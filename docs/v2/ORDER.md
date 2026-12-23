# Simulation tick

While the mission is playing, `step2` clears the previous events, runs the systems below in order and advances the tick once. A finished mission keeps its last events and tick.

Each line defines what a system may change. Slots marked `pending` in `src/core2/step.ts` do nothing until their rules are implemented.

1. `input` reads controls and updates movement, target and hold-fire requests.
2. `stance` updates the soldier's stance.
3. `move` updates position and facing, respecting obstacles.
4. `stamina` applies exertion and recovery.
5. `noise` records sounds that nearby foes may hear.
6. `senses` updates what each foe can see or hear.
7. `ai` chooses foe actions and updates routines.
8. `aim` updates target selection and aim, and turns the soldier to his target.
9. `fire` spends ammunition and records shots.
10. `damage` applies hits to fighters and cover.
11. `items` updates inventory and items on the ground.
12. `objectives` records mission progress.
13. `end` sets the mission outcome and emits the final event.
