# Sherdil 2 · The expedition

**First playable promise.** Arrive at Chowki 7 in the last light. Read the slope, choose a way to the armoury and hear someone moving inside. Decide whether to stay quiet. When the flare lights the ridge it also lights you. The people visible on that ridge must still exist when darkness returns. Survive the night, recover the voice on the radio and climb to the roof to answer the valley below.

This is the proposed experience for an original, offline, third-person game. A connected 20-operation journey and a separate solo survival mode share its movement, perception and terrain. The player controls sight, positioning, equipment and permission to fire. One of the first reviews will compare two ways through the same opening without taking a single optional supply.

## Five planning phases

Each row in the linked plans makes one decision, explains its consequence and specifies a future check. The 125 planning decisions are separate from the 2,500 implementation and review pockets. They award no gameplay points.

| Phase | Question | Decisions |
|---|---|---:|
| [1A · A light above Phoolghati](1A.md) | Why would I cross the snow? | 25 |
| [1B · The journey](1B.md) | What ties the village, lake, bridge and summit together? | 25 |
| [1C · The men the flare revealed](1C.md) | How did they find me and where did they go? | 25 |
| [1D · The soldier under your thumbs](1D.md) | Can I feel weight, direction, distance and danger? | 25 |
| [1E · What would earn a second expedition?](1E.md) | What evidence would make this worth playing again? | 25 |

## Integration decisions

* The [guide](../v2/PLAN2.md) supplies the initial contracts and data. Where a design proposal changes a contract, record and verify the change at the named S pocket. Keep the old release usable for comparison.
* S018 starts with a flat test yard. Before validating the playable ascent, give movement, line of sight and rendering the same elevation information. A rooftop cannot be reached from the room below by matching horizontal coordinates.
* S021 separates the ongoing encounter from step progress. Treat the first probe and the preparation timeout as two possible triggers of the same event. For the west gap, use the S021 timed collapse for the slice. Reconcile S065's earlier wording before campaign integration so the map and collision never disagree.
* The six-second opening camera return in 1A includes the stricter clip timing. Later S096 timing takes precedence for that revision. Manual input cancels the turn throughout.
* S022 is the first full play review. Keep the owner verdict and physical evidence pending until provided. Independent work may proceed without representing that review as passed.
* The [90-factor scorecard](../v2/SCORECARD.md) and the [80 experience criteria](../QUALITY.md) measure different things. See 1E for the higher coverage target and independent judgement required for release.

## Implementation path

[Tools and evidence](../../specs/S001/tasks.md) → [simulation](../../specs/S002/tasks.md) → [movement](../../specs/S003/tasks.md) → [visibility](../../specs/S004/tasks.md) → [character perception](../../specs/S011/tasks.md) → [3D field](../../specs/S018/tasks.md) → [Pehli Raat](../../specs/S021/tasks.md) → [first play review](../../specs/S022/tasks.md).

This path highlights dependencies. The complete sequence remains in the [100-phase plan](../v2/PLAN2.md).
