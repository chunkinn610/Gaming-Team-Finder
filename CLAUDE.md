# CLAUDE.md

Guide for Claude (and any agent) working in this repo. Keep it short; update it when the structure changes.

## Project

- **Gaming Team Finder**: Android app to find teammates for League of Legends and Valorant
  (profile with Riot ID and rank, player search, friends, chat, teams with join requests).
- Stack: Java + Kotlin, Gradle (Kotlin DSL), Firebase Auth, Firestore, Storage, App Check.
- Password reset uses an OTP server on Vercel: separate repo `chunkinn610/gtf-otp-backend`
  (`OtpApiClient.java` calls it; URL is `BuildConfig.OTP_BACKEND_BASE_URL`).
- Not planning to publish yet. Focus on finishing and improving existing features and testing.
  Do not suggest Play Store release work or buying a domain unless asked.
- This is the owner's personal repo. Never touch the class team repo (`2609_Team01`).

## Language

- Chat with the owner (Kiên) in **Vietnamese**.
- Everything in the repo is **English**: code, comments, commit messages, branch names,
  PR titles and descriptions, and all in-app strings.

## Branches

| Branch | Purpose |
|---|---|
| `main` | Release |
| `dev` | Tested, shared work |
| `epic/<area>` | One per area, created from `dev` |
| `feature/<area>-<task>` | New feature, from the epic |
| `fix/<area>-<bug>` | Bug in work still in the epic, from the epic |
| `fix/<bug>` | Bug in a finished part, from `dev` |
| `hotfix/<bug>` | Only after release, from `main` |

Flow: `feature` → Kiên tests → `epic` → test → `dev` → `main`.

One branch per feature, and split each feature into its own files. Do not pile everything into one file or one branch.

## Work rules

- Agents may change code on their own branches without asking each time.
- When done, give Kiên **exact test steps in Android Studio** (which branch to check out, which screen, what to tap, what to expect).
- **Never merge or deploy** (app, Firestore rules, Vercel) without Kiên's explicit OK after he has tested.
  Before a merge, summarize what will be merged and wait for confirmation.
- If feedback says it is not right yet, keep fixing on the same branch.

## Firestore rules

- Rules live in `firestore.rules`; indexes in `firestore.indexes.json`; config in `firebase.json`.
- **Before adding or changing any rule**, explain to Kiên which rule and why, and wait for approval.
- **Never deploy rules** without approval.
- Rules tests: `firestore-tests/` (`npm test` runs them on the Firestore emulator). Add a test for each rule change.

## Secrets: never commit

`google-services.json`, `local.properties` (holds `RIOT_API_KEY`), service account keys, `.env` files, passwords, API keys. They are in `.gitignore`; keep it that way.

## Code map (as on `dev`)

App code: `AndroidApp/app/src/main/java/com/example/gamingteamfinder/`, layouts in `res/layout/`.

| Area | Files |
|---|---|
| App entry, App Check | `GamingTeamFinderApp`, `AppCheckInitializer` (in `src/debug` and `src/release`) |
| Auth and sign-up | `WelcomeActivity`, `EmailLoginActivity`, `SignUpActivity`, `VerifyEmailActivity`, `RegistrationChangeEmailActivity` |
| Password reset (OTP) | `ForgotPasswordActivity`, `VerifyResetOtpActivity`, `ResetPasswordActivity`, `OtpApiClient`, `OtpRateLimitStore`, `OtpRequestHistory` |
| Home | `HomeActivity` |
| Profile and player search | `ProfileActivity`, `EditProfileActivity`, `ProfileData`, `SearchPlayerActivity`, `PlayerDetailActivity`, `LeagueRegions` |
| Friends | `FriendsActivity` |
| Notifications | `NotificationsActivity` |
| Messages | `MessagesActivity`, `ConversationActivity` |
| Teams and LFG | `TeamActivity`, `LfgActivity` (placeholder), `createTeam/` (`CreateTeamActivity`, `EditTeamActivity`, `TeamLogos`), `teamDetails/TeamDetailsActivity` |
| Settings and account | `SettingsActivity`, `AccountActivity` |
| Helpers | `utils/` (`TeamTimeConverter`, `TeamLogoHelper`, `TeamScheduleFormatter`) |

Most screens are still flat in the root package. **New code goes in a package per area**
(`profile/`, `friends/`, `notifications/`, `messages/`, `teams/`, ...), one class per file.
Move old files only as part of a planned change, not as a side effect.

## Firestore collections

| Path | Holds |
|---|---|
| `users/{uid}` | Public profile (Riot ID, game, rank, role, online state). No email here. |
| `playerRequests/{id}` | Friend / player requests between users |
| `friends/{id}` | Friendship records |
| `conversations/{id}/days/{dayId}/messages/{messageId}` | Chat, grouped by day |
| `teams/{teamId}` | Teams |
| `teams/{teamId}/members/{uid}` | Team members |
| `teams/{teamId}/joinRequests/{uid}` | Requests to join a team |

Check `firestore.rules` for the exact access rules before reading or writing a new path.

## In progress

Open area branches (not yet in `dev`): `epic/profile-search`, `epic/friends`, `epic/notifications`,
plus their `feature/*` branches. Check them before starting work in the same area.
