import type { Book, FeedItem as DbItem, ItemState as DbState } from "../../generated/prisma/client";

// Contract FeedItem serializer (DB row -> API shape).
export type ApiFeedItem = {
  id: string;
  type: string;
  title: string;
  bodyMd: string;
  actionLine: string;
  topicTags: string[];
  language: string;
  estSeconds: number;
  progressMs: number | null; // Phase 6 audiobook resume; null until then
  quiz: { options: string[]; correctIndex: number; explanation: string } | null;
  audioUrl: string | null;
  durationMs: number | null;
  book: { id: string; title: string; author: string; coverUrl: string | null } | null;
  sourceType: string;
  sourceRef: string;
  license: string;
  isAiGenerated: boolean;
  isGrounded: boolean;
  // Per-device interaction state (additive v1.1): the app renders ♥/👍 from the
  // server on a fresh session instead of guessing.
  saved: boolean;
  liked: boolean | null; // null = no rating
  dismissed: boolean;
  publishedAt: string;
};

export type ItemWithBook = DbItem & { book: Book | null };

export function toFeedItem(item: ItemWithBook, state?: DbState | null): ApiFeedItem {
  const quizRaw = item.quizJson as {
    options?: string[];
    correctIndex?: number;
    explanation?: string;
  } | null;
  return {
    id: item.id,
    type: item.type,
    title: item.title,
    bodyMd: item.bodyMd,
    actionLine: item.actionLine,
    topicTags: item.topicTags,
    language: item.language,
    estSeconds: item.estSeconds,
    progressMs: state?.progressMs ?? null,
    quiz:
      item.type === "quiz" && quizRaw
        ? {
            options: quizRaw.options ?? [],
            correctIndex: quizRaw.correctIndex ?? 0,
            explanation: quizRaw.explanation ?? "",
          }
        : null,
    audioUrl: item.audioUrl,
    durationMs: item.durationMs,
    book: item.book
      ? { id: item.book.id, title: item.book.title, author: item.book.author ?? "", coverUrl: item.book.coverUrl }
      : null,
    sourceType: item.sourceType,
    sourceRef: item.sourceRef,
    license: item.license,
    isAiGenerated: item.isAiGenerated,
    isGrounded: item.isGrounded,
    saved: state?.saved ?? false,
    liked: state?.liked ?? null,
    dismissed: state?.dismissed ?? false,
    publishedAt: (item.publishedAt ?? item.createdAt).toISOString(),
  };
}

export type ApiItemState = {
  itemId: string;
  seenAt: string | null;
  saved: boolean;
  liked: boolean | null;
  dismissed: boolean;
  dwellMs: number;
  srsDueAt: string | null;
};

export function toItemState(itemId: string, s: DbState): ApiItemState {
  return {
    itemId,
    seenAt: s.seenAt?.toISOString() ?? null,
    saved: s.saved,
    liked: s.liked,
    dismissed: s.dismissed,
    dwellMs: s.dwellMs,
    srsDueAt: s.srsDueAt?.toISOString() ?? null,
  };
}

// --- Ranking v1 (contract §GET /feed, no ML) ---
// 1. SRS-due first · 2. unseen from liked/saved topics · 3. ~20% exploration
// 4. never seen-within-30d unless saved. Deterministic per seed (sessionId).
// 5. Balanced mix across content buckets (books/concepts, quotes, audiobooks)
//    so the feed never clumps all quotes or all chapters of one book together.

// Minimal shapes so the ranker is unit-testable with plain objects (no DB rows).
export type RankableItem = {
  id: string;
  topicTags: string[];
  type?: string;
  bookId?: string | null;
};
export type RankableState = {
  itemId: string;
  seenAt: Date | null;
  saved: boolean;
  liked: boolean | null;
  srsDueAt: Date | null;
};

export function hashSeed(seed: string): number {
  let h = 2166136261;
  for (let i = 0; i < seed.length; i++) {
    h ^= seed.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return h >>> 0;
}

export function mulberry32(seed: number): () => number {
  let a = seed;
  return () => {
    a |= 0;
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function shuffleWith<T>(arr: T[], rand: () => number): T[] {
  const copy = [...arr];
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(rand() * (i + 1));
    const t = copy[i]!;
    copy[i] = copy[j]!;
    copy[j] = t;
  }
  return copy;
}

/** Avoid two consecutive items from the same book when alternatives exist. */
function spreadBooks<T extends RankableItem>(items: T[]): T[] {
  if (items.length <= 2) return items;
  const pool = [...items];
  const out: T[] = [];
  let lastBook: string | null = null;
  while (pool.length > 0) {
    let idx = pool.findIndex((it) => !it.bookId || it.bookId !== lastBook);
    if (idx === -1) idx = 0;
    const picked = pool.splice(idx, 1)[0]!;
    out.push(picked);
    lastBook = picked.bookId ?? null;
  }
  return out;
}

function bucketOf(type?: string): "quote" | "audio" | "book" {
  if (type === "quote") return "quote";
  if (type === "audio") return "audio";
  return "book";
}

export function rankFeed<T extends RankableItem>(
  items: T[],
  statesById: Map<string, RankableState>,
  seed: string,
  /** Refill mode (feed?excludeSeen=false): unseen first, then recently seen cards. */
  includeSeen = false,
): T[] {
  const now = Date.now();
  const thirtyDaysAgo = now - 30 * 24 * 60 * 60 * 1000;
  const likedTopics = new Set<string>();
  for (const s of statesById.values()) {
    if (s.saved || s.liked === true) {
      const item = items.find((i) => i.id === s.itemId);
      item?.topicTags.forEach((t) => likedTopics.add(t));
    }
  }
  const due: T[] = [];
  const preferred: T[] = [];
  const explore: T[] = [];
  const recentPool: T[] = [];
  for (const item of items) {
    const st = statesById.get(item.id);
    if (st?.srsDueAt && st.srsDueAt.getTime() <= now) {
      due.push(item); // rule 1 — before rule 4 on purpose (see header)
      continue;
    }
    const seenRecently = !!st?.seenAt && st.seenAt.getTime() > thirtyDaysAgo;
    if (seenRecently && !st?.saved) {
      if (includeSeen) recentPool.push(item);
      continue;
    }
    if (st?.seenAt) {
      explore.push(item); // seen long ago / saved
      continue;
    }
    if (item.topicTags.some((t) => likedTopics.has(t))) preferred.push(item);
    else explore.push(item);
  }

  const rand = mulberry32(hashSeed(seed));
  const mixGroup = (pool: T[]): T[] => {
    const buckets: Record<"book" | "quote" | "audio", T[]> = {
      book: [],
      quote: [],
      audio: [],
    };
    for (const item of pool) {
      buckets[bucketOf(item.type)].push(item);
    }
    const orderBase: ("book" | "quote" | "audio")[] = ["book", "quote", "audio"];
    const start = Math.floor(rand() * orderBase.length);
    const rotatedKeys = [
      orderBase[start]!,
      orderBase[(start + 1) % 3]!,
      orderBase[(start + 2) % 3]!,
    ];
    const queues = rotatedKeys
      .map((k) => spreadBooks(buckets[k]))
      .filter((q) => q.length > 0);

    const mixed: T[] = [];
    const indices = queues.map(() => 0);
    let remaining = pool.length;
    while (remaining > 0) {
      for (let qi = 0; qi < queues.length; qi++) {
        const q = queues[qi]!;
        const idx = indices[qi]!;
        if (idx < q.length) {
          mixed.push(q[idx]!);
          indices[qi] = idx + 1;
          remaining--;
        }
      }
    }
    return mixed;
  };

  const shuffledDue = spreadBooks(shuffleWith(due, rand));
  const shuffledPref = shuffleWith(preferred, rand);
  const shuffledExpPool = shuffleWith(explore, rand);

  // Interleave ~20% exploration into preferred items, then append remaining explore.
  const exp: T[] = [];
  const rest: T[] = [];
  for (const item of shuffledExpPool) {
    (rand() < 0.2 ? exp : rest).push(item);
  }
  const main = [...shuffledPref, ...rest];
  const combined: T[] = [];
  let ei = 0;
  for (let i = 0; i < main.length; i++) {
    combined.push(main[i]!);
    if (ei < exp.length && i % 4 === 3) combined.push(exp[ei++]!);
  }
  while (ei < exp.length) combined.push(exp[ei++]!);

  const unseenMixed = mixGroup(combined);
  const recentMixed = recentPool.length > 0 ? mixGroup(shuffleWith(recentPool, rand)) : [];

  return [...shuffledDue, ...unseenMixed, ...recentMixed];
}

export function encodeCursor(offset: number): string {
  return Buffer.from(JSON.stringify({ o: offset })).toString("base64url");
}

export function decodeCursor(cursor: string | null): number {
  if (!cursor) return 0;
  try {
    const parsed = JSON.parse(Buffer.from(cursor, "base64url").toString("utf8")) as {
      o?: number;
    };
    return Number.isInteger(parsed.o) && (parsed.o ?? 0) >= 0 ? (parsed.o as number) : 0;
  } catch {
    return 0; // unknown cursor -> first page (app treats cursors as opaque)
  }
}
