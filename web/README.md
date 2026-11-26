# Il polipo rosso (HTML)

Il gioco dell'app Android (`../android`) per il browser: sette livelli (prima
l'orecchio, poi i nomi), la canzone «Polipo rosso», scala di Do o di Re (con Fa♯
e Do♯), ★2 o ★4 risposte per livello. Una sola pagina per computer, tablet, TV
e cellulare (in verticale e in orizzontale): tocco, mouse, tastiera o telecomando
(frecce, Invio, Esc).

## Usare

- **File unico:** `dist/polipo.html` (circa 1,9 MB). Dentro c'è tutto: codice,
  grafica, font, pianoforte e voce. Si apre con un doppio clic, anche senza
  internet; si può mandare o mettere su una chiavetta.
- **Sul web (GitHub Pages):** si pubblica la cartella `dist/`. Accanto alla pagina
  ci sono `manifest.webmanifest`, `sw.js` e `icon.svg`: così sul cellulare si può
  installare come app e funziona anche offline.

## Sviluppare

```
npm test            # 23 test (gli stessi dell'app Android), con node:test
npm run serve       # http://127.0.0.1:8017/  (i moduli non si aprono da file://)
npm run build       # rifà dist/
```

Serve solo Node (nessuna libreria da scaricare).

## Architettura

Gli stessi strati dell'app Android, file per file:

```
src/domain/        JS puro, niente browser
  music.js           Ladder, Scale (Do, Re), NoteName
  song.js            la canzone nota per nota, compose()
  recording.js       la canzone cantata a lezione: quando comincia ogni nota, cut()
  levels.js          i 7 livelli, rules, rulesForAnswers (★2 / ★4)
  questions.js       un generatore di domande per tipo di livello (Strategy)
  effects.js         gli effetti (Command)
  session.js         GameSession: una mossa del bambino → gli effetti
src/presentation/
  runner.js          EffectRunner, SongPlayer, GamePresenter, SongPresenter
src/data/data.js     WebAudio (pianoforte e voce), LocalStore, TimerScheduler
src/ui/              canvas (mare, scaletta, polipo), schermate HTML, app.js
tools/build.mjs      il file unico (un piccolo bundler, senza dipendenze)
```

- L'audio usa Web Audio: poco ritardo e dissolvenze pulite. Parte dal primo tocco
  o tasto, come chiedono i browser.
- I disegni si aggiornano solo quanto serve: il mare a metà frequenza, la scaletta
  a ogni frame solo mentre qualcosa salta, niente quando la pagina è nascosta.
- Con «riduci movimento» attivo nel sistema, il mare resta fermo.

## Crediti

- Pianoforte: FluidR3_GM di Frank Wen (CC BY 3.0), versione mp3 di
  https://github.com/gleitz/midi-js-soundfonts
- Voce: frasi sintetizzate (`../tools/gen_audio.py`).
- La canzone cantata (`assets/canzone/polipo.mp3`): a velocità normale si sente lei, e il polipo segue
  le sue note (tempi trovati con `../tools/allinea_canzone.py`); «Lento» resta col pianoforte.
- Font: Baloo 2 (SIL Open Font License 1.1).
- Codice: GPL-3.0-or-later.

Il testo della canzone: `../docs/testo-canzone.md`.
