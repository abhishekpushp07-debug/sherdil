# Conventions

## Git hooks

There are no active Git hooks. Each pocket runs its own check, so hooks would repeat that work.

## Editor

Use spaces for horizontal whitespace, with two spaces per indentation level. Save files as UTF-8 with LF line endings and a final newline.

## Commit messages

Start the subject with the pocket ID and a short title. Keep the subject to 72 characters or fewer.

`P014.07: Hit-test buttons`

Use `node tools/commit-check.ts` to check the latest commit, or pass a quoted subject to check it directly.
