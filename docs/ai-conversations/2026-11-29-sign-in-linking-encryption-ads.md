# 2026-11-29: Sign-in, linking, encryption and ads

Branch: `v1-dev`. Follows [`2026-11-29-v1-dev-local-app.md`](2026-11-29-v1-dev-local-app.md).

## What the owner provided
- Firebase project `my-love-3001`: Google and phone sign-in enabled, Firestore (Standard edition, Native mode, Mumbai), Blaze plan. `app/google-services.json` is in place and excluded from git.
- AdMob IDs, in [`../ad-keys.md`](../ad-keys.md).
- A release keystore at `keystore/my-love-keystore.jks` (excluded from git, not yet wired into the build).

## Decisions
- **Firestore edition:** Standard, Native mode, database ID `(default)`. The MongoDB-compatible Enterprise edition does not work with the Firebase Android SDK, real-time listeners or security rules.
- **Linking without Cloud Functions:** linking and unlinking are single batched writes, and the security rules use `getAfter()` to check the whole batch. This enforces "both linked or neither" and "one partner at a time" with no server code.
- **Encryption (owner, 2026-11-29):** data is encrypted on the phone before upload. Only the couple can read their private content. Staff can decrypt account data only, and see Stories posts, comments and counts. This keeps ground rule 1 of the admin panel.
- **How:** each account has an RSA key in the Android key store; each couple has an AES-256 key wrapped for both partners; account data is sealed for an admin RSA key. Details in "Encrypted data" in [`../ADMIN_PANEL.md`](../ADMIN_PANEL.md).
- **Because names are encrypted,** someone who sends a link request sees "Waiting for the owner of ABC234" and not the person's name. The receiver does see who is asking.
- **Debug builds use test ad units**, never the real ones.

## Built
- Sign-in (Google, phone), account screen, Love ID with QR and share, link requests, accept, decline, start-date choice, unlink, sign out, delete account.
- `firebase/firestore.rules` with 21 tests in `firebase/rules-test`.
- `crypto/` (Crypto, KeyVault, AdminKey) and `firebase/admin-tools/decrypt.mjs`.
- Ads: consent, under-18 rules, banner on Calendar, app open ad, interstitial with the 60-second gap.
- A debug switch, `-PuseFirebaseEmulator=true`, that points the app at local Firebase emulators.

## Tested
- 42 unit tests and 21 rules tests pass.
- On an Android emulator against local Firebase emulators: phone sign-in for two accounts, request, accept, both sides linked, unlink. The stored records were checked to be ciphertext, and the admin tool decrypted a stored profile.
- Test banner and test app open ad appeared.

## Not tested
Google sign-in, a real SMS, QR scanning, two real phones, the consent form, anything against the live Firebase project.

## Waiting on the owner
- **Deploy the security rules** to the live project: `firebase deploy --only firestore:rules`. Until then the live database refuses everything, so sign-in cannot finish setting up an account.
- Move `keystore/my-love-admin-private-key.pem` somewhere safe (see the admin panel doc).
- In AdMob, create a privacy message under Privacy & messaging, so users in Europe are asked for consent.
- Add a test phone number in Firebase Authentication for testing phone sign-in without paying for SMS.

## Rules deployed (same day)

- The live Firestore database is a named database, `main-db-mumbai` (asia-south1), not `(default)`.
  `firebase.json` and `AccountRepository.FIRESTORE_DATABASE` now point at it.
- Rules are deployed to `main-db-mumbai`.
- The first deploy ran before this was known and made the CLI create an empty `(default)` database in `nam5` (US).
  The app never used it. It was deleted the same day, with the owner's approval.
