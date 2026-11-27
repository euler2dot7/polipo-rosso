// SPDX-License-Identifier: GPL-3.0-or-later
// The piano, the voice, the memory of the device and the clock (as in the Android app: data/).
import { Scale } from "../domain/music.js";

/**
 * Where a sound file is: `assets/…` next to the page, or inside the page itself when it was built into one file
 * (tools/build.mjs fills window.POLIPO_ASSETS with data: URLs).
 */
const assetUrl = path => (window.POLIPO_ASSETS && window.POLIPO_ASSETS[path]) || "assets/" + path;

/**
 * The piano (FluidR3_GM, one mp3 for each key) and the voice (one mp3 for each sentence), through Web Audio:
 * little delay, clean fades, and it works on phones once the first touch has unlocked the sound.
 * Nothing goes on the network beyond the page's own files.
 */
export class WebAudio {
  constructor() {
    this.ctx = null; this.buffers = new Map(); this.loading = new Map();
    this.sounding = []; this.voiceTurn = 0; this.voice = null;
  }

  /** Called from the first touch or key: browsers let a page sound only after the user has done something. */
  unlock() {
    if (!this.ctx) {
      const Ctx = window.AudioContext || window.webkitAudioContext;
      if (!Ctx) return;
      // iPhone: sound as media, so the silent switch does not mute the game (Safari 16.4+)
      try { if (navigator.audioSession) navigator.audioSession.type = "playback"; } catch (e) {}
      this.ctx = new Ctx();
      this.master = this.ctx.createGain(); this.master.gain.value = 0.9; this.master.connect(this.ctx.destination);
      for (let m = 43; m <= 84; m++) this.load("piano/m" + m + ".mp3");      // the piano is ready before it is needed
      this.load("canzone/polipo.mp3");                                         // and the song sung in class
    }
    if (this.ctx.state !== "running") {
      this.ctx.resume().catch(() => {});
      // older iPhones start the sound only when something is played inside the tap itself: a silent instant
      const src = this.ctx.createBufferSource();
      src.buffer = this.ctx.createBuffer(1, 1, 22050); src.connect(this.ctx.destination); src.start(0);
    }
  }

  load(path) {
    if (this.buffers.has(path)) return Promise.resolve(this.buffers.get(path));
    if (!this.loading.has(path)) {
      this.loading.set(path, fetch(assetUrl(path)).then(r => { if (!r.ok) throw new Error(path); return r.arrayBuffer(); })
        .then(data => new Promise((ok, no) => this.ctx.decodeAudioData(data, ok, no)))
        .then(buffer => { this.buffers.set(path, buffer); return buffer; })
        .catch(() => null));
    }
    return this.loading.get(path);
  }

  play(midis) {
    this.unlock();
    if (!this.ctx) return;
    this.fadeOut();
    const now = this.ctx.currentTime;
    this.sounding = midis.map(m => {
      const buffer = this.buffers.get("piano/m" + m + ".mp3");
      if (!buffer) { this.load("piano/m" + m + ".mp3"); return this.synth(m, now); }   // still loading: a soft tone
      const src = this.ctx.createBufferSource(), gain = this.ctx.createGain();
      src.buffer = buffer; src.connect(gain); gain.connect(this.master); src.start(now);
      return { src, gain };
    });
  }

  synth(midi, now) {
    const osc = this.ctx.createOscillator(), gain = this.ctx.createGain();
    osc.type = "triangle"; osc.frequency.value = 440 * Math.pow(2, (midi - 69) / 12);
    gain.gain.setValueAtTime(0.0001, now); gain.gain.exponentialRampToValueAtTime(0.35, now + 0.02); gain.gain.exponentialRampToValueAtTime(0.0001, now + 1.2);
    osc.connect(gain); gain.connect(this.master); osc.start(now); osc.stop(now + 1.25);
    return { src: osc, gain };
  }

  fadeOut() {
    if (!this.ctx) return;
    const now = this.ctx.currentTime;
    this.sounding.forEach(({ src, gain }) => {
      try { gain.gain.cancelScheduledValues(now); gain.gain.setValueAtTime(gain.gain.value, now); gain.gain.linearRampToValueAtTime(0, now + 0.25); src.stop(now + 0.3); } catch (e) {}
    });
    this.sounding = [];
  }

  /** Says the clips one after another, then calls `done` (also when a clip is missing or the sound is off). */
  say(clips, done) {
    this.hush();
    this.unlock();
    const mine = this.voiceTurn;
    let k = 0;
    const next = () => {
      if (mine !== this.voiceTurn) return;
      if (k >= clips.length || !this.ctx) { this.voice = null; done(); return; }
      const path = "voce/" + clips[k++] + ".mp3";
      this.load(path).then(buffer => {
        if (mine !== this.voiceTurn) return;
        if (!buffer) { next(); return; }
        const src = this.ctx.createBufferSource();
        src.buffer = buffer; src.connect(this.master);
        src.onended = () => setTimeout(next, 0);
        this.voice = src; src.start();
      });
    };
    next();
  }

  /**
   * Plays the recording of the song from `from` to `to` (seconds), with a short fade at the end; `started(ok)` is
   * called as it begins, or with false when it cannot sound (no sound, file missing).
   */
  sing(clip, from, to, started) {
    this.hush();
    this.unlock();
    const mine = this.voiceTurn;
    if (!this.ctx) { started(false); return; }
    this.load(clip).then(buffer => {
      if (mine !== this.voiceTurn) return;
      if (!buffer) { started(false); return; }
      const src = this.ctx.createBufferSource(), gain = this.ctx.createGain(), now = this.ctx.currentTime;
      const length = Math.max(0.1, Math.min(to, buffer.duration) - from);
      gain.gain.setValueAtTime(1, now + Math.max(0, length - 0.25)); gain.gain.linearRampToValueAtTime(0, now + length);
      src.buffer = buffer; src.connect(gain); gain.connect(this.master);
      src.start(now, from, length);
      this.voice = src;
      started(true);
    });
  }

  hush() {
    this.voiceTurn++;
    if (this.voice) { try { this.voice.onended = null; this.voice.stop(); } catch (e) {} this.voice = null; }
  }

  stopAll() { this.hush(); this.fadeOut(); }
}

/** The level, the scale of the day and the answers a level asks for, kept in this browser only. */
export class LocalStore {
  constructor(prefix = "polipo_html.") { this.prefix = prefix; this.memory = {}; }
  get(key, fallback) { try { const v = localStorage.getItem(this.prefix + key); return v === null ? fallback : v; } catch (e) { return key in this.memory ? this.memory[key] : fallback; } }
  set(key, value) { try { localStorage.setItem(this.prefix + key, String(value)); } catch (e) { this.memory[key] = String(value); } }
  get level() { return Math.max(0, parseInt(this.get("level", "0"), 10) || 0); }
  set level(v) { this.set("level", v); }
  get answers() { return this.get("answers", "2") === "4" ? 4 : 2; }
  set answers(v) { this.set("answers", v === 4 ? 4 : 2); }
  get scale() { return Scale.byId(this.get("scale", "DO")); }
  set scale(s) { this.set("scale", s.id); }
}

/** Time in the browser; cancelAll forgets only what this scheduler planned. */
export class TimerScheduler {
  constructor() { this.timers = new Set(); }
  now() { return performance.now(); }
  later(ms, task) { const id = setTimeout(() => { this.timers.delete(id); task(); }, ms); this.timers.add(id); }
  cancelAll() { this.timers.forEach(clearTimeout); this.timers.clear(); }
}
