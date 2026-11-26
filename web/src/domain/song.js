// SPDX-License-Identifier: GPL-3.0-or-later
// «Polipo rosso» as the teacher sings it in class (as in the Android app: domain/model/Song.kt).
import { Ladder } from "./music.js";

const notes = (...v) => { const out = []; for (let k = 0; k < v.length; k += 2) out.push({ semis: v[k], beats: v[k + 1] }); return out; };
const part = (id, label, named, bass, list) => Object.freeze({ id, label, named, bass, notes: list });

/** The parts of the song. Where the song names its notes the part is `named`. */
export const SongPart = Object.freeze({
  VERSE_1: part("VERSE_1", "La canzone", false, false, notes(
    4, 1, 2, .5, 4, .5, 0, 1, 7, 1,                       // Polipo rosso,
    4, .5, 7, .5, 5, .5, 4, .5, 2, 2,                     // oggi che farai?
    5, 1, 2, .5, 5, .5, 4, .5, 5, .5, 7, 1,               // Con i tuoi tentacoli
    5, .5, 4, .5, 2, .5, 0, .5, 2, 2)),                   // ti arrampicherai.
  VERSE_2: part("VERSE_2", "La canzone", false, false, notes(
    9, .5, 7, .5, 5, .5, 4, .5, 2, .5, 4, .5, 5, .5, 2, .5,
    4, .5, 2, .5, 0, 3,
    2, .5, 4, .5, 5, .5, 2, .5, 7, .5, 4, .5, 0, .5, 4, .5,  // per sperimentare gli intervalli
    -3, .5, 0, .5, -1, .5, 2, .5, 0, 2)),
  INTERVALS: part("INTERVALS", "Gli intervalli", true, false, [0, 2, 0, 4, 0, 5, 0, 7, 0, 9, 0, 11, 0, 12].map(s => ({ semis: s, beats: 1 }))),
  DOWN: part("DOWN", "La scala", true, false, notes(11, .5, 9, .5, 7, .5, 5, .5, 4, .5, 2, .5, 0, 1)),
  ARP: part("ARP", "L'arpeggio", true, false, notes(4, 1, 7, 1, 4, 1)),         // the Do of the cadence ends it
  CADENCE: part("CADENCE", "La cadenza", true, true, notes(0, 2, 5, 2, 0, 2, -5, 2, 0, 3)),
  // the scale and the arpeggio as they stand alone, from Do to Do, when a piece is played by itself
  SCALE: part("SCALE", "La scala", true, false, notes(12, 1, 11, .5, 9, .5, 7, .5, 5, .5, 4, .5, 2, .5, 0, 2)),
  ARPEGGIO: part("ARPEGGIO", "L'arpeggio", true, false, notes(0, 1, 4, 1, 7, 1, 4, 1, 0, 2))
});
export const WHOLE = [SongPart.VERSE_1, SongPart.VERSE_2, SongPart.INTERVALS, SongPart.DOWN, SongPart.ARP, SongPart.CADENCE];

const DOMINANT = [-5, -1, 2, 5];                            // the chord that leads into the next scale

/**
 * The song as moments: { atBeats, scale, label, midis, namedRung (-1 where nothing is named), perch (-1 below the ladder),
 *   ref (which note of the song it is, to find it in the recording) }.
 * @returns {{events: object[], lengthBeats: number}}
 */
export function compose(scales, parts = WHOLE) {
  const events = [];
  let at = 0;
  scales.forEach((scale, pass) => {
    const tonic = scale.tonicMidi;
    if (pass > 0) {
      events.push({ atBeats: at, scale, label: "", midis: DOMINANT.map(s => tonic + s), namedRung: -1, perch: -1,
                    ref: scale.id + ":DOMINANT" });
      at += 2;
    }
    parts.forEach(p => p.notes.forEach((n, i) => {
      const rung = Ladder.rungOf(n.semis), midi = tonic + n.semis;
      events.push({ atBeats: at, scale, label: p.label, midis: p.bass ? [midi - 12, midi] : [midi],
                    namedRung: p.named ? rung : -1, perch: n.semis >= 0 ? rung : -1, ref: `${scale.id}:${p.id}:${i}` });
      at += n.beats;
    }));
  });
  return { events, lengthBeats: at };
}
