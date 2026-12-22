import { NextResponse } from "next/server";
import { z } from "zod";
import { fail } from "@/lib/api";
import { requireAuth } from "@/lib/auth";
import { db } from "@/lib/db";
import { decodeCursor, encodeCursor, toFeedItem } from "@/lib/feed";

const SavedQuery = z.object({
  limit: z.coerce.number().int().min(1).max(50).default(20),
  cursor: z.string().optional(),
  q: z.string().max(200).optional(),
});

// Contract: GET /items/saved — most-recently-saved first, substring search.
export async function GET(req: Request) {
  let authed;
  try {
    authed = await requireAuth(req);
  } catch (err) {
    console.error("GET /items/saved auth DB error:", err);
    return fail("INTERNAL", "Saved shelf temporarily unavailable. Please retry.");
  }
  if (!authed) return fail("UNAUTHORIZED", "Login required.");
  const url = new URL(req.url);
  const parsed = SavedQuery.safeParse(Object.fromEntries(url.searchParams));
  if (!parsed.success) return fail("VALIDATION", "Bad query params.");
  const q = parsed.data;

  let states;
  try {
    states = await db.itemState.findMany({
      where: { tokenHash: authed.tokenHash, saved: true },
      orderBy: { updatedAt: "desc" },
      include: { item: { include: { book: true } } },
    });
  } catch (err) {
    console.error("GET /items/saved DB error:", err);
    return fail("INTERNAL", "Could not load saved items right now. Please retry.");
  }
  let rows = states
    .filter((s) => s.item.status === "published")
    .map((s) => ({ item: s.item, state: s }));
  if (q.q) {
    const needle = q.q.toLowerCase();
    rows = rows.filter(
      ({ item }) =>
        item.title.toLowerCase().includes(needle) ||
        item.bodyMd.toLowerCase().includes(needle),
    );
  }
  const offset = decodeCursor(q.cursor ?? null);
  const page = rows.slice(offset, offset + q.limit);
  const nextOffset = offset + page.length;
  return NextResponse.json({
    data: page.map(({ item, state }) => toFeedItem(item, state)),
    nextCursor: nextOffset >= rows.length ? null : encodeCursor(nextOffset),
  });
}
