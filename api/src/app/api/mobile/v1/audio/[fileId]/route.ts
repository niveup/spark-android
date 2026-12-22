import { NextResponse } from "next/server";
import fsSync from "node:fs";
import fs from "node:fs/promises";
import path from "node:path";
import os from "node:os";
import { Readable } from "node:stream";

// Up to 5 minutes execution on Vercel Fluid Compute
export const maxDuration = 300;

const SAFE_FILE_ID = /^[A-Za-z0-9_-]{1,128}$/;
// Telegram getFile paths expire after ~1 hour; refresh proactively at 45 minutes.
const FILE_INFO_TTL_MS = 45 * 60 * 1000;
const METADATA_TIMEOUT_MS = 10_000;
const AUDIO_TMP_DIR = path.join(os.tmpdir(), "spark_audio");
const LOCAL_AUDIO_DIR = path.join(process.cwd(), "public", "audio");
const MANIFESTS_DIR = path.join(process.cwd(), "src", "lib", "audio_manifests");

interface TelegramFileInfo {
  filePath: string;
  fileSize: number;
  cachedAt: number;
}

const fileInfoCache = new Map<string, TelegramFileInfo>();
const manifestCache = new Map<string, string[]>();
let manifestsLoaded = false;

async function loadManifests() {
  if (manifestsLoaded) return;
  try {
    const files = await fs.readdir(MANIFESTS_DIR);
    await Promise.all(
      files
        .filter((f) => f.endsWith(".json"))
        .map(async (f) => {
          try {
            const raw = await fs.readFile(path.join(MANIFESTS_DIR, f), "utf-8");
            const list = JSON.parse(raw);
            if (Array.isArray(list)) {
              for (const item of list) {
                const key = item.audio_key || item.audioKey;
                const ids = item.telegram_file_ids || item.telegramFileIds;
                if (key && Array.isArray(ids) && ids.length > 0) {
                  manifestCache.set(key, ids);
                }
              }
            }
          } catch (err) {
            console.warn(`Skipping invalid audio manifest ${f}:`, err);
          }
        })
    );
  } catch (err: unknown) {
    if ((err as NodeJS.ErrnoException)?.code !== "ENOENT") {
      console.warn("Could not read audio manifests directory:", err);
    }
  }
  manifestsLoaded = true;
}

async function findManifestEntry(fileId: string): Promise<string[] | null> {
  await loadManifests();
  return manifestCache.get(fileId) || null;
}

async function getTelegramFileInfo(
  fileId: string,
  token: string,
  forceRefresh = false
): Promise<TelegramFileInfo> {
  const cached = fileInfoCache.get(fileId);
  if (!forceRefresh && cached && Date.now() - cached.cachedAt < FILE_INFO_TTL_MS) {
    return cached;
  }

  const fileRes = await fetch(
    `https://api.telegram.org/bot${token}/getFile?file_id=${encodeURIComponent(fileId)}`,
    { signal: AbortSignal.timeout(METADATA_TIMEOUT_MS) }
  );
  if (!fileRes.ok) {
    throw new Error(`Telegram metadata error (${fileRes.status}) for ID: ${fileId}`);
  }
  const fileJson = (await fileRes.json()) as {
    ok: boolean;
    result?: { file_path?: string; file_size?: number };
  };

  if (!fileJson.ok || !fileJson.result?.file_path) {
    throw new Error(`File not found on Telegram for ID: ${fileId}`);
  }

  const info: TelegramFileInfo = {
    filePath: fileJson.result.file_path,
    fileSize: fileJson.result.file_size || 0,
    cachedAt: Date.now(),
  };
  fileInfoCache.set(fileId, info);
  return info;
}

async function statIfExists(filePath: string): Promise<fsSync.Stats | null> {
  try {
    return await fs.stat(filePath);
  } catch (err: unknown) {
    if ((err as NodeJS.ErrnoException)?.code === "ENOENT") return null;
    throw err;
  }
}

export async function GET(
  req: Request,
  { params }: { params: Promise<{ fileId: string }> }
) {
  const { fileId } = await params;
  if (!fileId || !SAFE_FILE_ID.test(fileId)) {
    return new NextResponse("Invalid file ID", { status: 400 });
  }

  // 1. Resolve cached file from local disk or serverless writable /tmp asynchronously
  const localCandidate = path.join(LOCAL_AUDIO_DIR, `${fileId}.mp3`);
  const tmpCandidate = path.join(AUDIO_TMP_DIR, `${fileId}.mp3`);

  let cachedFilePath: string | null = null;
  let cachedStat = await statIfExists(localCandidate).catch(() => null);
  if (cachedStat) {
    cachedFilePath = localCandidate;
  } else {
    cachedStat = await statIfExists(tmpCandidate).catch(() => null);
    if (cachedStat) cachedFilePath = tmpCandidate;
  }

  if (cachedFilePath && cachedStat) {
    try {
      const fileSize = cachedStat.size;
      const range = req.headers.get("range");

      if (range) {
        const match = range.match(/^bytes=(\d+)-(\d*)$/);
        if (!match) {
          return new NextResponse("Invalid range header", { status: 416 });
        }
        const start = parseInt(match[1], 10);
        const end = match[2] ? parseInt(match[2], 10) : fileSize - 1;

        if (!Number.isFinite(start) || !Number.isFinite(end) || start > end || start >= fileSize || end >= fileSize) {
          return new NextResponse("Requested range not satisfiable", {
            status: 416,
            headers: { "Content-Range": `bytes */${fileSize}` },
          });
        }

        const chunkSize = end - start + 1;
        const nodeStream = fsSync.createReadStream(cachedFilePath, { start, end });
        const webStream = Readable.toWeb(nodeStream);

        return new NextResponse(webStream as unknown as BodyInit, {
          status: 206,
          headers: {
            "Content-Range": `bytes ${start}-${end}/${fileSize}`,
            "Accept-Ranges": "bytes",
            "Content-Length": chunkSize.toString(),
            "Content-Type": "audio/mpeg",
            "Cache-Control": "public, max-age=31536000, immutable",
          },
        });
      }

      const nodeStream = fsSync.createReadStream(cachedFilePath);
      const webStream = Readable.toWeb(nodeStream);

      return new NextResponse(webStream as unknown as BodyInit, {
        status: 200,
        headers: {
          "Content-Length": fileSize.toString(),
          "Content-Type": "audio/mpeg",
          "Accept-Ranges": "bytes",
          "Cache-Control": "public, max-age=31536000, immutable",
        },
      });
    } catch (err) {
      console.error("Error streaming local audio file:", err);
    }
  }

  // 2. Direct instant streaming from Telegram with multi-part range mapping
  const token = process.env.TELEGRAM_BOT_TOKEN;
  if (!token) {
    return new NextResponse("Telegram bot not configured", { status: 500 });
  }

  const manifestParts = await findManifestEntry(fileId);
  const targetFileIds = manifestParts && manifestParts.length > 0 ? manifestParts : [fileId];

  try {
    // Resolve metadata for all parts in parallel
    const partsInfo = await Promise.all(
      targetFileIds.map((id) => getTelegramFileInfo(id, token))
    );

    const totalSize = partsInfo.reduce((sum, p) => sum + p.fileSize, 0);
    if (totalSize === 0) {
      return new NextResponse("Empty audio file", { status: 404 });
    }

    const rangeHeader = req.headers.get("range");
    let start = 0;
    let end = totalSize - 1;

    if (rangeHeader) {
      const match = rangeHeader.match(/^bytes=(\d+)-(\d*)$/);
      if (!match) {
        return new NextResponse("Invalid range header", { status: 416 });
      }
      start = parseInt(match[1], 10);
      if (match[2]) {
        end = parseInt(match[2], 10);
      }
    }

    if (end >= totalSize) end = totalSize - 1;
    if (!Number.isFinite(start) || !Number.isFinite(end) || start > end || start >= totalSize) {
      return new NextResponse(null, {
        status: 416,
        headers: { "Content-Range": `bytes */${totalSize}` },
      });
    }

    // Determine which part contains the requested `start` offset
    let currentOffset = 0;
    let targetPartIndex = 0;
    let partStart = 0;

    for (let i = 0; i < partsInfo.length; i++) {
      const p = partsInfo[i];
      if (start < currentOffset + p.fileSize) {
        targetPartIndex = i;
        partStart = start - currentOffset;
        break;
      }
      currentOffset += p.fileSize;
    }

    let targetPart = partsInfo[targetPartIndex];
    const partRemaining = targetPart.fileSize - partStart;
    const requestedChunk = end - start + 1;
    const chunkLength = Math.min(requestedChunk, partRemaining);
    const partEnd = partStart + chunkLength - 1;
    const actualEnd = start + chunkLength - 1;

    let tgRes = await fetch(
      `https://api.telegram.org/file/bot${token}/${targetPart.filePath}`,
      { headers: { Range: `bytes=${partStart}-${partEnd}` } }
    );

    // Telegram file paths expire after ~1 hour: refresh once on 403/404.
    if (tgRes.status === 403 || tgRes.status === 404) {
      const targetId = targetFileIds[targetPartIndex];
      fileInfoCache.delete(targetId);
      targetPart = await getTelegramFileInfo(targetId, token, true);
      tgRes = await fetch(
        `https://api.telegram.org/file/bot${token}/${targetPart.filePath}`,
        { headers: { Range: `bytes=${partStart}-${partEnd}` } }
      );
    }

    if (!tgRes.ok && tgRes.status !== 206) {
      return new NextResponse(`Source streaming error: ${tgRes.statusText}`, {
        status: tgRes.status,
      });
    }

    const responseHeaders = new Headers();
    responseHeaders.set("Content-Type", "audio/mpeg");
    responseHeaders.set("Accept-Ranges", "bytes");
    responseHeaders.set("Cache-Control", "public, max-age=31536000, immutable");
    responseHeaders.set("Content-Length", String(chunkLength));
    responseHeaders.set("Content-Range", `bytes ${start}-${actualEnd}/${totalSize}`);

    return new NextResponse(tgRes.body, {
      status: 206,
      headers: responseHeaders,
    });
  } catch (err: unknown) {
    console.error("Audio streaming error:", err);
    return new NextResponse("Audio stream temporarily unavailable", { status: 502 });
  }
}
