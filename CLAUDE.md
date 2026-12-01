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
| `dev` | Tested, shared work. Kiên tests the app here. |
| `<area>/epic` | One per area, created from `dev` |
| `<area>/<task>` | One feature, created from `<area>/epic` |
| `fix/epic` | All bug fixes, created from `dev` |
| `fix/<area>-<bug>` | One bug, created from `fix/epic` |
| `hotfix/<bug>` | Only after release, from `main` |

Areas: `profile-search`, `friends`, `notifications`, `messages`, `teams-lfg`.

How work is split (one area thread owns one epic):

```
main                              release (not used yet)
└── dev                           tested app; Kiên tests here
    ├── profile-search/epic       Profile & Player Search
    │   └── profile-search/<task> ...
    ├── friends/epic              Friends & Security
    │   └── friends/<task> ...
    ├── notifications/epic        Notifications
    │   └── notifications/<task> ...
    ├── messages/epic             Messages
    │   └── messages/<task> ...
    ├── teams-lfg/epic            Teams & LFG
    │   └── teams-lfg/<task> ...
    └── fix/epic                  all bug fixes
        ├── fix/profile-search-<bug>
        └── fix/<area>-<bug> ...
```

One branch per feature, and split each feature into its own files. Do not pile everything into one file or one branch.

## Work and test flow

Roles: the coordinator is called **Quản lí** (manager). Each area thread is an employee, named by its
English area name (e.g. "Profile & Player Search"). Kiên is the owner.

1. The area thread works on `<area>/<task>` branches and merges them into its own `<area>/epic`.
   Bug fixes go on `fix/<area>-<bug>` branches merged into `fix/epic`.
   It may change code on its own branches without asking each time.
2. When the work is done, Quản lí sends Kiên a plain report in Vietnamese. Each report says which
   thread did the work (by its English name), what was added or changed, why, and what users can now do.
3. Kiên reads the report first. Only after he approves is the epic merged into `dev`.
4. Kiên opens Android Studio on `dev` and tests the whole app like a real user.
   Bugs found there become `fix/<area>-<bug>` branches under `fix/epic`.
5. `dev` → `main` only when Kiên decides to release.

- **Never merge into `dev` or `main`, and never deploy** (app, Firestore rules, Vercel), without Kiên's explicit OK.
  Before a merge into `dev`, summarize what will be merged and wait for confirmation.
- If feedback says it is not right yet, keep fixing in the same area thread.

## Firestore rules

- Rules live in `firestore.rules`; indexes in `firestore.indexes.json`; config in `firebase.json`.
- **Before adding or changing any rule**, explain to Kiên which rule and why, and wait for approval.
- **Deploy rules only after Kiên approves each rule.**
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
| Teams and LFG | `createTeam/` (`CreateTeamActivity`, `EditTeamActivity`, `TeamLogos`), `teamDetails/TeamDetailsActivity`, `teams/` (`TeamJoinButton`, `TeamMembershipRepository`, `TeamMemberRow`, `RankButtons`), `teams/lfg/` (`LfgActivity`, `LfgPost`, `LfgPostRepository`, `LfgPostCard`, `CreateLfgPostDialog`) |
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
| `lfgPosts/{uid}` | One short Looking for Group post per player, ends at `expiresAt` |

Check `firestore.rules` for the exact access rules before reading or writing a new path.

## In progress

Some branches still use the old names (`epic/<area>`, `feature/<area>-<task>`, `fix/firestore-rules-missing-docs`):
`epic/profile-search`, `epic/friends`, `epic/notifications` and their `feature/*` branches.
Check them before starting work in the same area. New branches use the names above.
