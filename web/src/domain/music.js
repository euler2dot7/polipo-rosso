// SPDX-License-Identifier: GPL-3.0-or-later
// The note ladder, the names of the notes and the scales (as in the Android app: domain/model/Music.kt).

/** The ladder: eight rungs, a tone or a semitone apart. */
export const Ladder = Object.freeze({
  RUNGS: 8,
  SEMIS: [0, 2, 4, 5, 7, 9, 11, 12],
  ALL: [0, 1, 2, 3, 4, 5, 6, 7],
  ROMAN: ["I", "II", "III", "IV", "V", "VI", "VII", "VIII"],
  /** The rung of a pitch `semis` above the first degree, in any octave; -1 when it is not on the ladder. */
  rungOf(semis) {
    if (semis === 12) return 7;
    const i = this.SEMIS.indexOf(((semis % 12) + 12) % 12);
    return i === 7 ? -1 : i;
  },
  /** The colours of the degrees: I yellow, IV pink, V blue (the VIII is a first again, drawn grey on the sheet). */
  colourOf(rung) { return { 0: "yellow", 3: "pink", 4: "blue" }[rung] || null; }
});

const STEPS = ["Do", "Re", "Mi", "Fa", "Sol", "La", "Si"];
const NATURAL = [0, 2, 4, 5, 7, 9, 11];

/** The name of a note: a step of Do Re Mi Fa Sol La Si, sharp or not. */
export class NoteName {
  constructor(step, sharp = false) { this.step = step; this.sharp = sharp; Object.freeze(this); }
  get label() { return STEPS[this.step] + (this.sharp ? "♯" : ""); }
  /** The voice clip that says it. */
  get clip() { return "n" + this.step + (this.sharp ? "s" : ""); }
  equals(other) { return !!other && other.step === this.step && other.sharp === this.sharp; }
  get key() { return this.step + (this.sharp ? "s" : ""); }
}

/** The scale of the day: its first note and where it sounds (MIDI). Re carries Fa♯ and Do♯. */
export class Scale {
  constructor(id, step, tonicMidi) { this.id = id; this.step = step; this.tonicMidi = tonicMidi; Object.freeze(this); }
  get label() { return STEPS[this.step]; }
  midiOf(rung) { return this.tonicMidi + Ladder.SEMIS[rung]; }
  nameOf(rung) {
    const step = (this.step + rung) % 7;
    const pitch = ((this.midiOf(rung) % 12) + 12) % 12;
    return new NoteName(step, pitch === (NATURAL[step] + 1) % 12);
  }
}
Scale.DO = new Scale("DO", 0, 60);
Scale.RE = new Scale("RE", 1, 62);
Scale.ALL = [Scale.DO, Scale.RE];
Scale.byId = id => Scale.ALL.find(s => s.id === id) || Scale.DO;
