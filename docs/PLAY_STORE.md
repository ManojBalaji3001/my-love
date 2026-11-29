# Google Play release checklist

What has to be true before My Love is uploaded to Google Play, and what to enter in Play Console.
Written after a compliance check on 2026-11-29 (see `ai-conversations/2026-11-29-play-compliance.md`).
Re-check Google's current policy pages before submitting; the rules change several times a year.

## Status

| Item | Status |
|------|--------|
| Privacy policy, terms, contact and delete-account pages | Published at `https://my-love-3001.web.app/` on 2026-11-29 from `web/public/` |
| Links to those pages in the app | Done: Settings > About, and the sign-in screen |
| Release signing | Wired. Needs `keystore.properties` (copy `keystore.properties.example`) |
| R8 code shrinking | On for release builds |
| Cloud backup of private data | Off (`allowBackup="false"`, `data_extraction_rules.xml`) |
| Couple record deleted 7 days after unlink | **Not built.** The policy pages promise it, so build it before publishing them |
| Restore Credentials (sign-in restored on a new phone) | Not built. Required by Play from April 2027; needs a server |
| AdMob consent message | Owner: create it in AdMob > Privacy & messaging |
| Legal review of age rules | Open (see PROJECT_SCOPE.md, open questions) |

## Publishing the web pages

1. The contact email and developer name are filled in (`web/public/*.html` and `app/.../ui/common/Links.kt`). Update the "Last updated" date when the text changes.
2. Have the privacy policy and terms read by someone qualified. They are drafts, not legal advice.
3. `firebase deploy --only hosting` publishes them at `https://my-love-3001.web.app/`.

URLs for Play Console:

| Field | URL |
|-------|-----|
| Privacy policy | `https://my-love-3001.web.app/privacy.html` |
| Account deletion | `https://my-love-3001.web.app/delete-account.html` |
| Terms (trader declaration) | `https://my-love-3001.web.app/terms.html` |

## Building the release

1. Copy `keystore.properties.example` to `keystore.properties` and fill in the passwords and key alias.
2. `./gradlew :app:bundleRelease` produces the signed bundle.
3. Add the release SHA-1 and SHA-256 to the Firebase project, and download `google-services.json` again.
   If Play App Signing is used, also add the fingerprints Play Console shows under App integrity.
   Without them Google sign-in and phone sign-in fail in the release build.
4. Test the release build on a real phone against the live project before uploading. R8 can break things that work in debug.

## Play Console: Data safety form

These answers match what the app does today. Update them whenever a feature or SDK is added.

- Does the app collect or share user data: **Yes**
- Is all data encrypted in transit: **Yes**
- Can users request deletion: **Yes** (give the delete-account URL)

| Data type | Collected | Shared | Purpose | Source |
|-----------|-----------|--------|---------|--------|
| Name | Yes | No | App functionality, account management | Firestore (encrypted; staff can decrypt) |
| Email address | Yes | No | Account management | Firebase Auth (Google sign-in) |
| Phone number | Yes | No | Account management | Firebase Auth (phone sign-in) |
| User IDs | Yes | No | App functionality, account management | Firebase uid, Love ID |
| Approximate location | Yes | Yes | Advertising | AdMob, from the IP address |
| App interactions | Yes | Yes | Analytics, advertising | Firebase Analytics, AdMob |
| Device or other IDs | Yes | Yes | Advertising, analytics | Advertising ID, app-instance ID |
| Diagnostics | Yes | Yes | Analytics | AdMob, Firebase Analytics |

Not declared, and why:

- Journal, people, dates, check-in answers, mood, date of birth, photos: they never leave the phone.
- Content shared between partners: end-to-end encrypted with a key only the couple holds. Play does not count data the developer cannot read as collected. Confirm this wording in the form's help text when filling it in.

Google publishes what its SDKs collect; check the form against the current
[AdMob](https://developers.google.com/admob/android/privacy/play-data-disclosure) and
[Firebase](https://firebase.google.com/docs/android/play-data-disclosure) disclosure pages.

## Play Console: other declarations

| Declaration | Answer |
|-------------|--------|
| Advertising ID | Yes, used for advertising and analytics |
| Contains ads | Yes |
| Target audience | 13 and over only. Never tick a band under 13: that applies the Families policy, which the ad setup does not meet |
| Content rating | Complete the questionnaire. Unrated apps are not allowed. Redo it when Stories (user content) ships |
| App access | Give reviewers a way in: a Firebase test phone number and its code, and a second one so they can try linking |
| Trader status | Declare by 1 February 2027 (EEA and UK law) |
| Developer verification | Register `com.mb.mylove` in Play Console |
| Closed test | A new personal account needs 12 testers for 14 consecutive days before production access |

## When Stories is built

User-generated content needs, before launch: reporting, blocking, moderation, and published child-safety
standards with a contact. Update the Data safety form, the content rating and the privacy policy.
