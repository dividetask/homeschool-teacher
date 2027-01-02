# Homeschool Teacher

An Android app that teaches basic math to young children through short,
rotating lessons. It is being rebuilt one lesson at a time. So far it opens
with adding animals together, moves on to the same sums written down and
across, and then to bigger ones on a number line.

Four correct answers in a row tentatively complete a lesson, which unlocks
the next and makes this one come up less often. It is complete once every
question it can ask has been answered right twice running, here or in
another lesson that asks it; questions not there yet are asked first. Two
wrong in a row send the learner back to firm up earlier lessons. A
"Random / Mixed" mode rotates between unlocked lessons on that basis. All
progress persists on the device.

The older lessons (more addition, subtraction, binary, multiplication,
division, games and reading) are in the code but do not run; see `docs/code.md` § Parked
lessons.

## Build

```
./gradlew :app:assembleDebug
```

Requires the Android SDK (set `ANDROID_HOME` or `sdk.dir` in
`local.properties`). The APK lands in `app/build/outputs/apk/debug/`.

Run the unit tests for the lesson-selection logic with:

```
./gradlew :shared:test
```

## Project layout

- `app/` — the Android application (Jetpack Compose UI, ViewModels,
  persistence, text-to-speech).
- `shared/` — pure-Kotlin logic (lesson registry, progress rules, random
  lesson selection, chess engine, tic-tac-toe logic) kept free of Android
  dependencies so it can move to Kotlin Multiplatform for an iOS port.
- `docs/lessons.md` — the source of truth for how lessons behave:
  variables, screens, rules, and per-lesson definitions.
- `docs/code.md` — how the code is organized and how to add a lesson.
- `app/src/main/assets/config.yaml` — runtime-tunable word lists and
  session settings.
- `worksheets/` — a standalone Linux command-line tool that generates
  printable PDF practice sheets for the math lessons. Nothing to do with
  the Android build; see `worksheets/README.md`.
