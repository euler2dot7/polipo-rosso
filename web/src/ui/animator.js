// SPDX-License-Identifier: GPL-3.0-or-later
// One loop of animation frames for every canvas, drawing each only as often as it needs:
// the sea moves slowly (every second frame is enough), the ladder at every frame while something jumps and
// every third frame at rest, and nothing at all while the page is hidden.

export class Animator {
  constructor() { this.items = new Set(); this.frame = 0; this.running = false; }

  /** item: { draw(), fast? (boolean getter), every? (frames between draws at rest, default 1) } */
  add(item) { this.items.add(item); item.draw(); this.start(); return () => this.items.delete(item); }

  start() {
    if (this.running) return;
    this.running = true;
    const tick = () => {
      if (!this.items.size) { this.running = false; return; }
      this.frame++;
      this.items.forEach(item => { if (item.fast || this.frame % (item.every || 1) === 0) item.draw(); });
      requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  }
}
