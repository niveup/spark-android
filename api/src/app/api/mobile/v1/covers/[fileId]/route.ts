import { NextResponse } from "next/server";
import fs from "node:fs/promises";
import path from "node:path";
import os from "node:os";

export const maxDuration = 60;

const SAFE_FILE_ID = /^[A-Za-z0-9_-]{1,128}$/;
const FETCH_TIMEOUT_MS = 10_000;
const CACHE_TMP_DIR = path.join(os.tmpdir(), "spark_covers");
const LOCAL_CACHE_DIR = path.join(process.cwd(), "public", "covers");
const inFlightCovers = new Map<string, Promise<Buffer | null>>();

async function readIfExists(filePath: string): Promise<Buffer | null> {
  try {
    return await fs.readFile(filePath);
  } catch (err: unknown) {
    if ((err as NodeJS.ErrnoException)?.code === "ENOENT") return null;
    console.warn("Server disk cache read error:", err);
    return null;
  }
}

async function fetchCoverFromTelegram(fileId: string, token: string): Promise<{ buffer: Buffer; contentType: string } | { status: number; message: string }> {
  const fileRes = await fetch(
    `https://api.telegram.org/bot${token}/getFile?file_id=${encodeURIComponent(fileId)}`,
    { signal: AbortSignal.timeout(FETCH_TIMEOUT_MS) }
  );
  if (!fileRes.ok) {
    return { status: 502, message: "Telegram metadata request failed" };
  }
  const fileJson = (await fileRes.json()) as {
    ok: boolean;
    result?: { file_path?: string };
  };

  if (!fileJson.ok || !fileJson.result?.file_path) {
    return { status: 404, message: "File not found on Telegram" };
  }

  const imageRes = await fetch(
    `https://api.telegram.org/file/bot${token}/${fileJson.result.file_path}`,
    { signal: AbortSignal.timeout(FETCH_TIMEOUT_MS) }
  );
  if (!imageRes.ok) {
    return { status: 502, message: "Failed to download image from Telegram" };
  }

  const contentType = imageRes.headers.get("content-type") || "image/jpeg";
  if (!contentType.startsWith("image/") && contentType !== "application/octet-stream") {
    return { status: 502, message: "Invalid image response from upstream" };
  }

  const buffer = Buffer.from(await imageRes.arrayBuffer());
  if (buffer.length === 0) {
    return { status: 404, message: "Empty cover file" };
  }

  return {
    buffer,
    contentType: contentType === "application/octet-stream" ? "image/jpeg" : contentType,
  };
}

export async function GET(
  _req: Request,
  { params }: { params: Promise<{ fileId: string }> }
) {
  const { fileId } = await params;
  if (!fileId || !SAFE_FILE_ID.test(fileId)) {
    return new NextResponse("Invalid file ID", { status: 400 });
  }

  // 1. Check local disk or serverless /tmp asynchronously
  const localBuffer = await readIfExists(path.join(LOCAL_CACHE_DIR, `${fileId}.jpg`));
  const cachedBuffer = localBuffer ?? (await readIfExists(path.join(CACHE_TMP_DIR, `${fileId}.jpg`)));
  if (cachedBuffer) {
    return new NextResponse(new Uint8Array(cachedBuffer), {
      status: 200,
      headers: {
        "Content-Type": "image/jpeg",
        "Cache-Control": "public, max-age=31536000, immutable",
      },
    });
  }

  const token = process.env.TELEGRAM_BOT_TOKEN;
  if (!token) {
    return new NextResponse("Telegram bot not configured", { status: 500 });
  }

  try {
    // Deduplicate concurrent upstream fetches for the same cover
    let pending = inFlightCovers.get(fileId);
    if (!pending) {
      pending = (async () => {
        const res = await fetchCoverFromTelegram(fileId, token);
        if (!("buffer" in res)) {
          throw res;
        }
        try {
          await fs.mkdir(CACHE_TMP_DIR, { recursive: true });
          const tmpPath = path.join(CACHE_TMP_DIR, `${fileId}.${process.pid}.${Date.now()}.tmp`);
          const finalPath = path.join(CACHE_TMP_DIR, `${fileId}.jpg`);
          await fs.writeFile(tmpPath, res.buffer);
          await fs.rename(tmpPath, finalPath);
        } catch (saveErr) {
          console.warn("Could not save cover to disk cache:", saveErr);
        }
        return res.buffer;
      })().finally(() => {
        inFlightCovers.delete(fileId);
      });
      inFlightCovers.set(fileId, pending);
    }

    const buffer = await pending;
    if (!buffer) {
      return new NextResponse("Cover not found", { status: 404 });
    }

    return new NextResponse(new Uint8Array(buffer), {
      status: 200,
      headers: {
        "Content-Type": "image/jpeg",
        "Cache-Control": "public, max-age=31536000, immutable",
      },
    });
  } catch (err: unknown) {
    if (err && typeof err === "object" && "status" in err && "message" in err) {
      const typed = err as { status: number; message: string };
      return new NextResponse(typed.message, { status: typed.status });
    }
    console.error("Telegram cover stream error:", err);
    return new NextResponse("Cover temporarily unavailable", { status: 502 });
  }
}
