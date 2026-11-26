// SPDX-License-Identifier: GPL-3.0-or-later
// The note ladder (as in the Android app: ui/widget/LadderView.kt):
// grey rails, thin rungs a tone or a semitone apart, I yellow, IV pink and V blue, the numbers on the left;
// the octopus (or its cloud of ink) on the right. Touch a rung, or move along it with the arrows and press Enter.
import { Ladder } from "../domain/music.js";
import { OctopusPainter, InkPainter, Palette, fit, seconds } from "./paint.js";

const W = 450, H = 650, RAIL_L = 150, RAIL_R = 318, RAIL_W = 20, HIT = 44, OCTOPUS_X = 395;
const ARPEGGIO = new Set([0, 2, 4, 7]);
const COLOUR = { yellow: Palette.YELLOW, pink: Palette.PINK, blue: Palette.BLUE };
export const rungY = i => 596 - Ladder.SEMIS[i] * 46;
const overshoot = p => { const s = 1.6; p -= 1; return p * p * ((s + 1) * p + s) + 1; };

export class LadderView {
  constructor(canvas, font, onRung = () => {}) {
    this.canvas = canvas; this.font = font; this.onRung = onRung;
    this.octopus = new OctopusPainter(); this.ink = new InkPainter(font);
    this.lit = -1; this.hinted = -1; this.cloud = false; this.focusRung = 0;
    this.flashAt = new Array(8).fill(-10); this.flashRight = new Array(8).fill(false);
    this.fromY = rungY(0); this.toY = rungY(0); this.movedAt = -10;
    this.keyboard = false;
    canvas.tabIndex = 0;
    canvas.setAttribute("role", "group"); canvas.setAttribute("aria-label", "Scaletta");
    canvas.addEventListener("pointerdown", e => this.pointer(e));
    canvas.addEventListener("keydown", e => this.key(e));
    canvas.addEventListener("focus", () => { this.dirty = true; });
    canvas.addEventListener("blur", () => { this.dirty = true; });
  }

  // ------------------------------------------------------------ the ladder port
  move(rung) { this.fromY = this.octopusY(); this.toY = rungY(rung); this.movedAt = seconds(); this.focusRung = rung; }
  inked(on) { this.cloud = on; this.dirty = true; }
  inkShake() { this.ink.shake(); }
  mood(m) { this.octopus.mood = m; }
  light(rung) { this.lit = rung; this.dirty = true; }
  flash(rung, right) { if (rung >= 0 && rung < 8) { this.flashAt[rung] = seconds(); this.flashRight[rung] = right; } }
  hint(rung) { this.hinted = rung; }

  /**
   * Something moves fast: the octopus jumping, a flash, a hop, a dance. Then the ladder is drawn at every frame;
   * at rest only the arms wave and the cloud breathes, slowly, and the animator draws it less often (ui/animator.js).
   */
  get fast() {
    const t = seconds();
    return this.dirty || t - this.movedAt < 0.35 || this.flashAt.some(f => t - f < 0.6) || this.octopus.busy;
  }

  octopusY() { const p = Math.min(1, Math.max(0, (seconds() - this.movedAt) / 0.32)); return this.fromY + (this.toY - this.fromY) * overshoot(p); }

  draw() {
    const c = fit(this.canvas), cw = this.canvas.clientWidth, ch = this.canvas.clientHeight;
    if (!cw || !ch) return;
    this.dirty = false;
    const k = Math.min(cw / W, ch / H);
    c.clearRect(0, 0, cw, ch);
    c.save(); c.translate((cw - W * k) / 2, (ch - H * k) / 2); c.scale(k, k);
    c.fillStyle = Palette.SHADOW; round(c, 10, 18, W - 16, H - 20, 34); c.fill();
    c.fillStyle = "rgba(255,255,255,.93)"; round(c, 6, 8, W - 16, H - 18, 34); c.fill();
    for (const x of [RAIL_L, RAIL_R]) {
      c.fillStyle = "rgba(0,0,0,.16)"; c.fillRect(x + 5, 30, RAIL_W, 602);
      const g = c.createLinearGradient(x, 0, x + RAIL_W, 0);
      g.addColorStop(0, "#8D8D8D"); g.addColorStop(0.35, "#D4D4D4"); g.addColorStop(1, "#9A9A9A");
      c.fillStyle = g; c.fillRect(x, 26, RAIL_W, 602);
    }
    for (let i = 0; i < 8; i++) this.rung(c, i);
    const y = this.octopusY();
    if (this.cloud) this.ink.draw(c, OCTOPUS_X, y - 4, 100); else this.octopus.draw(c, OCTOPUS_X, y - 8, 92);
    c.restore();
  }

  rung(c, i) {
    const y = rungY(i), colour = COLOUR[Ladder.colourOf(i)] || null, x0 = RAIL_L + RAIL_W, x1 = RAIL_R, mid = (x0 + x1) / 2;
    if (ARPEGGIO.has(i)) { c.fillStyle = "#D8D8D8"; c.beginPath(); c.ellipse(52, y, 42, 26, 0, 0, Math.PI * 2); c.fill(); }
    c.fillStyle = colour || Palette.INK; c.font = "40px Baskerville, 'Libre Baskerville', Georgia, 'Times New Roman', serif"; c.textAlign = "center";
    c.fillText(Ladder.ROMAN[i], 52, y + 14);

    c.save();
    const t = seconds() - this.flashAt[i];
    if (t >= 0 && t < 0.6) {
      if (this.flashRight[i]) { const s = 1 + 0.16 * Math.sin(t / 0.6 * Math.PI); c.translate(mid, y); c.scale(s, s); c.translate(-mid, -y); }
      else c.translate(Math.sin(t * 50) * 11 * (1 - t / 0.6), 0);
    }
    if (i === this.lit) {                                        // a lit rung glows
      c.translate(mid, y); c.scale(1.07, 1.07); c.translate(-mid, -y);
      for (let g = 4; g >= 1; g--) { c.fillStyle = "rgba(255,140,0,.13)"; round(c, x0 - 6 - g * 5, y - 8 - g * 5, x1 - x0 + 12 + g * 10, 16 + g * 10, 16); c.fill(); }
    }
    if (colour) { c.fillStyle = colour; round(c, x0 - 6, y - 7, x1 - x0 + 12, 14, 5); c.fill(); }
    else {
      c.fillStyle = i === this.lit ? "#fff" : "#BDBDBD"; c.fillRect(x0, y - 6, x1 - x0, 9);
      c.fillStyle = "#2B2B2B"; c.fillRect(x0, y + 3, x1 - x0, 4);
    }
    if (i === this.lit || i === this.hinted) {
      const beat = i === this.hinted ? 0.5 + 0.5 * Math.sin(seconds() * 7) : 1;
      c.strokeStyle = Palette.ORANGE; c.globalAlpha = (130 + 125 * beat) / 255; c.lineWidth = 5 + 6 * beat;
      round(c, x0 - 12, y - 17, x1 - x0 + 24, 34, 14); c.stroke(); c.globalAlpha = 1;
    }
    if (i === this.focusRung && this.keyboard && document.activeElement === this.canvas) {   // where the arrows stand
      c.strokeStyle = Palette.FOCUS; c.lineWidth = 5; c.setLineDash([14, 10]);
      round(c, x0 - 20, y - 24, x1 - x0 + 40, 48, 18); c.stroke(); c.setLineDash([]);
    }
    c.restore();
  }

  pointer(e) {
    this.keyboard = false;
    const box = this.canvas.getBoundingClientRect(), cw = box.width, ch = box.height, k = Math.min(cw / W, ch / H);
    const x = (e.clientX - box.left - (cw - W * k) / 2) / k, y = (e.clientY - box.top - (ch - H * k) / 2) / k;
    let best = 0;
    for (let i = 1; i < 8; i++) if (Math.abs(y - rungY(i)) < Math.abs(y - rungY(best))) best = i;
    if (Math.abs(y - rungY(best)) <= HIT / 2 && x > RAIL_L - 30 && x < RAIL_R + RAIL_W + 30) { e.preventDefault(); this.onRung(best); }
  }

  key(e) {
    const k = e.key;
    let used = true;
    if (k === "ArrowUp" && this.focusRung < 7) this.focusRung++;
    else if (k === "ArrowDown" && this.focusRung > 0) this.focusRung--;
    else if (k === "Enter" || k === " ") this.onRung(this.focusRung);
    else if (k >= "1" && k <= "8") { this.focusRung = +k - 1; this.onRung(this.focusRung); }
    else used = false;
    if (used) { e.preventDefault(); e.stopPropagation(); this.keyboard = true; }
  }
}

function round(c, x, y, w, h, r) {
  c.beginPath(); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r);
  c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath();
}
