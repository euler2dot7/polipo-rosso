// SPDX-License-Identifier: GPL-3.0-or-later
// The same tests as the Android app (MusicTest, GameTest, PracticeTest), on the JavaScript domain.
import test from "node:test";
import assert from "node:assert/strict";
import { Ladder, Scale } from "../src/domain/music.js";
import { compose, WHOLE } from "../src/domain/song.js";
import { LEVELS, Kind, rules, rulesForAnswers } from "../src/domain/levels.js";
import { seeded, upDown, echo, nameIt, fresh, standardMakers } from "../src/domain/questions.js";
import { GameSession } from "../src/domain/session.js";
import { MemoryStore } from "./fakes.js";

const names = s => Ladder.ALL.map(r => s.nameOf(r).label);

test("the scale of Do has no sharps", () =>
  assert.deepEqual(names(Scale.DO), ["Do", "Re", "Mi", "Fa", "Sol", "La", "Si", "Do"]));

test("the scale of Re carries Fa sharp and Do sharp", () => {
  assert.deepEqual(names(Scale.RE), ["Re", "Mi", "Fa♯", "Sol", "La", "Si", "Do♯", "Re"]);
  assert.equal(Scale.RE.nameOf(2).clip, "n3s");
  assert.equal(Scale.RE.nameOf(6).clip, "n0s");
  assert.deepEqual(Ladder.ALL.map(r => Scale.RE.midiOf(r)), [62, 64, 66, 67, 69, 71, 73, 74]);
});

test("rungs of the song", () => {
  assert.equal(Ladder.rungOf(12), 7);
  assert.equal(Ladder.rungOf(-5), 4);
  assert.equal(Ladder.rungOf(1), -1);
  assert.equal(Ladder.rungOf(-1), 6);
});

test("the whole song in Do and in Re, as transcribed from the video", () => {
  const song = compose([Scale.DO, Scale.RE]);
  assert.equal(song.events.length, 149);
  assert.equal(song.lengthBeats, 130);
  assert.deepEqual(WHOLE.map(p => p.notes.length), [21, 24, 14, 7, 3, 5]);
  assert.equal(song.events[0].namedRung, -1);
  assert.deepEqual(song.events.slice(45, 59).map(e => e.namedRung), [0, 1, 0, 2, 0, 3, 0, 4, 0, 5, 0, 6, 0, 7]);
  assert.deepEqual(song.events[69].midis, [48, 60]);
  assert.deepEqual(song.events[75].midis, [66]);
});

const context = (kind, { near = 0, clean = 0, seed = 1, last = null, used = [] } = {}) =>
  ({ level: LEVELS.find(l => l.kind === kind), scale: Scale.DO, random: seeded(seed), last, near, clean, choices: 3, used });

test("up or down begins far apart and comes nearer", () => {
  for (let seed = 0; seed < 200; seed++) {
    const far = upDown(context(Kind.UP_DOWN, { seed })), close = upDown(context(Kind.UP_DOWN, { near: 2, seed }));
    assert.ok(Math.abs(far.to - far.from) >= 4);
    assert.equal(Math.abs(close.to - close.from), 1);
    for (const r of [far.from, far.to, close.from, close.to]) assert.ok(r >= 0 && r <= 7);
  }
});

test("the echo goes by step, two notes then three", () => {
  for (let seed = 0; seed < 200; seed++) {
    assert.equal(echo(context(Kind.ECHO, { seed })).way.length, 2);
    const three = echo(context(Kind.ECHO, { clean: 1, seed })).way;
    assert.equal(three.length, 3);
    for (let k = 1; k < 3; k++) assert.equal(Math.abs(three[k] - three[k - 1]), 1);
  }
});

test("which note is it offers three different names with the right one", () => {
  for (let seed = 0; seed < 100; seed++) {
    const q = nameIt(context(Kind.NAME, { seed }));
    assert.equal(new Set(q.offered.map(n => n.key)).size, 3);
    assert.ok(q.offered.some(n => n.equals(Scale.DO.nameOf(q.target))));
  }
});

test("a note is never asked twice in a row", () => {
  let last = null;
  for (let seed = 0; seed < 300; seed++) {
    const t = fresh(context(Kind.WHERE, { seed, last }));
    if (last !== null) assert.notEqual(t, last);
    assert.ok([0, 2, 4].includes(t));
    last = t;
  }
});

/** A child who always answers right (or wrong first, `wrongFirst` times a question). */
function bot(session, wrongFirst = 0) {
  const effects = [...session.start()];
  let guard = 0;
  const right = q => {
    switch (q.type) {
      case "UpDown": return session.onUpDown(q.up);
      case "Where": case "Find": return session.onRung(q.target);
      case "Seek": session.onRung(q.target); return session.onConfirm();
      case "NameIt": return session.onName(q.offered.findIndex(n => n.equals(session.scale.nameOf(q.target))));
      case "Echo": return q.way.slice(session.echoAt).flatMap(r => session.onRung(r));
    }
  };
  const wrong = q => {
    switch (q.type) {
      case "UpDown": return session.onUpDown(!q.up);
      case "Where": return session.onRung((q.target + 1) % 3 === q.target ? 1 : (q.target + 1) % 8);
      case "Find": return session.onRung(q.target === 6 ? 5 : 6);
      case "Seek": session.onRung((q.target + 1) % 5); return session.onConfirm();
      case "NameIt": return session.onName(q.offered.findIndex(n => !n.equals(session.scale.nameOf(q.target))));
      case "Echo": return session.onRung(q.way[0] === 0 ? 7 : 0);
    }
  };
  while (!effects.some(e => e.type === "goHome")) {
    assert.ok(guard++ < 500, "the sitting never ends");
    const q = session.question;
    assert.ok(q, "no question and no end");
    for (let k = 0; k < wrongFirst; k++) effects.push(...wrong(q));
    effects.push(...right(q));
  }
  return effects;
}
const last = (effects, type) => effects.filter(e => e.type === type).pop();

test("a sitting is three levels, two stars each, and the store remembers", () => {
  const store = new MemoryStore(0);
  const effects = bot(new GameSession(Scale.DO, store, { random: seeded(3) }));
  assert.equal(store.level, 3);
  assert.deepEqual(last(effects, "stars"), { type: "stars", got: 6, goal: 6, fresh: true });
  assert.equal(effects.filter(e => e.type === "sing").length, 3);
  assert.equal(effects[effects.length - 1].type, "goHome");
  assert.ok(effects.some(e => e.type === "inked" && e.on));
  // by ear no name is shown: the bubble says only "?"
  assert.ok(effects.filter(e => e.type === "bubble").every(e => e.text === null || e.text === "?"));
  assert.ok(effects.some(e => e.type === "bubble" && e.text === "?"));
});

test("the whole path, in Re: names with sharps, then the whole song, then back to the beginning", () => {
  const store = new MemoryStore(3);
  const second = bot(new GameSession(Scale.RE, store, { random: seeded(5) }));
  assert.equal(store.level, 6);
  assert.ok(second.filter(e => e.type === "say").flatMap(e => e.clips).some(c => c === "n3s" || c === "n0s"));
  const third = bot(new GameSession(Scale.RE, store, { random: seeded(5) }));
  assert.equal(store.level, 0);
  assert.equal(third.filter(e => e.type === "sing")[0].song.events.length, 74);
});

test("from the second mistake the game helps, and a late answer gives no star", () => {
  const store = new MemoryStore(1);
  const effects = bot(new GameSession(Scale.DO, store, { random: seeded(2) }), 2);
  assert.ok(effects.some(e => e.type === "hint" && e.rung >= 0));
  assert.ok(effects.some(e => e.type === "inkShake"));
  assert.ok(effects.filter(e => e.type === "stars").every(e => e.got === 0));
  assert.equal(store.level, 4);
});

test("in up or down the right arrow blinks after two mistakes", () =>
  assert.ok(bot(new GameSession(Scale.DO, new MemoryStore(0), { random: seeded(9) }), 2).some(e => e.type === "hintChoice")));

test("seeking costs nothing, trying rungs is never a mistake", () => {
  const session = new GameSession(Scale.DO, new MemoryStore(2), { random: seeded(4) });
  session.start();
  const q = session.question;
  Ladder.ALL.filter(r => r !== q.target).forEach(r => assert.ok(!session.onRung(r).some(e => e.type === "flash" && !e.right)));
  session.onRung(q.target);
  assert.ok(session.onConfirm().some(e => e.type === "stars"));
});

test("a custom level kind is played by its own maker", () => {
  const session = new GameSession(Scale.DO, new MemoryStore(), {
    random: seeded(1), levels: [{ kind: Kind.WHERE, rungs: [7], longRungs: [7], song: null, introClip: null }],
    rules: rules({ starsPerLevel: 1 }), makers: Object.assign(standardMakers(), { [Kind.WHERE]: () => ({ type: "Where", target: 7 }) })
  });
  session.start();
  assert.deepEqual(session.question, { type: "Where", target: 7 });
});

// ------------------------------------------------------------ 2 or 4 right answers a level
function targets(levelIndex, answers, seed) {
  const session = new GameSession(Scale.DO, new MemoryStore(levelIndex), { random: seeded(seed), rules: rulesForAnswers(answers) });
  const out = [];
  session.start();
  while (session.levelIndex === levelIndex && session.question) {   // a child who answers late: no stars, all questions
    const q = session.question;
    out.push(q.target);
    if (q.type === "Where") { session.onRung((q.target + 1) % 8); session.onRung((q.target + 1) % 8); session.onRung(q.target); }
    else if (q.type === "Find") { session.onRung(q.target === 6 ? 5 : 6); session.onRung(q.target); }
    else throw new Error("only levels 2 and 4 here");
  }
  return out;
}

test("four answers ask up to eight questions, two up to four", () => {
  assert.equal(targets(1, 4, 1).length, 8);
  assert.equal(targets(1, 2, 1).length, 4);
});

test("long levels hear the whole arpeggio, every rung before any comes again", () => {
  for (let seed = 0; seed < 30; seed++) {
    const asked = targets(1, 4, seed);
    assert.deepEqual(new Set(asked.slice(0, 4)), new Set([0, 2, 4, 7]));
    assert.deepEqual(new Set(asked.slice(4)), new Set([0, 2, 4, 7]));
  }
});

test("short levels keep the three notes of the arpeggio", () => {
  for (let seed = 0; seed < 30; seed++) assert.deepEqual(new Set(targets(1, 2, seed).slice(0, 3)), new Set([0, 2, 4]));
});

test("names come in turns too", () => {
  for (let seed = 0; seed < 30; seed++) assert.equal(new Set(targets(3, 4, seed).slice(0, 3).map(r => Scale.DO.nameOf(r).key)).size, 3);
});

test("a long sitting has twelve stars", () => {
  const effects = bot(new GameSession(Scale.DO, new MemoryStore(0), { random: seeded(3), rules: rulesForAnswers(4) }));
  assert.deepEqual(last(effects, "stars"), { type: "stars", got: 12, goal: 12, fresh: true });
});
