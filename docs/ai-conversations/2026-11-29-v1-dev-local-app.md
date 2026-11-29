# 2026-11-29 — Start of v1 development: the Local-state app

**Tool / model:** Claude Code (Fable 5.2)
**Goal:** Create the `v1-dev` branch and start building from `docs/PROJECT_SCOPE.md`.

## What was built
Everything that works with no account and no server: first launch, the five tabs, People, Calendar,
journals with photos, daily check-in, Question of the Day, Vibe Check, settings and app lock.
See "Build status" in `docs/PROJECT_SCOPE.md` for the full list and what is not started.

## Decisions
- **Build the Local state first.** It is the only part that can be built and tested without the
  Firebase project, the OAuth client and the AdMob account, which only the owner can create.
- **Kotlin pinned to 2.4.21.** The Android Gradle Plugin bundles Kotlin 2.2.10, but current
  libraries are compiled with 2.4 and will not load with the older compiler.
- **Compose BOM 2026.09.00, not the newest.** The newest needs compile SDK 37.1, which is not
  installed on this machine. Installing it would allow the upgrade.
- **Check-in reminders use a one-off alarm with a 15-minute window, re-set each day.** A repeating
  inexact alarm was tried first; the system gave it an 18-hour delivery window.
- **Sign-in screen says "not available yet"** instead of showing buttons that cannot work.
- **Analytics goes through an interface that only writes to the log for now,** so Firebase can be
  dropped in later without touching callers.

## Verified on the Pixel 9 emulator
First launch including the under-13 block and Back between steps, the Vibe tab, check-in,
Question of the Day, Vibe Check, a journal entry, adding a person and a date, setting a PIN and
unlocking with it, and that both check-in alarms are scheduled. 26 unit tests pass.

## Not verified
A check-in or date notification actually appearing, picking a photo, fingerprint unlock,
switching language, and the right-to-left layout.
