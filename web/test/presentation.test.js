// SPDX-License-Identifier: GPL-3.0-or-later
// The same tests as PresentationTest of the Android app.
import test from "node:test";
import assert from "node:assert/strict";
import { Scale } from "../src/domain/music.js";
import { compose } from "../src/domain/song.js";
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
