// SPDX-License-Identifier: GPL-3.0-or-later
// The same tests as PresentationTest of the Android app.
import test from "node:test";
import assert from "node:assert/strict";
import { Scale } from "../src/domain/music.js";
import { compose, SongPart } from "../src/domain/song.js";
import { cut } from "../src/domain/recording.js";
import { E } from "../src/domain/effects.js";
import { seeded } from "../src/domain/questions.js";
import { GameSession } from "../src/domain/session.js";
import { EffectRunner, GamePresenter, SongPlayer } from "../src/presentation/runner.js";
import { FakeScheduler, FakeAudio, RecordingView, MemoryStore } from "./fakes.js";

const setup = () => {
  const clock = new FakeScheduler(), audio = new FakeAudio(clock), view = new RecordingView();
  return { clock, audio, view, runner: new EffectRunner(view, audio, clock, new SongPlayer(audio, clock), 100) };
};

test("effects wait for each other", () => {
  const { clock, view, runner } = setup();
  runner.run([E.light(1), E.wait(500), E.light(2), E.say(["guarda"]), E.light(3)]);
  assert.deepEqual(view.calls, ["light 1"]);
  assert.ok(runner.busy);
  clock.advance(499); assert.equal(view.calls.length, 1);
  clock.advance(1); assert.deepEqual(view.calls, ["light 1", "light 2"]);
  clock.advance(300); assert.equal(view.calls[view.calls.length - 1], "light 3");
  assert.ok(!runner.busy);
});

test("cancel stops everything, and late callbacks do nothing", () => {
  const { clock, audio, view, runner } = setup();
  runner.run([E.say(["polipo"]), E.light(5)]);
  runner.cancel();
  clock.advance(5000);
  assert.ok(!view.calls.includes("light 5"));
  assert.ok(!runner.busy);
  assert.equal(audio.stopped, 1);
});

test("the song plays every note in time and lights the named ones", () => {
  const { clock, audio, view, runner } = setup();
  const song = compose([Scale.DO]);
  runner.run([E.sing(song), E.light(9)]);
  clock.advance(150 + song.lengthBeats * 100 + 10);
  assert.equal(audio.played.length, 74);
  assert.ok(view.calls.includes("bubble Si"));
  assert.equal(view.calls[view.calls.length - 1], "light 9");
  assert.ok(view.calls.includes("music false") && view.calls.includes("mood DANCE"));
});

test("a whole sitting through the presenter, with the moves of a child taken only when not busy", () => {
  const { clock, audio, view, runner } = setup();
  const session = new GameSession(Scale.DO, new MemoryStore(0), { random: seeded(11) });
  const p = new GamePresenter(session, runner);
  p.start();
  assert.ok(p.busy);
  p.onUpDown(true);                                           // too early: dropped
  let guard = 0;
  while (!view.home) {
    assert.ok(guard++ < 2000, "stuck");
    clock.advance(250);
    if (view.home || p.busy) continue;
    const q = session.question;
    if (q.type === "UpDown") { assert.equal(view.choicesNow.type, "UpDown"); p.onUpDown(q.up); }
    else if (q.type === "Where") p.onRung(q.target);
    else if (q.type === "Seek") { p.onRung(q.target); p.onConfirm(); }
    else assert.fail("not in the first three levels: " + q.type);
  }
  assert.ok(view.calls.includes("stars 6/6"));
  for (const c of ["su_giu", "dove", "cerca", "canzone", "party"]) assert.ok(audio.said.includes(c), c);
});

/** Audio that can sing the recording (or not, when `ok` is false). */
class SingingAudio extends FakeAudio {
  constructor(clock, ok = true) { super(clock); this.ok = ok; this.sung = []; }
  sing(clip, from, to, started) { this.sung.push({ clip, from, to }); started(this.ok); }
}

test("at normal speed the song is the recording, and the octopus follows its notes", () => {
  const clock = new FakeScheduler(), audio = new SingingAudio(clock), view = new RecordingView();
  const song = compose([Scale.DO]), stretch = cut(song);
  assert.ok(stretch && stretch.at.length === song.events.length);
  assert.ok(stretch.at.every((t, k) => k === 0 || t > stretch.at[k - 1]), "the notes go forward in time");
  let done = false, seen = 0;
  new SongPlayer(audio, clock).play(song, 590, () => seen++, () => { done = true; }, true);
  assert.equal(audio.sung.length, 1);
  assert.equal(audio.played.length, 0, "no piano over the recording");
  clock.advance((stretch.to - stretch.from) * 1000 + 10);
  assert.equal(seen, song.events.length);
  assert.ok(done);
});

test("the pieces of the song are cut from the recording; the scale and arpeggio alone are played on the piano", () => {
  assert.ok(cut(compose([Scale.RE], [SongPart.VERSE_1])));
  assert.ok(cut(compose([Scale.DO], [SongPart.CADENCE])));
  assert.ok(cut(compose([Scale.DO, Scale.RE])));
  assert.equal(cut(compose([Scale.DO], [SongPart.SCALE])), null);
  assert.equal(cut(compose([Scale.DO], [SongPart.ARPEGGIO])), null);
});

test("without the recording, or slow, the piano sings", () => {
  const clock = new FakeScheduler(), audio = new SingingAudio(clock, false);
  new SongPlayer(audio, clock).play(compose([Scale.DO], [SongPart.VERSE_1]), 100, () => {}, () => {}, true);
  clock.advance(5000);
  assert.ok(audio.played.length > 0);
  const slow = new SingingAudio(clock);
  new SongPlayer(slow, clock).play(compose([Scale.DO], [SongPart.VERSE_1]), 820, () => {}, () => {}, false);
  assert.equal(slow.sung.length, 0);
});
