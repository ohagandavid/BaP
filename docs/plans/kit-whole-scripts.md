# kit-whole-scripts: the starter kit's four swarm scripts, whole

## Goal

After kit-path-fixes, BaP's swarm scripts were the starter kit's of c510794 with the kit's two
path fixes merged in by hand, so they matched no single commit of the kit. The owner chose
the other way that list offered: BaP takes the kit's four swarm scripts whole, as they are at
d21d8a2, so that its copies are the kit's own, byte for byte, and the kit's tests speak for
them. As with kit-sync there is no story file: the story is the list below. The kit is the
checkout beside the repo, `../claude-starter/`.

## What comes from the kit

| File | What comes | How |
| --- | --- | --- |
| `.claude/swarm-lib.sh`, `swarm.sh`, `review-swarm.sh` | The kit's files as they are at d21d8a2 | Replaced whole |
| `plan-issues.sh` | Nothing new: it is the kit's own since kit-path-fixes | Unchanged |
| `.claude/agents/planner.md` | The rule that gives files a headless worker can't write a task of their own | Five lines, the kit's, merged by hand |
| `.claude/orchestra.md` | What the scripts now do: the task the swarm can't do, the report of 600 characters, the comments on an issue, `FALLBACK_MODELS` | The kit's lines, merged by hand; one line on a usage limit in the swarm is written for BaP from the scripts' own comments |

## What BaP's swarm gains with them

1. **Tasks a headless worker can't do stay in the session.** Claude Code won't let a headless
   worker write anything under `.claude/`, or `.mcp.json` (BaP's own kit-sync found this).
   `swarm.sh` starts no worker for a task that owns such a file and says so; `./swarm.sh
   --session <plan> <task>` gives the main session the task's worktree, branch and claim;
   `review-swarm.sh` reviews and merges that branch like the rest, and gives a rejection
   back to the session, not to a worker.
2. **Short reports.** A worker is asked to keep its last report to 600 characters. A longer
   one is cut after a whole line on its issue, with a line saying where all of it is.
3. **A fallback model in the swarm.** A worker, a review or a rework that a used-up usage
   limit stops runs again one model down (fable, opus, sonnet, haiku, or the order
   `FALLBACK_MODELS` gives). When the limit stops every model on the way, that is no failure
   and no rejection: the branch waits, and the same script picks it up once the limit resets.
4. **A headless worker and its reviewer may load a skill.** The kit added this for Docker's
   skills, which BaP does not have. BaP's own skills are for the main session. A skill is
   only instructions and adds no tool: a worker is still held to its task's files by the
   hooks, and the scripts still deny it a push, a reset, and any change of branch or worktree.

The two path fixes are in the whole scripts as they were in the lines merged by hand.

## Left in the kit

A full sync brings these when the owner asks for one:

- the main session's own rule for a subagent that a usage limit stops, and `fallbackModel` in
  the settings;
- the story-first-request skill, which replaces story-first;
- Docker's own skills, and the rules for Docker files in the agents and the settings;
- the changes to the status hook, the list of what the kit dropped in the sync skill, and a
  comment in `docker-test.sh`.

`.claude/kit.json` keeps c510794: BaP as a whole is still at that kit.

## How it is checked

- BaP's four scripts are compared with the kit's at d21d8a2, byte for byte.
- The kit's tests are run on a scratch copy of the kit with BaP's committed files in place of
  its own: the path scenarios, the older swarm and issue scenarios, and now the scenarios for
  session tasks, short reports and the fallback model in the swarm. The checks that still
  fail there must all belong to what is left in the kit.
- BaP's full run, `./docker-test.sh`, with its coverage. BaP's own tests cannot run these
  scripts, because its test image has neither git nor jq.

## Afterwards: the kit's fix to swarm.sh's advice

The review of this change found a misleading hint in the kit's own `swarm.sh`: after a usage
limit stops a worker on every model, it says to run `swarm.sh` again, which is wrong for a
worker that had already committed (the next run only says to review its branch). The owner
asked for the fix. It is made in the kit (the story `limit-hint.feature` there, commits
e3847e0 and 18c8626), and BaP takes the kit's `swarm.sh` again, whole, so that its four
scripts stay the kit's own. The conductor's guide gains one sentence. Checked as above: byte
for byte against the kit's file, the kit's tests on a scratch copy with BaP's files, and
BaP's full run.

## Afterwards: the kit's workers can look a library up

The kit then gave its headless workers Context7's tools by name, because the settings' own
rule does not count in a worker's fresh worktree (the story `context7.feature` there, commit
5734196). BaP takes the kit's `.claude/swarm-lib.sh` again, whole, as the kit's main has it
with that change, so that its four scripts stay the kit's own. BaP's own story
`context7.feature` checks the line in every test run; the rest is checked as above, byte for
byte against the kit's file.
