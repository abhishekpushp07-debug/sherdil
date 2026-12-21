# P006 Data validation

## Why
Game numbers and words live in big tables where one typo can break a mission. This phase makes the computer find such typos in seconds, so the owner never pays to debug them on a phone.

## Stories
1. As the owner, I want a wrong number in a table to fail a check so that players never meet it.
2. As the owner, I want game text checked for missing languages and real names so that nothing embarrassing ships.
3. As a builder, I want one command for all data checks so that I know when to stop.

## Success
- One command checks every data table and design file and ends cleanly on the current data.
- A deliberately broken value is reported with the table and item it came from.
- A missing translation or a listed real name is reported.
- Asking which checks to run after a data change includes the data check.

## Not in this phase
- Do not change any mission, weapon or enemy number.
- Do not add a schema library or any other dependency.
