// SPDX-License-Identifier: GPL-3.0-or-later
// The pictures, drawn on a canvas (as in the Android app: ui/paint/Painters.kt): the red octopus and its cloud of ink.
import { Mood } from "../domain/effects.js";

export const Palette = Object.freeze({
  YELLOW: "#FFD93D", PINK: "#FF8CC6", BLUE: "#4DA3FF", INK: "#4A2C12", CARD: "#FFFDF7", CREAM: "#F3E7D0",
  ORANGE: "#FF6A00", RED: "#F2554F", RED_DARK: "#C7332F", SHADOW: "rgba(20,80,120,.24)", FOCUS: "#1F7FB5"
});

/** Seconds, the clock of every animation. */
export const seconds = () => performance.now() / 1000;
const TAU = Math.PI * 2;

/**
 * The red octopus, drawn in a unit box around (0, 0): about 110 wide and 100 tall, the head above, the arms below.
 * Its arms wave, it blinks, and its face follows the mood.
 */
export class OctopusPainter {
  constructor() { this.gladAt = -10; this.sadAt = -10; this._mood = Mood.CALM; }
  get mood() { return this._mood; }
  set mood(m) { if (m === Mood.GLAD) this.gladAt = seconds(); if (m === Mood.SAD) this.sadAt = seconds(); this._mood = m; }
  /** True while it moves more than its usual bob (the ladder keeps drawing). */
  get busy() { const t = seconds(); return t - this.gladAt < 0.6 || t - this.sadAt < 0.5 || this._mood === Mood.DANCE; }

  /** Draws the octopus with its centre at (x, y), `size` pixels for the unit box of 100. */
  draw(c, x, y, size) {
    const t = seconds(), s = size / 100;
    c.save();
    c.translate(x, y); c.scale(s, s);
    const hopT = t - this.gladAt, hop = hopT >= 0 && hopT < 0.55 ? Math.sin(hopT / 0.55 * Math.PI) : 0;
    c.translate(0, -16 * hop + 2.5 * Math.sin(t * 2.2));
    const k = 1 + 0.12 * hop;
    c.translate(0, 40); c.scale(k, k);
    if (this._mood === Mood.DANCE) c.rotate(13 * Math.PI / 180 * Math.sin(t * Math.PI / 0.59));
    c.translate(0, -40);
    const sadT = t - this.sadAt;
    if (sadT >= 0 && sadT < 0.45) c.translate(Math.sin(sadT * 70) * 4, 0);

    this.arms(c, t);
    const head = c.createRadialGradient(-12, -24, 2, -12, -24, 46);
    head.addColorStop(0, "#FF8A80"); head.addColorStop(1, Palette.RED);
    c.fillStyle = head;
    c.beginPath(); c.ellipse(0, -7, 33, 31, 0, 0, TAU); c.fill();
    c.strokeStyle = Palette.RED_DARK; c.lineWidth = 3; c.stroke();
    c.fillStyle = "rgba(255,255,255,.28)";                  // spots and shine
    dot(c, 18, -24, 4.5); dot(c, 25, -12, 2.8); dot(c, -24, -2, 3);
    c.fillStyle = "rgba(255,255,255,.43)";
    c.save(); c.translate(-12, -24); c.rotate(-22 * Math.PI / 180); c.beginPath(); c.ellipse(0, 0, 10, 5, 0, 0, TAU); c.fill(); c.restore();
    c.fillStyle = "#FFAB9C"; dot(c, -22, 6, 6); dot(c, 22, 6, 6);
    this.face(c, t);
    c.restore();
  }

  arms(c, t) {
    const bases = [-26, -16, -6, 6, 16, 26];
    c.lineWidth = 10; c.lineCap = "round"; c.lineJoin = "round";
    bases.forEach((bx, k) => {
      const out = bx < 0 ? -1 : 1, phase = k * 1.1;
      let px = 0, py = 0;
      c.beginPath();
      for (let n = 0; n <= 10; n++) {
        const s = n / 10, wave = Math.sin(s * Math.PI * 1.6 + phase + t * 3.2) * 7 * s;
        px = bx * (1 + s * 0.6) + out * s * s * 14 + wave; py = 14 + s * 40;
        if (n === 0) c.moveTo(px, py); else c.lineTo(px, py);
      }
      c.strokeStyle = k % 2 === 0 ? Palette.RED : "#E2443F"; c.stroke();
      c.fillStyle = c.strokeStyle; dot(c, px, py, 5);
      c.fillStyle = "#FFC9BF"; dot(c, bx * 1.15 + out * 1.5, 30, 1.8); dot(c, bx * 1.3 + out * 4, 40, 1.5);
    });
  }

  face(c, t) {
    const blink = (t % 4.6) > 4.45, happy = this._mood === Mood.DANCE;
    for (const ex of [-12, 12]) {
      if (blink || happy) {
        c.strokeStyle = "#2B1A12"; c.lineWidth = 3; c.beginPath();
        if (happy) { c.moveTo(ex - 7, -5); c.quadraticCurveTo(ex, -14, ex + 7, -5); } else { c.moveTo(ex - 7, -7); c.lineTo(ex + 7, -7); }
        c.stroke();
      } else {
        c.fillStyle = "#fff"; dot(c, ex, -7, 10);
        c.strokeStyle = Palette.RED_DARK; c.lineWidth = 1.5; c.beginPath(); c.arc(ex, -7, 10, 0, TAU); c.stroke();
        const look = Math.sin(t * 0.7) * 1.6;
        c.fillStyle = "#2B1A12"; dot(c, ex + 1.5 + look, -6, 5.5);
        c.fillStyle = "#fff"; dot(c, ex + 3.5 + look, -8.5, 2);
      }
    }
    c.strokeStyle = "#7A1C19"; c.lineWidth = 3; c.lineCap = "round"; c.beginPath();
    if (this._mood === Mood.SAD) {
      c.moveTo(-7, 14); c.quadraticCurveTo(0, 7, 7, 14); c.stroke();
      c.fillStyle = "#7FD3F2"; dot(c, -17, 3 + (t * 20) % 8, 2.5);
    } else if (this._mood === Mood.GLAD) {
      c.moveTo(-9, 7); c.quadraticCurveTo(0, 22, 9, 7); c.closePath();
      c.fillStyle = "#B8433A"; c.fill(); c.fillStyle = "#FF8C8C"; dot(c, 0, 13, 3.2);
    } else { c.moveTo(-8, 8); c.quadraticCurveTo(0, 17, 8, 8); c.stroke(); }
  }
}

/** The cloud of ink the octopus hides in, with a question mark. It breathes, and shakes when the octopus is not there. */
export class InkPainter {
  constructor(font) { this.font = font; this.shakeAt = -10; }
  shake() { this.shakeAt = seconds(); }
  draw(c, x, y, size) {
    const t = seconds(), s = size / 100 * (1 + 0.05 * Math.sin(t * 3.4));
    const st = t - this.shakeAt, shake = st >= 0 && st < 0.45 ? Math.sin(st * 60) * 9 * (1 - st / 0.45) : 0;
    c.save(); c.translate(x + shake * s, y); c.scale(s, s);
    c.fillStyle = "#3A2D5C";
    [[0, 2, 27], [-21, 9, 17], [21, 10, 18], [-11, -15, 16], [14, -13, 15]].forEach(([bx, by, r]) => dot(c, bx, by, r));
    c.fillStyle = "#5B4B88"; dot(c, -15, -14, 6); dot(c, 19, 7, 7); dot(c, -23, 12, 5);
    c.fillStyle = "rgba(58,45,92,.6)";
    for (let k = 0; k < 3; k++) { const p = (t * 0.6 + k / 3) % 1; dot(c, -18 + k * 18, -30 - p * 30, 5 * (1 - p)); }
    c.fillStyle = "#fff"; c.font = `800 36px ${this.font}`; c.textAlign = "center"; c.fillText("?", 0, 14);
    c.restore();
  }
}

export function dot(c, x, y, r) { c.beginPath(); c.arc(x, y, Math.max(0, r), 0, TAU); c.fill(); }

/** A five-pointed star of radius 1. */
export function star(c) {
  c.beginPath();
  for (let k = 0; k < 10; k++) {
    const r = k % 2 === 0 ? 1 : 0.45, a = -Math.PI / 2 + k * Math.PI / 5;
    if (k === 0) c.moveTo(Math.cos(a) * r, Math.sin(a) * r); else c.lineTo(Math.cos(a) * r, Math.sin(a) * r);
  }
  c.closePath();
}

/** A canvas that follows its element's size, sharp on every screen. Returns the 2D context, in CSS pixels. */
export function fit(canvas) {
  const ratio = Math.min(window.devicePixelRatio || 1, 2);       // more is not seen, and costs battery
  const w = Math.round(canvas.clientWidth * ratio), h = Math.round(canvas.clientHeight * ratio);
  if (canvas.width !== w || canvas.height !== h) { canvas.width = w; canvas.height = h; }
  const c = canvas.getContext("2d");
  c.setTransform(ratio, 0, 0, ratio, 0, 0);
  return c;
}
