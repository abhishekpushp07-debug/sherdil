# P084 Server: project and schema

## Why
A real server project lets later phases add cloud save and record boards. Setting it up carefully means the app carries only a public key and the owner knows what was done.

## Stories
1. As the owner, I set up the project with short Hinglish steps so that I can do it without help.
2. As the owner, I want only the public key in the app and no secret in the repository so that nobody can take over the data.
3. As the builder, I can check the real project with one command so that later phases start on solid ground.

## Success
- The real project holds all tables and 21 mission limits.
- A check script signs in, reads public data and is refused direct score writes.
- A scan of the repository finds no secret key.
- All local server tests pass.

## Not in this phase
- Any sign-in or server call from the game itself; that starts in phase 85.
- Paid plans or a custom domain.
