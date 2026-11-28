# Admin Panel — Backend Document

> Companion to [`PROJECT_SCOPE.md`](PROJECT_SCOPE.md) and [`SCREEN_FLOW.md`](SCREEN_FLOW.md). Status: draft for review (2026-11-29).
> Items marked **[decide]** need an owner decision.

## Purpose

The admin panel is a web app for My Love staff. App users never see it. It is used to:

- manage users and act on abuse;
- handle data export and deletion requests;
- moderate Stories posts and comments;
- keep the Couple Goals Board clean;
- change the app's settings and content without an app update (minimum version, limits, reward values, ads, Questions of the Day).

At launch the only staff member is the owner, who holds the Owner role and does the moderation.

## Ground rules

1. **Staff cannot read private content.** Respect notes, Moments, pokes, Wishes, Goals, Surprises, love notes, daily answers, moods and shared journal entries are never shown in the panel. Staff see only counts and dates (for example "linked since March"). Journals, People and check-in answers are not on the server at all. (Confirmed by the owner, 2026-11-29.)
2. **Every admin action is logged** with who, what, when and why, and the log cannot be edited or deleted from the panel.
3. **Admins never write to the database directly.** The panel calls admin-only Cloud Functions, which check the admin's role, perform the change and write the log entry.
4. **Least access.** Each admin has one role and sees only what that role needs.
5. **Anonymous stays anonymous.** The author of an anonymous post is hidden from staff. Revealing it is a deliberate, logged step limited to senior roles. Posts published under a name show that name to staff as they do to users.

## Roles

| Role | Can do |
|------|--------|
| **Owner** | Everything, including managing admins, configuration, announcements |
| **Senior moderator** | Moderator rights, plus reveal an anonymous author, ban accounts, exclude a couple from the Couple Goals Board, handle appeals |
| **Moderator** | Review reports and posts, hide / remove / restore content, warn users, suspend from the Stories, rename a reported couple name, remove a couple from the current boards |
| **Support** | Look up users, handle data export and deletion requests, unlink a couple on request, force sign-out |
| **Viewer** | Read-only dashboards |

## Access and security
- Sign-in with Google, restricted to an allowlist of admin accounts. Two-step verification is required on those accounts.
- The role is stored as a Firebase Auth custom claim (`admin`, `role`) and checked by every admin function. Firestore security rules deny all client access to admin collections.
- Sessions expire after 8 hours. Admin accounts are separate from the staff member's personal My Love account.
- The panel is hosted on its own address and is not linked from the app or any public page.

## Sections of the panel

### 1. Dashboard
- Users: total, new today / this week, active today / this month, by language, country and age band.
- Couples: linked couples, new links, unlinks, couples on the Couple Goals Board.
- Stories: posts and comments per day, open reports, median time to resolve a report (target: within 24 hours), items caught by photo screening.
- Success numbers from the scope: linking rate, 7- and 30-day retention, Respects per couple per week.
- Health: failed notifications, failed Cloud Functions, storage used.

### 2. Users
- **Search** by user ID, name, email, phone number or Love ID. Users sign in with a Google account or a phone number, so either the email or the phone number may be missing.
- **User page:** profile, sign-in method, age band (13 to 15, 16 to 17, 18 or over), sign-up date, last active, language, app version, link status (linked or not, since when), Stories activity (posts, comments, reports made, reports received), sanction history.
- **Actions:**

  | Action | Effect | Role |
  |--------|--------|------|
  | Warn | Sends a notification with the reason | Moderator |
  | Suspend from Stories | Cannot post, comment or like for 1, 7 or 30 days; couple features unaffected | Moderator |
  | Ban from Stories | Permanent version of the above | Senior moderator |
  | Ban account | Cannot sign in; the couple is unlinked and the partner is notified and keeps the usual 7 days to save the shared history | Senior moderator |
  | Lift sanction | Reverses any of the above | Senior moderator |
  | Unlink couple | Same as the in-app unlink, done on a verified user request | Support |
  | Force sign-out | Revokes sessions, for a lost or stolen phone | Support |

- Every sanction needs a reason picked from a list plus an optional note. The user is told the reason and can appeal from the app.

### 3. Data requests
For privacy law obligations and user support. Users can normally do both of these themselves in the app (Settings → Account).
- **Export:** generate a file of everything the server holds about a user: profile, their Stories posts and comments, and their half of the couple data. The user is notified and downloads it inside the app. Staff trigger it but cannot open the file.
- **Delete:** run account deletion for a user who cannot do it in the app. Shows what will be removed and waits for a second confirmation.
- **Request log:** date received, type, status, date completed, so response times can be shown if a regulator asks.
- **Retention jobs:** status of the automatic clean-ups listed under Automatic jobs.

### 4. Stories moderation
This is the section used every day.

**Queues**
- **Reported:** posts, comments and users reported by other users, most-reported first.
- **Auto-flagged:** photos the screening marked as likely explicit or violent, held before anyone can see them.
- **New posts** (optional): recent posts visible to everyone, for spot checks.
- **Appeals:** authors contesting a removal, and users contesting a sanction.

**What the moderator sees:** the post text and photos, comments, visibility setting, number and reasons of reports, screening scores. For a post published under a name, the author and their sanction history. For an anonymous post, the author is hidden; the moderator sees only whether that author has earlier sanctions.

**Post statuses**

| Status | Visible to | Set by |
|--------|-----------|--------|
| `active` | Whoever the author's visibility setting allows | Default |
| `under_review` | Author only | Photo screening, or automatically after 3 reports **[decide: threshold]** |
| `hidden` | Author only, with the reason | Moderator |
| `removed` | Nobody; kept for the appeal window, then deleted | Moderator |
| `deleted` | Nobody; deleted immediately | Author |

**Actions on a post or comment:** approve (clear the reports), hide, remove, restore, and "remove and sanction author" in one step, which works on anonymous posts without showing who the author is. Removing needs a reason from the guideline list, and the author is notified with that reason and how to appeal.

**Reveal anonymous author:** Senior moderator only. Requires a written reason and is recorded in the audit log.

**Posts set to "Only me"** are seen by nobody else, cannot be reported, and appear in no queue. Their photos are still screened on upload. (Contact-only visibility, planned for a later release, will let the people who can see such a post report it.)

**Child safety and illegal content:** a separate "escalate" action freezes the content, locks the account and alerts the Owner at once. Such material is preserved and reported as the law requires and is never simply deleted. The exact legal procedure needs a lawyer's input before launch.

**Report reasons** (shown to users and used in the queues): nudity or sexual content, harassment or hate, violence or threats, self-harm, spam or scam, someone's private information, a minor at risk, other.

### 5. Couple Goals Board
Staff see exactly what the public boards show, plus the tools to keep them clean. They do not see what a couple did to earn the points.

- **Boards:** Global and each country, for the week, month and all time.
- **Reported names:** couple names reported by users, with Rename (resets it to a neutral default and notifies the couple) and Dismiss.
- **Suspicious couples:** couples flagged automatically, for example for earning the maximum possible every day for weeks or for activity at a machine-like rhythm. Shown as counts and timings only.
- **Actions:** remove a couple from the current boards (Moderator), or exclude them permanently (Senior moderator). Their points and level inside the app are not touched.
- **Blocked words:** the list used by the couple-name filter, in all 9 languages.
- Only couples in which both partners are 16 or over can appear; the server enforces this from the age bands.

### 6. Configuration
Owner only. Every change is versioned and can be rolled back.

- **App versions:** the minimum supported version (older versions get the blocking "Update required" popup) and the latest version (older versions get the optional prompt). Needs a confirmation step, because a wrong minimum locks every user out until they update.
- **Limits:** Respects a day, Golden Hearts a week, Moments a day, pokes a day, rewarded wishes a day, rewarded surprises a week, rewarded goals a month, photos per post, report threshold.
- **Rewards:** point values, level thresholds and names, badge list, coupon price tiers.
- **Ads:** switch banner, interstitial and app open ads on or off separately, and set the minimum gap between interstitials (60 seconds at launch).
- **Questions of the Day:** add, edit, schedule and retire questions. The app ships with a bundled bank of 365; questions added here reach each phone the next time it is online. A new question is written in English and machine-translated into the other 8 languages on saving, and each translation can then be edited.
- **Community guidelines** and report reasons, in all 9 languages.
- **Feature switches:** turn the Stories, new posts, sharing or the Couple Goals Board on or off without an app update, for example during an abuse incident or when the owner is unavailable to moderate.

Settings the app reads directly (versions, limits, ad settings, feature switches) are delivered through Firebase Remote Config. Content and the tables the server uses (Questions of the Day, guidelines, blocked words, reward tables) are stored in the Firestore `config` collection.

### 7. Announcements
- Send a notification to all users, or by language or country: for maintenance, new features or policy changes.
- Owner only, with a preview and a test send to the sender's own phone first.

### 8. Admins and audit log
- Add, remove and change the role of admins (Owner only).
- **Audit log:** searchable by admin, user, action and date. Entries cannot be changed.

## What the panel does not do
- Show or edit private couple content, or any journal.
- Edit a user's post or comment. Staff can hide or remove content but never rewrite it.
- Change a couple's points or streak by hand **[decide: allow a logged correction for support cases]**.
- Sign in as a user.

## Backend design

### Data collections (Firestore)

| Collection | Holds | Who can read / write |
|------------|-------|----------------------|
| `users/{uid}` | Profile, language, notification address, age band, status (`active`, `community_suspended`, `community_banned`, `banned`), sanction end date | The user (own profile); admin functions |
| `couples/{coupleId}/…` | All private couple data | The two partners only; admin functions read counts only |
| `posts/{postId}` | Text, photo paths, visibility, status, anonymous flag, like / comment / report counts, timestamps. The author ID is stored here only for posts published under a name | Read according to visibility, status and the reader's age band; status changed only by admin functions |
| `posts/{postId}/private/author` | The author ID of every post, named or anonymous | The author and server functions only. This is how "My posts", author edits, blocking and sanctions work on anonymous posts without exposing the author |
| `posts/{postId}/comments/{id}` | Author ID, text, status | As for posts |
| `posts/{postId}/likes/{uid}` | One document per like | The liker |
| `reports/{id}` | Target (post, comment, user or couple name), reporter, reason, note, status, resolution | Created by any signed-in user; read by admin functions only |
| `blocks/{uid}/blocked/{id}` | Who a user has blocked. Blocking from an anonymous post is done by a server function, which stores the author without showing it to the blocker | The user (list of entries, shown as "Anonymous author" where needed) |
| `sanctions/{id}` | User, type, reason, admin, start and end | Admin functions only; the user can read their own |
| `appeals/{id}` | Post or sanction contested, the user's message, outcome | Created by the user; resolved by admin functions |
| `dataRequests/{id}` | Export and deletion requests and their status | Admin functions only; the user can read their own |
| `leaderboards/{board}_{period}` | The prepared top 100 for each board and period: couple ID, couple name, level, country, points | Read by any linked user; written by a scheduled function |
| `leaderboardEntries/{coupleId}` | Opt-in from each partner, country, period totals, exclusion flag | The two partners (opt-in and country only); server functions |
| `config/…` | Questions of the Day, guidelines, blocked words, reward tables | Read by the app and by server functions; written by admin functions |
| `auditLogs/{id}` | Admin, action, target, reason, before and after values, time | Written by admin functions; read by Owner and Senior moderator |

Photos are stored in Firebase Storage under `community/{postId}/…`, readable only through the same rules as the post.

### Admin functions (callable Cloud Functions)
Each function checks the caller's role, makes the change, and writes an audit entry in one step.

| Area | Functions |
|------|-----------|
| Dashboard | `getStats` (reads totals that a scheduled function prepares every hour) |
| Users | `searchUsers`, `getUser`, `warnUser`, `setCommunitySuspension`, `banUser`, `liftSanction`, `forceSignOut`, `adminUnlinkCouple` |
| Data requests | `createExport`, `deleteUserData`, `listDataRequests` |
| Moderation | `listQueue`, `getPostForReview`, `setPostStatus`, `setCommentStatus`, `resolveReport`, `sanctionPostAuthor`, `revealAnonymousAuthor`, `escalate`, `resolveAppeal` |
| Couple Goals Board | `getLeaderboard`, `listSuspiciousCouples`, `renameCouple`, `removeFromLeaderboard`, `excludeFromLeaderboard`, `saveBlockedWords` |
| Configuration | `setAppVersions`, `saveLimits`, `saveRewardConfig`, `saveAdSettings`, `saveDailyQuestion`, `saveGuidelines`, `setFeatureSwitch`, `rollbackConfig` |
| Announcements | `sendAnnouncement` |
| Admins | `setAdminRole`, `removeAdmin`, `searchAuditLog` |

User-facing server functions that the panel relies on: `reportItem`, `blockAuthor`, `submitAppeal`, `requestMyData`, `getMyRank` (returns a couple's own rank and its neighbours, since only the top 100 is stored).

### Automatic jobs
- **On photo upload:** screen with Cloud Vision SafeSearch; hold the post as `under_review` if it scores as likely explicit or violent.
- **On report:** count reports; move the post to `under_review` at the threshold.
- **On sanction expiry:** restore the user's Stories access.
- **On unlink:** remove the couple's Couple Goals Board entry at once; delete the shared history when both partners have saved it, or after 7 days, whichever comes first.
- **On account deletion:** delete the user's own data at once, unlink the couple as above, and delete the user's posts, comments, likes and photos. **[decide: or keep comments and show them as "deleted user"]**
- **Hourly:** rebuild the Couple Goals Board top 100 lists and flag suspicious couples; prepare dashboard totals.
- **Weekly and monthly (UTC):** close the period boards and award the seasonal badges.
- **Daily:** delete `removed` posts past the appeal window.

### Technology
| Area | Choice | Reason |
|------|--------|--------|
| Front end | React with TypeScript | Widely known; many ready-made admin table and form components |
| Hosting | Firebase Hosting | Same project as the app; no extra server |
| Sign-in | Firebase Auth (Google) with custom claims | Same system as the app, with roles enforced on the server |
| Server | Callable Cloud Functions using the Firebase Admin SDK | The only path to privileged data, so every action can be checked and logged |
| Search | Firestore queries on exact fields at launch | Enough for searching by ID, email or phone; a search service can be added if name search is needed at scale |
| Photo screening | Cloud Vision SafeSearch | Managed service, pay per image |

## Build order
These steps follow the app's milestones in `PROJECT_SCOPE.md`. Until step 2 exists, the minimum app version and other settings are changed in the Firebase console.

| # | Step | Contents | App milestone |
|---|------|----------|---------------|
| 1 | Access | Admin sign-in, roles, audit log, admin management | 10 |
| 2 | Configuration | App versions, limits, reward tables, ad settings, Questions of the Day, feature switches | 10 |
| 3 | Users | Search, user page, warn / suspend / ban, lift sanction, force sign-out, unlink | 10 |
| 4 | Couple Goals Board | Boards, reported names, suspicious couples, remove and exclude, blocked words | 10 |
| 5 | Moderation | Report queue, auto-flagged queue, post and comment actions, author notifications, appeals, escalate | 11 |
| 6 | Data requests, dashboard, announcements | Export, deletion, request log, stats, broadcast notifications | 13 |

The Couple Goals Board cannot be switched on before step 4 works, and the Stories cannot be switched on before step 5 works.

## Open Questions
- **[decide]** How many reports hide a post automatically (this document assumes 3)?
- **[decide]** How long is the appeal window before a removed post is deleted for good? Suggested: 30 days.
- **[decide]** When an account is deleted, are its comments on other people's posts deleted too?
- **[decide]** May staff correct a couple's points by hand for support cases?
- **Moderation at launch is done by the owner** (decided 2026-11-29), checking the queue daily. One person is a single point of failure, so the "turn off new posts" switch is the fallback when the owner is unavailable.
- **Languages:** posts will arrive in nine languages. The moderator needs a "translate" button on each post.
- **Legal:** the procedure for illegal content and for law-enforcement requests needs a lawyer before launch.
