// SPDX-License-Identifier: GPL-3.0-or-later
// The levels, the path and the rules (as in the Android app: domain/game/Levels.kt).
// The ear comes first and the names after, as in the thesis «Giochiamo a leggere la musica?»
// (the body and the ear, then the ladder, then the names).
import { Ladder } from "./music.js";
import { SongPart } from "./song.js";

export const Kind = Object.freeze({
  UP_DOWN: "UP_DOWN",   // two notes: did the octopus go up or down?
  WHERE: "WHERE",       // Do, then another note: touch the rung of the second one
  SEEK: "SEEK",         // Do, then another note: try the rungs, and say "here" on the octopus; no mistake, only looking
  FIND: "FIND",         // the voice names a note: touch its rung
  NAME: "NAME",         // a rung lights: choose its name among bubbles
  ECHO: "ECHO"          // two notes, then three, by step: walk the same way on the rungs
});
/** In the levels for the ear no name is shown and the octopus hides in a cloud of ink. */
export const byEar = kind => kind === Kind.UP_DOWN || kind === Kind.WHERE || kind === Kind.SEEK || kind === Kind.ECHO;

/** A level: its kind, the rungs in play, the piece of the song after it (null: all of it), the sentence that explains it,
 * and the rungs in play when the levels are long. */
const level = (kind, rungs, song, introClip, longRungs = rungs) => Object.freeze({ kind, rungs, song, introClip, longRungs });
const TO_SOL = [0, 1, 2, 3, 4];

export const LEVELS = Object.freeze([
  level(Kind.UP_DOWN, Ladder.ALL, [SongPart.VERSE_1], "su_giu"),
  // long: the whole arpeggio of the «tuffo» (I, III, V, VIII), sung in every lesson from the first year
  level(Kind.WHERE, [0, 2, 4], [SongPart.ARPEGGIO], "dove", [0, 2, 4, 7]),
  level(Kind.SEEK, TO_SOL, [SongPart.INTERVALS], "cerca"),
  level(Kind.FIND, [0, 1, 2], [SongPart.VERSE_2], "polipo"),
  level(Kind.FIND, TO_SOL, [SongPart.SCALE], null),
  level(Kind.NAME, Ladder.ALL, [SongPart.CADENCE], null),
  level(Kind.ECHO, Ladder.ALL, null, "eco")
]);

/** How long things last and how much is asked. */
export function rules(over = {}) {
  return Object.freeze(Object.assign({
    starsPerLevel: 2, mostQuestions: 4, long: false, levelsPerSitting: 3,
    hintFromMistake: 2, choices: 3, noteMs: 780, stepMs: 950
  }, over));
}
/** Two right answers a level (up to four questions), or four (up to eight, with the whole arpeggio). */
export const rulesForAnswers = answers => rules({ starsPerLevel: answers, mostQuestions: answers * 2, long: answers > 2 });
