// SPDX-License-Identifier: GPL-3.0-or-later
// Playing the effects out (as in the Android app: presentation/EffectRunner.kt, SongPlayer.kt, Presenters.kt).
//
// Ports, given from outside:
//   audio     { play(midis), say(clips, done), stopAll(), sing?(clip, from, to, started) }
//   scheduler { now(), later(ms, task), cancelAll() }
//   ladder    { move(rung), inked(on), inkShake(), mood(m), light(rung), flash(rung, right), hint(rung) }
//   gameView  ladder + { bubble(text), choices(c), mark(i, right), hintChoice(i), stars(got, goal, fresh),
//                        confetti(n), music(on), goHome() }
//   songView  ladder + { bubble(text), part(label), playing(on) }
import { Mood } from "../domain/effects.js";
import { compose } from "../domain/song.js";
import { RECORDING, cut } from "../domain/recording.js";

/**
 * Plays a song: at normal speed the recording from class (voice and piano) where it has the song, otherwise the
 * piano note by note. Every moment is timed from the beginning, so the notes do not drift.
 */
export class SongPlayer {
  constructor(audio, scheduler, recording = RECORDING) { Object.assign(this, { audio, scheduler, recording }); this.generation = 0; }

  /** `sung`: the recording if it can (normal speed only: it cannot go slower). */
  play(song, beatMs, onEvent, onDone, sung = false) {
    const stretch = sung && this.audio.sing ? cut(song, this.recording) : null;
    if (!stretch) { this.piano(song, beatMs, onEvent, onDone); return; }
    const mine = ++this.generation;
    this.audio.sing(this.recording.clip, stretch.from, stretch.to, ok => {
      if (mine !== this.generation) return;
      if (!ok) { this.piano(song, beatMs, onEvent, onDone); return; }    // no sound file: the piano sings it
      const began = this.scheduler.now();
      let k = 0;
      const step = () => {
        if (mine !== this.generation) return;
        if (k >= song.events.length) { onDone(); return; }
        onEvent(song.events[k++]);
        const next = k < song.events.length ? stretch.at[k] : stretch.to;
        this.scheduler.later(Math.max(0, began + (next - stretch.from) * 1000 - this.scheduler.now()), step);
      };
      this.scheduler.later(Math.max(0, (stretch.at[0] - stretch.from) * 1000), step);
    });
  }

  piano(song, beatMs, onEvent, onDone) {
    const mine = ++this.generation, began = this.scheduler.now() + 150;
    let k = 0;
    const step = () => {
      if (mine !== this.generation) return;
      if (k >= song.events.length) { onDone(); return; }
      const now = song.events[k++];
      this.audio.play(now.midis);
      onEvent(now);
      const next = k < song.events.length ? song.events[k].atBeats : song.lengthBeats;
      this.scheduler.later(Math.max(0, began + next * beatMs - this.scheduler.now()), step);
    };
    this.scheduler.later(150, step);
  }

  stop() { this.generation++; }
}

/** A moment of the song on a ladder: the octopus dances, and where the song names its notes they light. */
export function follow(view, event) {
  view.light(event.namedRung);
  view.bubble(event.namedRung >= 0 ? event.scale.nameOf(event.namedRung).label : null);
  if (event.namedRung >= 0) view.move(event.namedRung);
  else if (event.perch >= 0) view.move(event.perch);
}

/**
 * Plays the effects of the session out, one after another. While something is still to come the game is busy
 * and the child's moves are not taken.
 */
export class EffectRunner {
  constructor(view, audio, scheduler, songs, beatMs = 590) {
    Object.assign(this, { view, audio, scheduler, songs, beatMs });
    this.queue = []; this.waiting = false; this.generation = 0;
  }

  get busy() { return this.waiting || this.queue.length > 0; }

  run(effects) { this.queue.push(...effects); if (!this.waiting) this.pump(); }

  cancel() {
    this.generation++;
    this.queue = []; this.waiting = false;
    this.songs.stop(); this.audio.stopAll(); this.scheduler.cancelAll();
  }

  pump() { while (!this.waiting && this.queue.length) this.apply(this.queue.shift()); }

  /** Waits for something that takes time; the queue goes on when it is over, unless it was cancelled meanwhile. */
  block(start) {
    this.waiting = true;
    const mine = this.generation;
    let over = false;
    start(() => { if (mine === this.generation && !over) { over = true; this.waiting = false; this.pump(); } });
  }

  apply(e) {
    const v = this.view;
    switch (e.type) {
      case "play": this.audio.play(e.midis); break;
      case "wait": this.block(done => this.scheduler.later(e.ms, done)); break;
      case "say": this.block(done => this.audio.say(e.clips, done)); break;
      case "sing": this.block(done => {
        v.hint(-1); v.light(-1); v.inked(false); v.music(true); v.mood(Mood.DANCE);
        this.songs.play(e.song, this.beatMs, ev => follow(v, ev), () => {
          v.light(-1); v.mood(Mood.CALM); v.move(0); v.bubble(null); v.music(false);
          done();
        }, true);
      }); break;
      case "move": v.move(e.rung); break;
      case "inked": v.inked(e.on); break;
      case "inkShake": v.inkShake(); break;
      case "mood": v.mood(e.mood); break;
      case "light": v.light(e.rung); break;
      case "flash": v.flash(e.rung, e.right); break;
      case "hint": v.hint(e.rung); break;
      case "bubble": v.bubble(e.text); break;
      case "choices": v.choices(e.choices); break;
      case "mark": v.mark(e.index, e.right); break;
      case "hintChoice": v.hintChoice(e.index); break;
      case "stars": v.stars(e.got, e.goal, e.fresh); break;
      case "confetti": v.confetti(e.count); break;
      case "goHome": v.goHome(); break;
      default: throw new Error("unknown effect " + e.type);
    }
  }
}

/** The game screen: the child's moves go to the session, its effects to the runner. Moves while busy are dropped. */
export class GamePresenter {
  constructor(session, runner) { this.session = session; this.runner = runner; }
  get busy() { return this.runner.busy; }
  start() { this.runner.run(this.session.start()); }
  take(move) { if (!this.runner.busy) this.runner.run(move()); }
  onRung(i) { this.take(() => this.session.onRung(i)); }
  onUpDown(up) { this.take(() => this.session.onUpDown(up)); }
  onConfirm() { this.take(() => this.session.onConfirm()); }
  onName(i) { this.take(() => this.session.onName(i)); }
  onRepeat() { this.take(() => this.session.repeat()); }
  stop() { this.runner.cancel(); }
}

/** The song screen: the whole song in Do, in Re, or in Do and then in Re as in class. */
export class SongPresenter {
  constructor(view, audio, player, scales) {
    Object.assign(this, { view, audio, player });
    this.routes = [{ label: "Do", scales: [scales.DO] }, { label: "Re", scales: [scales.RE] }, { label: "Do e Re", scales: [scales.DO, scales.RE] }];
    this.speeds = [{ label: "Lento", beatMs: 820, sung: false }, { label: "Normale", beatMs: 590, sung: true }];
    this.route = this.routes[2]; this.speed = this.speeds[1]; this.playing = false;
  }

  /** When the song is not playing, the ladder is a ladder: a rung sounds and says its name. */
  onRung(i) {
    if (this.playing) return;
    const scale = this.route.scales[0];
    this.audio.play([scale.midiOf(i)]);
    this.view.light(i); this.view.move(i); this.view.bubble(scale.nameOf(i).label);
  }

  toggle() { if (this.playing) this.stop(); else this.play(); }

  play() {
    this.playing = true;
    this.view.playing(true); this.view.mood(Mood.DANCE);
    this.player.play(compose(this.route.scales), this.speed.beatMs, ev => { this.view.part(ev.label); follow(this.view, ev); }, () => this.stop(),
      this.speed.sung);
  }

  stop() {
    this.playing = false;
    this.player.stop(); this.audio.stopAll();
    const v = this.view;
    v.playing(false); v.light(-1); v.move(0); v.bubble(null); v.part(""); v.mood(Mood.CALM);
  }
}
