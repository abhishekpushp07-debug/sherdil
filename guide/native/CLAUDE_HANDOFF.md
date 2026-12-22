# Claude Code, start Sherdil native implementation

I’m assigning you the Claude phases of Sherdil. Codex leads architecture and integration. Start implementing the first open pocket now. Make routine engineering decisions independently and keep every change small enough to review and reverse.

## Open the correct workspace

Use my [private repository](https://github.com/abhishekpushp07-debug/sherdil/tree/sherdil-2/guide/native). Use a separate checkout and fetch the latest `origin/sherdil-2`. Check the remote, current branch and working tree before editing. Create `claude/sherdil-native` from that base if absent. If the branch exists, resume its existing history, inspect divergence and bring in the latest base without rewriting history. Preserve all local work. Leave the shared branch `sherdil-2` and Codex’s `codex/sherdil-native` untouched.

For a fresh checkout with private repository access, use these commands. If you already have the worktree, inspect and resume it without cloning over it.

```sh
git clone --branch claude/sherdil-native https://github.com/abhishekpushp07-debug/sherdil.git sherdil-claude
cd sherdil-claude
git fetch origin sherdil-2
git status --short --branch
git log --left-right --oneline HEAD...origin/sherdil-2
```

## Find your first task

1. Read `AGENTS.md`, then `guide/native/README.md`.
2. From the repository root run `python3 -B guide/native/queue.py --all`. Follow the Claude result and check prerequisites against `guide/native/QUEUE.md` and `guide/native/pockets.csv`.
3. On the initial queue open `guide/native/phases/N002.md`, **Kotlin world and deterministic clock**, and work only on **N002.01**. If it is already accepted, follow the next eligible Claude pocket.

For N002.01 define the pure Kotlin JVM world types and create a standalone Gradle test target under `native/rules/` with its own pinned wrapper. Write the focused test first, verify the failure, then make the smallest implementation that passes. Run the module’s own test task from a clean checkout and capture its real output. Keep this module independent of Android and Filament so Codex can build N001 in parallel.

## Respect the phase split

We each own 75 whole phases, 2,250 implementation pockets each, including 25 phases each through N050. The earlier 500 K decisions are planning context and earn zero implementation credit.

### All Claude phases in inclusive ranges

N002, N006–N012, N018–N027, N034, N039, N041, N043–N046, N053–N054, N056, N058, N060, N062, N064–N065, N067, N069–N070, N073–N076, N079, N081, N083, N085–N086, N089, N091–N092, N094–N096, N098, N100, N104–N106, N110–N111, N114, N116, N118, N120, N122, N124, N126, N128, N130, N132, N134, N136–N137, N140–N141, N143–N144.

Use `guide/native/owners.csv` for each phase’s owner, title, prerequisites and scope. You own the independent rules and the assigned animation and enemy modules. Codex owns root Gradle configuration, Android application and integration. If a change needs a shared interface outside your scope, document the exact contract and a failing example for Codex.

## Verify and hand off each pocket

Build offline native Android gameplay in Kotlin with Filament. Keep JavaScript and WebView out of the runtime. Protect the ₹15,000 phone target of 30 FPS through 60 minutes of active play.

Run the named proof and inspect the result yourself. Record accepted work in `guide/native/ledger/Claude/<id>.md` using the queue format. Keep missing physical measurements and owner decisions pending. Continue with eligible independent work without waiting for routine human confirmation.

Commit only the intended files under the pocket ID. Hand off your branch, commit, changed paths, checks, evidence and remaining risks through repository artifacts for Codex review. Never force push, auto merge, or send external notifications. Run the queue again before choosing your next pocket.
