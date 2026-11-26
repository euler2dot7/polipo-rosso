#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Makes the Italian voice clips of I cappellini with edge-tts.

    pip install edge-tts      # and ffmpeg
    tools/gen_audio.py [--force]
"""
import asyncio
import subprocess
import sys
from pathlib import Path

import edge_tts

VOICE = "it-IT-ElsaNeural"
RATE = "-8%"
OUT = Path(__file__).resolve().parent.parent / "web" / "assets" / "voce"
def clips():
    return {
        "i_cappellini": "Ogni basso ha il suo colore. Ascolta, e metti al bambino il cappellino giusto!",
        "avanti": "Si va avanti!",
        # a row is named by its colours; the grown-ups can add the degrees and the names of the notes
        "c0": "Giallo!", "c3": "Rosa!", "c4": "Azzurro!",
        "o0": "Prima!", "o3": "Quarta!", "o4": "Quinta!",
        "n0": "Do!", "n1": "Re!", "n2": "Mi!", "n3": "Fa!", "n4": "Sol!", "n5": "La!", "n6": "Si!",
        # the scale of Re carries two sharps (the Android app names them)
        "n3s": "Fa diesis!", "n0s": "Do diesis!",
        "praise1": "Giusto!", "praise2": "Benissimo!", "praise3": "Evviva!", "praise4": "Che bello!",
        # the game of the octopus (polipo-gioco.html)
        "polipo": "Aiuta il polipo rosso a salire sulla scaletta! Ascolta la nota, e tocca il suo piolo.",
        "su_giu": "Ascolta due suoni. Il polipo è salito, o è sceso?",
        "dove": "Il polipo si è nascosto! Ascolta, e tocca il piolo dove è salito.",
        "cerca": "Cerca il suono del polipo sulla scaletta. Quando lo trovi, tocca il polipo!",
        "eco": "Ascolta la strada del polipo, e rifalla sui pioli!",
        "guarda": "Guarda e ascolta!", "che_nota": "Che nota è?", "canzone": "E adesso, la canzone!",
        "party": "Che musicista!",
    }


async def make(name, text, force):
    target = OUT / f"{name}.mp3"
    if target.exists() and not force:
        return
    raw = OUT / f"{name}.raw.mp3"
    await edge_tts.Communicate(text, VOICE, rate=RATE).save(str(raw))
    trim = ("silenceremove=start_periods=1:start_threshold=-45dB,areverse,"
            "silenceremove=start_periods=1:start_threshold=-45dB,areverse,"
            "apad=pad_dur=0.08")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(raw), "-af", trim,
                    "-ac", "1", "-ar", "24000", "-b:a", "40k", str(target)], check=True)
    raw.unlink()


async def main():
    OUT.mkdir(parents=True, exist_ok=True)
    wanted = clips()
    for name, text in wanted.items():
        await make(name, text, "--force" in sys.argv)
    for extra in OUT.glob("*.mp3"):
        if extra.stem not in wanted:
            extra.unlink()
    print(len(wanted), "clips")


asyncio.run(main())
