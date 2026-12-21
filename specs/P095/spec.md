# P095 Automated playtests

## Why
Changing one number can quietly make a mission unwinnable or a level too slow. One command now says whether every mission can still be won and how the balance moved since last time.

## Stories
1. As the owner, I run one command and see whether every mission is still winnable so that I never ship a broken one.
2. As the owner, I see how mission time and level pace moved since the last saved table so that tuning stays on purpose.
3. As the builder, I see how two play styles and the card offers differ so that I know which weapons carry too much.

## Success
- One command prints a row for all 20 missions with a change from the saved table.
- A mission won under 3 times in 10, a time change over 25 percent or a pace change over 20 percent fails the command.
- The full run finishes in under 3 minutes on the builder's machine.
- The same code and seeds give the same table twice.

## Not in this phase
- No change to mission, weapon or enemy numbers.
- Not part of everyday checks; it runs at gates only.
