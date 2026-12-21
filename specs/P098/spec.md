# P098 Safety check

## Why
Before strangers install the game, nothing secret may sit in the repository and nothing unsafe may ship. This protects the owner's accounts, the players' rows and the record boards.

## Stories
1. As the owner, I want no key in the code or its history so that nobody can take over my accounts.
2. As a player, I want my save and rows closed to others so that nobody reads or changes them.
3. As a player, I want impossible scores refused so that the boards mean something.

## Success
- The secret scan finds nothing in the tree, and every leaked key in history is replaced.
- Two test players on the real project cannot read or change each other's private rows.
- Calls above the per-minute limit are refused for all three functions.
- No denied name appears in code, design files or store text.
- docs/SECURITY.md records each check and each remaining risk.

## Not in this phase
- No new online features or sign-in methods.
- No rewriting of git history without the owner's yes.
