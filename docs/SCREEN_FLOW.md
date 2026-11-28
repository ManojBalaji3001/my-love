# Screen Flow — My Love

> Companion to [`PROJECT_SCOPE.md`](PROJECT_SCOPE.md), which says what each module does. This document says what the user sees, screen by screen.
> Status: draft for review (2026-11-29). No visual design yet; this is structure and content only.

## The three states
Every screen below behaves according to the user's state:

- **Local:** no sign-in. Nothing the user writes leaves the phone.
- **Signed in:** Google or phone number. Adds the Stories (16+), inviting a partner and backup.
- **Linked:** connected to a partner. Adds everything the couple does together.

## Navigation
Five tabs along the bottom:

| Tab | Contains | When not linked |
|-----|----------|-----------------|
| **Vibe** | Today at a glance, and the quick actions | Shown, with fewer sections (see B) |
| **Us** | Wishes, Goals, Surprises, Our Story, Treasured, Rewards, Couple Goals Board, Coupons, Our Journey | One screen: a preview of what linking unlocks, with a "Link with your partner" button |
| **Journal** | All journals | Works fully |
| **Stories** | The forum | Local: "Sign in to read and share stories". Hidden for users under 16 |
| **Me** | Profile, People, Calendar, Settings | Works fully |

---

## A. First launch
There is no language screen: the app opens in the phone's language, or in English if that language is not supported.

1. **Splash.**
2. **Consent form** (Europe only): Google's ad consent form, shown once.
3. **Welcome:** three slides: appreciate each other, make wishes come true, keep your story.
4. **Date of birth:** under 13 cannot continue. Under 16 will not see the Stories tab.
5. **About you:** your name and photo (photo optional).
6. **Your person:** "Who is this app for?" Choose **Love**, **Crush** or **Bestie**, enter their name, pick a pet name for them (Pookie, Bae, Babe and so on, or your own word), and optionally the date you met or got together. This can be skipped.
7. **Vibe**, in the Local state.

## B. Vibe
Vibe answers three questions: how are we doing, what is waiting for me, and what should I do today. Sections appear top to bottom in this order. A section with nothing to show is hidden, except **Today**, which is always there.

| # | Section | Local | Signed in | Linked |
|---|---------|-------|-----------|--------|
| 1 | **Top bar** | Your photo (opens Me) and the app name | Same, plus a bell that opens the notification list | Same |
| 2 | **Couple card** | Your photo, your person's name, "Day 482 together" if a start date is set | Same | Both photos and names, days together, couple level with a progress bar, streak count. Tapping opens Rewards |
| 3 | **Waiting for you** | Hidden | Hidden | Only items that need your action: confirm a wish your partner marked done, a new wish from your partner, a revealed surprise to react to, a coupon your partner redeemed, a Goal step to tick. It sits this high because these items hold up the couple's reward |
| 4 | **Invite card** | "Link with your partner" with a Sign in button | Your Love ID with Share and Scan buttons, or "Waiting for Priya to accept" | Hidden |
| 5 | **Partner today** | Hidden | Hidden | Partner's mood, their love note to you, and their latest poke ("Thinking of you · 10:42") with a one-tap reply |
| 6 | **Quick actions** | Journal, Add date | Journal, Add date | **Respect**, **Poke**, **Moment**, **Journal** |
| 7 | **Today** | Daily check-in (met today? felt loved today?), Question of the Day (answer for yourself), mood, journal | Same | Daily check-in, Question of the Day (answer / waiting for partner / see both answers), mood, journal. Each row shows a tick when done, and whether today already counts for the streak |
| 8 | **Coming up** | The next three dates from the Calendar with countdowns | Same | Same, including dates marked "ours" by either partner |
| 9 | **Recent** | Hidden | Hidden | The last five Our Story entries with "See all" |
| 10 | **Gentle Reminder** | Hidden | Hidden | Shown only to a partner who has been giving little: "It's been a while since you appreciated Priya." Dismissable |

Pulling down refreshes. Vibe works offline and shows the last known state. Vibe has no ads.

## C. Sign-in and linking
8. **Sign in:** Continue with Google, or Continue with phone number.
9. **Phone code:** enter the SMS code (phone route only).
10. **Invite partner:** your Love ID, QR code and share link; a field and scanner for your partner's ID.
11. **Link request:** the inviter sees the other person's name and photo and accepts or declines.
12. **Couple setup:** couple name, start date (if the two entered different dates, choose one), couple photo, country.
13. **Linked!** celebration, then Vibe in the Linked state.

## D. Respect, Pokes and Moments (from Vibe)
14. **Give Respect:** shows how many of today's 3 are left. Choose a category and write what your partner did; the Send button stays off until there is a note. A switch turns it into this week's **Golden Heart** if that is still unused. After sending, a bar offers **Edit** and **Undo** for 5 minutes; the Respect is delivered when the 5 minutes end.
15. **Respect received:** the partner's notification opens a card that unfolds to show the note, with a thank-you reaction and a "Treasure this" button. A Golden Heart has its own gold animation.
16. **Send a poke:** a grid of the pokes you have (the starting 14, plus any unlocked by levels). Tap to send; the partner is notified at once.
17. **Post a Moment:** write what you did, pick a category, post. The partner can give a Respect on it, which opens screen 14 with the category filled in.
18. **Love note:** write or change the short note pinned on your partner's Vibe and widget. Reached from **Partner today**.

## E. Daily check-in
Opened by tapping either daily notification, or from **Today** on Vibe. It works in every state.

- **Notification 1:** "Did you meet your partner today?" With "We live apart" switched on in settings, it reads "Did you talk to your partner today?" Tapping it opens the page at this question, with **Yes** and **No**. The day is marked on your own Calendar.
- **Notification 2:** "Did you feel loved by your partner today?" **Yes** goes to Give Respect (screen 14). If you are not linked, or have already given all 3 Respects today, Yes saves a private "felt loved" mark and says so. **No** records the answer and closes.
- The page shows both questions, with today's answers if already given. An answer can be changed until midnight; a Respect already sent is not affected.
- Both answers are private. The partner never sees them.

## F. Us tab (Linked)
The tab opens on an overview with entry points to each area.

19. **Wishes list:** sections for open, done-awaiting-confirmation, fulfilled and "Someday".
20. **New wish:** text, size (small / medium / big), optional due date.
21. **Wish detail:** the partner sees "Done"; the wisher then sees "Confirm". Confirming plays the reward animation.
22. **Goals list, New goal** (title and steps) and **Goal detail:** steps to tick, progress bar, "We did it" when both confirm.
23. **Surprises:** "Planned by me" (visible only to you, with New surprise and a Reveal button) and "Revealed" (both see it; the receiver gives 1 to 5 stars, which is when the points arrive).
24. **Our Story:** the full history with filters for type and date. No ads.
25. **Treasured:** every Respect you have received, Golden Hearts and favourites first, shown as notes with dates. Also reachable from your profile.
26. **Rewards:** current level and name, progress to the next, what the next level unlocks, the list of all ten levels with their unlocks, Love Points, Hearts, streak with the repair button, and the badge wall.
27. **Level up / badge earned:** a full-screen celebration shown to both partners, with a "Share card" button.
28. **Couple Goals Board:** a Global / My country switch and a This week / This month / All time switch. Shows the top 100 couples (rank, couple name, level emblem, flag, points) and, pinned at the bottom, your own rank with the couples just above and below. If the couple has not joined, a "Join the Couple Goals Board" card explains what becomes public and asks both partners to agree; if either partner is under 16 the card says joining is not available yet. Each row has a Report option.
29. **Coupons:** "For me" (redeem with hearts), "From me" (ones you wrote, with redeemed ones marked to deliver), and New coupon.
30. **Our Journey:** week / month / year switch; charts for points, Respects, wishes and mood; the category mix; weekly and yearly recaps with a "Share card" button.

## G. Journal tab
31. **Journals:** a card for each journal, titled with the person's pet name ("Pookie's journal"): your Love, each Crush, each Bestie. Add a journal by adding a person.
32. **Journal calendar:** the month, with days that have an entry marked, and "On this day" from earlier years.
33. **Entry editor:** text, up to 2 photos. In the partner journal only, a "Visible to my partner" switch.
34. **From my partner:** entries the partner chose to share (Linked only).

## H. Stories tab (Signed in, 16+)
35. **Feed:** Latest and Popular, with each post showing the author (or "Anonymous"), text, photos, and like / comment / share counts.
36. **Post detail:** full post and comments. A menu on the post, on each comment and on each author offers Report; the author menu also offers Block.
37. **New post:** text and up to 4 photos; "Post as" (my name or anonymous); "Who can see" (Everyone or Only me). The first post shows the community guidelines to accept. After publishing, a full-screen ad may show.
38. **My posts:** all your posts, including anonymous ones; change visibility or delete. A post that staff hid or removed shows the reason and an Appeal button.
39. **Public profile card:** another user's name, photo, bio and the posts they published under their name.
40. **Account notice:** if staff warned you or suspended you from the Stories, a screen shows the reason, how long it lasts, and an Appeal button.
41. **Shared link, cannot open:** someone who opens a shared post link while signed out sees "Sign in to read this story"; someone under 16 sees that the Stories is not available to them.

## I. Me tab
42. **Profile:** photo, name, nickname, bio, birthday, gender, phone number, sign-in details, Love ID, and link status with the partner's name. Edit button, and a shortcut to Treasured.
43. **People:** three groups, labelled **Love**, **Crushes** and **Besties**. Each person opens a person page.
44. **Person page:** photo, name, pet name (changeable), their dates, notes, and a shortcut to their journal. For a crush, when you have no partner yet: "We're together now", which turns the record into your partner.
45. **Add person:** type (Crush or Bestie), name, pet name, photo. Any number of each can be added.
46. **Calendar:** month view showing saved dates, journal days, days met and streak days; a list of upcoming dates below.
47. **Add date:** choose a type (my birthday, partner's birthday, first met, first date, proposal, anniversary, wedding, custom), the person it belongs to, the date, yearly repeat, reminders, and whether it is "ours" (shared with the partner).
48. **Settings:**
    - **Notifications:** a main switch showing whether notifications are allowed on the phone. If they are off, tapping it asks for permission, or opens the phone's notification settings for My Love if permission was refused before. Below it: each notification type, the times of the two daily check-ins, and quiet hours.
    - **Language:** shows the current language; opens a list of the nine languages.
    - **Look and feel:** theme, widget style, couple card frame and Respect card design. Items not yet unlocked show the level that unlocks them.
    - **App lock:** PIN, fingerprint, hide notification content.
    - **Backup:** connect Google account, switch backup on, last backup time, restore.
    - **Partner:** "We live apart" switch; "Show us on the Couple Goals Board" switch (needs both partners, both 16 or over) and country; unlink, with the step to save your history to Drive or to a file on the phone.
    - **Saved archives:** open a saved history from a past relationship, read-only.
    - **Stories:** blocked users, with Unblock.
    - **Account:** download my data, sign out, delete account.
    - **About:** version number and build, Check for update, privacy policy, terms, community guidelines, contact support, rate the app, open-source licences.
49. **Restore:** offered after sign-in on a phone with no data when a Drive backup exists: "Bring back your journals, people and dates?"

## J. Outside the tabs
- **Update required popup:** shown on opening when the installed version is older than the minimum set in Firebase. It cannot be closed. "Update" starts Google Play's in-app update, or opens the Play Store if that is unavailable. Nothing else in the app can be used until the update is installed.
- **Update available prompt:** for a non-mandatory update; has "Update" and "Later", and appears at most once a day.
- **Lock screen:** PIN or fingerprint when the app opens.
- **Notification list** (the bell on Vibe): everything received, newest first; tapping an item opens the right screen.
- **Backup prompt:** shown once, after a week of use without backup.
- **Widget:** days together and next date; when linked, also streak, partner's mood, love note and latest poke.
- **Ads:**
  - **App open ad:** a full-screen ad when the app is opened from its icon or brought back from the background. It comes after the lock screen, and is skipped on the first launch, over the update popup, and when the app was opened from a notification or the widget.
  - **Banner:** a strip at the bottom of the Stories feed, Couple Goals Board, Calendar and Rewards.
  - **Interstitial:** a full-screen ad after publishing a post or a comment, skipped if the last one was less than 60 seconds ago.
  - **No ads** on Vibe, Give Respect, Respect received, Treasured, Our Story, journals, the daily check-in or surprises.

## K. Admin panel (web, staff only)
Described fully in [`ADMIN_PANEL.md`](ADMIN_PANEL.md): sign in, dashboard, users, data requests, Stories moderation, Couple Goals Board, configuration, announcements, admins and audit log.

---

## Example: one day for a linked couple
1. The morning reminder opens Vibe. **Today** shows the Question of the Day; both answer and the answers unlock.
2. He taps **Poke → Thinking of you**. Her phone buzzes and her Vibe shows it under **Partner today**.
3. She posts a Moment, "Made your lunch". He gives a Respect on it and writes "You woke up early for this." Five minutes later it is delivered: she opens the card and the couple earns 2 points. He has 2 Respects left today.
4. He taps "Done" on her wish for flowers. It appears in her **Waiting for you**; she confirms and the couple earns 5 points.
5. At night each writes in their journal. Both were active, so the streak grows by a day.

## Open points
- The Us tab holds a lot. If it feels crowded in design, Wishes could become its own tab and Stories could move under Me for users who rarely post.
- No visual design, colours or illustrations are defined yet.
