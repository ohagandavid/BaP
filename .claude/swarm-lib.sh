# Shared by swarm.sh and review-swarm.sh (sourced, not run). Needs bash 4.3+, git, jq and
# Claude Code (claude). HERE is the top of the worktree the script was started in.

die() { echo "$*" >&2; exit 2; }
command -v jq >/dev/null || die "jq is needed (apt install jq)."

# The model an agent's file names (its front matter's model:), or the fallback when the file
# or the line is missing.
agent_model() {
  local m
  m=$(awk 'NR == 1 && $0 != "---" { exit } NR > 1 && /^---$/ { exit } /^model:/ { sub(/^model:[ \t]*/, ""); sub(/[ \t\r]+$/, ""); print; exit }' "$HERE/.claude/agents/$1.md" 2>/dev/null)
  printf '%s' "${m:-$2}"
}

# Settings: the environment wins over .claude/orchestra.env, which wins over these defaults.
swarm_settings() {
  local line key
  if [ -f "$HERE/.claude/orchestra.env" ]; then
    while IFS= read -r line; do
      case $line in ''|'#'*) continue ;; esac
      key=${line%%=*}
      [ -n "${!key+x}" ] || eval "$line"
    done < "$HERE/.claude/orchestra.env"
  fi
  : "${TEST_CMD:=./run-tests.sh}" "${QUICK_TEST_CMD:=$TEST_CMD}" "${WORKER_BASH:=}"
  # The models follow the agents' files (and so the orchestra's table, which check-agents.sh
  # holds to them): a worker is an implementer, the reviewer the reviewer, and a race puts the
  # implementer's model against the planner's.
  : "${WORKER_MODEL:=$(agent_model implementer sonnet)}" "${REVIEW_MODEL:=$(agent_model reviewer opus)}"
  : "${BEST_OF_MODELS:=$(agent_model implementer sonnet) $(agent_model planner opus)}"
  : "${MAX_PARALLEL:=3}" "${MAX_TURNS:=15}" "${MAX_REVIEWS:=2}" "${CLAUDE:=claude}" "${GH:=gh}"
  OUT=$HERE/tests/out/swarm
}
swarm_settings

swarm_load_plan() {
  PLAN=$1
  [ -f "$PLAN" ] || die "No plan at $PLAN (the planner writes docs/plans/<task>.json)."
  # From here on the plan is named from the project's top folder, however it was given: its
  # name goes into issues, comments and workers' briefs, and a full path would say where the
  # project sits on this machine.
  PLAN=$(realpath -m --relative-to="$HERE" "$PLAN" 2>/dev/null) && [ -n "$PLAN" ] || PLAN=${1#"$HERE"/}
  jq -e '.tasks | type == "array" and length > 0' "$PLAN" >/dev/null 2>&1 || die "$PLAN has no tasks."
  jq -e '[.tasks[].id] | length == (unique | length)' "$PLAN" >/dev/null || die "$PLAN has two tasks with one id."
  SPEC=$(jq -r '.spec // empty' "$PLAN")
  MACHINE_FOLDERS=$(machine_folders)
  plan_paths
}

# A plan is committed, and plan-issues.sh publishes it, so it never says where things sit on
# this machine. Refused here, before a worker starts or anything is posted: a file named by an
# absolute path (/..., ~... or a drive letter), and any word, in the plan or in its spec, of
# the folder this project sits in or of the user's home folder.
PLAN_PATHS_HOW="A plan is committed and can be published as issues, so it never says where things sit on this machine. Write a path from the project's top folder (docs/plans/<task>.md), or as ../<folder>/ for a folder beside the project."
# jq, for a folder $d of this machine. A folder counts only as a whole name: /srv/shop is not
# /srv/shopping or /srv/shop.old, and ../shop/x is a relative path even when the folder is
# /shop; a full stop that ends a sentence ends the name too.
#   names($d): does this string name the folder, or something in it?
#   rewrite($d; $slash; $bare): the string with the folder taken out of every path
#     ($slash in its place) and, where no path follows it, $bare in its place.
MACHINE_JQ='def whole($before; $after): ($before | test("[A-Za-z0-9._~-]$") | not)
    and ($after | test("^([A-Za-z0-9_-]|[.]+[A-Za-z0-9_-])") | not);
  def names($d): split($d) as $p | any(range(1; $p | length); whole($p[. - 1]; $p[.]));
  def rewrite($d; $slash; $bare): split($d) as $p
    | reduce range(1; $p | length) as $i ($p[0] // "";
        if whole(.; $p[$i]) | not then . + $d + $p[$i]
        elif $p[$i] | test("^/[A-Za-z0-9._~-]") then . + $slash + $p[$i][1:]
        elif $p[$i] | startswith("/") then . + $bare + $p[$i][1:]
        else . + $bare + $p[$i] end);'

# The folders of this machine that a plan may not name and that nothing posted may show, one
# a line, the longest first: the folder, what it is, and what stands for it in a post when no
# path follows it and when one does. They are the project's own folder, the folder it sits in
# (its worktrees sit there too) and the user's home, each also by its other name when a link
# leads to it. swarm_load_plan keeps the list in MACHINE_FOLDERS (emptied here, so that a
# variable of that name in the environment is never taken for it).
MACHINE_FOLDERS=
machine_folders() {
  local main came inside
  main=$(cd "$(git rev-parse --git-common-dir 2>/dev/null)/.." 2>/dev/null && pwd -P) || main=$HERE
  # The scripts cd to HERE, git's name for the top folder, before they read this file; cd
  # left the name the session came in by in OLDPWD.
  came=${OLDPWD:-}
  if [ -n "$came" ] && [ "$(git -C "$came" rev-parse --show-toplevel 2>/dev/null)" = "$HERE" ]; then
    inside=$(git -C "$came" rev-parse --show-prefix); inside=${inside%/}
    came=${came%"${inside:+/$inside}"}
  else
    came=
  fi
  {
    printf '%s\tthis project'"'"'s folder\t./\t\n' "$HERE" ${came:+"$came"}
    printf '%s\tthe folder this project sits in\t../\t../\n' "$(dirname "$main")" ${came:+"$(dirname "$came")"}
    printf '%s\tthe folder this worktree sits in\t../\t../\n' "$(dirname "$HERE")"
    [ -z "${HOME:-}" ] || printf '%s\tyour home folder\t~/\t~/\n' "$HOME" "$(cd "$HOME" 2>/dev/null && pwd -P)"
  } | awk -F'\t' -v OFS='\t' '{ sub(/\/+$/, "", $1) }
      # not the root: every absolute path is in it, and so is the // of every URL
      $1 != "" && !seen[$1]++ { print length($1), $0 }' | sort -t "$(printf '\t')" -k1,1nr -s | cut -f2-
}

plan_paths() {
  local bad dir what where
  bad=$(jq -r '
    def machine: type == "string" and test("^(/|~|[A-Za-z]:)");
    def list: if type == "array" then .[] else . end;
    [ (.spec | select(machine) | "\"\(.)\" (the spec)"),
      (.contract // [] | list | select(machine) | "\"\(.)\" (the contract)"),
      (.tasks[] | .id as $id | ("owns", "reads") as $k | .[$k] // [] | list | select(machine)
        | "\"\(.)\" (task \"\($id)\", \($k))")
    ] | join(", ")' "$PLAN")
  [ -z "$bad" ] || die "$PLAN names a file by an absolute path: $bad.
$PLAN_PATHS_HOW"
  while IFS=$'\t' read -r dir what _; do
    [ -n "$dir" ] || continue
    where=$(jq -r --arg d "$dir" "$MACHINE_JQ"'
      first(paths(type == "string") as $p | select(getpath($p) | names($d))
        | if $p[0] == "tasks" and ($p | length) > 2 then "the \($p[2]) of task \"\(getpath($p[:2]).id)\""
          else ($p | map(tostring) | join(".")) end)' "$PLAN")
    [ -z "$where" ] || die "$PLAN names a folder of this machine: $dir ($what), in $where.
$PLAN_PATHS_HOW"
    [ -f "$SPEC" ] || continue
    where=$(jq -nRr --arg d "$dir" "$MACHINE_JQ"' first(inputs | select(names($d)) | input_line_number)' "$SPEC")
    [ -z "$where" ] || die "$SPEC, the spec of $PLAN, names a folder of this machine: $dir ($what), in line $where.
$PLAN_PATHS_HOW"
  done <<< "$MACHINE_FOLDERS"
}

# for_github: standard input as it may go to GitHub, in an issue, a comment or a merge commit.
# Those quote words the scripts did not write (a worker's report, a reviewer's reasons, the
# last lines of a test run), and any of them can name a folder of this machine. The project's
# own folder is dropped from a path (js/board.js), the folder the project sits in becomes ../
# and the user's home ~/. Only what leaves the machine is rewritten: the terminal and
# tests/out/swarm/ keep the full paths.
for_github() {
  : "${MACHINE_FOLDERS:=$(machine_folders)}"
  jq -Rsj --arg folders "$MACHINE_FOLDERS" "$MACHINE_JQ"'
    reduce ($folders | split("\n")[] | select(. != "") | split("\t")) as $f (.; rewrite($f[0]; $f[3] // ""; $f[2]))'
}
plan_ids() { jq -r '.tasks[].id' "$PLAN"; }
plan_has() { jq -e --arg id "$1" 'any(.tasks[]; .id == $id)' "$PLAN" >/dev/null; }
plan_task() { jq -r --arg id "$1" ".tasks[] | select(.id == \$id) | $2" "$PLAN"; }
contract_files() { jq -r '.contract // [] | .[]' "$PLAN"; }

# A task has merged when its merge commit is on the current branch.
task_merged() { git log --format=%s HEAD | grep -qxF "Swarm merge: $1"; }

# Holds the worker in a worktree to its task: the ownership hook reads the claim.
claim_task() { (cd "$1" && .claude/own-task.sh "$PLAN" "$2" >/dev/null); }

# Worktrees sit beside this one: ../<this folder>-swarm-<name>.
worktree_for() { echo "$(dirname "$HERE")/$(basename "$HERE")-swarm-$1"; }

# Does a path belong to the task? An owned path ending in / owns everything under it.
owns_path() {
  local id=$1 path=$2 o
  while IFS= read -r o; do
    [ -n "$o" ] || continue
    if [ "$path" = "$o" ] || { [ "${o%/}" != "$o" ] && [ "${path#"$o"}" != "$path" ]; }; then return 0; fi
  done < <(plan_task "$id" '.owns // [] | .[]')
  return 1
}

# The worker's whole brief: the task, its files, the spec with the contract, and the rules
# (the implementer agent's own instructions, so the two never drift apart).
task_prompt() {
  local id=$1
  printf 'Your task, "%s" (id %s), from the plan %s:\n\n%s\n\n' \
    "$(plan_task "$id" '.title // .id')" "$id" "$PLAN" "$(plan_task "$id" '.prompt')"
  printf 'Files you own (change only these): %s\n' "$(plan_task "$id" '.owns // [] | join(", ")')"
  printf 'Files to read first: %s\n' "$(plan_task "$id" '.reads // [] | join(", ")')"
  printf 'Read-only contract: %s\n' "$(jq -r '.contract // [] | join(", ")' "$PLAN")"
  [ -n "$SPEC" ] && printf 'Spec: %s\n' "$SPEC"
  printf '\nTest while working with: %s (narrow it to your story where it allows), and %s before you finish.\n' "$QUICK_TEST_CMD" "$QUICK_TEST_CMD"
  printf 'Commit your work before you finish (git add <your files> && git commit -m "...").\n'
}

# Runs one headless worker in the current directory and prints Claude Code's JSON result.
#   run_worker <model> <prompt>
run_worker() {
  local model=$1 prompt=$2 rules
  rules=$(awk 'f > 1; /^---$/ { f++ }' "$HERE/.claude/agents/implementer.md" 2>/dev/null)
  # git restore, git rm and rm undo a stray change, and git merge brings in the task branch
  # after a conflict: the commit guard and review-swarm.sh ask a worker for exactly these.
  local tools="Read,Glob,Grep,Edit,Write,Bash(git add:*),Bash(git commit:*),Bash(git status:*),Bash(git diff:*),Bash(git log:*),Bash(git restore:*),Bash(git rm:*),Bash(rm:*),Bash(git merge:*)"
  [ -n "$WORKER_BASH" ] && tools+=",$WORKER_BASH"
  "$CLAUDE" -p "$prompt" --model "$model" --max-turns "$MAX_TURNS" --output-format json \
    --append-system-prompt "$rules" \
    --allowedTools "$tools" \
    --disallowedTools "Bash(git push:*),Bash(git reset:*),Bash(git branch -D:*),Bash(git worktree:*),Bash(git checkout:*),Bash(git switch:*)"
}

# done: the worker committed and said DONE; stopped: it ran out of turns or said STOPPED;
# failed: no commit, or Claude Code itself failed.
worker_status() {
  local name=$1 base=$2 f=$OUT/$1.json ahead
  ahead=$(git rev-list --count "$base..swarm/$name" 2>/dev/null || echo 0)
  if ! jq -e . "$f" >/dev/null 2>&1; then echo failed; return; fi
  if [ "$(jq -r '.subtype // ""' "$f")" = error_max_turns ] || jq -r '.result // ""' "$f" | grep -q '^STOPPED'; then
    echo stopped
  elif [ "$ahead" -gt 0 ] && [ "$(jq -r '.is_error // false' "$f")" = false ]; then
    echo done
  else
    echo failed
  fi
}

# GitHub issues, only for a plan the owner published with plan-issues.sh.
issues_repo() { jq -r '.issues.repo // empty' "$PLAN"; }
issue_of() { [ -n "$(issues_repo)" ] && plan_task "$1" '.issue // empty'; }
# post_issue <task-id> <text>: comments on the task's issue, with the folders of this machine
# taken out of the text (for_github); a failure is one line, never fatal. A text that could
# not be rewritten is not posted.
post_issue() {
  local n repo text
  n=$(issue_of "$1") || return 0
  [ -n "$n" ] || return 0
  repo=$(issues_repo)
  text=$(printf '%s\n\n<sub>Posted by the starter kit'"'"'s swarm scripts, from a local run; nothing was pushed.</sub>\n' "$2" | for_github) \
    || { echo "could not rewrite the comment for issue #$n of $repo, so it was not posted (carrying on)" >&2; return 0; }
  printf '%s\n' "$text" | "$GH" issue comment "$n" --repo "$repo" --body-file - >/dev/null 2>&1 \
    || echo "could not post to issue #$n of $repo (carrying on)" >&2
}
