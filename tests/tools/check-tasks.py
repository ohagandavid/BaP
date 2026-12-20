#!/usr/bin/env python3
"""Checks the beginner task files and runs their reference solutions in BaP's sandbox images.

It reads src/main/resources/tasks/beginner/ and src/test/resources/solutions/beginner/, checks
the rules every task keeps (20 tasks a project, known cheat-sheet cards and ideas, goals that fit
the screen), then runs every solution of a language in one container and compares what it
printed with its task's goal. It needs Docker and the sandbox images BaP builds.

usage: tests/tools/check-tasks.py [language ...]      (python java basic lisp; default: all four)
"""
import glob, os, re, subprocess, sys, tempfile

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TASKS = os.path.join(ROOT, 'src/main/resources/tasks/beginner')
SOLUTIONS = os.path.join(ROOT, 'src/test/resources/solutions/beginner')
TOPICS = {'say', 'lines', 'numbers', 'sums', 'join', 'notes', 'box', 'wordbox', 'change', 'if', 'else', 'compare',
          'block', 'elseif', 'andor', 'ifinside', 'repeat', 'counting', 'stepping', 'while', 'remainder',
          'sameline', 'nest', 'function', 'inputs', 'answer', 'list', 'each', 'places'}
NEEDS = {'sum', 'variable', 'decision', 'loop', 'while', 'function', 'list', 'note', 'remainder'}
IMAGES = {'python': 'python:3-alpine', 'java': 'eclipse-temurin:21-jdk-alpine', 'basic': 'bap-sandbox-basic:1', 'lisp': 'bap-sandbox-lisp:1'}
EXT = {'python': 'py', 'java': 'java', 'basic': 'bas', 'lisp': 'lisp'}
RUN = {'python': 'python', 'java': 'java -Xmx96m -XX:TieredStopAtLevel=1', 'basic': 'yabasic', 'lisp': 'sbcl --script'}


def parse_project(path):
    project, tasks, task, goal = {}, [], None, None
    for raw in open(path, encoding='utf-8').read().split('\n'):
        if goal is not None:
            if raw.strip() == '':
                goal = None
            else:
                goal.append(raw)
            continue
        if raw.strip() == '':
            continue
        key, _, value = raw.partition(':')
        value = value.strip()
        if key == 'task':
            task = {'task': value, 'needs': []}
            tasks.append(task)
        elif key == 'goal':
            assert value == '', f'{path}: text after goal:'
            goal = task['goal'] = []
        elif task is None:
            project[key] = value
        elif key in ('uses', 'needs'):
            task[key] = value.split()
        else:
            task[key] = value
    project['tasks'] = tasks
    project['file'] = os.path.basename(path)[:-4]
    return project


def parse_solutions(path):
    out, n = {}, None
    for line in open(path, encoding='utf-8').read().split('\n'):
        m = re.fullmatch(r'=== (\d+)', line)
        if m:
            n = int(m.group(1))
            out[n] = []
        elif n is not None:
            out[n].append(line)
    return {k: '\n'.join(v).strip('\n') + '\n' for k, v in out.items()}


def source(language, code):
    """The code as BaP's Sandbox would send it (with the wrapper this story adds for Java functions)."""
    if language == 'basic':
        return code if code.endswith('\n') else code + '\n'
    if language != 'java' or re.search(r'\bclass\b', code):
        return code
    if re.search(r'\bstatic\s+void\s+main\s*\(', code):
        return 'public class Main { ' + code + '\n}\n'
    if re.search(r'\bvoid\s+main\s*\(', code):
        return 'public class Main { ' + code + '\npublic static void main(String[] args) { new Main().main(); }}\n'
    return 'public class Main { public static void main(String[] args) { ' + code + '\n}}\n'


def strip_strings(language, code):
    code = re.sub(r'"(?:\\.|[^"\\\n])*"', '""', code)
    if language == 'python':
        code = re.sub(r"'(?:\\.|[^'\\\n])*'", "''", code)
    return code


def strip_notes(language, code):
    if language == 'python':
        return re.sub(r'#.*', '', code)
    if language == 'java':
        return re.sub(r'//.*', '', re.sub(r'/\*.*?\*/', '', code, flags=re.S))
    if language == 'basic':
        return re.sub(r"(?im)(^\s*#.*|\brem\b.*|//.*|'.*)", '', code)
    return re.sub(r';.*', '', code)


NOTE = {'python': r'#', 'java': r'//|/\*', 'basic': r"(?im)^\s*#|\brem\b|//|'", 'lisp': r';'}
USES = {
    'sum': {'lisp': r'\(\s*[-+*]\s', None: r'[0-9A-Za-z_)$]\s*[-+*]\s*[0-9A-Za-z_(]'},
    'remainder': {'lisp': r'\(\s*(mod|rem)\s', 'basic': r'(?i)\bmod\s*\(', None: r'%'},
    'variable': {'lisp': r'\(\s*(defvar|defparameter|setq|setf|let\*?)\b', 'python': r'(?m)^\s*[A-Za-z_]\w*\s*=(?!=)',
                 'basic': r'(?mi)^\s*(let\s+)?[a-z_]\w*\$?\s*=', 'java': r'\b[A-Za-z_]\w*\s*=(?!=)'},
    'decision': {'lisp': r'\(\s*(if|when|unless|cond)\b', 'basic': r'(?i)\bif\b', None: r'\bif\b'},
    'loop': {'lisp': r'\(\s*(loop|dotimes|dolist|do)\b', 'basic': r'(?i)\b(for|while|repeat|do)\b', None: r'\b(for|while)\b'},
    'while': {'lisp': r'\b(while|until)\b', 'basic': r'(?i)\b(while|until)\b', None: r'\bwhile\b'},
    'function': {'lisp': r'\(\s*defun\s', 'python': r'\bdef\s+\w+\s*\(', 'basic': r'(?i)\bsub\s+\w+',
                 'java': r'\b[A-Za-z_][\w<>\[\]]*\s+(?!main\b|if\b|for\b|while\b|switch\b)[A-Za-z_]\w*\s*\([^()]*\)\s*\{'},
    'list': {'lisp': r"\(\s*(list|vector|make-array)\b|'\(", 'basic': r'(?i)\bdim\b', None: r'\['},
}


def uses(language, need, code):
    bare = strip_strings(language, code)
    if need == 'note':
        return re.search(NOTE[language], bare) is not None
    pattern = USES[need].get(language) or USES[need][None]
    return re.search(pattern, strip_notes(language, bare)) is not None


def normal(text):
    lines = [l.rstrip() for l in text.split('\n')]
    while lines and lines[0] == '':
        lines.pop(0)
    while lines and lines[-1] == '':
        lines.pop()
    return lines


def run_all(language, files):
    """Runs every file in one container; gives back {name: (stdout, stderr, exit)}."""
    with tempfile.TemporaryDirectory() as d:
        os.chmod(d, 0o755)
        for name, code in files.items():
            with open(os.path.join(d, name), 'w', encoding='utf-8') as f:
                f.write(code)
        script = ('cd /tmp && for f in /w/*; do echo "@@@FILE $(basename $f)"; '
                  f'timeout -s KILL 5 {RUN[language]} $f 2>/tmp/err </dev/null; echo; echo "@@@EXIT $?"; '
                  'sed "s/^/@@@ERR /" /tmp/err; done')
        p = subprocess.run(['docker', 'run', '--rm', '--network', 'none', '--read-only', '--tmpfs', '/tmp:rw,size=16m',
                            '--user', '65534:65534', '-v', f'{d}:/w:ro', IMAGES[language], 'sh', '-c', script],
                           capture_output=True, text=True)
        results, name = {}, None
        for line in p.stdout.split('\n'):
            if line.startswith('@@@FILE '):
                name = line[8:]
                results[name] = [[], [], None]
            elif line.startswith('@@@EXIT '):
                results[name][2] = int(line[8:])
            elif line.startswith('@@@ERR '):
                results[name][1].append(line[7:])
            elif name is not None:
                results[name][0].append(line)
        if p.returncode != 0:
            print('docker failed:', p.stderr[:500])
        return {k: ('\n'.join(v[0]), '\n'.join(v[1]), v[2]) for k, v in results.items()}


projects = [parse_project(p) for p in sorted(glob.glob(os.path.join(TASKS, '*.txt')))]
problems = 0


def problem(text):
    global problems
    problems += 1
    print('PROBLEM', text)


# ---- the task files themselves
assert len(projects) == 10, len(projects)
for p in projects:
    for key in ('project', 'customer', 'brief', 'ideas'):
        if not p.get(key):
            problem(f"{p['file']}: no {key}")
    if len(p['tasks']) != 20:
        problem(f"{p['file']}: {len(p['tasks'])} tasks")
    for i, t in enumerate(p['tasks'], 1):
        where = f"{p['file']} task {i} ({t['task']})"
        for key in ('task', 'ask', 'hint', 'uses', 'goal'):
            if not t.get(key):
                problem(f'{where}: no {key}')
        for u in t.get('uses', []):
            if u not in TOPICS:
                problem(f'{where}: unknown topic {u}')
        if len(t.get('uses', [])) > 3:
            problem(f'{where}: more than 3 topics')
        for n in t['needs']:
            if n not in NEEDS:
                problem(f'{where}: unknown need {n}')
        for line in t.get('goal', []):
            if line != line.strip():
                problem(f'{where}: goal line with space at an end: {line!r}')
            if len(line) > 34:
                problem(f'{where}: goal line of {len(line)} characters')
            if re.search(r'["\\~%{}$;\']', line):
                problem(f'{where}: awkward character in goal line {line!r}')
        if len(t.get('goal', [])) > 12:
            problem(f'{where}: goal of {len(t["goal"])} lines')
titles = [t['task'] for p in projects for t in p['tasks']]
if len(set(titles)) != len(titles):
    problem('two tasks share a title: ' + ', '.join(sorted({x for x in titles if titles.count(x) > 1})))
asks = [t['ask'] for p in projects for t in p['tasks']]
if len(set(asks)) != len(asks):
    problem('two tasks share their words')
goals = ['\n'.join(t['goal']) for p in projects for t in p['tasks']]
print(f"{len(projects)} projects, {len(titles)} tasks; longest ask {max(map(len, asks))} characters, "
      f"longest hint {max(len(t['hint']) for p in projects for t in p['tasks'])}, "
      f"longest goal {max(len(t['goal']) for p in projects for t in p['tasks'])} lines; "
      f"{len(set(goals))} different goals")
used = {u for p in projects for t in p['tasks'] for u in t['uses']}
print('topics never used:', sorted(TOPICS - used) or 'none')

# ---- the solutions
languages = sys.argv[1:] or [l for l in IMAGES if glob.glob(os.path.join(SOLUTIONS, '*', l + '.txt'))]
for language in languages:
    files, expect = {}, {}
    for pi, p in enumerate(projects, 1):
        path = os.path.join(SOLUTIONS, p['file'], language + '.txt')
        if not os.path.exists(path):
            continue
        solutions = parse_solutions(path)
        for ti, t in enumerate(p['tasks'], 1):
            where = f"{language} {p['file']} task {ti} ({t['task']})"
            if ti not in solutions:
                problem(f'{where}: no solution')
                continue
            code = solutions[ti]
            name = f'p{pi:02d}t{ti:02d}.{EXT[language]}'
            files[name] = source(language, code)
            expect[name] = (where, t, code)
            for need in t['needs']:
                if not uses(language, need, code):
                    problem(f'{where}: the solution does not show "{need}"')
    if not files:
        continue
    results = run_all(language, files)
    passed = 0
    for name, (where, t, code) in sorted(expect.items()):
        out, err, code_ = results.get(name, ('', 'not run', None))
        if normal(out) != t['goal'] or code_ != 0:
            problem(f"{where}: exit {code_}\n  wanted {t['goal']}\n  got    {normal(out)}\n  errors {err[:300]!r}")
        elif err.strip():
            problem(f'{where}: right output, but it wrote errors: {err[:300]!r}')
        else:
            passed += 1
    print(f'{language}: {passed} of {len(expect)} solutions print their goal')
print('PROBLEMS:', problems)
sys.exit(1 if problems else 0)
