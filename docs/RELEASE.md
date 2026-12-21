# Release: from browser to Play Store

## The shape
The game is a web page. Capacitor wraps that page in an Android app. Nothing in `src/` knows which of the two it is running in, except the four small files in `src/platform`.

## Versions (checked December 2026; check again before phase 90)
| Thing | Use | Why |
|---|---|---|
| Capacitor | the newest major (8 at the time of writing) | each major is tied to one Android target SDK; an old major cannot be uploaded |
| Android target SDK | what Google Play asks for new apps (API 36 from 31 August 2026) | Play refuses uploads below it |
| 16 kB memory pages | required for apps targeting Android 15 and above | check every native plugin before adding it |
| Ads plugin | the AdMob plugin for Capacitor that supports the Capacitor major in use | rewarded and full-screen ads, consent form |
| Node | the version in `.nvmrc` | the tests use Node's own test runner and type stripping |

## The gates, in order
1. `npm run test:all`, `npm run test:server`, `npm run sim -- all 10`: all green, no mission under 3 of 10.
2. The safety check: no keys in the repository or its history, dependency audit clean, row-level security tests pass.
3. The game runs at 30 rule ticks and at least 50 drawn frames a second with 200 enemies on the cheapest test phone.
4. The owner has played all 20 missions and filled the 20 forms. Star targets are re-set from them.
5. The lawyer has answered the three questions in the Game Bible.
6. Store listing: no real event, place, person or organisation is named. Screenshots come from `tools/shots.ts`.
7. The age-rating questionnaire is answered truthfully: blood yes, realistic military setting yes.
8. A signed app bundle is uploaded to internal testing first, then closed testing, then production.

## Keys
The upload key and its password never enter the repository, the chat, or any file the agent can read. The owner keeps them. The agent prepares the build; the owner signs and uploads, or sets the key in the build machine's secrets himself.
