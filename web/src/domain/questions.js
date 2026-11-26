// SPDX-License-Identifier: GPL-3.0-or-later
// What the game asks, one maker for each kind of level (Strategy; as in the Android app: domain/game/Questions.kt).
// A question is { type, target?, ... }; a new kind of level is a new maker, the session does not change.
import { Ladder } from "./music.js";
import { Kind } from "./levels.js";

/** Random numbers that tests can repeat: mulberry32. */
export function seeded(seed) {
  let a = seed >>> 0;
  const next = () => { a = (a + 0x6D2B79F5) >>> 0; let t = a; t = Math.imul(t ^ (t >>> 15), t | 1); t ^= t + Math.imul(t ^ (t >>> 7), t | 61); return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
  return { next, int: n => Math.floor(next() * n), bool: () => next() < 0.5, pick: list => list[Math.floor(next() * list.length)],
           shuffle: list => { const out = list.slice(); for (let i = out.length - 1; i > 0; i--) { const j = Math.floor(next() * (i + 1)); [out[i], out[j]] = [out[j], out[i]]; } return out; } };
}
export const randomSource = () => seeded((Math.random() * 2 ** 32) >>> 0);

/**
 * What makes two questions the same: in the levels of the names the name (the Do above is a Do too),
 * in the levels for the ear the rung (the Do above is another sound to find).
 */
export const noteKey = (level, scale, rung) => (level.kind === Kind.FIND || level.kind === Kind.NAME ? "n" + scale.nameOf(rung).key : "r" + rung);

/**
 * A rung of the level that is not the one before, drawn in turns: the notes of the level all come once before any
 * comes again, so a level makes the child hear all of them.
 * c = { level, scale, random, last, near, clean, choices, used }
 */
export function fresh(c) {
  const key = r => noteKey(c.level, c.scale, r);
  const notLast = c.level.rungs.filter(r => c.last == null || key(r) !== key(c.last));
  const usedKeys = new Set(c.used.map(key));
  const untouched = notLast.filter(r => !usedKeys.has(key(r)));
  return c.random.pick(untouched.length ? untouched : notLast);
}

/** Far apart at first (a fifth or more), nearer after every right answer, then next to each other. */
export function upDown(c) {
  const r = c.random;
  const span = c.near === 0 ? 4 + r.int(4) : c.near === 1 ? 2 + r.int(2) : 1;
  let from;
  do { from = r.int(Ladder.RUNGS); } while (from - span < 0 && from + span > 7);
  const to = from + span > 7 ? from - span : from - span < 0 ? from + span : from + (r.bool() ? span : -span);
  return { type: "UpDown", from, to, up: to > from, target: null };
}
export const where = c => ({ type: "Where", target: fresh(c) });
export const seek = c => ({ type: "Seek", target: fresh(c) });
export const find = c => ({ type: "Find", target: fresh(c) });
export function nameIt(c) {
  const target = fresh(c), right = c.scale.nameOf(target);
  const seen = new Set([right.key]), others = [];
  c.level.rungs.forEach(r => { const n = c.scale.nameOf(r); if (!seen.has(n.key)) { seen.add(n.key); others.push(n); } });
  return { type: "NameIt", target, offered: c.random.shuffle(c.random.shuffle(others).slice(0, c.choices - 1).concat(right)) };
}
/** Two notes, then three after the first star; always by step, from a rung that is shown. */
export function echo(c) {
  const way = [c.random.int(Ladder.RUNGS)];
  while (way.length < (c.clean >= 1 ? 3 : 2)) {
    const next = way[way.length - 1] + (c.random.bool() ? 1 : -1);
    if (next >= 0 && next <= 7) way.push(next);
  }
  return { type: "Echo", way, target: null };
}

export const standardMakers = () => ({
  [Kind.UP_DOWN]: upDown, [Kind.WHERE]: where, [Kind.SEEK]: seek, [Kind.FIND]: find, [Kind.NAME]: nameIt, [Kind.ECHO]: echo
});
