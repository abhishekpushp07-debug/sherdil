# P001 Open the Kit

## Why
The builder starts from a repository that is known to install, check and build, so later failures point at new work only. The owner stops paying for the builder to rediscover the rules and commands in every session.

## Stories
1. As the owner, I want the project to install and build from written steps so that any fresh session can start work.
2. As the builder, I want one short list of commands and costs so that I run only the cheapest useful check.
3. As the owner, I want scripts that refuse media files and messy commits so that the repository stays clean.

## Success
- A clean copy installs, tests and builds by following the README alone.
- Every command has a measured time written down.
- Asking for one named test runs one test.
- No picture, sound or font file exists in the source or design folders.

## Not in this phase
- No change to the game rules or to the golden file.
- No new packages and no git hooks.
