# Il polipo rosso (Android, tablet e TV)

Il gioco della versione web (`../web`) come app Android: sette livelli (prima
l'orecchio, poi i nomi), la canzone «Polipo rosso», scala di Do o di Re
(con Fa♯ e Do♯). Tablet con il tocco, Android TV con il telecomando
(frecce e OK; il tasto play/pausa ripete).

## Leggera e libera

- Kotlin e Android puri: **nessuna libreria** a run time (solo JUnit nei test),
  nessun permesso, niente rete, niente servizi Google. APK di release ~1,4 MB.
- Tutta la grafica è disegnata su Canvas (mare, polipo, scaletta): nessuna immagine.
- Il pianoforte, la voce e il font sono quelli della versione web
  (`../web/assets`), presi come asset senza copiarli.

## Architettura (clean architecture, SOLID)

```
domain/        Kotlin puro, nessun import Android
  model/       Ladder, Scale (Do, Re), NoteName, SongPart, SongComposer
  game/        Level, Path, Rules, Question, QuestionMaker (Strategy),
               Effect (Command), GameSession (stato del gioco, puro)
  port/        AudioPort, Scheduler, LevelStore, ScaleStore (interfacce)
presentation/  GamePresenter, SongPresenter (MVP), EffectRunner (esegue gli
               effetti in ordine, con i tempi), SongPlayer, interfacce delle viste
data/          AndroidAudio (SoundPool + MediaPlayer), PrefsStore, HandlerScheduler
ui/            Activity, widget disegnati (LadderView, SeaView, BubbleButton…)
PolipoApp.kt   AppContainer: composition root, l'unico che sceglie le implementazioni
```

- **Single responsibility**: la sessione decide *cosa* succede, il runner *quando*,
  le viste *come* si vede.
- **Open/closed**: un nuovo tipo di livello è un nuovo `QuestionMaker`, la sessione non cambia.
- **Interface segregation**: `LadderDisplay`, `BubbleDisplay`, `GameView`, `SongView`.
- **Dependency inversion**: il dominio dipende solo dalle porte; Android sta fuori.

## Costruire e provare

```
./gradlew testDebugUnitTest     # 18 test: musica, domande, sedute intere, presenter
./gradlew assembleDebug         # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease       # da firmare con la propria chiave
```

Serve JDK 17 e l'Android SDK 36. Licenza del codice: GPL-3.0-or-later.

## Telecomando TV (es. Xiaomi XMRM-19)

Pulsante col telecomando in alto a sinistra nella schermata principale: «Telecomando facile» sì/no.

Sempre:
- schermata principale: tasti 1–7 = livello, rosso = Do, verde = Re, OK = Gioca;
- gioco: rosso / verde / giallo = bolla con quel colore; blu (o Play) = «ancora»;
  CH ▲▼ = su/giù; numeri 1–8 = gradino I–VIII della scaletta; Indietro = casa.

Telecomando facile (un tasto, una risposta, senza spostare il fuoco):
- Su o giù: ▲ / ▼;
- Dov'è, Nomi, Eco: ▲▼ sulla scaletta, OK sceglie;
- Cerca il polipo: ▲▼ muove il polipo (suona), OK = «È qui»;
- Che nota è: ◀ OK ▶ = bolla a sinistra, in mezzo, a destra.
