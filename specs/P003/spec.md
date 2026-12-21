# P003 Type contracts

## Why
Every shape the game uses says what it means and refuses wrong values before the game even runs. This stops the cheaper builder from spending tries on mistakes the compiler can catch for free.

## Stories
1. As the builder, I want a missed case to fail the type check so that new content cannot be half added.
2. As the builder, I want data tables to be read only so that no code can change game numbers by accident.
3. As the builder, I want each shape explained where it is defined so that I need not read other files.

## Success
- Every shared shape has a one-line explanation.
- A wrong or missing value in the listed examples stops the build.
- Game data cannot be altered while the game runs.
- All twenty missions replay exactly as before.

## Not in this phase
- No change to any game number or behaviour.
- No special unit types for seconds or pixels.
- No new packages.
