# 2026-11-29: Google Play compliance check and fixes

## What was asked
Check Play Store compliance using the `mjmirza/app-store-compliance` playbook, then fix what was found.
Also: add privacy policy, terms and conditions, contact us and an email button to Settings.

## What was done
- Ran the playbook's scanner (v2.5.4, read-only, not installed) and checked its Google Play rules by hand.
  Result: 0 critical, 5 high, 2 medium; two of the highs were false alarms.
- Cloud backup switched off. The scope says private records stay on the phone unless the user turns on
  their own Drive backup, but Android's automatic backup was copying the journal database to Google.
  Phone-to-phone transfer still carries the database and files, not sign-in state.
- Release build: signing from `keystore.properties` (not committed), R8 shrinking on. APK went from 32 MB to 6.6 MB.
  AGP 9's new `optimization { enable = true }` block needs an experimental flag, so the standard
  `isMinifyEnabled` / `isShrinkResources` settings are used instead.
- Drafted privacy policy, terms, contact and delete-account pages in `web/public/`, with Firebase Hosting config.
  Not deployed: they contain placeholders and need the owner's review.
- Settings > About now has Privacy policy, Terms and conditions, Contact us and Email us. The sign-in screen links the terms and policy.
- Wrote `docs/PLAY_STORE.md` with the Data safety answers and the other Play Console declarations.

## Tested
- Unit tests pass. Release build installs and runs on the emulator through onboarding, Me, Settings and the sign-in screen.
- Not tested: sign-in, linking and encryption in the release build (the emulator switch is debug-only),
  the web pages in a browser, the email button with a real address.

## Open
- Owner: contact email, developer name, review of the legal text, keystore passwords, Play Console forms.
- Build the 7-day deletion of unlinked couple records; the policy pages state it.
- Restore Credentials (Play requirement from April 2027) needs a server.
