// SPDX-License-Identifier: GPL-3.0-or-later
// What the game wants done, in order (Command; as in the Android app: domain/game/Effect.kt).
// The session only says what happens; the presentation layer plays it out, with the time it takes.
// Every effect is instant except wait, say and sing.

export const Mood = Object.freeze({ CALM: "CALM", GLAD: "GLAD", SAD: "SAD", DANCE: "DANCE" });

/** What stands beside the ladder for the child to touch. */
export const Choices = Object.freeze({
  NONE: Object.freeze({ type: "None" }),
  UP_DOWN: Object.freeze({ type: "UpDown" }),     // up (0) and down (1)
  CONFIRM: Object.freeze({ type: "Confirm" }),    // one button with the octopus: "it is here"
  names: names => ({ type: "Names", names })
});

export const E = Object.freeze({
  play: midis => ({ type: "play", midis }),
  wait: ms => ({ type: "wait", ms }),
  say: clips => ({ type: "say", clips }),
  sing: song => ({ type: "sing", song }),
  move: rung => ({ type: "move", rung }),
  inked: on => ({ type: "inked", on }),
  inkShake: () => ({ type: "inkShake" }),
  mood: mood => ({ type: "mood", mood }),
  light: rung => ({ type: "light", rung }),
  flash: (rung, right) => ({ type: "flash", rung, right }),
  hint: rung => ({ type: "hint", rung }),
  bubble: text => ({ type: "bubble", text }),
  choices: choices => ({ type: "choices", choices }),
  mark: (index, right) => ({ type: "mark", index, right }),
  hintChoice: index => ({ type: "hintChoice", index }),
  stars: (got, goal, fresh) => ({ type: "stars", got, goal, fresh }),
  confetti: count => ({ type: "confetti", count }),
  goHome: () => ({ type: "goHome" })
});
