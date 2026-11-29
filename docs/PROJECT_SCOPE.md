# Project Scope — My Love

> Living document. Update it whenever scope or decisions change.
> Status: scope agreed with the owner on 2026-11-29, except for the items under Open Questions.
> Companion documents: [`SCREEN_FLOW.md`](SCREEN_FLOW.md) (what the user sees) and [`ADMIN_PANEL.md`](ADMIN_PANEL.md) (the staff panel).

## Overview
- **App name:** My Love
- **Platform:** Android only (v1)
- **Package:** `com.mb.mylove`
- **Language / build:** Kotlin, Gradle (Kotlin DSL), version catalog (`gradle/libs.versions.toml`)
- **Backend:** Firebase
- **Repository:** https://github.com/ManojBalaji3001/my-love

## Problem / Purpose

My Love is an app for two people in a relationship. It turns the small things partners do for each other into something visible: one partner appreciates an action with a **Respect**, sets a **wish** the other can fulfil, or plans a **surprise**, and both watch a shared score, level and streak grow over weeks, months and years.

Around that private couple space there are two public parts, both optional: a **Stories** forum where users share their love stories, and a **Couple Goals Board** where couples who choose to join are ranked against other couples.

It is for young couples, including long-distance couples, who want a light, playful daily habit rather than therapy-style exercises. The minimum age is 13; the public parts are 16+ (see Open Questions for the legal review).

## What the market tells us

| App | What it does well | Where it falls short |
|-----|-------------------|----------------------|
| Paired | Questions of the Day, quizzes, expert content | Almost everything is paywalled, and it charges per person rather than per couple |
| Lovewick | Date ideas, love notes, forget-me-not notes about the partner | No streaks or daily habit loop |
| Between | Private chat, shared journal and memories | It is a messenger; nothing rewards doing things for each other |
| Cupla | Shared calendar, to-do lists, date planner | Logistics only, no emotional layer |
| Agapé | Daily discussion cards | Content gets repetitive |

Sources: [Habi roundup](https://habi.app/insights/best-couple-apps/), [Flamme comparison](https://www.flamme.app/the-7-best-couples-app-alternatives-to-paired-updated-2026), [Connected Couples roundup](https://connectedcouples.app/blog/best-couples-apps-2026), [Unstar review analysis](https://unstar.app/blog/paired-lasting-love-poke-evergreen-cupla-couples-apps-ranked-2026), and [user reviews of Beloved](https://justuseapp.com/en/app/6443615953/beloved-couples-relationship/reviews), a similar app. These are secondary roundups; prices and feature lists were not checked against the stores.

**What users complain about**
- Paywalls that block the core experience, and being charged twice for one couple.
- Losing the pairing or shared data after a re-login or update.
- Content that repeats after a few weeks.
- Apps collecting more personal data than seems necessary.

**The gap My Love fills.** Existing apps are built around *talking* (questions, quizzes) or *organising* (calendars). None is built around *appreciating what your partner actually did*. That is the core of My Love.

**The risk in that gap.** A 13-year study of more than 7,000 couples found that when a partner starts keeping score of who did what, relationship satisfaction drops, and stays lower for up to two years ([University of Toronto summary](https://www.utm.utoronto.ca/main-news/cant-tally-love-tracking-favours-may-hurt-relationship-utm-research-indicates), [PsyPost](https://www.psypost.org/love-doesnt-thrive-on-ledgers-keeping-score-in-relationships-foreshadows-decline-study-finds/)). An app that shows "you gave 12, she gave 30" would build exactly that habit. The design principles below exist to avoid it.

## Design principles

1. **One team, one score.** Points, level, streak and badges belong to the couple. The app never shows a count or total per partner, and the two partners are never compared with each other. A couple can choose to be ranked, as a team, against other couples.
2. **Appreciation comes from your partner.** You can post what you did, mark a wish as done or reveal a surprise, but the points arrive only when your partner responds. The only points earned without the partner's response are the small ones for daily habits: the journal entry, and the Question of the Day and mood once both have done them.
3. **Appreciation is precious.** Respect is limited, must say what it is for, and cannot be taken back. Quick affection has its own channel (Pokes) so Respect never becomes a reflex.
4. **The app never tells one partner that the other gives less.** If one partner has been giving little, only that partner sees a gentle reminder. The shared streak is the one place where both can see whether each has been active today.
5. **Never punish.** Streaks can be repaired, Love Points never go down, and nothing in the app says a partner is behind the other. Ranking against other couples happens only for couples who chose it.
6. **Private by default.** What a person or a couple writes is readable only by them. Other users can see only what someone chose to make public: a Stories post, or a couple's name and score on the Couple Goals Board. Staff cannot read private content.
7. **A linked couple never loses its data by accident.** While linked, the pairing and shared data live on the server and survive reinstall, phone change and re-login.

## The three user states

| State | How you get there | What works |
|-------|-------------------|------------|
| **Local** | Install and open. No account. | Journals, People, calendar and reminders, days-together counter, Question of the Day (your own answer), private mood log, daily check-in, app lock, widget, local notifications |
| **Signed in** | Sign in with Google or phone number | Everything in Local, plus inviting a partner, the Stories (16+), Google Drive backup (with a Google account), and cloud notifications for Stories activity |
| **Linked** | Both partners signed in, one accepts the other's invite | Everything: Respect, Moments, Pokes, Wishes, Goals, Surprises, rewards, coupons, Couple Goals Board, Insights, shared journal entries, and cloud notifications from the partner |

- Love Points, levels, streaks and badges exist only for a linked couple. Activity before linking does not earn points afterwards.
- **What "Local" means precisely:** there is no account, and nothing the user writes leaves the phone. The app still contacts Google services when the phone is online, for four things that carry no user content: the update check and remote settings, anonymous usage analytics, crash reports, and ads.

## Names used in the app
These documents use the names the user sees. For anyone reading older notes or code, this is what each was called before:

| Name in the app | Earlier working name | What it is |
|-----------------|----------------------|------------|
| **Vibe** | Home | The first tab: today at a glance |
| **Stories** | Community | The public forum |
| **Poke** | Nudge | A one-tap message to the partner |
| **Our Story** | Timeline | The couple's shared history |
| **Goal** | Dream | A bigger shared objective with steps |
| **Hearts** | Love Coins | The spendable balance for coupons |
| **Couple Goals Board** | Leaderboard | Couples ranked against other couples |
| **Question of the Day** | Daily question | One question a day for both partners |
| **Vibe Check** | Mood check-in | One-tap daily mood |
| **Gentle Reminder** | Private reminder | The card shown only to a partner who has been giving little |

To keep these apart from similar words: a Surprise is rated with 1 to 5 **stars** (not hearts, which are the currency); a **Golden Heart** is the rare weekly Respect; and a **Goal** is a couple's own objective, unrelated to the Couple Goals Board.

## Modules (v1)

### 1. Account and profile
- **No sign-up needed to start.** The app opens straight into the Local state.
- **Sign-in is by Google account or by phone number (SMS code).** It is asked for only when the user wants an online feature: linking with a partner, the Stories, or backup.
- Google Drive backup needs a Google account. A user who signed in by phone number is asked to connect one before switching backup on.
- **Age:** first launch asks for date of birth, and anyone under 13 cannot continue. The date stays on the phone; at sign-in the app sends only an age band (13 to 15, 16 to 17, 18 or over), which the server uses to enforce the 16+ rules. The band is refreshed each time the app opens, so the public parts unlock on a 16th birthday. After sign-in the date of birth can be changed only through support.
- **Profile screen:** photo, name, nickname, short bio, birthday (the date of birth above), gender (optional), phone number (optional unless used for sign-in), sign-in details, Love ID and link status. Other Stories users see only a public card: name, photo, bio and the posts that user published under their name.
- **Settings:** notifications, quiet hours, app lock, look and feel (themes and other unlocks), language, "We live apart", Couple Goals Board, Google Drive backup, blocked users, download my data, and an About section (version number and build, check for update, privacy policy, terms, community guidelines, contact support, rate the app, open-source licences).
- **Notifications switch in settings:** shows whether notifications are allowed on the phone. If they are not, tapping it asks for the permission, or opens the phone's notification settings for My Love when the permission was already refused.
- **Languages (9):** English, Tamil, Hindi, Arabic, French, Japanese, Chinese (Simplified), Spanish, German. Translations are machine-generated. The app starts in the phone's language with no language screen; if the phone's language is not one of the nine it starts in English and sends an `unsupported_language` analytics event carrying the phone's language code, so we can see which languages to add next. The language can be changed in settings. Arabic is right-to-left, so every screen is built to mirror.
- **Download my data:** the user asks for a file of everything held about them on the server and downloads it inside the app when it is ready.
- **Delete account** (required by Google Play): removes the user's own server data at once, unlinks the couple as described below, and offers to delete the Drive backup.

### 2. Couple linking
- Both partners must be signed in.
- Each signed-in user gets a short **Love ID** (6 characters) plus a shareable invite link and QR code.
- The partner enters the ID or opens the link; the inviter confirms; the couple is created.
- **Couple profile:** couple name, relationship start date, couple photo, country. If the two partners entered different start dates before linking, they pick one when linking.
- **The local partner record:** a user who entered their partner's name before linking keeps their private notes, dates and journal about that person. On linking, the record is attached to the partner's account, and the name and photo then come from the partner's own profile.
- One partner at a time.
- **What linking shares.** Linking does not open one partner's app to the other. A partner receives only what is sent to them or made for the two of them:

  | Your partner sees | Your partner never sees |
  |-------------------|-------------------------|
  | Respects and Golden Hearts you give them, as a notification and a card | Your People: crush and best friends, their dates, notes and journals |
  | Your wishes, so they can fulfil them, and shared Goals | Journal entries you have not made visible |
  | Completions and achievements: wish confirmed, surprise revealed, goal completed, level up, badge earned, as a popup and notification | Surprises you are still planning |
  | Journal entries you chose to make visible | Your private dates, and your daily check-in answers |
  | What you send on purpose: pokes, love notes, Moments, your mood and your daily answer | Your settings, backup, and your Stories activity (unless you post under your name and they find it) |
  | The couple's shared score, Our Story, coupons, Insights, and dates marked "ours" | Any count of how much you gave compared with them |

- **Unlinking** means disconnecting the two accounts, for example after a breakup or after linking the wrong person. Either partner can do it alone after confirming, and the other is notified. Deleting an account or being banned unlinks the couple in the same way.
- **On unlink:** each partner can save the shared history as an archive, either to their own Google Drive or as a file on the phone. The archive holds everything both could see: Our Story, Respects received (the Treasured collection), Moments, Wishes, Goals, revealed Surprises, coupons, daily answers, love notes, points and badges. Unrevealed Surprises are not included. The server copy is deleted once both have saved it, or after 7 days, whichever comes first; a partner who did not cause the unlink always gets the full 7 days. A saved archive can be opened read-only inside the app. The couple's Couple Goals Board entry is removed at once. Linking again, with anyone, starts from zero.

### 3. Respect, Moments and Our Story
Respect is the heart of the app, so it is deliberately **scarce, specific and permanent**. Affection that should flow freely goes through Pokes; Respect is kept for things that mattered.

- **Scarce:** each person can give **3 Respects a day** in total, from every entry point combined. Unused ones do not carry over.
- **Specific:** a Respect always says why. The giver picks a category and writes a short note about what the partner did; it cannot be sent empty.
- **Golden Heart:** once a week each person can make one of their Respects a Golden Heart, for something that meant a great deal. It counts as one of that day's 3, is worth more, arrives with its own animation, and is marked in gold on Our Story. It does not carry over.
- **Permanent:** for 5 minutes after sending, the giver can edit or undo it. Only then is it delivered: the partner is notified and the couple's points are added. After delivery it can never be changed or taken back.
- **Received as a gift:** the partner gets a card to open, showing the note, and can answer with a thank-you reaction. It is never just a counter going up.
- **Treasured:** every Respect a person has received is kept in their Treasured collection, with Golden Hearts first. They can favourite the ones they love most. The collection shows the notes, not a total.
- **Never forced:** the streak can be kept alive by other activity, so nobody has to send a hollow Respect to save it, and the app never reminds anyone that they have Respects left to use.
- **Three ways to give one,** all leading to the same screen and sharing the same daily 3:
  - **Direct:** the Respect button on Vibe.
  - **On a Moment:** from something the partner posted. One Respect per Moment.
  - **From the daily check-in:** answering Yes to "Did you feel loved by your partner today?"
- **Moment:** a short post by one partner about something they did ("Cooked dinner tonight"). Up to 3 a day per person. Posting one does not oblige the partner to respond.
- **Categories:** Care, Time together, Help, Gift, Words, Support, Fun, Other.
- **Our Story:** the couple's shared history of everything that happened: Respects, Moments, fulfilled Wishes, revealed Surprises, completed Goals, redeemed coupons, levels and badges. Each entry shows who did it. It can be filtered by type and date. It shows entries only, never counts per partner.

### 4. Pokes
One-tap messages to the partner, for linked couples.

- **Starting set of 14,** each with its own emoji and animation: Thinking of you, Miss you, Love you, Hug, Kiss, Good morning, Good night, Proud of you, Thank you, Sorry, Have you eaten?, Take care, Call me when you're free, All the best.
- **More through levels:** a playful pack of 8 more at level 3, and at level 6 one custom poke each, written once in the person's own words (up to 30 characters) and changeable at most once a week.
- The partner gets a notification at once and sees the latest poke on Vibe and on the widget. They can answer with one tap (heart or hug back).
- Pokes are chosen from a list, never typed on the spot, so this is not a chat.
- A poke earns no points but counts as that day's activity for the streak. Up to 20 a day per person.

### 5. Wishes, Goals and Surprises

| Type | Who creates it | Visible to partner | Example | Completion |
|------|----------------|--------------------|---------|------------|
| **Wish** | The person who wants it | Yes | "Bring me flowers", "Call me at lunch" | Partner taps "Done", wisher confirms |
| **Goal** | Either partner; shared | Yes | "Trip to Goa", "Learn to cook biryani together" | Has steps; both tick steps off; both confirm at the end |
| **Surprise** | The person planning it | **Hidden** until reveal | "Planning a birthday dinner" | Planner reveals it; receiver reacts with 1 to 5 stars |

- A Wish has an optional due date and a size (small / medium / big) chosen by the wisher. Size sets the reward.
- When the wisher confirms, the points go to the couple, and the partner who fulfilled it gets the notification and is named on Our Story entry.
- Wishes that pass their due date quietly move to a "Someday" list; they never show as failed.
- A Surprise earns its points when the receiver reacts, not when the planner reveals it.

### 6. Rewards
Every earning adds the same amount to two couple totals:
- **Love Points:** the lifetime total. It sets the couple's level and never goes down.
- **Hearts:** the spendable balance, used to redeem coupons.

| Action | Points and hearts | Limit on what is rewarded |
|--------|------------------|---------------------------|
| Respect delivered | 2 | 3 a day per person |
| Golden Heart delivered | 10 | 1 a week per person |
| Question of the Day answered by both | 2 | Once a day |
| Vibe Check by both | 1 | Once a day |
| Journal entry in the partner journal | 1 | Once a day per person |
| Wish fulfilled: small / medium / big | 5 / 10 / 20 | First 3 a day per couple |
| Surprise, when the receiver reacts | 10, plus 1 per star | First 2 a week per couple |
| Goal completed | 50 | First 1 a month per couple |

More wishes, surprises and goals can always be made and completed; beyond the limit they simply earn nothing. Because every rewarded action is limited, points cannot be piled up in a day, which the Couple Goals Board depends on.

- **Levels:** ten couple levels. Each one unlocks something the couple keeps.

  | Level | Name | Love Points | Roughly reached after | Unlocks |
  |-------|------|-------------|-----------------------|---------|
  | 1 | Spark | 0 | Linking | The app |
  | 2 | Glow | 100 | 1 week | Two extra colour themes |
  | 3 | Flame | 300 | 3 weeks | Playful poke pack (8 more pokes) |
  | 4 | Bloom | 700 | 2 months | Widget styles |
  | 5 | Harmony | 1,500 | 4 months | Frames for the couple card and share cards |
  | 6 | Devotion | 3,000 | 7 months | One custom poke each, in your own words |
  | 7 | Kindred | 5,000 | 1 year | Respect card designs |
  | 8 | Soulmates | 8,000 | 1.5 years | "Our Story Book": the whole of Our Story as a PDF keepsake |
  | 9 | Evermore | 12,000 | 2.5 years | Premium themes and animated couple card |
  | 10 | Forever | 18,000 | 3.5 years | Gold couple emblem and the Forever badge |

  - Timings assume an active couple earning about 100 points a week.
  - Unlocks are for looks and expression only. No core feature is ever locked behind a level.
  - Unlocks last as long as the couple stays linked. Reaching a level plays a celebration for both partners and offers a share card.
- **Streaks:** a day counts when *both* partners did at least one thing in the app. One free streak repair per week.
- **Badges:** couple badges only, for example 100 days together, 7-day streak, first Goal completed, 100 Respects shared, and the seasonal Couple Goals Board badges.
- **Love Coupons:** each partner writes coupons for the other ("Movie night, my pick", "Breakfast in bed"). The writer picks a price tier; the other partner redeems it with Hearts.

All values are starting numbers, changeable from the admin panel without an app update.

### 7. Couple Goals Board
Couples ranked against other couples, worldwide and within their country. The two partners are never ranked against each other.

- **Two boards:** Global, and My country.
- **Three periods on each board:**

  | Period | Ranked by | Resets (UTC) |
  |--------|-----------|--------------|
  | This week | Love Points earned this week | Every Monday |
  | This month | Love Points earned this month | 1st of each month |
  | All time | Total Love Points | Never |

  The weekly and monthly boards give a new couple a real chance; the all-time board favours couples who have been on the app longest.
- **What it measures.** Because every rewarded action is limited, a couple cannot buy rank with one busy day. The boards reward couples who show up for each other consistently.
- **Opt-in.** A couple appears only if **both** partners switch it on, and either can switch it off at any time. Points are counted whether or not the couple has joined, so joining mid-week shows the full week's total.
- **Age:** both partners must be 16 or over for the couple to appear, because the couple's name becomes public. Any linked user can view the boards.
- **What is shown:** rank, couple name, level emblem, country flag and points for the period. No photos, and nothing from the couple's private data.
- **The view:** the top 100 couples, and the couple's own rank with the couples just above and below, worked out by the server on request.
- **Country** is set in the couple profile, suggested from the phone's region. Partners in different countries choose one.
- **Prizes:** a seasonal badge for the top 3, top 10 and top 100 of each weekly and monthly board, global and per country. Badges are the only prize.
- **Safety:** couple names pass a bad-word filter and can be reported. Staff can rename or remove a couple, and exclude couples whose activity looks automated.
- Ranks are calculated on the server and refreshed every hour.

### 8. Daily rituals
- **Question of the Day:** the same question for everyone each day, chosen by date. The app ships with a bank of at least 365 questions in all nine languages, so it works offline and in the Local state. Questions added later from the admin panel reach the app the next time it is online. Users who are not linked answer for themselves. For a linked couple, answers unlock only after both have answered.
- **Vibe Check:** one tap a day. Before linking, it is a private log. Linked, the partner sees it and can respond with a reaction.
- **Love note:** a short pinned note to the partner, shown on their Vibe and widget (linked only).
- **Daily check-in:** two local notifications a day, each opening the check-in page. They work in every state, at times the user can change, and a question already answered that day is not asked again.
  - **"Did you meet your partner today?"** Yes or No. The answer is shown on the person's own Calendar as days met. With "We live apart" switched on in settings, the question becomes "Did you talk to your partner today?" so long-distance couples are not asked a question they must answer No to every day.
  - **"Did you feel loved by your partner today?"** Yes opens Give Respect. If the user is not linked, or has already given all 3 Respects today, Yes saves a private "felt loved" mark for the day instead. No simply records the answer.
  - **Both answers are private.** They stay on the phone and the partner never sees them; the partner sees only a Respect if one is sent. The server learns only that the person was active today, for the streak.
  - Answering either question counts as the day's activity for the streak. Neither earns points by itself.

### 9. Love Journal
Personal daily diaries. Works in every state.

- **Several journals:** one for the partner, and one for each crush or best friend added under People.
- One entry per day in each journal: text and up to **2 photos**. Past days can be edited. Photos are compressed before saving.
- **Private by default.** Entries are stored on the writer's phone.
- **Shareable by choice (partner journal only):** the writer can switch on "Visible to my partner" for a single entry, or set it as the default for new entries, and can switch it off at any time. Sharing needs a linked partner. Crush and best-friend journals can never be shared.
- **Shared entries:** while visibility is on, a copy of the entry (text and compressed photos) is held in Firebase so the partner can read it. Switching visibility off removes the copy from the server and from the partner's phone.
- **Backup:** with a Google account connected, the user can switch on backup to their own Google Drive, in a hidden app-only folder. It then runs automatically, on Wi-Fi by default. Restoring on a new phone brings everything back. Without backup the data exists only on the phone, and the app says so clearly. After a week of use without backup, the app shows a gentle one-time prompt: "Your memories are only on this phone. Back them up?"
- Calendar view of past entries, plus "On this day" from previous years.
- Only a partner-journal entry earns a Love Point, and for an entry that is not shared the server learns only that one was written today.

### 10. People (crush and best friends)
Besides the partner, a user can keep private records for other important people.

- **Types:** any number of crushes and any number of best friends.
- **Names shown in the app.** This document says partner, crush and best friend so the rules stay clear, but the app speaks the way its users do:

  | In this document | Shown in the app | Pet names the user can pick instead |
  |------------------|------------------|-------------------------------------|
  | Partner | **Love** | Pookie, Bae, Babe, Boo, Baby, Honey, or their own word |
  | Crush | **Crush** | Cutie, The One, Secret, or their own word |
  | Best friend | **Bestie** | BFF, Bro, Sis, Buddy, or their own word |

  The chosen pet name is used wherever the app refers to that person: on Vibe, in the journal title ("Pookie's journal") and in notifications ("Your Pookie sent a hug"). Each user picks their own; the two partners need not use the same one. These words stay in English in every language unless a translator supplies a local equivalent, because machine translation gets slang wrong.
- **Each person has:** name, photo, nickname, their important dates (in the Calendar), notes, and their own journal.
- **Entirely private.** These records are stored on the phone and in the user's own Drive backup. They are never sent to Firebase, never visible to the partner, and are covered by app lock.
- People are not linked accounts: the crush or best friend is not told and does not need the app. Respect, Pokes, Wishes and rewards remain partner-only.
- A crush can be turned into the partner record when the relationship starts, keeping their dates and journal. This is offered only when the user has no partner record yet.

### 11. Calendar and important dates
- A month calendar that shows saved dates, journal days, days met and streak days.
- **Ready-made date types:** my birthday, partner's birthday, first met, first date, proposal, anniversary, wedding, plus custom dates. Dates can also be saved for a crush or a best friend.
- Each date repeats yearly by default and has reminders 7 days before, 1 day before and on the day.
- "Days together" counter and countdown to the next date.
- Dates are stored on the phone. Only the relationship start date and dates the user marks as "ours" are shared with a linked partner; every other date stays private.

### 12. Insights
For linked couples.
- **Our Journey:** week / month / year charts of the couple's combined activity: Love Points, Respects, Wishes fulfilled, streak history, mood trend.
- **Category mix:** which kinds of care show up most in the relationship (Care, Time, Words and so on).
- **Gentle Reminder:** if one partner has given much less than usual recently, only they see a card such as "It's been a while since you appreciated Priya. Anything from this week?"
- **Recap:** a weekly summary and a yearly "Our Year" recap.

### 13. Notifications

| Kind | Used for |
|------|----------|
| **Cloud (Firebase Cloud Messaging)**, from the partner | Respect or Golden Heart received, thank-you reaction, poke received and poke reply, new Moment, new love note, mood shared and mood reaction, daily answer waiting or unlocked, new Wish, Wish marked done, Wish confirmed, Goal step ticked, Goal completed, Surprise revealed and stars received, coupon written and coupon redeemed, journal entry shared |
| **Cloud**, about the couple | Link request, link accepted, partner unlinked, level up, badge earned (including seasonal Couple Goals Board badges), streak about to end, weekly recap |
| **Cloud**, Stories and staff | Like or comment on your post, post hidden or removed, appeal result, warning or suspension, couple name reset by staff, announcements |
| **Local (scheduled on the phone)** | The two daily check-in questions, Question of the Day reminder, journal reminder, anniversary and birthday reminders, backup failed, backup prompt |

- Cloud notifications need sign-in; those from the partner and about the couple need a linked partner.
- Each type can be switched off, and quiet hours delay notifications until they end.
- Notification text is in the receiver's language, which the app stores in the user's server profile along with the phone's notification address.
- A notification list inside the app (the bell on Vibe) keeps everything received.

### 14. Home screen widget
- Not linked: days together and the next special date.
- Linked: also the current streak, partner's mood, latest love note and latest poke.

### 15. Stories (forum)
A public space inside the app where users share their stories. It is for users aged **16 and over**; younger users do not see it at all. It needs sign-in (Google or phone number) but not a linked partner. It is separate from the couple space: nothing from the couple's private data appears here, and forum activity earns no Love Points.

- **Post:** a story with text and up to 4 photos.
- **Identity:** the author chooses, per post, to post under their name or **anonymously**. Anonymous hides the name and photo from other users and from staff. A senior staff member can reveal the author only through a deliberate, logged step when abuse has to be handled.
- **Others can:** like, comment, and share. Sharing sends a link that opens the post in the app; someone who is signed out, or under 16, sees a screen saying so instead of the post.
- **Visibility,** set by the author and changeable at any time:

  | Setting | Who can see the post | Release |
  |---------|----------------------|---------|
  | Everyone | All signed-in users aged 16 or over | v1 |
  | Only me | The author | v1 |
  | My contacts | Users who are in the author's phone contacts | Later |
  | My contacts except… | Contacts, minus the people the author picks | Later |

  The author can also delete a post, which removes it with its photos, likes and comments.
- **Why contact visibility waits:** it needs SMS-verified phone numbers on both sides, the contacts permission, and careful number matching. It will work the way WhatsApp status privacy does.
- **Feed:** latest and popular posts, plus "My posts".
- **Report and block:** any post, comment or user can be reported. Blocking a user hides everything they post, including their anonymous posts, without revealing which ones those are.
- **Safety,** required by Google Play for apps with user-generated content: community guidelines accepted before the first post, automatic screening of photos, and human moderation through the admin panel.

### 16. Share to social media
- Shareable image cards for milestones: level up, badge, days together, weekly recap and yearly recap.
- Cards are generated on the phone and contain only what the user chooses. Notes, wishes, journal and Our Story entries are never included.

### 17. Privacy and app lock
- PIN or biometric lock for the whole app, with an option to hide notification content on the lock screen.
- Firestore security rules allow only the two partners to read the couple's data. An unrevealed Surprise is readable only by its planner.
- Staff cannot read private couple content; see `ADMIN_PANEL.md`.

### 18. Ads
The app is free and paid for by ads, using Google AdMob.

| Ad type | Where it shows |
|---------|----------------|
| **Banner** | At the bottom of browsing screens: Stories feed, Couple Goals Board, Calendar, Rewards |
| **Interstitial** (full screen) | After a Stories post is published and after a comment is posted |
| **App open** | When the app is opened from its icon or brought back from the background |

- **Interstitial spacing:** at least 60 seconds between two interstitials. If a post or comment is made sooner than that, no ad is shown.
- **App open ad:** not on the very first launch, never over the "Update required" popup, only after the app lock is passed, and never when the app was opened by tapping a notification or the widget.
- **Never on intimate screens:** no ad of any kind on Give Respect, Respect received, Treasured, Our Story, journal screens, the daily check-in, surprises, or the lock screen.
- **Consent:** in Europe, ads may only be shown after the user answers Google's consent form, which the app shows on first launch there.
- **Young users:** for anyone under 18, ads are requested as non-personalised and limited to general-audience content.
- Ads appear in every state, including Local, whenever the phone is online.
- All three ad types, and the 60-second gap, can be changed from the admin panel without an app update.

### 19. App updates
- **Mandatory update:** a minimum supported version is set in Firebase. On opening, any older version shows an "Update required" popup that cannot be dismissed. The app first tries Google Play's in-app update screen, which downloads and installs the update without leaving the app; if that is unavailable, the button opens the Play Store listing. After updating, the app opens normally.
- **Optional update:** when a newer version exists but is not mandatory, a dismissable "Update available" prompt appears, at most once a day, and the update downloads in the background.
- The check needs an internet connection but not sign-in, so it also reaches users in the Local state. Offline, the app uses the last value it fetched.
- The minimum version is changed from the admin panel.

## Where data lives

| Data | Phone | Firebase | User's Google Drive |
|------|-------|----------|---------------------|
| Journal entries and photos | Always | Only a copy of partner-journal entries the writer made visible | Backup, if switched on |
| People (crush, best friends), their dates, notes and journals | Always | Never | Backup, if switched on |
| Dates | Always | Only the relationship start date and dates marked "ours", once linked | Backup, if switched on |
| Mood log and daily answers before linking | Always | No | Backup, if switched on |
| Daily check-in answers ("met", "felt loved") | Always | Never; only an "active today" flag | Backup, if switched on |
| Date of birth | Always | Only the age band, after sign-in | No |
| Profile, language, notification address, phone number if given | Cache | After sign-in | No |
| Couple data: Respects and Treasured favourites, Moments, pokes, Wishes, Goals, Surprises, coupons, couple mood and daily answers, love notes, points, level, streak and daily activity flags, badges | Offline cache | Always, while linked | Archive on unlink, if the user saves it there |
| Unlink archive | As a file, if the user saves it there | Deleted within 7 days of unlinking | If the user saves it there |
| Couple Goals Board entry (couple name, level, country, period points), for couples who joined | Cache | While joined | No |
| Stories posts, photos, comments, likes, reports, blocks | Cache | Always, until deleted | No |
| Usage analytics, crash reports and the advertising ID | — | Held by Google's services; no written content or names | No |
| Contact matches for contact-only posts (later release) | Contacts stay on the phone | Hashed numbers for matching | No |

## Out of Scope (v1)
- Chat / messaging, including direct messages between Stories users
- Shared photo albums
- Contact-based visibility for Stories posts (planned for a later release)
- iOS and a web version of the user app (the admin panel is a web app for staff only)
- Paid plans and in-app purchases (v1 is free and supported by ads; if a paid ad-free plan is added later, pricing is per couple, not per person)
- AI-generated suggestions, location sharing, shared to-do lists

## Tech Decisions
| Area | Choice | Reason |
|------|--------|--------|
| UI | Jetpack Compose, Material 3 | Current Android standard; faster to build custom, playful UI |
| Architecture | MVVM with repositories, single activity, Hilt for DI | Simple, testable, well documented |
| Auth | Firebase Auth with Google sign-in or phone number (SMS code), optional | Matches the sign-in decision; both can be attached to one account |
| Local storage | Room database; photos in app-private storage | Local features and the journals must work with no account |
| Toolchain | Android Gradle Plugin 9.2.1, Kotlin 2.4.21, KSP 2.3.14, compile SDK 37, Compose BOM 2026.09.00 | The Compose version is one release behind the newest because the newest needs SDK 37.1, which is not installed on the development machine |
| Couple data | Cloud Firestore with offline persistence | Real-time sync between two phones |
| Shared journal photos, Stories photos | Firebase Storage | Firestore cannot hold images |
| Server logic | Cloud Functions | Points, limits, levels, streaks, Couple Goals Board ranks and cloud notifications are computed on the server so neither phone can fake them |
| Settings the app reads | Firebase Remote Config | Minimum app version, ad switches and gap, limits, feature switches, changed without an app release |
| Content and server-side tables | Firestore `config` collection | Added Questions of the Day, guidelines, blocked words, and the reward tables the Cloud Functions use |
| Cloud notifications | Firebase Cloud Messaging | Partner, couple, Stories and staff events |
| Local notifications | AlarmManager / WorkManager with notification channels | Time-based reminders that work offline |
| Backup | Google Drive API, app-only folder, run by WorkManager | User's data in the user's own Drive; the app cannot see their other Drive files |
| Photo screening | Cloud Vision SafeSearch, run by a Cloud Function on upload | Catches explicit images before anyone sees them |
| Admin panel | Web app on Firebase Hosting, calling admin-only Cloud Functions | See `ADMIN_PANEL.md` |
| Languages | Android string resources for 9 locales, per-app language setting, RTL layouts | Arabic is right-to-left |
| Charts | Vico (Compose charts) | Native Compose, actively maintained |
| Widget | Jetpack Glance | Compose-style widgets |
| App lock | AndroidX Biometric, PIN stored hashed | Standard |
| In-app updates | Google Play In-App Updates library (immediate mode for mandatory, flexible mode for optional) | Updates inside the app instead of sending the user to the store |
| Ads | Google AdMob (banner, interstitial, app open) with Google's consent SDK (UMP) | Pays for the app's running costs |
| Analytics | Firebase Analytics | Tune point values, find drop-off. Events carry no written content or names |
| Crash reporting | Firebase Crashlytics | Find crashes in release builds |

Cost note: Cloud Functions and Storage require the Firebase Blaze (pay-as-you-go) plan. Phone sign-in is billed per SMS, and photo screening per image. The cost is small at launch scale but not zero.

## Milestones
Each milestone ends with something that can be installed and tried. Notifications and screens are built with the feature they belong to. All text is written as string resources from the start so translation can happen at the end.

| # | Milestone | Contents | Status |
|---|-----------|----------|--------|
| 1 | Project setup and git init | | Done (2026-11-29) |
| 2 | Foundation (works with no sign-in) | App shell with RTL-ready layouts, age gate, automatic language with the `unsupported_language` event, profile, settings (notification switch, About), Remote Config with the mandatory and optional update prompts, local storage, People records and notes, calendar and important dates, days-together counter, local notification framework, Analytics and Crashlytics | In progress: everything except Remote Config, the update prompts, Firebase Analytics and Crashlytics, which need the Firebase project |
| 3 | Sign-in and linking | Google and phone-number sign-in, age band, Love ID / link / QR, couple profile, local partner record attached on linking, "We live apart", Firestore security rules with automated tests, basic unlink | |
| 4 | Core loop | Respect (daily limit, required note, 5-minute edit and undo, card, Golden Heart, Treasured), Moments, Our Story, Cloud Functions base, cloud notifications, in-app notification list | |
| 5 | Pokes and daily rituals | Pokes (starting set), Question of the Day with the bundled bank, Vibe Check, love note, daily check-in notifications and page, widget | |
| 6 | Objectives | Wishes, Goals, Surprises | |
| 7 | Rewards | Love Points, Hearts, reward limits, levels with the level-up celebration, streaks and repair, badges, Love Coupons, and the unlocks for levels 2 to 5 (themes, playful poke pack, widget styles, frames). Unlocks for levels 6 to 10 ship in later updates, since no couple reaches level 6 for about seven months | |
| 8 | Journal and backup | Journals (partner, crush, best friends), shared entries, app lock, Drive backup and restore, backup prompt, unlink archive (Drive or file) and archive viewer | |
| 9 | Insights | Charts, category mix, Gentle Reminder, weekly recap | |
| 10 | Admin panel base and Couple Goals Board | Admin sign-in, roles, audit log, user search and user page, configuration (app versions, limits, reward tables, Questions of the Day, ad settings, feature switches); Couple Goals Board (global and country; weekly, monthly, all time; opt-in; name filter and reporting; seasonal badges) with its staff tools | |
| 11 | Stories | Posts, photos, likes, comments, sharing, visibility (Everyone, Only me), report and block, public profile card, photo screening, moderation queues, sanctions and appeals, interstitial ads | |
| 12 | Languages | Machine translation into the 8 other languages, RTL check in Arabic | |
| 13 | Release | Banner and app open ads with the consent form, share cards, yearly recap, download my data, account deletion, admin data requests, dashboard and announcements, privacy policy and terms, Google Play data safety form, Play Store listing, closed test with real couples | |

### Build status (2026-11-29, branch `v1-dev`)
Built and running on an emulator:
- First launch: welcome, age gate, about you, your person (Love, Crush or Bestie with a pet name).
- Vibe, Journal and Me tabs. The Us and Stories tabs show placeholders that say what is not built yet.
- People, Calendar with the ready-made date types, and date reminders.
- Journals with up to 2 photos per entry, a month view and "On this day".
- Daily check-in, Question of the Day (60 questions so far, not 365), Vibe Check.
- Settings: notifications switch, check-in times, language, theme, "We live apart", version.
- App lock with PIN and fingerprint or face.
- **Sign-in** with Google or phone number, and the account screen: Love ID, QR code, share, sign out, delete account.
- **Couple linking:** send a request by Love ID or QR scan, accept or decline, choose between two start dates, unlink. The partner's name and the start date are written onto the local partner record.
- **Encryption before upload:** names, link requests and the couple's shared data are encrypted on the phone. See "Encrypted data" in [`ADMIN_PANEL.md`](ADMIN_PANEL.md).
- **Firestore security rules** (`firebase/firestore.rules`) with 21 tests (`firebase/rules-test`).
- Firebase Analytics.
- **Ads** (AdMob): the consent check, the under-18 rules, a banner on the Calendar, the app open ad with its rules, and the interstitial with its 60-second gap. The interstitial has nothing to follow yet, because Stories posts and comments are not built. Debug builds show Google's test ads only. Banners on the Stories feed, Couple Goals Board and Rewards wait for those screens. Changing ad settings from the admin panel waits for Remote Config.

Pulled forward from later milestones because they need no server: the daily rituals (milestone 5) and journals and app lock (milestone 8).

Ads were tested on an emulator with test ads: the banner and the app open ad both appeared. The consent form itself could not be tested, because no privacy message has been created in the AdMob account yet.

How sign-in and linking were tested: against the local Firebase emulators, with two phone-number test accounts on one Android emulator. Not yet tested: Google sign-in, a real SMS, QR scanning, and two real phones against the live project.

Linking details not built yet: the invite link (needs a web address), the couple name, couple photo and country, the unlink archive and its 7-day deletion (needs Cloud Functions), and a notification to the partner on link or unlink (needs cloud notifications).

Not started:
- Everything a linked couple does together: Respect, Pokes, Moments, Wishes, Goals, Surprises, rewards, Our Story, Insights, the Couple Goals Board.
- Stories, cloud notifications, Remote Config and the update prompts, Crashlytics, the admin panel.
- **Google Drive backup:** needs a Google Cloud OAuth client.
- **In-app updates and release:** need the Play Console.
- The home screen widget, the other 8 languages (the language switch exists but only English text is in the app), and the remaining 305 daily questions.

## How we will know it works
Three numbers, watched from the first closed test:
- **Linking rate:** the share of signed-in users who link with a partner.
- **Retention:** the share of linked couples still active 7 days and 30 days after linking.
- **Respects per couple per week:** whether the core habit is forming.

## To be specified per module
Before a module is built, its spec must settle the rules a developer would otherwise guess:

- **Time:** whose time zone defines "today" for streaks, daily limits and the Question of the Day when partners live in different zones.
- **Streak:** exactly which actions count, and how a repair is triggered.
- **Gentle Reminder:** the threshold, the measure, and how often it can appear.
- **Wishes:** what happens if the wisher never confirms or disagrees; editing, deleting and declining; fulfilling a "Someday" wish.
- **Goals:** who edits steps; what happens if one partner never confirms.
- **Surprises:** what is stored before reveal.
- **Coupons:** price tiers, limits, expiry, and whether redeeming needs a "delivered" confirmation.
- **Badges:** the full list.
- **Couple Goals Board:** how ties are ordered; the rules that flag a couple as suspicious; what happens to a couple's rank when they change country.
- **Linking:** Love ID format, expiry and protection against guessing; invite timeout.
- **Sign-in on a second device:** how local data and existing account data are merged.
- **Age:** a reinstall asks for the date of birth again; how far that weakens the 16+ rules and whether anything should be done about it.
- **Backup:** restore conflicts; whether the Drive backup is encrypted.
- **Encryption:** decided 2026-11-29. Data is encrypted on the phone before upload. Only the couple can read their private content; staff can decrypt account data only.
- **App lock:** recovery from a forgotten PIN.
- **Analytics:** the event list and consent flow.
- **Stories:** text limits; whether comments can be anonymous; whether the author can turn comments off.

## Decisions made (2026-11-29)
- The app has three states: Local (no account, nothing written leaves the phone), Signed in, and Linked. Sign-in is optional, by Google account or phone number.
- No per-partner comparison anywhere. Insights uses a shared score, Our Story and a Gentle Reminder.
- Linking shares only what is sent to the partner or made for both. People, crush, private journals, private dates and check-in answers stay private. Staff cannot read private content.
- Respect is precious: 3 a day per person, a note is required, one Golden Heart a week, edit and undo for 5 minutes, then delivered as a card and kept in Treasured.
- Pokes are the channel for quick affection.
- Three objective types: Wish, Goal, Surprise. Every rewarded action has a limit.
- Ten named levels, each with a cosmetic unlock.
- Couple Goals Board: couples against couples, global and by country, weekly, monthly and all time, opt-in by both partners, 16+.
- Daily rituals: Question of the Day, mood, love note, and two daily check-in notifications with private answers. Long-distance couples get "talked today" instead of "met today".
- Journals: one per person (partner, crush, each best friend), stored on the phone, backed up to the user's own Google Drive. Partner-journal entries can be shared with the partner as a copy through Firebase.
- On unlink, shared history can be saved to Drive or to a file; the server copy is deleted within 7 days.
- Stories: posts with photos, named or anonymous, with likes, comments and sharing; 16+; launches with Everyone and Only me, contact-based visibility later. The owner moderates at launch.
- Calendar with ready-made date types. A full profile screen. Settings include language, the notifications switch and the version number.
- Nine languages; Chinese is Simplified; translations are machine-generated. Language follows the phone, falls back to English, and reports the missing language to analytics.
- Notifications use both local scheduling and Firebase Cloud Messaging.
- Mandatory updates are controlled from Firebase, using Google Play's in-app update where available.
- The app is ad-supported through AdMob: banner, interstitial after each post and comment with at least 60 seconds between interstitials, and app open ads.
- Minimum age is 13; the Stories and appearing on the Couple Goals Board are 16+.
- People: any number of crushes and best friends. The app shows them as Love, Crush and Bestie, with pet names such as Pookie that the user can pick.
- Feature names chosen by the owner: Vibe, Stories, Poke, Our Story, Goal, Hearts, Couple Goals Board, Question of the Day, Vibe Check, Gentle Reminder.
- No chat or shared photo albums in v1.
- Success is measured by linking rate, 7- and 30-day retention, and Respects per couple per week.

## Open Questions
- **Launch in one step or two.** Recommended: release the couple app first (milestones 2 to 9), then the Couple Goals Board, Stories and admin panel. The owner has not decided; the milestones above keep everything in one v1.
- **Banner placement.** The four screens listed under Ads are a proposal for the owner to confirm.
- **Legal review of the age rules (needed before release).** Several target markets set the age for consenting to data processing above 13: Germany 16, France 15, Spain 14, and India's data protection law treats everyone under 18 as a child, requires verifiable parental consent, and restricts tracking of children, which affects Firebase Analytics and ads. The Stories at 16+ still includes minors, so Google Play's child-safety rules for social apps apply. Options: add parental consent with analytics and personalised ads switched off for minors; set ages per country; or raise the ages.
- **Couple Goals Board pressure on Respect.** Ranking may push couples to send their 3 Respects every day to keep their place, which works against keeping Respect precious. To watch in the closed test.
- **Translation quality:** machine translation with no native review will produce awkward or wrong phrasing in places, which matters most for the Questions of the Day. A native-speaker pass on at least Tamil and Hindi is worth considering.
- **Who writes the 365 Questions of the Day,** and in what tone? They are needed by milestone 5.
- **Visual identity:** colour palette and mascot are not yet defined.
