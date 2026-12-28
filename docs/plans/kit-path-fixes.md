# kit-path-fixes: two path fixes from the Claude starter kit

## Goal

BaP's swarm scripts are the starter kit's as of c510794. Since then the kit has learned two
ways of keeping a machine's folders off GitHub, both after BaP's own kit-sync plan named
folders of the machine in issues #1 and #2. This brings both into BaP, and nothing else of
the kit's newer work. As with kit-sync there is no story file: the story is the list below,
for the owner's OK. The kit is the checkout beside the repo, `../claude-starter/`, at d21d8a2.

## What BaP gains

1. **The plan check.** `swarm.sh`, `review-swarm.sh` and `plan-issues.sh` stop on a plan that
   names a file by an absolute path (one that starts with `/`, with `~` or with a drive
   letter), or whose words or spec name the folder the repo sits in or the home folder. They
   say which path it is, where the plan has it and how to write it. No worker starts and
   nothing is posted.
2. **What is posted.** A plan is named from the repo's top folder, however it is handed to a
   script. Issue titles and bodies, comments, and the reviewer's words in a merge commit are
   rewritten before they leave the machine: the repo's own folder is dropped from a path, the
   folder the repo sits in becomes `../` and the home folder `~/`. The terminal and
   `tests/out/swarm/` keep the full paths. A comment that cannot be rewritten is not posted.

## Taken from the kit

| File | What comes | How |
| --- | --- | --- |
| `.claude/swarm-lib.sh` | The plan's name from the top folder, the check, the list of this machine's folders, the rewrite, and comments sent through it | The kit's own lines, merged by hand into BaP's copy |
| `plan-issues.sh` | Titles and bodies sent through the rewrite | The kit's file, whole: the fix is its only change since c510794 |
| `review-swarm.sh` | The reviewer's words in a merge commit sent through the rewrite | One line and its comment, merged by hand |
| `.claude/agents/planner.md` | The rule on how a plan names files | Six lines, merged by hand |
| `.claude/orchestra.md` | What the scripts post, in "GitHub issues" | Five lines, merged by hand |
| `CLAUDE.md` | BaP's own "Relative paths only" rule says what the scripts now do | BaP's wording kept, two sentences added |
| `docs/design.md` | The same, in "Nothing says where the repo sits" | Two sentences; the document is rebuilt |

## Left in the kit

A full sync brings these when the owner asks for one:

- tasks the main session does itself (`swarm.sh --session`), and workers' reports cut to 600
  characters;
- the fallback model when a usage limit is used up;
- the story-first-request skill, which replaces story-first;
- Docker's own skills;
- the changes to the status hook, the settings and the agents' files that go with those.

`.claude/kit.json` keeps c510794: BaP as a whole is still at that kit.

## How it is checked

- **Before anything in BaP changed**, on a scratch copy of the kit with BaP's scripts plus the
  two fixes in place of the kit's own: the kit's tests for its ten path scenarios pass (78
  checks), and so do its older swarm and issue scenarios (119 checks). The checks that fail
  there all belong to the work left in the kit.
- **After the merge by hand**: the same run again, against the files as committed.
- **BaP's full run**, `./docker-test.sh`, with its coverage. BaP's own tests cannot run these
  scripts, because its test image has neither git nor jq; the relative-paths story reads the
  new lines like every other file of the repo.

## Risk

Until the next full sync, BaP's three scripts match no single commit of the kit: they are the
kit's of c510794 with the two fixes. A full sync replaces them with the kit's own.

**Afterwards.** The owner then chose to take the kit's four swarm scripts whole, which ended
that risk: `kit-whole-scripts.md` has what came with them.
