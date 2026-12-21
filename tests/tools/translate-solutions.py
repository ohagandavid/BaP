#!/usr/bin/env python3
"""Writes the BASIC, Java and Lisp reference solutions from the Python ones.

The beginner tasks use only what all four languages share, so each Python solution has a
line-for-line twin in the other three. This reads solutions/beginner/<project>/python.txt
and writes java.txt, basic.txt and lisp.txt beside it, in the style the cheat sheets teach.
Run SolutionsTest afterwards (./gradlew test --tests '*SolutionsTest'): it runs all four
in the sandbox and marks them against their tasks' goals.

usage: tests/tools/translate-solutions.py
"""
import ast, glob, json, os, re

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SOLUTIONS = os.path.join(ROOT, 'src/test/resources/solutions/beginner')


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


def const(node):
    """The number a node stands for, if it is one written out (3 or -1)."""
    if isinstance(node, ast.Constant) and isinstance(node.value, int):
        return node.value
    if isinstance(node, ast.UnaryOp) and isinstance(node.op, ast.USub) and isinstance(node.operand, ast.Constant):
        return -node.operand.value
    return None


def num(value):
    return ast.Constant(value=value)


def plus(node, k):
    """node + k, tidied: 5 + 1 is 6, and (row + 1) - 1 is row."""
    if k == 0:
        return node
    c = const(node)
    if c is not None:
        return num(c + k)
    if isinstance(node, ast.BinOp) and isinstance(node.op, (ast.Add, ast.Sub)) and const(node.right) is not None:
        return plus(node.left, k + (const(node.right) if isinstance(node.op, ast.Add) else -const(node.right)))
    return ast.BinOp(left=node, op=ast.Add() if k > 0 else ast.Sub(), right=num(abs(k)))


def is_print(s):
    return isinstance(s, ast.Expr) and isinstance(s.value, ast.Call) and getattr(s.value.func, 'id', '') == 'print'


def print_parts(call):
    """What a print shows, as pieces with the spaces Python adds written out, and whether it ends the line."""
    end = '\n'
    for kw in call.keywords:
        end = kw.value.value
    segs = []
    for a in call.args:
        seg = ['lit', a.value] if isinstance(a, ast.Constant) and isinstance(a.value, str) else ['expr', a]
        if segs:
            if segs[-1][0] == 'lit':
                segs[-1][1] += ' '
            elif seg[0] == 'lit':
                seg[1] = ' ' + seg[1]
            else:
                segs.append(['lit', ' '])
        segs.append(seg)
    if end == ' ':
        if segs and segs[-1][0] == 'lit':
            segs[-1][1] += ' '
        else:
            segs.append(['lit', ' '])
    return segs, end == '\n'


def range_of(it):
    """(start, stop, step) of a range(...) call, start and stop as nodes."""
    a = it.args
    if len(a) == 1:
        return num(0), a[0], 1
    return a[0], a[1], (const(a[2]) if len(a) == 3 else 1)


class Program:
    def __init__(self, code):
        self.notes = [l[1:].strip() for l in code.split('\n') if l.startswith('#')]
        tree = ast.parse(code)
        self.funcs = {n.name: n for n in tree.body if isinstance(n, ast.FunctionDef)}
        self.main = [n for n in tree.body if not isinstance(n, ast.FunctionDef)]
        self.types, self.lengths = {}, {}
        self.params = {f: {a.arg: None for a in n.args.args} for f, n in self.funcs.items()}
        self.answers = {f: any(isinstance(x, ast.Return) and x.value is not None for x in ast.walk(n)) for f, n in self.funcs.items()}
        self.scan(self.main, self.types)
        for _ in range(4):
            for scope, body in [(None, self.main)] + [(f, n.body) for f, n in self.funcs.items()]:
                env = self.env(scope, known_only=True)
                for node in [x for s in body for x in ast.walk(s)]:
                    if isinstance(node, ast.Call) and getattr(node.func, 'id', '') in self.funcs:
                        for name, arg in zip(list(self.params[node.func.id]), node.args):
                            if isinstance(arg, ast.Name) and arg.id not in env:
                                continue
                            self.params[node.func.id][name] = self.typ(arg, env)
        for f in self.params:
            for k, v in self.params[f].items():
                self.params[f][k] = v or 'int'

    def env(self, scope, known_only=False):
        env = dict(self.types)
        if scope:
            env.update({k: (v or 'int') for k, v in self.params[scope].items() if v or not known_only})
            self.scan(self.funcs[scope].body, env)
        return env

    def typ(self, node, env):
        if isinstance(node, ast.Constant):
            return 'str' if isinstance(node.value, str) else 'int'
        if isinstance(node, ast.Name):
            return env.get(node.id, 'int')
        if isinstance(node, ast.List):
            return self.typ(node.elts[0], env) + '[]'
        if isinstance(node, ast.Subscript):
            return env.get(node.value.id, 'int[]')[:-2]
        return 'int'  # sums, and the answers functions give back, are numbers in these tasks

    def scan(self, body, env):
        for s in body:
            if isinstance(s, ast.Assign) and isinstance(s.targets[0], ast.Name):
                name = s.targets[0].id
                if name not in env:
                    env[name] = self.typ(s.value, env)
                if isinstance(s.value, ast.List):
                    self.lengths[name] = len(s.value.elts)
            elif isinstance(s, ast.For):
                env[s.target.id] = 'int' if isinstance(s.iter, ast.Call) else env[s.iter.id][:-2]
                self.scan(s.body, env)
            elif isinstance(s, (ast.If, ast.While)):
                self.scan(s.body, env)
                self.scan(s.orelse, env)


def first_set_inside(stmt, known):
    """Names a compound statement gives their first value to, in order."""
    out = []
    for n in ast.walk(stmt):
        if isinstance(n, ast.Assign) and isinstance(n.targets[0], ast.Name) and n.targets[0].id not in known and n.targets[0].id not in out:
            out.append(n.targets[0].id)
    return out


def loads(stmts):
    return {n.id for s in stmts for n in ast.walk(s) if isinstance(n, ast.Name) and isinstance(n.ctx, ast.Load)}


CMP = {ast.Gt: '>', ast.Lt: '<', ast.GtE: '>=', ast.LtE: '<=', ast.Eq: '==', ast.NotEq: '!='}
ARITH = {ast.Add: ('+', 5), ast.Sub: ('-', 5), ast.Mult: ('*', 6), ast.Mod: ('%', 6)}


# ------------------------------------------------------------------ Java
class Java:
    def __init__(self, p):
        self.p = p
        self.scopes = [set()]

    def expr(self, n, parent=0):
        if isinstance(n, ast.Constant):
            return json.dumps(n.value) if isinstance(n.value, str) else str(n.value)
        if const(n) is not None:
            return str(const(n))
        if isinstance(n, ast.Name):
            return n.id
        if isinstance(n, ast.Subscript):
            return f'{n.value.id}[{self.expr(n.slice)}]'
        if isinstance(n, ast.Call):
            return f"{n.func.id}({', '.join(self.expr(a) for a in n.args)})"
        if isinstance(n, ast.BinOp):
            sym, prec = ARITH[type(n.op)]
            s = f'{self.expr(n.left, prec)} {sym} {self.expr(n.right, prec + 1)}'
        elif isinstance(n, ast.Compare):
            prec, s = 4, f'{self.expr(n.left, 5)} {CMP[type(n.ops[0])]} {self.expr(n.comparators[0], 5)}'
        elif isinstance(n, ast.BoolOp):
            prec = 2 if isinstance(n.op, ast.And) else 1
            s = (' && ' if prec == 2 else ' || ').join(self.expr(v, prec + 1) for v in n.values)
        else:  # not
            return f'!({self.expr(n.operand)})'
        return f'({s})' if prec < parent else s

    def jtype(self, t):
        return {'int': 'int', 'str': 'String', 'int[]': 'int[]', 'str[]': 'String[]'}[t]

    def declared(self, name):
        return any(name in s for s in self.scopes)

    def block(self, body, env, ind, later=frozenset()):
        self.scopes.append(set())
        out = []
        for i, s in enumerate(body):
            out += self.stmt(s, env, ind, loads(body[i + 1:]) | later)
        self.scopes.pop()
        return out

    def stmt(self, s, env, ind, later):
        pad = '    ' * ind
        if is_print(s):
            segs, newline = print_parts(s.value)
            parts = [json.dumps(v) if k == 'lit' else (f'({self.expr(v)})' if isinstance(v, ast.BinOp) and len(segs) > 1 else self.expr(v)) for k, v in segs]
            return [f"{pad}System.out.{'println' if newline else 'print'}({' + '.join(parts)});"]
        if isinstance(s, ast.Expr):
            return [f'{pad}{self.expr(s.value)};']
        if isinstance(s, ast.Return):
            return [f'{pad}return {self.expr(s.value)};']
        if isinstance(s, ast.Assign):
            t = s.targets[0]
            if isinstance(t, ast.Subscript):
                return [f'{pad}{self.expr(t)} = {self.expr(s.value)};']
            value = '{' + ', '.join(self.expr(e) for e in s.value.elts) + '}' if isinstance(s.value, ast.List) else self.expr(s.value)
            if self.declared(t.id):
                return [f'{pad}{t.id} = {value};']
            self.scopes[-1].add(t.id)
            return [f'{pad}{self.jtype(env[t.id])} {t.id} = {value};']
        out = []
        # a variable first filled inside this statement but used after it has to be made before it
        for name in first_set_inside(s, set().union(*self.scopes)):
            if name in later:
                self.scopes[-1].add(name)
                out.append(f"{pad}{self.jtype(env[name])} {name} = {'\"\"' if env[name] == 'str' else '0'};")
        if isinstance(s, ast.If):
            out.append(f'{pad}if ({self.expr(s.test)}) {{')
            out += self.block(s.body, env, ind + 1)
            node = s
            while len(node.orelse) == 1 and isinstance(node.orelse[0], ast.If):
                node = node.orelse[0]
                out.append(f'{pad}}} else if ({self.expr(node.test)}) {{')
                out += self.block(node.body, env, ind + 1)
            if node.orelse:
                out.append(f'{pad}}} else {{')
                out += self.block(node.orelse, env, ind + 1)
            out.append(f'{pad}}}')
        elif isinstance(s, ast.While):
            out.append(f'{pad}while ({self.expr(s.test)}) {{')
            out += self.block(s.body, env, ind + 1)
            out.append(f'{pad}}}')
        elif isinstance(s, ast.For):
            v = s.target.id
            if isinstance(s.iter, ast.Name):
                out.append(f'{pad}for ({self.jtype(env[v])} {v} : {s.iter.id}) {{')
            else:
                a, b, step = range_of(s.iter)
                if step > 0:
                    test = f'{v} < {self.expr(b, 5)}' if const(a) == 0 else f'{v} <= {self.expr(plus(b, -1), 5)}'
                    move = f'{v}++' if step == 1 else f'{v} = {v} + {step}'
                else:
                    test = f'{v} >= {self.expr(plus(b, 1), 5)}'
                    move = f'{v}--' if step == -1 else f'{v} = {v} - {-step}'
                out.append(f'{pad}for (int {v} = {self.expr(a)}; {test}; {move}) {{')
            out += self.block(s.body, env, ind + 1)
            out.append(f'{pad}}}')
        return out

    def program(self):
        p, out = self.p, [f'// {n}' for n in self.p.notes]
        for name, f in p.funcs.items():
            env = p.env(name)
            args = ', '.join(f'{self.jtype(env[a.arg])} {a.arg}' for a in f.args.args)
            self.scopes = [set(a.arg for a in f.args.args)]
            out.append(f"{'int' if p.answers[name] else 'void'} {name}({args}) {{")
            out += self.block(f.body, env, 1)
            out += ['}', '']
        self.scopes = [set()]
        if p.funcs:
            out.append('void main() {')
            out += self.block(p.main, p.types, 1)
            out.append('}')
        else:
            out += self.block(p.main, p.types, 0)
        return '\n'.join(out) + '\n'


# ------------------------------------------------------------------ BASIC (Yabasic)
class Basic:
    BCMP = {**CMP, ast.Eq: '=', ast.NotEq: '<>'}

    def __init__(self, p):
        self.p = p
        self.subst = {}

    def name(self, n, env):
        return n + ('$' if env.get(n, 'int').startswith('str') else '')

    def expr(self, n, env, parent=0):
        if isinstance(n, ast.Constant):
            return json.dumps(n.value) if isinstance(n.value, str) else str(n.value)
        if const(n) is not None:
            return str(const(n))
        if isinstance(n, ast.Name):
            if n.id in self.subst:
                lst, idx = self.subst[n.id]
                return f'{self.name(lst, env)}({idx})'
            return self.name(n.id, env)
        if isinstance(n, ast.Subscript):  # BASIC's places are counted from 1
            return f'{self.name(n.value.id, env)}({self.expr(plus(n.slice, 1) if const(n.slice) is not None else n.slice, env)})'
        if isinstance(n, ast.Call):
            return f"{n.func.id}({', '.join(self.expr(a, env) for a in n.args)})"
        if isinstance(n, ast.BinOp):
            if isinstance(n.op, ast.Mod):
                return f'MOD({self.expr(n.left, env)}, {self.expr(n.right, env)})'
            sym, prec = ARITH[type(n.op)]
            s = f'{self.expr(n.left, env, prec)} {sym} {self.expr(n.right, env, prec + 1)}'
        elif isinstance(n, ast.Compare):
            prec, s = 4, f'{self.expr(n.left, env, 5)} {self.BCMP[type(n.ops[0])]} {self.expr(n.comparators[0], env, 5)}'
        elif isinstance(n, ast.BoolOp):
            prec = 2 if isinstance(n.op, ast.And) else 1
            s = (' AND ' if prec == 2 else ' OR ').join(self.expr(v, env, prec + 1) for v in n.values)
        else:
            return f'NOT ({self.expr(n.operand, env)})'
        return f'({s})' if prec < parent else s

    def block(self, body, env, ind):
        return [l for s in body for l in self.stmt(s, env, ind)]

    def stmt(self, s, env, ind):
        pad = '  ' * ind
        if is_print(s):
            segs, newline = print_parts(s.value)
            parts = ', '.join(json.dumps(v) if k == 'lit' else self.expr(v, env) for k, v in segs)
            return [(f'{pad}PRINT {parts}' if parts else f'{pad}PRINT') + ('' if newline else ';')]
        if isinstance(s, ast.Expr):
            return [f'{pad}{self.expr(s.value, env)}']
        if isinstance(s, ast.Return):
            return [f'{pad}RETURN {self.expr(s.value, env)}']
        if isinstance(s, ast.Assign):
            t = s.targets[0]
            if isinstance(s.value, ast.List):
                n = self.name(t.id, env)
                return [f'{pad}DIM {n}({len(s.value.elts)})'] + [f'{pad}{n}({i}) = {self.expr(e, env)}' for i, e in enumerate(s.value.elts, 1)]
            return [f'{pad}{self.expr(t, env)} = {self.expr(s.value, env)}']
        out = []
        if isinstance(s, ast.If):
            out.append(f'{pad}IF {self.expr(s.test, env)} THEN')
            out += self.block(s.body, env, ind + 1)
            node = s
            while len(node.orelse) == 1 and isinstance(node.orelse[0], ast.If):
                node = node.orelse[0]
                out.append(f'{pad}ELSIF {self.expr(node.test, env)} THEN')
                out += self.block(node.body, env, ind + 1)
            if node.orelse:
                out.append(f'{pad}ELSE')
                out += self.block(node.orelse, env, ind + 1)
            out.append(f'{pad}ENDIF')
        elif isinstance(s, ast.While):
            out.append(f'{pad}WHILE {self.expr(s.test, env)}')
            out += self.block(s.body, env, ind + 1)
            out.append(f'{pad}WEND')
        elif isinstance(s, ast.For):
            v = s.target.id
            if isinstance(s.iter, ast.Name):  # BASIC goes through a list by its place numbers
                self.subst[v] = (s.iter.id, 'place')
                out.append(f'{pad}FOR place = 1 TO {self.p.lengths[s.iter.id]}')
                out += self.block(s.body, env, ind + 1)
                out.append(f'{pad}NEXT place')
                del self.subst[v]
                return out
            a, b, step = range_of(s.iter)
            used = [n for st in s.body for n in ast.walk(st) if isinstance(n, ast.Name) and n.id == v]
            places = [n for st in s.body for n in ast.walk(st) if isinstance(n, ast.Subscript) and isinstance(n.slice, ast.Name) and n.slice.id == v]
            shift = 0
            if const(a) == 0 and step == 1 or places:
                # a loop that only says how many times, or one that walks a list's places: both start at 1 here
                assert len(used) == len(places), f'{v} is used as a number in a loop BASIC would count from 1'
                shift = 1
            last = plus(b, -1 if step > 0 else 1)
            line = f'{pad}FOR {v} = {self.expr(plus(a, shift), env)} TO {self.expr(plus(last, shift), env)}'
            out.append(line + (f' STEP {step}' if step != 1 else ''))
            out += self.block(s.body, env, ind + 1)
            out.append(f'{pad}NEXT {v}')
        return out

    def program(self):
        p, out = self.p, [f'REM {n}' for n in self.p.notes]
        for name, f in p.funcs.items():
            env = p.env(name)
            out.append(f"SUB {name}({', '.join(self.name(a.arg, env) for a in f.args.args)})")
            out += self.block(f.body, env, 1)
            out += ['END SUB', '']
        out += self.block(p.main, p.types, 0)
        return '\n'.join(out) + '\n'


# ------------------------------------------------------------------ Lisp
class Lisp:
    LCMP = {**CMP, ast.Eq: '=', ast.NotEq: '/='}

    def __init__(self, p):
        self.p = p
        self.defined = set()

    def expr(self, n):
        if isinstance(n, ast.Constant):
            return json.dumps(n.value) if isinstance(n.value, str) else str(n.value)
        if const(n) is not None:
            return str(const(n))
        if isinstance(n, ast.Name):
            return n.id
        if isinstance(n, ast.Subscript):
            return f'(nth {self.expr(n.slice)} {n.value.id})'
        if isinstance(n, ast.Call):
            return '(' + ' '.join([n.func.id] + [self.expr(a) for a in n.args]) + ')'
        if isinstance(n, ast.BinOp):
            if isinstance(n.op, ast.Mod):
                return f'(mod {self.expr(n.left)} {self.expr(n.right)})'
            sym = ARITH[type(n.op)][0]
            terms, node = [n.right], n.left
            while isinstance(n.op, (ast.Add, ast.Mult)) and isinstance(node, ast.BinOp) and type(node.op) is type(n.op):
                terms.insert(0, node.right)  # 24 * 60 * 60 is one (* 24 60 60)
                node = node.left
            return '(' + ' '.join([sym, self.expr(node)] + [self.expr(t) for t in terms]) + ')'
        if isinstance(n, ast.Compare):
            return f'({self.LCMP[type(n.ops[0])]} {self.expr(n.left)} {self.expr(n.comparators[0])})'
        if isinstance(n, ast.BoolOp):
            return '(' + ' '.join(['and' if isinstance(n.op, ast.And) else 'or'] + [self.expr(v) for v in n.values]) + ')'
        return f'(not {self.expr(n.operand)})'

    def forms(self, s):
        """How many separate bracketed things a statement becomes."""
        if is_print(s):
            segs, newline = print_parts(s.value)
            return len(segs) + newline
        return 1

    def body(self, stmts, ind, top=False):
        return [l for s in stmts for l in self.stmt(s, ind, top)]

    def one(self, stmts, ind):
        """A path of an if as one bracketed thing: the statement itself, or several wrapped in progn."""
        if len(stmts) == 1 and self.forms(stmts[0]) == 1:
            return self.stmt(stmts[0], ind)
        lines = [' ' * ind + '(progn'] + self.body(stmts, ind + 2)
        lines[-1] += ')'
        return lines

    def stmt(self, s, ind, top=False):
        pad = ' ' * ind
        if is_print(s):
            segs, newline = print_parts(s.value)
            parts = [f"(princ {json.dumps(v) if k == 'lit' else self.expr(v)})" for k, v in segs] + (['(terpri)'] if newline else [])
            return [pad + ' '.join(parts)]
        if isinstance(s, ast.Expr):
            return [pad + self.expr(s.value)]
        if isinstance(s, ast.Return):  # a Lisp function gives back the last thing it works out
            return [pad + self.expr(s.value)]
        if isinstance(s, ast.Assign):
            t = s.targets[0]
            if isinstance(t, ast.Subscript):
                return [f'{pad}(setf {self.expr(t)} {self.expr(s.value)})']
            value = '(' + ' '.join(['list'] + [self.expr(e) for e in s.value.elts]) + ')' if isinstance(s.value, ast.List) else self.expr(s.value)
            if top and t.id not in self.defined:
                self.defined.add(t.id)
                return [f'{pad}(defvar {t.id} {value})']
            return [f'{pad}(setq {t.id} {value})']
        out = []
        if top:  # a variable first filled inside this statement is made before it
            for name in first_set_inside(s, self.defined):
                self.defined.add(name)
                out.append(f"{pad}(defvar {name} {'\"\"' if self.p.types[name] == 'str' else '0'})")
        if isinstance(s, ast.If):
            if len(s.orelse) == 1 and isinstance(s.orelse[0], ast.If):  # a chain is a cond
                clauses, node = [(self.expr(s.test), s.body)], s
                while len(node.orelse) == 1 and isinstance(node.orelse[0], ast.If):
                    node = node.orelse[0]
                    clauses.append((self.expr(node.test), node.body))
                if node.orelse:
                    clauses.append(('t', node.orelse))
                for i, (test, stmts) in enumerate(clauses):
                    lines = [f"{pad}{'(cond ' if i == 0 else '      '}({test}"] + self.body(stmts, ind + 7)
                    lines[-1] += ')'
                    out += lines
                out[-1] += ')'
            else:
                out.append(f'{pad}(if {self.expr(s.test)}')
                out += self.one(s.body, ind + 4)
                if s.orelse:
                    out += self.one(s.orelse, ind + 4)
                out[-1] += ')'
        elif isinstance(s, ast.While):
            out.append(f'{pad}(loop while {self.expr(s.test)} do')
            out += self.body(s.body, ind + 2)
            out[-1] += ')'
        elif isinstance(s, ast.For):
            v = s.target.id
            if isinstance(s.iter, ast.Name):
                out.append(f'{pad}(dolist ({v} {s.iter.id})')
            else:
                a, b, step = range_of(s.iter)
                if const(a) == 0 and step == 1:
                    out.append(f'{pad}(dotimes ({v} {self.expr(b)})')
                elif step > 0:
                    out.append(f"{pad}(loop for {v} from {self.expr(a)} to {self.expr(plus(b, -1))}{'' if step == 1 else f' by {step}'} do")
                else:
                    out.append(f"{pad}(loop for {v} from {self.expr(a)} downto {self.expr(plus(b, 1))}{'' if step == -1 else f' by {-step}'} do")
            out += self.body(s.body, ind + 2)
            out[-1] += ')'
        return out

    def program(self):
        p, out = self.p, [f'; {n}' for n in self.p.notes]
        for name, f in p.funcs.items():
            lines = [f"(defun {name} ({' '.join(a.arg for a in f.args.args)})"] + self.body(f.body, 2)
            lines[-1] += ')'
            out += lines + ['']
        out += self.body(p.main, 0, top=True)
        return '\n'.join(out) + '\n'


for path in sorted(glob.glob(os.path.join(SOLUTIONS, '*', 'python.txt'))):
    solutions = parse_solutions(path)
    for language, maker in (('java', Java), ('basic', Basic), ('lisp', Lisp)):
        with open(os.path.join(os.path.dirname(path), language + '.txt'), 'w', encoding='utf-8') as f:
            for n in sorted(solutions):
                try:
                    f.write(f'=== {n}\n' + maker(Program(solutions[n])).program())
                except Exception as e:
                    raise RuntimeError(f'{path} task {n} to {language}: {e!r}') from e
print('translated', len(glob.glob(os.path.join(SOLUTIONS, '*', 'python.txt'))), 'projects')
