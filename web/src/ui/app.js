// SPDX-License-Identifier: GPL-3.0-or-later
// The composition root (as in the Android app: PolipoApp.kt): the only place that knows which class stands behind
// each port. Also the things every screen shares: the sea, the confetti, the keys of a keyboard or a TV remote.
import { Scale } from "../domain/music.js";
import { GameSession } from "../domain/session.js";
import { rulesForAnswers } from "../domain/levels.js";
import { EffectRunner, GamePresenter, SongPlayer, SongPresenter } from "../presentation/runner.js";
import { WebAudio, LocalStore, TimerScheduler } from "../data/data.js";
import { Animator } from "./animator.js";
import { Sea } from "./sea.js";
import { fit, seconds, star, Palette } from "./paint.js";
import { homeScreen, gameScreen, songScreen } from "./screens.js";

const still = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;

class App {
  constructor(root) {
    this.root = root;
    this.font = "'Baloo 2', 'Trebuchet MS', sans-serif";
    this.audio = new WebAudio();
    this.store = new LocalStore();
    this.animator = new Animator();
    this.screen = null;
    const sea = new Sea(document.getElementById("sea"), { still });
    sea.every = 2;
    this.animator.add(sea);
    this.confettiLayer = new Confetti(document.getElementById("confetti"), this.animator);
    // the first touch or key unlocks the sound (browsers allow sound only after the user does something)
    const unlock = () => this.audio.unlock();
    // phones count only the end of a touch as a "user gesture", so listen to every kind of tap
    for (const type of ["pointerdown", "pointerup", "touchend", "click", "keydown"]) window.addEventListener(type, unlock, { capture: true });
    window.addEventListener("keydown", e => this.key(e));
  }

  gamePresenter(view) {
    const scheduler = new TimerScheduler();
    const session = new GameSession(this.store.scale, this.store, { rules: rulesForAnswers(this.store.answers) });
    return new GamePresenter(session, new EffectRunner(view, this.audio, scheduler, new SongPlayer(this.audio, scheduler)));
  }
  songPresenter(view) { return new SongPresenter(view, this.audio, new SongPlayer(this.audio, new TimerScheduler()), Scale); }

  show(name) {
    if (this.screen) { this.screen.unmount(); this.screen.root.remove(); }
    this.screen = { home: homeScreen, game: gameScreen, song: songScreen }[name](this);
    this.screen.name = name;
    this.root.append(this.screen.root);
    this.screen.mount();
    document.body.dataset.screen = name;
  }

  confetti(n) { this.confettiLayer.burst(n); }

  /**
   * The keys of a keyboard or a TV remote: arrows move between buttons (the ladder takes up and down itself),
   * Enter presses, Escape or Back goes home.
   */
  key(e) {
    if (e.defaultPrevented) return;
    if ((e.key === "Escape" || e.key === "Backspace" || e.key === "BrowserBack" || e.key === "GoBack") && this.screen && this.screen.name !== "home") {
      e.preventDefault(); this.show("home"); return;
    }
    if (e.key === "MediaPlayPause" && this.screen && this.screen.presenter && this.screen.presenter.onRepeat) { this.screen.presenter.onRepeat(); return; }
    const dir = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }[e.key];
    if (dir) { e.preventDefault(); moveFocus(dir); }
  }
}

/** Moves the focus to the nearest visible button in that direction (spatial navigation, for TV remotes). */
function moveFocus([dx, dy]) {
  const from = document.activeElement && document.activeElement !== document.body ? document.activeElement.getBoundingClientRect() : null;
  const all = [...document.querySelectorAll("button, canvas[tabindex]")].filter(n => n.offsetParent !== null && !n.closest("[hidden]"));
  if (!from) { all[0] && all[0].focus(); return; }
  const cx = from.left + from.width / 2, cy = from.top + from.height / 2;
  let best = null, bestScore = Infinity;
  all.forEach(n => {
    if (n === document.activeElement) return;
    const r = n.getBoundingClientRect(), x = r.left + r.width / 2, y = r.top + r.height / 2;
    const along = (x - cx) * dx + (y - cy) * dy, across = Math.abs((x - cx) * dy) + Math.abs((y - cy) * dx);
    if (along <= 4) return;
    const score = along + across * 2.5;
    if (score < bestScore) { bestScore = score; best = n; }
  });
  if (best) best.focus();
}

/** Confetti and notes falling over the screen, on a canvas that never takes a touch. */
class Confetti {
  constructor(canvas, animator) { this.canvas = canvas; this.animator = animator; this.bits = []; this.off = null; }
  get fast() { return true; }
  burst(n) {
    const now = seconds(), colours = [Palette.YELLOW, Palette.PINK, Palette.BLUE, "#fff", Palette.RED];
    for (let k = 0; k < n; k++) this.bits.push({ born: now, x: Math.random(), delay: Math.random() * 0.4, time: 1.4 + Math.random() * 1.3,
      colour: colours[k % colours.length], size: 10 + Math.random() * 12, kind: k % 4, spin: Math.random() * 12 });
    if (!this.off) this.off = this.animator.add(this);
  }
  draw() {
    const c = fit(this.canvas), w = this.canvas.clientWidth, h = this.canvas.clientHeight, now = seconds();
    c.clearRect(0, 0, w, h);
    this.bits = this.bits.filter(b => now - b.born < b.delay + b.time);
    this.bits.forEach(b => {
      if (now - b.born < b.delay) return;
      const p = (now - b.born - b.delay) / b.time, x = b.x * w, y = -b.size + p * h * 1.1;
      c.save(); c.translate(x, y); c.rotate(p * b.spin); c.fillStyle = b.colour;
      if (b.kind === 0) { c.fillStyle = b.colour === "#fff" ? Palette.INK : b.colour; c.font = `${b.size * 2.2}px sans-serif`; c.textAlign = "center"; c.fillText("♪", 0, 0); }
      else if (b.kind === 1) { c.scale(b.size / 2, b.size / 2); star(c); c.fill(); }
      else c.fillRect(-b.size / 2, -b.size / 2, b.size, b.size);
      c.restore();
    });
    if (!this.bits.length) { this.off(); this.off = null; c.clearRect(0, 0, w, h); }
  }
}

const app = new App(document.getElementById("app"));
app.show("home");
window.addEventListener("resize", () => app.animator.items.forEach(i => i.draw()));
if (location.hash === "#debug") window.POLIPO = app;

// installable as an app (only when the page is served, not opened from a file)
if ("serviceWorker" in navigator && location.protocol.startsWith("http") && !location.hostname.match(/^(localhost|127\.)/)) {
  navigator.serviceWorker.register("sw.js").catch(() => {});
}
