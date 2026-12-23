# What an enemy believes and does

Every enemy is in one of five states. He acts on what he saw, heard or was told, never on where the soldier really is. The rules are in `native/ai/n022`, and a test there plays every row of this table. [SENSES.md](SENSES.md) explains awareness.

| From | When | To | Reason | How the player can read it |
|---|---|---|---|---|
| Routine | awareness reaches 35 | Suspicious | HEARD or SAW | He stops what he was doing and turns towards the place. |
| Routine | awareness reaches 70 | Alert | HEARD or SAW | A shot or a long look brings his weapon up at once. |
| Suspicious | awareness reaches 70 | Alert | HEARD or SAW | The weapon comes up while he is still on his way. |
| Routine | awareness reaches 100 and he sees him | Combat | CONFIRMED | His weapon points at the soldier and follows him. |
| Suspicious | awareness reaches 100 and he sees him | Combat | CONFIRMED | The same. The soldier stayed in view for too long. |
| Alert | awareness reaches 100 and he sees him | Combat | CONFIRMED | The same. The search has found the soldier. |
| Suspicious | he has looked for 8 to 12 s and nobody is there | Routine | NOTHING_THERE | He turns away and walks back to his job. |
| Combat | he has not seen him for 1 s | Lost | LOST_SIGHT | He walks towards the place where he saw the soldier last. |
| Lost | he sees him again | Combat | SAW | He turns straight back to the soldier. |
| Lost | another 6 s pass | Alert | SLIPPED_AWAY | He stops pressing forward and begins to look around. |
| Alert | 30 to 45 s pass without a sight or a sound | Routine | GAVE_UP | The weapon comes down and he returns to work, more watchful than before. |

## What the player sees in each state

- **Routine:** he walks his beat, stands at his post, warms his hands, sleeps, talks or works.
- **Suspicious:** he stops, turns to the place, walks there with the weapon down and looks both ways.
- **Alert:** he searches with the weapon up, from the last known place to the cover around it.
- **Combat:** he faces the soldier. The fighting rules move his feet and fire his gun.
- **Lost:** he walks with the weapon up to where he saw the soldier last, even when the soldier has gone elsewhere.

## Details that the table leaves out

- A change takes one tick, and his body follows on the next one.
- A new sight or sound moves the place he goes to, and the time of a look or a search starts again. In Combat and Lost only his eyes move that place.
- The look begins when he reaches the spot. If he cannot reach it, it begins where he was stopped.
- Awareness left over from an earlier alarm never starts a new one by itself.
- A search adds 20 to the awareness he keeps, up to 30. A false alarm adds nothing.
- Time stops for a man who is far away. A sound he heard there counts when he comes near again.
