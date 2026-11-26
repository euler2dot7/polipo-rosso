// SPDX-License-Identifier: GPL-3.0-or-later
// Stand-ins for the ports, to test without a browser and without time.

export class MemoryStore { constructor(level = 0) { this.level = level; } }

/** A clock that moves only when the test says so. */
export class FakeScheduler {
  constructor() { this.clock = 0; this.tasks = []; }
  now() { return this.clock; }
  later(ms, task) { this.tasks.push({ at: this.clock + ms, task }); }
  cancelAll() { this.tasks = []; }
  get pending() { return this.tasks.length; }
  /** Runs every task due in the next `ms`, in time order (tasks may plan more tasks). */
  advance(ms) {
    const end = this.clock + ms;
    for (;;) {
      const due = this.tasks.filter(t => t.at <= end);
      if (!due.length) break;
      const next = due.reduce((a, b) => (b.at < a.at ? b : a));
      this.tasks.splice(this.tasks.indexOf(next), 1);
      this.clock = Math.max(this.clock, next.at);
      next.task();
    }
    this.clock = end;
  }
}

/** The voice takes 300 ms a clip; every note is written down. */
export class FakeAudio {
  constructor(scheduler) { this.scheduler = scheduler; this.played = []; this.said = []; this.stopped = 0; }
  play(midis) { this.played.push(midis); }
  say(clips, done) { this.said.push(...clips); this.scheduler.later(300 * clips.length, done); }
  stopAll() { this.stopped++; }
}

export class RecordingView {
  constructor() { this.calls = []; this.choicesNow = null; this.home = false; this.cloud = false; this.octopus = 0; }
  move(r) { this.octopus = r; this.calls.push("move " + r); }
  inked(on) { this.cloud = on; }
  inkShake() { this.calls.push("shake"); }
  mood(m) { this.calls.push("mood " + m); }
  light(r) { this.calls.push("light " + r); }
  flash(r, right) { this.calls.push(`flash ${r} ${right}`); }
  hint(r) { if (r >= 0) this.calls.push("hint " + r); }
  bubble(t) { if (t != null) this.calls.push("bubble " + t); }
  choices(c) { this.choicesNow = c; }
  mark(i, right) { this.calls.push(`mark ${i} ${right}`); }
  hintChoice(i) { this.calls.push("hintChoice " + i); }
  stars(got, goal) { this.calls.push(`stars ${got}/${goal}`); }
  confetti() {}
  music(on) { this.calls.push("music " + on); }
  goHome() { this.home = true; }
}
