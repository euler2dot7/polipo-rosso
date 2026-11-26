// SPDX-License-Identifier: GPL-3.0-or-later
// A sitting of the game of the red octopus (as in the Android app: domain/game/GameSession.kt).
// Pure: every move of the child gives back the effects to play out, in order; the session never waits or sounds by
// itself, so it is tested without a browser and without time.
//
// A right answer at once is a star; a level ends with rules.starsPerLevel stars or after rules.mostQuestions questions;
// from the rules.hintFromMistake-th mistake the game helps. After every level a piece of the song; after the last
// one, all of it. A sitting is rules.levelsPerSitting levels, and the store remembers the level.
import { E, Mood, Choices } from "./effects.js";
import { Kind, LEVELS, rules as defaultRules } from "./levels.js";
import { compose } from "./song.js";
import { standardMakers, noteKey, randomSource } from "./questions.js";

const PRAISE = ["praise1", "praise2", "praise3", "praise4"];

export class GameSession {
  /**
   * @param scale   the scale of the day
   * @param store   { level } (read and written)
   */
  constructor(scale, store, { random = randomSource(), levels = LEVELS, rules = defaultRules(), makers = standardMakers() } = {}) {
    this.scale = scale; this.store = store; this.random = random; this.levels = levels; this.rules = rules; this.makers = makers;
    this.levelIndex = Math.min(Math.max(0, store.level | 0), levels.length - 1);
    this.question = null; this.echoAt = 0; this.stars = 0;
    this.startedAt = this.levelIndex; this.sitting = 0;
    this.clean = 0; this.asked = 0; this.mistakes = 0; this.near = 0; this.last = null; this.chosen = -1; this.used = [];
  }

  /** The level being played, with the rungs of its length. */
  get level() {
    const l = this.levels[this.levelIndex];
    return this.rules.long ? Object.assign({}, l, { rungs: l.longRungs }) : l;
  }
  get goal() { return this.rules.starsPerLevel * Math.min(this.rules.levelsPerSitting, this.levels.length - this.startedAt); }

  play(rung) { return E.play([this.scale.midiOf(rung)]); }
  name(rung) { return this.scale.nameOf(rung); }
  hear(...rungs) { return rungs.flatMap(r => [this.play(r), E.wait(this.rules.noteMs)]); }

  start() {
    this.sitting = 0; this.stars = 0; this.startedAt = this.levelIndex;
    return [E.stars(0, this.goal, false), ...this.beginLevel()];
  }

  beginLevel() {
    this.clean = 0; this.asked = 0; this.last = null; this.near = 0; this.used = [];
    const out = [E.inked(false), E.move(0), E.mood(Mood.CALM), E.choices(Choices.NONE), E.bubble(null)];
    if (this.level.introClip) out.push(E.say([this.level.introClip]));
    if (this.level.kind === Kind.FIND) out.push(...this.teach());
    return out.concat(this.ask());
  }

  /** Before a level of names the octopus climbs its rungs and the voice names each one. */
  teach() {
    const out = [E.say(["guarda"])];
    this.level.rungs.forEach(r => out.push(this.play(r), E.light(r), E.move(r), E.bubble(this.name(r).label), E.wait(180),
                                             E.say([this.name(r).clip]), E.wait(this.rules.stepMs - 600)));
    return out.concat([E.light(-1), E.move(0), E.bubble(null), E.wait(450)]);
  }

  ask() {
    this.asked++; this.mistakes = 0; this.chosen = -1; this.echoAt = 0;
    const lvl = this.level, key = r => noteKey(lvl, this.scale, r);
    const keys = new Set(lvl.rungs.map(key)), usedKeys = new Set(this.used.map(key));
    if ([...keys].every(k => usedKeys.has(k))) this.used = [];                                  // a new turn
    const q = this.makers[lvl.kind]({ level: lvl, scale: this.scale, random: this.random, last: this.last,
                                      near: this.near, clean: this.clean, choices: this.rules.choices, used: this.used.slice() });
    this.question = q;
    if (q.target != null) { this.last = q.target; this.used.push(q.target); }
    const out = [E.hint(-1), E.light(-1), E.mood(Mood.CALM), E.bubble(null)];
    // by ear the bubble says only "?": the answer is on the ladder, and no name is given away
    switch (q.type) {
      case "UpDown": return out.concat([E.choices(Choices.UP_DOWN), E.inked(true), E.move(0)], this.hear(q.from, q.to));
      case "Where": return out.concat([E.choices(Choices.NONE), E.inked(true), E.move(0)], this.hear(0, q.target), [E.bubble("?")]);
      case "Seek": return out.concat([E.choices(Choices.CONFIRM), E.inked(true), E.move(0)], this.hear(0, q.target), [E.bubble("?")]);
      case "Find": return out.concat([E.choices(Choices.NONE), E.inked(false), E.bubble(this.name(q.target).label), E.say([this.name(q.target).clip])]);
      case "NameIt": return out.concat([E.inked(false), E.move(q.target), E.light(q.target), this.play(q.target), E.bubble("?"),
                                        E.choices(Choices.names(q.offered)), E.wait(500), E.say(["che_nota"])]);
      case "Echo": return out.concat([E.choices(Choices.NONE)], this.present(q, false));
      default: throw new Error("unknown question " + q.type);
    }
  }

  /** The way of the echo: the first note is shown, the others are for the ear (or shown too, after the mistakes). */
  present(q, show) {
    this.echoAt = 0;
    const out = [E.hint(-1), E.inked(false), E.mood(Mood.CALM)];
    q.way.forEach((r, k) => {
      out.push(this.play(r));
      out.push(...(k === 0 || show ? [E.move(r), E.light(r)] : [E.light(-1), E.inked(true)]));
      out.push(E.wait(this.rules.noteMs));
    });
    return out.concat([E.light(-1), E.move(q.way[0]), E.inked(true), E.hint(q.way[0]), E.bubble("?")]);
  }

  repeat() {
    const q = this.question;
    if (!q) return [];
    switch (q.type) {
      case "UpDown": return this.hear(q.from, q.to);
      case "Where": case "Seek": return this.hear(0, q.target);
      case "Find": return [E.bubble(this.name(q.target).label), E.say([this.name(q.target).clip])];
      case "NameIt": return [this.play(q.target), E.flash(q.target, true)];
      case "Echo": return this.present(q, this.mistakes >= this.rules.hintFromMistake);
    }
    return [];
  }

  /** A finger on a rung. The rung always sounds. */
  onRung(i) {
    const q = this.question;
    if (!q) return [];
    const sound = this.play(i);
    switch (q.type) {
      case "UpDown": case "NameIt": return [sound];
      case "Seek": this.chosen = i; return [sound, E.light(i), E.move(i)];            // only trying
      case "Echo":
        if (i === q.way[this.echoAt]) {
          this.echoAt++;
          const step = [sound, E.hint(-1), E.inked(false), E.move(i), E.light(i), E.flash(i, true)];
          return this.echoAt === q.way.length ? step.concat([E.mood(Mood.GLAD)], this.reward([])) : step;
        }
        this.mistakes++;
        return [sound, E.flash(i, false), E.wait(900)].concat(this.present(q, this.mistakes >= this.rules.hintFromMistake));
      case "Where": case "Find": {
        const target = q.target;
        const right = q.type === "Find" ? this.level.rungs.includes(i) && this.name(i).equals(this.name(target)) : i === target;   // the Do above is a Do too
        if (right) return [sound, E.inked(false), E.flash(i, true), E.light(i), E.move(i), E.mood(Mood.GLAD)].concat(this.reward([]));
        this.mistakes++;
        const again = q.type === "Find" ? [E.bubble(this.name(target).label), E.say([this.name(target).clip])] : this.hear(0, target);
        return [sound, E.flash(i, false), q.type === "Find" ? E.mood(Mood.SAD) : E.inkShake(), E.wait(850), E.mood(Mood.CALM)]
          .concat(this.mistakes >= this.rules.hintFromMistake ? [E.hint(target)] : [], again);
      }
    }
    return [];
  }

  /** Up (true) or down (false). */
  onUpDown(up) {
    const q = this.question;
    if (!q || q.type !== "UpDown") return [];
    if (up === q.up) {
      this.near++;
      return [E.mark(up ? 0 : 1, true), E.move(q.from), E.inked(false), this.play(q.from), E.light(q.from), E.wait(this.rules.noteMs),
              E.move(q.to), this.play(q.to), E.light(q.to), E.mood(Mood.GLAD)].concat(this.reward([]));
    }
    this.mistakes++;
    return [E.mark(up ? 0 : 1, false), E.wait(800)]
      .concat(this.mistakes >= this.rules.hintFromMistake ? [E.hintChoice(q.up ? 0 : 1)] : [], this.hear(q.from, q.to));
  }

  /** "It is here", on the rung the child has stopped on. A wrong guess costs only the star. */
  onConfirm() {
    const q = this.question;
    if (!q || q.type !== "Seek") return [];
    if (this.chosen < 0) return this.hear(0, q.target);
    if (this.chosen === q.target) return [E.inked(false), this.play(q.target), E.flash(q.target, true), E.mood(Mood.GLAD)].concat(this.reward([]));
    this.mistakes++;
    return [E.inkShake(), E.wait(800)].concat(this.mistakes >= this.rules.hintFromMistake ? [E.hint(q.target)] : [], this.hear(0, q.target));
  }

  /** One of the bubbles with a name. */
  onName(index) {
    const q = this.question;
    if (!q || q.type !== "NameIt") return [];
    const right = this.name(q.target);
    if (q.offered[index].equals(right)) {
      return [E.mark(index, true), E.bubble(right.label), this.play(q.target), E.flash(q.target, true), E.mood(Mood.GLAD)].concat(this.reward([right.clip]));
    }
    this.mistakes++;
    return [E.mark(index, false), E.mood(Mood.SAD), E.wait(750), E.mood(Mood.CALM), this.play(q.target)];
  }

  /** A right answer: a star when it came at once, praise, then the next question or the end of the level. */
  reward(clips) {
    this.question = null;
    const out = [];
    const atOnce = this.mistakes === 0;
    if (atOnce) { this.clean++; this.stars++; out.push(E.stars(this.stars, this.goal, true)); }
    out.push(E.confetti(atOnce ? 18 : 6), E.wait(750), E.say(clips.concat(this.random.pick(PRAISE))), E.wait(400));
    if (this.clean < this.rules.starsPerLevel && this.asked < this.rules.mostQuestions) return out.concat(this.ask());

    const song = this.level.song;
    this.levelIndex++; this.sitting++;
    const over = this.levelIndex >= this.levels.length;           // the path is walked: next time it begins again
    if (over) this.levelIndex = 0;
    this.store.level = this.levelIndex;
    out.push(E.say(["canzone"]));
    const rest = [E.confetti(90), E.say(["party"]), E.wait(600), E.goHome()];
    if (over) return out.concat([E.confetti(60), E.sing(compose([this.scale]))], rest);
    if (this.sitting >= this.rules.levelsPerSitting) return out.concat([E.sing(compose([this.scale], song))], rest);
    return out.concat([E.sing(compose([this.scale], song)), E.say(["avanti"])], this.beginLevel());
  }
}
