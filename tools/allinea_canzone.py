#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Finds when every note of «Polipo rosso» begins in the recording from class.

The notes come from web/src/domain/song.js (Do, then Re); the sound is cut from the video. Each note gets the
stretch of sound that best matches its pitch class, with a duration close to the one written (dynamic programming
over a chromagram). Needs numpy, ffmpeg and node.

    tools/allinea_canzone.py VIDEO.mp4 > times.json

The clip in web/assets/canzone/polipo.mp3 begins at CLIP_START seconds of the video; the times printed are relative
to it. web/src/domain/recording.js and android/.../domain/model/Recording.kt hold the result.
"""
import json, subprocess, sys, tempfile, wave
from pathlib import Path
import numpy as np

CLIP_START = 32.5          # the first sung note, a little before it (the spoken introduction is left out)
SONG = (31.6, 106.6)       # where to look, in the video
LAST = 105.9               # where the last note dies away
BEAT, HOP, N, SR = 0.56, 0.02, 2048, 16000
ROOT = Path(__file__).resolve().parent.parent

def events():
    js = ('import { compose } from "./web/src/domain/song.js"; import { Scale } from "./web/src/domain/music.js";'
          'const s = compose([Scale.DO, Scale.RE]); console.log(JSON.stringify({ len: s.lengthBeats,'
          ' events: s.events.map(e => ({ at: e.atBeats, midi: e.midis[e.midis.length - 1], ref: e.ref })) }));')
    return json.loads(subprocess.check_output(["node", "--input-type=module", "-e", js], cwd=ROOT))

def sound(video):
    with tempfile.TemporaryDirectory() as tmp:
        wav = Path(tmp) / "a.wav"
        subprocess.check_call(["ffmpeg", "-v", "error", "-y", "-i", video, "-vn", "-ac", "1", "-ar", str(SR), str(wav)])
        w = wave.open(str(wav))
        return np.frombuffer(w.readframes(w.getnframes()), np.int16).astype(float) / 32768

def chroma(x):
    f = np.fft.rfftfreq(N, 1 / SR); band = (f > 120) & (f < 1400)
    pcs = np.round(69 + 12 * np.log2(f[band] / 440)).astype(int) % 12
    win, out = np.hanning(N), []
    for t in np.arange(*SONG, HOP):
        i = int(t * SR) - N // 2
        c = np.bincount(pcs, (np.abs(np.fft.rfft(x[i:i + N] * win))[band]) ** 2, 12)
        out.append(c / (c.sum() + 1e-12))
    return np.log(np.array(out) + 0.03)

def align(C, song):
    ev = song["events"]; F = len(C)
    pc = [e["midi"] % 12 for e in ev]
    ends = [e["at"] for e in ev[1:]] + [song["len"]]
    dur = [(ends[k] - ev[k]["at"]) * BEAT / HOP for k in range(len(ev))]
    cum = np.vstack([np.zeros(12), np.cumsum(C, 0)])
    best = np.full(F + 1, -1e18); best[:int(1.5 / HOP)] = 0
    back = []
    for k in range(len(ev)):
        d0 = dur[k]; nb = np.full(F + 1, -1e18); arg = np.zeros(F + 1, int)
        for d in range(max(2, int(d0 * 0.45)), int(d0 * 2.6) + 3):
            cand = best[:F + 1 - d] + cum[d:, pc[k]] - cum[:-d, pc[k]] - 4.0 * np.log(d / d0) ** 2
            better = cand > nb[d:]
            nb[d:][better] = cand[better]; arg[d:][better] = d
        back.append(arg); best = nb
    t = int(round((LAST - SONG[0]) / HOP)); starts = [0.0] * len(ev)
    for k in range(len(ev) - 1, -1, -1):
        t -= back[k][t]; starts[k] = SONG[0] + t * HOP
    return {"notes": [[e["ref"], round(s - CLIP_START, 2)] for e, s in zip(ev, starts)], "end": round(LAST - CLIP_START, 2)}

if __name__ == "__main__":
    json.dump(align(chroma(sound(sys.argv[1])), events()), sys.stdout, indent=1)
