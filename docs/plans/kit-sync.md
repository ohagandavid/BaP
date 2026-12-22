# kit-sync: bring BaP up to the Claude starter kit at c510794

## Goal

Bring BaP's kit files up to the starter kit at commit c510794, as the kit's `/sync-from-kit`
skill does, without losing anything BaP made its own. There is no story file: the story is the
list the owner approved (below). New kit files are copied, files only an older kit wrote are
replaced, and the two files BaP changed are merged three ways, keeping BaP's changes.

Reference copies (in folders beside the repo, named from the repo's top folder; same paths inside as BaP):

- **Target** (the kit today): `../bap-from-kit-c510794/`
- **Ancestor** (the kit at BaP's start, b523466): `../bap-from-kit-b523466/`

## Contract

There are no shared function names, ids or data shapes. The contract is which file belongs to
which task, and the four BaP changes that must survive.

### Who owns what

| File | Task | What happens to it |
| --- | --- | --- |
| `.claude/agents/unit-tester.md` | dotclaude | new: copy from the target |
| `.claude/agents/shipper.md` | dotclaude | new: copy from the target |
| `.claude/check-agents.sh` | dotclaude | new: copy from the target, executable |
| `.claude/agents/designer.md`, `doc-writer.md`, `implementer.md`, `planner.md`, `reviewer.md`, `story-writer.md`, `test-runner.md` | dotclaude | replace with the target's |
| `.claude/hooks/own-files.sh`, `.claude/hooks/commit-first.sh` | dotclaude | replace with the target's, keep the executable bit |
| `.claude/orchestra.md` | dotclaude | replace with the target's |
| `.claude/swarm-lib.sh` | dotclaude | replace with the target's |
| `.claude/skills/ship-it/SKILL.md` | dotclaude | replace with the target's |
| `.claude/kit.json` | dotclaude | `kit_commit` becomes `"c510794"`; `type` `java`, `name` `BaP`, `slug` `bap` stay |
| `swarm.sh`, `review-swarm.sh` | scripts | replace with the target's, keep the executable bit |
| `docker-test.sh` | scripts | three-way merge (below), keep the executable bit |
| `CLAUDE.md` | scripts | three-way merge (below) |

Nothing else changes: not `build.gradle.kts`, `tests/README.md`, `tests/stories/`,
`src/`, `docs/design.md`, nor any other `.claude/` file (settings, other hooks, other skills,
`orchestra.env`, `own-task.sh`).

`.claude/kit.json` after the sync:

```json
{
  "type": "java",
  "name": "BaP",
  "slug": "bap",
  "kit_commit": "c510794"
}
```

### BaP's changes that must survive

1. **docker-test.sh keeps BaP's Docker socket.** The comment "BaP runs players' code in Docker
   sandboxes ...", the `SOCK=/var/run/docker.sock DOCKER_ARGS=()` line, the `if [ -S "$SOCK" ] ...`
   block that fills `DOCKER_ARGS`, and `"${DOCKER_ARGS[@]}"` in the `docker run` line all stay.
2. **docker-test.sh takes the kit's two changes.** The `CMD=(...)` line moves up to just after
   `cd "$(dirname "$0")"`, followed by the kit's comment and its
   `if [ "${CMD[0]}" = ./gradlew ] && [ -f .claude/check-agents.sh ]; then bash .claude/check-agents.sh || exit 1; fi`
   block, before the `PW=` line (so it runs before anything is pulled). The old `CMD=` line
   lower down goes.
3. **CLAUDE.md keeps BaP's `OfficePage`** in section 5 ("such as `OfficePage`"), where the kit
   writes `CounterPage`. Any other line where BaP differs from the ancestor also stays.
4. **CLAUDE.md takes the kit's new lines**: the "Who does each step" paragraph with `unit-tester`
   and `shipper` and the sentence on the orchestra's model table and `.claude/check-agents.sh`,
   the `unit-tester` and `shipper` entries of section 7, and any other line the kit changed
   since the ancestor.

The owner reports that both merges have no conflicts: every line BaP changed is one the kit
left alone, and the other way round.

## Tasks

### dotclaude: Bring .claude/ up to kit c510794 (done in the main session)

Claude Code refuses a headless worker's writes under `.claude/`, so the main session does this
one itself, after claiming it (`.claude/own-task.sh docs/plans/kit-sync.json dotclaude`).
Copy the three new files and replace the twelve older ones from the target, as in the table;
keep executable bits on the hooks and on `check-agents.sh`; set `kit_commit` to `c510794`.
Check: `bash .claude/check-agents.sh` prints "Agents: N checked against .claude/orchestra.md
..." and exits 0, and `git diff --stat main -- .claude/` lists only the files in the table.

- Owns: `.claude/`
- Reads: the target's `.claude/` files named in the table, `.claude/kit.json`
- Makes pass: the approved list's items on `.claude/`.

### scripts: Bring the swarm scripts, docker-test.sh and CLAUDE.md up to kit c510794

A headless worker. Replaces `swarm.sh` and `review-swarm.sh` with the target's, and merges
`docker-test.sh` and `CLAUDE.md` three ways (ancestor b523466, BaP, target c510794), keeping
the four changes in the contract. Checks with `./docker-test.sh`, which runs
`.claude/check-agents.sh` only when that file exists, so it works before or after dotclaude.

- Owns: `swarm.sh`, `review-swarm.sh`, `docker-test.sh`, `CLAUDE.md`
- Reads: the target's and the ancestor's `docker-test.sh` and `CLAUDE.md`, BaP's own two
- Makes pass: the approved list's items on the scripts, docker-test.sh and CLAUDE.md.

Neither task waits on the other (`after` is empty for both).

## Risks

- **Executable bits.** A copy by Write or Edit loses no bit on a file that exists, but a new file
  (`.claude/check-agents.sh`) is made without one; `docker-test.sh` calls it with `bash`, so it
  works either way, but give it `chmod +x` to match the kit. Check with `git diff --summary`
  that no mode changes on the hooks, `swarm.sh`, `review-swarm.sh` or `docker-test.sh`.
- **check-agents.sh fails the run once both are in** if the agents and the orchestra's table
  disagree. Both come from the same kit commit, so they should agree; if a BaP agent was edited
  by hand later, the script names the two files to change together.
- **Models in the new agents.** The kit's agents name full model ids, and the new
  `swarm-lib.sh` takes `WORKER_MODEL`, `REVIEW_MODEL` and `BEST_OF_MODELS` from them
  (`agent_model`) unless `.claude/orchestra.env` or the environment sets them. If BaP's
  `orchestra.env` sets them, it wins; check that is still what the owner wants.
- **The swarm runs its own old copy.** `review-swarm.sh` in the main session's worktree is the
  old one until scripts merges; the new `swarm-lib.sh` is a superset of the old (it only adds
  `agent_model`, used inside itself), so either order works.
- **CLAUDE.md drift.** If BaP's CLAUDE.md differs from the ancestor anywhere besides
  `OfficePage`, the worker keeps that too; the reviewer should check `git diff main -- CLAUDE.md`
  shows only kit lines coming in and no BaP line going out.
