import { createHash } from "node:crypto";
import { NextResponse } from "next/server";
import { fail } from "@/lib/api";
import { rateLimited, requireAuth } from "@/lib/auth";
import { db } from "@/lib/db";

const ALLOWED_BOOK_TITLES = [
  "the 48 laws of power",
  "the laws of human nature",
  "the art of war",
  "atomic habits",
  "what is life",
  "why i am an atheist",
];

function isAllowedBook(title: string): boolean {
  const normalized = title.toLowerCase().replace(/[^a-z0-9]/g, " ").replace(/\s+/g, " ").trim();
  return ALLOWED_BOOK_TITLES.some((allowed) => {
    const normAllowed = allowed.toLowerCase().replace(/[^a-z0-9]/g, " ").replace(/\s+/g, " ").trim();
    return normalized.includes(normAllowed) || normAllowed.includes(normalized);
  });
}

// Contract: GET /api/mobile/v1/books — list all books with covers, chapters & audio
export async function GET(req: Request) {
  let authed;
  try {
    authed = await requireAuth(req);
  } catch (err) {
    console.error("GET /books auth DB error:", err);
    return fail("INTERNAL", "Library temporarily unavailable. Please try again.");
  }
  if (!authed) return fail("UNAUTHORIZED", "Login required.");
  if (rateLimited(`books:${authed.tokenHash}`, 60)) {
    return fail("RATE_LIMITED", "Too many requests. Please slow down.");
  }

  let books;
  try {
    books = await db.book.findMany({
      orderBy: { createdAt: "asc" },
      select: {
        id: true,
        title: true,
        author: true,
        coverUrl: true,
        audioUrl: true,
        isPublicDomain: true,
        isEditorsChoice: true,
        category: true,
        items: {
          where: { status: "published" },
          orderBy: { createdAt: "asc" },
          select: {
            id: true,
            title: true,
            type: true,
            audioUrl: true,
            durationMs: true,
            actionLine: true,
          },
        },
      },
    });
  } catch (err) {
    console.error("GET /books DB error:", err);
    return fail("INTERNAL", "Could not load library right now. Please retry.");
  }

  const allowedBooks = books.filter((b) => isAllowedBook(b.title));

  const data = allowedBooks.map((b) => ({
    id: b.id,
    title: b.title,
    author: b.author || "Unknown",
    coverUrl: b.coverUrl,
    isPublicDomain: b.isPublicDomain,
    isEditorsChoice: b.isEditorsChoice ?? false,
    category: b.category ?? null,
    hasAudio: !!b.audioUrl || b.items.some((it) => !!it.audioUrl),
    chapterCount: b.items.length,
    chapters: b.items.map((it) => ({
      id: it.id,
      title: it.title,
      type: it.type,
      audioUrl: it.audioUrl,
      durationMs: it.durationMs,
      actionLine: it.actionLine,
    })),
  }));

  const body = JSON.stringify({ data });
  const etag = `W/"${createHash("sha256").update(body).digest("hex").slice(0, 16)}"`;
  const headers = {
    "Content-Type": "application/json; charset=utf-8",
    // Authenticated endpoint: never mark public for shared caches.
    "Cache-Control": "private, max-age=60, stale-while-revalidate=600",
    ETag: etag,
  };

  if (req.headers.get("if-none-match") === etag) {
    return new NextResponse(null, { status: 304, headers });
  }

  return new NextResponse(body, { status: 200, headers });
}
