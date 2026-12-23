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
- Two men on alert within 20 m of each other search as a pair. One leads. The other walks backwards 3 m behind him and watches the way they came. They share one search time and end together.
- Whoever loses his partner searches alone. After a death, a surrender or a fight he begins again with the full time.
- Men who are not a pair share the places: nobody looks where another man looks now, and nobody walks into a man who is there already.
- A searcher who wants to walk where another one walks lets him go ahead. Whoever stops for that stands for half a second, so nobody steps to and fro.
- A sound that goes on where he already looks keeps him looking. He moves on when it has been quiet for 1.5 s.
- A sleeper sees nothing and hears half as far. After he wakes he lies there for 1.5 s more.
- To see all the jobs at once, open the scenario `camp()` in `native/ai/n022`. It brings its duties with it.
- Time stops for a man who is far away. A sound he heard there counts when he comes near again.

## When a squad loses its nerve

Morale belongs to a squad and starts at 100. These rules are in `native/ai/n026`, and a test there plays every row. A man here is Fighting in any state above, or he is Fleeing, Surrendered, Tied or Gone.

|Move | From | When | To | How the player can read it|
|---|---|---|---|---|
|morale-30 | Fighting | morale falls to 30, and he is in the weaker half | Fleeing | He lowers his weapon, turns away and runs for the nearest way out away from where he believes the soldier is. |
|morale-15 | Fighting | morale falls to 15; whoever is in the open, within 20 m of the soldier and sees him gives up, and the rest run | Fleeing or Surrendered | Near men who see him drop their weapons and stand with their hands up. Far men, and those who have not noticed him, turn and run. |
|reach-exit | Fleeing | he comes within 1 m of a way out | Gone | He runs off the field at an exit and does not come back. |
|tie | Surrendered | the soldier holds the button for 2 s within reach of him | Tied | His hands are bound and he stays where he is. The soldier no longer aims at him. |
|rearm | Surrendered | for 40 s the soldier is farther than 15 m away or does not see him, and his weapon still lies there | Fighting | His weapon is gone from the ground, and he stands armed and fights again. |

A running man also gives up, if his squad is broken or he finds no way out, once he is near the soldier in the open and sees him. He looks where he runs, so he sees only a soldier who stands in his way. If he finds no way out, he turns towards the place where he believes the soldier is. A Bhaari never gives up. He only runs.

A mission can also call a man off at any morale. He runs for the way out it names first, then for the others, and his leaving costs his squad no morale.
