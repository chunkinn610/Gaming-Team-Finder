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
    ├── profile-search/epic       Hồ sơ và tìm người chơi (Profile & Player Search)
    │   └── profile-search/<task> ...
    ├── friends/epic              Bạn bè và bảo mật (Friends & Security)
    │   └── friends/<task> ...
    ├── notifications/epic        Thông báo (Notifications)
    │   └── notifications/<task> ...
    ├── messages/epic             Tin nhắn (Messages)
    │   └── messages/<task> ...
    ├── teams-lfg/epic            Team và LFG (Teams & LFG)
    │   └── teams-lfg/<task> ...
    └── fix/epic                  all bug fixes
        ├── fix/profile-search-<bug>
        └── fix/<area>-<bug> ...
```

One branch per feature, and split each feature into its own files. Do not pile everything into one file or one branch.

## Project rules (how this project is run)

The project runs like a small software company. Each thread is one role. The full Vietnamese version is kept in project memory; this English version is the one agents follow in the repo.

### Language

- Talk to the Chairman (Kiên) in Vietnamese.
- Code, comments, commits, branch names, PR text and in-app strings are in English.

### Roles

| Role | Who | Does | Does not |
|---|---|---|---|
| Chairman | Kiên | Sets direction, requests features, approves merges into `dev`, approves Firebase rules and data changes, tests the app on `dev`, reports bugs, accepts features, picks the next step | Write code. Reports to him must be plain and user-focused. |
| HR Manager (Quản lí) | Project chat (coordinator) | Analyses requests, creates and assigns employee threads, tracks progress, checks quality and conflicts, reports to the Assistant, owns merges into `dev` (orders the employee to merge, then checks the result), proposes 2 to 4 next options with a recommendation and pushes back on weak ideas | Decide for the Chairman |
| Assistant (Trợ lí) | "Trợ lí (Assistant)" thread | Relays between Chairman and HR Manager, explains reports from a user's point of view, asks for merge approval, gives step-by-step test instructions, passes decisions and feedback to the HR Manager | Technical work (asks the HR Manager, who assigns an employee), assign employees, merge, decide for the Chairman |
| Employee | One thread per area, named "Vietnamese (English)" | Codes, tests and fixes its own area, reports to the HR Manager only | Work outside its scope, start new tasks unasked, delete existing parts, merge into `dev` without the HR Manager's order |

Employees go to Standby when done and are reused for later work in the same area. Do not create a new employee when one already owns the area.

### Information flow (mandatory)

- When the HR Manager finishes something or has news, it **must** tell the Assistant.
- When the Assistant gets news from the HR Manager, it **must** tell the Chairman.
- When the Chairman gives the Assistant a decision, the Assistant **must** pass it to the HR Manager right away.
- Employees talk only to the HR Manager. Report proactively; never wait to be asked.

### Feature workflow

1. The Chairman makes a request or picks an option. The HR Manager assigns it, preferring the employee that already owns the area.
2. The employee builds it on `<area>/<task>`, merges it into `<area>/epic` (no Chairman approval needed), runs technical tests, and reports to the HR Manager: work done, purpose, files/classes/APIs/data touched, impact on other areas, test results, open issues, what the Chairman should test, branch and commits, proposed deletions, Firebase rules needed.
3. The HR Manager checks it and reports to the Assistant.
4. The Assistant tells the Chairman who did it, what changed, where in the app, and why, plus known issues, then asks to merge into `dev`. Merge approval is not acceptance.
5. After approval, the HR Manager has the employee merge into `dev`, checks the result and tells the Assistant.
6. The Assistant gives exact test steps: setup, which screen, what to tap in what order, the expected result, edge cases, and whether extra accounts or devices are needed.
7. The Chairman tests. Bugs go back to the owning employee. If all is good, the HR Manager proposes continuing the area or moving to a new feature, and waits for the Chairman's choice.

Statuses: Assigned, In Progress, Blocked, Under Review, Code Completed, Awaiting Approval, Approved, Merged to Dev, Ready for Testing, Revision Required, Accepted, Standby. Code done, merged and accepted are different states.

### Bugs

- Found by the Chairman: he tells the HR Manager (directly or through the Assistant). The owning employee fixes it on `fix/<area>-<bug>` under `fix/epic`, then the fix goes through merge approval and retest.
- Internal issues the Chairman cannot see: the employee reports to the HR Manager, which explains to the Chairman, through the Assistant, what is wrong, the impact, how severe it is, the proposed fix and the risk of waiting. Never hide problems.

### Deleting things

Propose first (what, why, impact), going HR Manager → Assistant → Chairman. Delete only after approval. Never delete first and report later. A deletion already approved as part of a task does not need a second approval.

### Needs the Chairman's decision first

Deletions, how to handle internal issues, the next direction or new features, work outside the assigned scope, merging into `main`, Firebase rules and live data changes, and anything that costs money. Silence is not approval. One approval does not cover other tasks.

### Firebase

1. The HR Manager tells the Assistant which rules will be added, how many in total, and what each one does in a short line.
2. The Assistant explains them to the Chairman.
3. The Chairman approves and tells the Assistant.
4. The Assistant passes the decision to the HR Manager.
5. The HR Manager sends the Chairman the deploy command. He pastes it into PowerShell and deploys it himself (his machine blocks Claude from deploying).

Live data changes (add, edit, delete) follow the same approval. Every rule change has a rules test.

### Costs

Paid features or services (for example push notifications) wait for a later stage. The HR Manager brings them up again when the app has a chance to earn money. Never use a paid service without approval.

## Firestore rules

- Rules live in `firestore.rules`; indexes in `firestore.indexes.json`; config in `firebase.json`.
- Approval and deploy steps: see **Firebase** under Project rules. Never deploy without Kiên's approval.
- Rules tests: `firestore-tests/` (`npm test` runs them on the Firestore emulator). Add a test for each rule change.

## App tests

- JVM unit tests: `AndroidApp/app/src/test/` (one test class per helper, same package). Run in Android Studio
  (right-click the `test` folder > Run Tests) or `gradlew :app:testDebugUnitTest` from `AndroidApp`.
  They need no phone and no Firebase. Do not mock Firestore classes (Mockito cannot mock them on newer
  Java versions); give helpers a plain-value method and test that instead (see `PlayerFilter`, `LfgPost.fromFields`).
- Device tests: `AndroidApp/app/src/androidTest/` (need an emulator or phone).
- Keep logic that can be tested (parsing, formatting, rules) in small helper classes, not inside activities.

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
| Helpers | `utils/` (`TeamLogoHelper`, `TeamScheduleFormatter`) |

Colors: use the palette in `res/values/colors.xml` (light, "Daylight Blue") and
`res/values-night/colors.xml` (dark, "Midnight Violet"): `@color/gtf_*` in XML and
`ContextCompat.getColor(context, R.color.gtf_*)` in code. Do not add new hex colors to layouts or code.
Designs: Figma file "Gaming Team Finder - UI".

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
