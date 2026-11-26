// SPDX-License-Identifier: GPL-3.0-or-later
// The three screens (as in the Android app: ui/Screens.kt): the first one, the game and the song.
// Buttons, the speech bubble and the stars are HTML, animated in CSS; the ladder and the octopus are a canvas.
import { Scale } from "../domain/music.js";
import { LEVELS } from "../domain/levels.js";
import { OctopusPainter, fit, seconds } from "./paint.js";
import { LadderView } from "./ladder.js";

const ICON = {
  up: '<svg viewBox="0 0 24 24"><path d="M12 3l9 10h-5.5v8h-7v-8H3z"/></svg>',
  down: '<svg viewBox="0 0 24 24" style="transform:rotate(180deg)"><path d="M12 3l9 10h-5.5v8h-7v-8H3z"/></svg>',
  play: '<svg viewBox="0 0 24 24"><path d="M7 4v16l13-8z"/></svg>',
  stop: '<svg viewBox="0 0 24 24"><path d="M6 6h12v12H6z"/></svg>',
  speaker: '<svg viewBox="0 0 24 24"><path d="M3 9v6h4l5 5V4L7 9H3zm11.5-.9v7.8a4.5 4.5 0 0 0 0-7.8zM14 3.2v2.1a7 7 0 0 1 0 13.4v2.1a9 9 0 0 0 0-17.6z"/></svg>',
  home: '<svg viewBox="0 0 24 24"><path d="M12 3l10 9h-3v9h-5v-6h-4v6H5v-9H2z" fill="#F2554F"/></svg>',
  star: '<svg viewBox="-1 -1 2 2"><path d="M0-1 .29-.4.95-.31.47.15.59.81 0 .5-.59.81-.47.15-.95-.31-.29-.4z"/></svg>'
};
const SHELL = '<svg viewBox="0 0 60 56"><path class="body" d="M30 53 22 51C4 45-1 23 11 10 21-1 39-1 49 10 61 23 56 45 38 51Z"/><path class="ribs" d="M30 49 13 17M30 49 24 8M30 49 36 8M30 49 47 17"/></svg>';

const el = (html) => { const t = document.createElement("template"); t.innerHTML = html.trim(); return t.content.firstElementChild; };
const button = (cls, label, inner, onClick) => { const b = el(`<button class="${cls}" aria-label="${label}" title="${label}">${inner}</button>`); b.addEventListener("click", onClick); return b; };

/** A canvas with the octopus alone, big and floating: the hero of the first screen. */
class Hero {
  constructor(canvas) { this.canvas = canvas; this.octopus = new OctopusPainter(); this.every = 2; canvas.addEventListener("pointerdown", () => { this.octopus.mood = "GLAD"; }); }
  get fast() { return this.octopus.busy; }
  draw() {
    const c = fit(this.canvas), w = this.canvas.clientWidth, h = this.canvas.clientHeight;
    c.clearRect(0, 0, w, h);
    const s = Math.min(w / 1.4, h / 1.25);
    this.octopus.draw(c, w / 2, h * 0.42 + Math.sin(seconds() * 1.8) * h * 0.04, s);
  }
}

// ---------------------------------------------------------------- the first screen

export function homeScreen(app) {
  const { store } = app;
  const root = el(`<section class="screen home">
      <header><span></span><h1>Il polipo rosso</h1><span class="slot"></span></header>
      <div class="split">
        <canvas class="hero" aria-label="Polipo"></canvas>
        <div class="side">
          <h2>Livelli</h2><div class="shells"></div>
          <div class="play-slot"></div>
          <h2>La scala</h2><div class="chips scales"></div>
          <div class="song-slot"></div>
        </div>
      </div>
      <footer>Pianoforte: FluidR3_GM di Frank Wen (CC BY 3.0) · Font: Baloo 2 (OFL) · Codice: GPL-3.0</footer>
    </section>`);

  const answers = button("round answers", "", `${ICON.star}<b></b>`, () => { store.answers = store.answers === 2 ? 4 : 2; refresh(); });
  root.querySelector(".slot").append(answers);
  const shells = LEVELS.map((l, k) => {
    const b = button("shell", `Livello ${k + 1}`, `${SHELL}<b>${k + 1}</b>`, () => { store.level = k; refresh(); play.focus(); });
    root.querySelector(".shells").append(b);
    return b;
  });
  const play = button("big yellow breathe", "Gioca", ICON.play, () => app.show("game"));
  root.querySelector(".play-slot").append(play);
  const scales = Scale.ALL.map(s => {
    const b = button("chip", s.label, s.label, () => { store.scale = s; app.audio.play([s.tonicMidi]); refresh(); });
    root.querySelector(".scales").append(b);
    return b;
  });
  root.querySelector(".song-slot").append(button("chip", "La canzone", "🎵 La canzone", () => app.show("song")));

  function refresh() {
    shells.forEach((b, k) => { b.classList.toggle("here", k === store.level); b.classList.toggle("done", k < store.level); });
    scales.forEach((b, k) => b.classList.toggle("on", Scale.ALL[k] === store.scale));
    answers.querySelector("b").textContent = store.answers;
    answers.setAttribute("aria-label", `${store.answers} risposte per livello`); answers.title = answers.getAttribute("aria-label");
  }
  refresh();
  return {
    root,
    mount() { this.off = app.animator.add(new Hero(root.querySelector(".hero"))); play.focus(); },
    unmount() { this.off && this.off(); }
  };
}

// ---------------------------------------------------------------- what the game and the song share

function ladderPage(app, title) {
  const root = el(`<section class="screen stage-screen">
      <header><span class="slot-home"></span><h1 class="small">${title}</h1><span class="slot-right"></span></header>
      <div class="stage">
        <canvas class="ladder"></canvas>
        <div class="panel">
          <div class="part"></div>
          <div class="bubble" aria-live="polite"><span></span></div>
          <div class="choices"></div>
          <div class="music" hidden><span>♪</span><span>♫</span><span>♪</span></div>
          <div class="tools"></div>
        </div>
      </div>
    </section>`);
  const ladder = new LadderView(root.querySelector(".ladder"), app.font);
  ladder.every = 3;
  root.querySelector(".slot-home").append(button("round", "Casa", ICON.home, () => app.show("home")));
  const bubbleBox = root.querySelector(".bubble"), bubbleText = bubbleBox.querySelector("span");
  const view = {
    move: r => ladder.move(r), inked: on => ladder.inked(on), inkShake: () => ladder.inkShake(), mood: m => ladder.mood(m),
    light: r => ladder.light(r), flash: (r, right) => ladder.flash(r, right), hint: r => ladder.hint(r),
    bubble(text) {
      bubbleBox.classList.toggle("shown", text != null);
      if (text != null && bubbleText.textContent !== text) { bubbleText.textContent = text; pop(bubbleBox); }
    }
  };
  return { root, ladder, view };
}

const pop = node => { node.classList.remove("pop"); void node.offsetWidth; node.classList.add("pop"); };

// ---------------------------------------------------------------- the game

export function gameScreen(app) {
  const { root, ladder, view } = ladderPage(app, "");
  root.classList.add("game");
  root.querySelector("h1").textContent = "";
  const starsBox = el('<div class="stars" role="img"></div>');
  root.querySelector(".slot-right").append(starsBox);
  const choicesBox = root.querySelector(".choices"), music = root.querySelector(".music");
  const again = button("round", "Ancora", ICON.speaker, () => presenter.onRepeat());
  root.querySelector(".tools").append(again);
  let buttons = [];

  Object.assign(view, {
    choices(c) {
      choicesBox.replaceChildren();
      if (c.type === "UpDown") buttons = [button("big yellow", "Su", ICON.up, () => presenter.onUpDown(true)), button("big white", "Giù", ICON.down, () => presenter.onUpDown(false))];
      else if (c.type === "Confirm") {
        const b = button("big white here", "È qui", "<canvas></canvas>", () => presenter.onConfirm());
        buttons = [b];
      } else if (c.type === "Names") buttons = c.names.map((n, k) => button("bubble-btn breathe", n.label, n.label, () => presenter.onName(k)));
      else buttons = [];
      choicesBox.append(...buttons);
      const here = choicesBox.querySelector(".here canvas");
      if (here) { const hero = new Hero(here); hero.every = 2; this.offHere && this.offHere(); this.offHere = app.animator.add(hero); }
      // the keys go where the answer is given: the choices, or the ladder
      (buttons.length && c.type !== "Confirm" ? buttons[0] : ladder.canvas).focus({ preventScroll: true });
    },
    mark(i, right) { const b = buttons[i]; if (b) { b.classList.add(right ? "yes" : "no"); } },
    hintChoice(i) { const b = buttons[i]; if (b) b.classList.add("hint"); },
    stars(got, goal, fresh) {
      starsBox.innerHTML = Array.from({ length: goal }, (_, k) => `<i class="${k < got ? "got" : ""} ${fresh && k === got - 1 ? "new" : ""}">${ICON.star}</i>`).join("");
      starsBox.setAttribute("aria-label", `${got} stelle su ${goal}`);
    },
    confetti: n => app.confetti(n),
    music(on) { music.hidden = !on; choicesBox.hidden = on; again.style.visibility = on ? "hidden" : ""; if (on) view.bubble(null); },
    goHome: () => app.show("home")
  });

  ladder.onRung = r => presenter.onRung(r);
  const presenter = app.gamePresenter(view);
  return {
    root, presenter,
    mount() { this.off = app.animator.add(ladder); presenter.start(); ladder.canvas.focus({ preventScroll: true }); },
    unmount() { presenter.stop(); this.off && this.off(); view.offHere && view.offHere(); }
  };
}

// ---------------------------------------------------------------- the song

export function songScreen(app) {
  const { root, ladder, view } = ladderPage(app, "Polipo rosso");
  root.classList.add("song");
  const tools = root.querySelector(".tools"), part = root.querySelector(".part");
  const playSlot = el('<div class="play-slot"></div>');
  root.querySelector(".choices").append(playSlot);
  const routes = el('<div class="chips"></div>'), speeds = el('<div class="chips"></div>');
  tools.append(routes, speeds);
  let presenter;

  Object.assign(view, {
    part(label) { part.textContent = label; },
    playing(on) {
      const b = button("big yellow" + (on ? "" : " breathe"), on ? "Ferma" : "Suona", on ? ICON.stop : ICON.play, () => presenter.toggle());
      playSlot.replaceChildren(b);
      b.focus({ preventScroll: true });
    }
  });
  presenter = app.songPresenter(view);
  const refresh = () => {
    [...routes.children].forEach((b, k) => b.classList.toggle("on", presenter.routes[k] === presenter.route));
    [...speeds.children].forEach((b, k) => b.classList.toggle("on", presenter.speeds[k] === presenter.speed));
  };
  presenter.routes.forEach(r => routes.append(button("chip", r.label, r.label, () => { presenter.stop(); presenter.route = r; refresh(); })));
  presenter.speeds.forEach(s => speeds.append(button("chip", s.label, s.label, () => { presenter.stop(); presenter.speed = s; refresh(); })));
  ladder.onRung = r => presenter.onRung(r);
  refresh();
  return {
    root, presenter,
    mount() { this.off = app.animator.add(ladder); view.playing(false); },
    unmount() { presenter.stop(); this.off && this.off(); }
  };
}
