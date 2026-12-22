import fs from "node:fs/promises";
import path from "node:path";
import { ok, fail } from "@/lib/api";

const SUBTITLES_DIR = path.join(process.cwd(), "src", "lib", "subtitles");
const MAX_CACHE_ENTRIES = 80;
const subtitleMemoryCache = new Map<string, unknown[]>();
const missingKeyCache = new Set<string>();

function candidateKeys(safeKey: string): string[] {
  const keys = [safeKey];
  if (safeKey.startsWith("the-laws-of-human-nature_")) {
    keys.push(safeKey.replace("the-laws-of-human-nature_", "human_nature_"));
  } else if (safeKey.startsWith("human_nature_")) {
    keys.push(safeKey.replace("human_nature_", "the-laws-of-human-nature_"));
  }
  return keys;
}

function setCachedSubtitles(key: string, data: unknown[]) {
  if (subtitleMemoryCache.size >= MAX_CACHE_ENTRIES) {
    const oldest = subtitleMemoryCache.keys().next().value;
    if (oldest) subtitleMemoryCache.delete(oldest);
  }
  subtitleMemoryCache.set(key, data);
}

export async function GET(
  _req: Request,
  { params }: { params: Promise<{ key: string }> }
) {
  const { key } = await params;
  const safeKey = (key ?? "").replace(/[^a-zA-Z0-9_\-]/g, "");
  if (!safeKey) return fail("VALIDATION", "Missing subtitle key");

  const cachedData = subtitleMemoryCache.get(safeKey);
  if (cachedData) {
    const res = ok(cachedData);
    res.headers.set("Cache-Control", "public, s-maxage=86400, stale-while-revalidate=604800");
    return res;
  }

  if (missingKeyCache.has(safeKey)) {
    const res = ok([]);
    res.headers.set("Cache-Control", "public, s-maxage=3600, stale-while-revalidate=86400");
    return res;
  }

  for (const k of candidateKeys(safeKey)) {
    const filePath = path.join(SUBTITLES_DIR, `${k}.json`);
    try {
      const raw = await fs.readFile(filePath, "utf-8");
      const content = JSON.parse(raw);
      const list = Array.isArray(content) ? content : [];
      setCachedSubtitles(safeKey, list);
      const res = ok(list);
      res.headers.set("Cache-Control", "public, s-maxage=86400, stale-while-revalidate=604800");
      return res;
    } catch (err: unknown) {
      if ((err as NodeJS.ErrnoException)?.code === "ENOENT") continue;
      console.error(`Failed reading subtitles for ${safeKey}:`, err);
      return fail("INTERNAL", "Could not load transcript right now.");
    }
  }

  if (missingKeyCache.size < 200) {
    missingKeyCache.add(safeKey);
  }
  const res = ok([]);
  res.headers.set("Cache-Control", "public, s-maxage=3600, stale-while-revalidate=86400");
  return res;
}
