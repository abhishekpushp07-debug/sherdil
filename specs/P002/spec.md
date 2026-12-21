# P002 Specs and the constitution

## Why
The builder gets a small, exact next step and a script that rejects rule breaks, instead of rereading long documents. The owner can see what is done, blocked and checked without reading code.

## Stories
1. As the owner, I want broken house rules to fail a command so that bad code is caught without my review.
2. As the builder, I want to see only the next pocket so that each session stays small and cheap.
3. As the owner, I want a short phase report so that I know what is done and what is stuck.

## Success
- A file that breaks any house rule makes one command fail and name the line.
- The next job can be shown on screen without showing any other job.
- A job cannot be marked done before the ones above it.
- All one hundred phase plans pass one format check.

## Not in this phase
- No change to the game or its rules.
- No new packages or outside services.
- No rewriting of later phase plans to make the format check pass.
