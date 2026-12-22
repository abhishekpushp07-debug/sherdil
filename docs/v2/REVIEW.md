# What three independent reviews of this plan found

Before this plan was handed over, reviewers who had not written it judged fresh samples of 120 pockets, three times. A pocket failed when a capable builder following AGENTS.md would be blocked, would build the wrong thing, or its check would pass without the goal being met.

| Review | Pockets | Pass | Minor | Fail |
|---|---|---|---|---|
| 1 (first draft) | 120 | 32 | 57 | 31 |
| 2 (after a full fix round) | 120 | 51 | 48 | 21 |
| 3 (after a second fix round) | 120 | 51 | 43 | 26 |

After the third review the failures it found, and pockets like them, were fixed, and the step pockets of the twenty operations were rewritten; those last fixes were not reviewed again. **Expect to repair about one card in five.** Use the repair rule (AGENTS.md rule 8, `docs/POCKET_PROTOCOL.md`); do not guess and do not skip.

## The faults that kept turning up
1. The check passes on empty or unchanged work: "every X has a Y" with no X; a command an earlier pocket already passed.
2. A test of a pure function passes while the thing is never drawn or wired into the game.
3. The goal says more than the check asserts.
4. The card leans on something built later, or by no pocket; or it gives a second rule for something an earlier pocket already built.
5. A number, a name or what must change is left to be guessed.
6. A file the steps must edit is not under Change, or the file that holds the behaviour is not under Read.
7. A SEE or WATCH criterion depends on which frames the contact sheet happens to show.

When you meet one, repair the card in the direction of the stronger check and the earlier rule, log it in `docs/REPAIRS.md`, and go on. If one phase needs more than five repairs, finish it and say so in the phase report: the owner has asked to be told.
