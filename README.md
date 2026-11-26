# Il polipo rosso 🐙

[![CI](https://github.com/euler2dot7/polipo-rosso/actions/workflows/ci.yml/badge.svg)](https://github.com/euler2dot7/polipo-rosso/actions/workflows/ci.yml)
[![Pages](https://github.com/euler2dot7/polipo-rosso/actions/workflows/pages.yml/badge.svg)](https://euler2dot7.github.io/polipo-rosso/)
[![Release](https://img.shields.io/github/v/release/euler2dot7/polipo-rosso)](https://github.com/euler2dot7/polipo-rosso/releases/latest)
[![License: GPL v3+](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](LICENSE)

A music game for young children: help the red octopus climb the note ladder.
Seven levels — first by ear (up or down? where is the octopus?), then with the
note names (Do Re Mi…) — and the song «Polipo rosso», in C or D major.

The game is in Italian. It runs in any browser and as an Android app for
tablets and Android TV (touch, mouse, keyboard or TV remote).

**Play it in the browser:** https://euler2dot7.github.io/polipo-rosso/

| Home | Game | The song |
|---|---|---|
| ![Home screen](docs/img/home.png) | ![The note ladder](docs/img/gioco.png) | ![The song](docs/img/canzone.png) |

## Repository layout

| Folder | What |
|---|---|
| [`web/`](web/) | Browser version: plain ES modules, no dependencies. Builds to a single offline HTML file and an installable PWA. |
| [`android/`](android/) | Android / Android TV app: pure Kotlin, no runtime libraries, no permissions, no network. |
| `web/assets/` | Piano samples, voice clips, the song sung in class and the font — **shared** by both apps (Android reads them as assets). |
| [`tools/`](tools/) | `gen_audio.py`: regenerates the voice clips. `allinea_canzone.py`: finds when each note begins in the sung song. |
| [`docs/`](docs/) | Song lyrics and notes. |

Both versions share the same architecture (domain → presentation → data/ui)
and the same tests.

## Quick start

**Web** (needs only Node ≥ 20):
```sh
cd web
npm test          # unit tests
npm run serve     # http://127.0.0.1:8017/
npm run build     # dist/polipo.html — one file, works offline
```

**Android** (needs JDK 17 and Android SDK 36):
```sh
cd android
./gradlew testDebugUnitTest
./gradlew assembleDebug    # app/build/outputs/apk/debug/app-debug.apk
```

Every push to `main` deploys the web game to GitHub Pages
(enable it under *Settings → Pages → Source: GitHub Actions*).

## Credits and licences

- Code: [GPL-3.0-or-later](LICENSE).
- Piano: FluidR3_GM by Frank Wen (CC BY 3.0), mp3 version from
  [gleitz/midi-js-soundfonts](https://github.com/gleitz/midi-js-soundfonts).
- Voice: synthesized clips, generated with `tools/gen_audio.py`.
- The song «Polipo rosso» sung in class (`web/assets/canzone/polipo.mp3`): played on the song page at normal
  speed and after the levels; the slow speed, and the scale and arpeggio alone, use the piano.
- Font: Baloo 2 (SIL Open Font License 1.1).

## Releases

Pushing a tag `v*` (for example `git tag v1.1 && git push origin v1.1`) builds the signed APK on GitHub and
publishes it on the [Releases](../../releases) page. The signing key is kept in the repository secrets
(`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`), never in the code.
Raise `versionCode` and `versionName` in `android/app/build.gradle*` before each new release.
