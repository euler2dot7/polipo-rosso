// SPDX-License-Identifier: GPL-3.0-or-later
// The sea behind every screen (as in the Android app: ui/widget/SeaView.kt): light from above, bubbles, fish,
// a jellyfish, seaweed and coral, the sand with a starfish and a crab walking.
import { star, dot, fit, seconds } from "./paint.js";
import { seeded } from "../domain/questions.js";

export class Sea {
  constructor(canvas, { still = false } = {}) {
    this.canvas = canvas; this.still = still;
    const r = seeded(7);
    this.bubbles = Array.from({ length: 18 }, () => [r.next(), 6 + r.next() * 18, 9 + r.next() * 12, r.next()]);
    this.grains = Array.from({ length: 70 }, () => [r.next(), r.next(), r.next()]);
  }

  /** The sea always moves a little, unless the user asked for less motion. */
  get busy() { return !this.still; }

  draw() {
    const c = fit(this.canvas), w = this.canvas.clientWidth, h = this.canvas.clientHeight, t = this.still ? 0 : seconds();
    if (!w || !h) return;
    const u = h / 100;
    const water = c.createLinearGradient(0, 0, 0, h);
    water.addColorStop(0, "#C9F3FF"); water.addColorStop(0.38, "#7FD3F2"); water.addColorStop(0.78, "#3FA6DC"); water.addColorStop(1, "#2A86C4");
    c.fillStyle = water; c.fillRect(0, 0, w, h);

    c.fillStyle = "rgba(255,255,255,.18)";                    // light from above
    for (let k = 0; k < 5; k++) {
      const x = w * (0.08 + k * 0.22) + Math.sin(t * 0.4 + k) * w * 0.02;
      c.beginPath(); c.moveTo(x, 0); c.lineTo(x + w * 0.07, 0); c.lineTo(x - w * 0.06, h * 0.75); c.lineTo(x - w * 0.16, h * 0.75); c.closePath(); c.fill();
    }
    this.jellyfish(c, w * 0.83 + Math.sin(t * 0.3) * w * 0.03, h * (0.26 + 0.04 * Math.sin(t * 0.8)), u * 7, t);
    this.fish(c, ((t * 0.032) % 1.3 - 0.15) * w, h * 0.22, u * 5, "#FFC145", "#FF9F1C", false, t);
    this.fish(c, (1.15 - (t * 0.024 + 0.5) % 1.3) * w, h * 0.6, u * 4.2, "#A48BFF", "#7A5CFF", true, t);
    this.fish(c, ((t * 0.045 + 0.3) % 1.3 - 0.15) * w, h * 0.44, u * 3, "#7CE0B8", "#2FB98A", false, t);

    this.weeds(c, w * 0.03, h, u, t, 0);
    this.weeds(c, w * 0.9, h, u, t, 2);
    this.coral(c, w * 0.16, h * 0.93, u * 1.1, "#FF7AA8");
    this.coral(c, w * 0.8, h * 0.94, u * 0.9, "#FF9F6B");

    const sand = c.createLinearGradient(0, h * 0.86, 0, h);
    sand.addColorStop(0, "#FFE9AE"); sand.addColorStop(1, "#F3CF87");
    c.fillStyle = sand; c.beginPath(); c.ellipse(w / 2, h * 1.065, w * 0.65, h * 0.185, 0, 0, Math.PI * 2); c.fill();
    c.fillStyle = "#E5BF79";
    this.grains.forEach(([gx, gy, gr]) => { const y = h * (0.92 + gy * 0.08); if (y > h * 0.9) dot(c, gx * w, y, 1.2 + gr * 2); });
    c.save(); c.translate(w * 0.7, h * 0.955); c.rotate(-0.25); c.scale(u * 2.6, u * 2.6); c.fillStyle = "#FF8A5C"; star(c); c.fill(); c.restore();
    this.crab(c, w * (0.35 + 0.12 * Math.sin(t * 0.35)), h * 0.95, u * 3, t);

    this.bubbles.forEach(([bx, size, period, offset]) => {
      const p = ((t / period) + offset) % 1, x = bx * w + Math.sin(p * 9) * 14, y = h * (1.05 - p * 1.15);
      c.strokeStyle = "rgba(255,255,255,.75)"; c.lineWidth = 2; c.beginPath(); c.arc(x, y, size, 0, Math.PI * 2); c.stroke();
      c.fillStyle = "rgba(255,255,255,.2)"; c.fill();
      c.fillStyle = "rgba(255,255,255,.82)"; dot(c, x - size * 0.35, y - size * 0.35, size * 0.22);
    });
  }

  weeds(c, x, h, u, t, phase) {
    c.lineWidth = u * 1.6; c.lineCap = "round";
    ["#3FB56C", "#2F9D5A", "#62CC84"].forEach((colour, k) => {
      const bx = x + k * u * 3.5, sway = Math.sin(t * (0.9 + k * 0.2) + phase + k) * u * 2.5;
      c.strokeStyle = colour; c.beginPath(); c.moveTo(bx, h);
      c.bezierCurveTo(bx - u * 3, h - u * 12, bx + u * 3 + sway, h - u * 22, bx + sway * 1.6, h - u * (28 + k * 4)); c.stroke();
    });
  }

  coral(c, x, y, s, colour) {
    c.strokeStyle = colour; c.lineWidth = s * 2.4; c.lineCap = "round";
    const line = (x0, y0, x1, y1) => { c.beginPath(); c.moveTo(x + x0 * s, y + y0 * s); c.lineTo(x + x1 * s, y + y1 * s); c.stroke(); };
    line(0, 0, 0, -8); line(0, -10, -4, -14); line(0, -8, 5, -13); line(-4, -14, -7, -18); line(5, -13, 6, -18);
    c.fillStyle = colour; dot(c, x - 7 * s, y - 18 * s, s * 1.6); dot(c, x + 6 * s, y - 18 * s, s * 1.6);
  }

  fish(c, x, y, s, body, fin, back, t) {
    c.save(); c.translate(x, y); if (back) c.scale(-1, 1);
    const wag = Math.sin(t * 9) * s * 0.25;
    c.fillStyle = fin; c.beginPath(); c.moveTo(-s * 0.9, 0); c.lineTo(-s * 1.7, -s * 0.6 + wag); c.lineTo(-s * 1.7, s * 0.6 + wag); c.closePath(); c.fill();
    c.fillStyle = body; c.beginPath(); c.ellipse(0, 0, s, s * 0.6, 0, 0, Math.PI * 2); c.fill();
    c.strokeStyle = "#fff"; c.lineWidth = s * 0.14; c.beginPath(); c.moveTo(-s * 0.1, -s * 0.5); c.lineTo(-s * 0.1, s * 0.5); c.stroke();
    c.fillStyle = "#fff"; dot(c, s * 0.55, -s * 0.12, s * 0.2);
    c.fillStyle = "#2B1A12"; dot(c, s * 0.6, -s * 0.12, s * 0.11);
    c.restore();
  }

  jellyfish(c, x, y, s, t) {
    const squeeze = 1 + 0.08 * Math.sin(t * 2.4);
    c.strokeStyle = "rgba(255,160,210,.6)"; c.lineWidth = s * 0.12;
    for (let k = -2; k <= 2; k++) {
      c.beginPath(); c.moveTo(x + k * s * 0.3, y);
      c.quadraticCurveTo(x + k * s * 0.3 + Math.sin(t * 2 + k) * s * 0.3, y + s * 0.8, x + k * s * 0.35, y + s * 1.5); c.stroke();
    }
    c.fillStyle = "rgba(255,170,215,.8)"; c.beginPath(); c.ellipse(x, y, s * squeeze, s * 0.9 / squeeze, 0, Math.PI, 0); c.closePath(); c.fill();
    c.fillStyle = "rgba(255,255,255,.55)"; dot(c, x - s * 0.4, y - s * 0.45, s * 0.15);
    c.fillStyle = "#7A2B55"; dot(c, x - s * 0.25, y - s * 0.15, s * 0.07); dot(c, x + s * 0.25, y - s * 0.15, s * 0.07);
  }

  crab(c, x, y, s, t) {
    const step = Math.sin(t * 8) * s * 0.1;
    c.strokeStyle = "#D9483B"; c.lineWidth = s * 0.14;
    for (const k of [-1, 1]) for (let n = 0; n < 3; n++) {
      c.beginPath(); c.moveTo(x + k * s * 0.5, y); c.lineTo(x + k * s * (0.9 + n * 0.15), y + s * 0.4 + (n % 2 === 0 ? step : -step)); c.stroke();
    }
    c.fillStyle = "#F06A55"; c.beginPath(); c.ellipse(x, y - s * 0.05, s * 0.8, s * 0.4, 0, 0, Math.PI * 2); c.fill();
    dot(c, x - s * 1.05, y - s * 0.55, s * 0.28); dot(c, x + s * 1.05, y - s * 0.55, s * 0.28);
    c.lineWidth = s * 0.1;
    c.beginPath(); c.moveTo(x - s * 0.25, y - s * 0.4); c.lineTo(x - s * 0.3, y - s * 0.75); c.moveTo(x + s * 0.25, y - s * 0.4); c.lineTo(x + s * 0.3, y - s * 0.75); c.stroke();
    c.fillStyle = "#fff"; dot(c, x - s * 0.3, y - s * 0.8, s * 0.14); dot(c, x + s * 0.3, y - s * 0.8, s * 0.14);
    c.fillStyle = "#2B1A12"; dot(c, x - s * 0.3, y - s * 0.8, s * 0.07); dot(c, x + s * 0.3, y - s * 0.8, s * 0.07);
  }
}
