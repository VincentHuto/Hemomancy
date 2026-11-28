"""Strip source-text assertions from mixed test files.

A statement is a pin when it reads a mod .java file or uses a value derived from one. Pins are removed; then helpers,
fields, imports and @Test methods left with nothing to do are removed; a file with no test left is reported as EMPTY.
Usage: trim.py <repo> <list> <out-dir|--apply>
"""
import os, re, sys

repo, listfile, out = sys.argv[1:4]
T = os.path.join(repo, 'src/test/java/com/vincenthuto/hemomancy')

SEED_LIT = re.compile(r'"[^"\n]*(\.java|src/main/java|src/gameTest/java)[^"\n]*"')
SEED_CALL = re.compile(r'\b(readMainJava|mainJava|readDialogueRoutes)\s*\(')
COMPOUND = ('for', 'if', 'while', 'do', 'try', 'switch', 'synchronized')


def mask(s):
    """Same length; string, char and comment contents blanked so structure can be scanned."""
    out = list(s)
    i, n = 0, len(s)
    while i < n:
        c = s[i]
        if s.startswith('"""', i):
            j = s.find('"""', i + 3)
            j = n if j < 0 else j
            for k in range(i + 3, j):
                if out[k] != '\n': out[k] = ' '
            i = j + 3
        elif c == '"' or c == "'":
            j = i + 1
            while j < n and s[j] != c and s[j] != '\n':
                j += 2 if s[j] == '\\' else 1
            for k in range(i + 1, min(j, n)): out[k] = ' '
            i = j + 1
        elif s.startswith('//', i):
            j = s.find('\n', i)
            j = n if j < 0 else j
            for k in range(i, j): out[k] = ' '
            i = j
        elif s.startswith('/*', i):
            j = s.find('*/', i + 2)
            j = n if j < 0 else j + 2
            for k in range(i, j):
                if out[k] != '\n': out[k] = ' '
            i = j
        else:
            i += 1
    return ''.join(out)


def match_close(m, i, o, c):
    d = 0
    for k in range(i, len(m)):
        if m[k] == o: d += 1
        elif m[k] == c:
            d -= 1
            if d == 0: return k
    raise ValueError('unbalanced')


def skip_ws(m, i):
    while i < len(m) and m[i] in ' \t\r\n': i += 1
    return i


def statements(m, a, b):
    """(start, end, compound_header_end, body_open, body_close) for each statement in m[a:b]."""
    res = []
    i = skip_ws(m, a)
    while i < b:
        word = re.match(r'[A-Za-z_]\w*', m[i:b])
        w = word.group(0) if word else ''
        if m[i] == ';':
            i = skip_ws(m, i + 1); continue
        if m[i] == '{':
            e = match_close(m, i, '{', '}')
            res.append((i, e + 1, i, i, e)); i = skip_ws(m, e + 1); continue
        if w in COMPOUND:
            j = i + len(w)
            j = skip_ws(m, j)
            hdr_end = j
            if j < b and m[j] == '(':
                hdr_end = match_close(m, j, '(', ')') + 1
            k = skip_ws(m, hdr_end)
            if k < b and m[k] == '{':
                e = match_close(m, k, '{', '}')
                body = (k, e)
                end = e + 1
                while True:
                    nx = skip_ws(m, end)
                    mm = re.match(r'(else|catch|finally)\b', m[nx:b])
                    if not mm:
                        break
                    q = skip_ws(m, nx + len(mm.group(0)))
                    if m[q] == '(':
                        q = skip_ws(m, match_close(m, q, '(', ')') + 1)
                    if m[q:q + 2] == 'if':
                        q = skip_ws(m, q + 2)
                        q = skip_ws(m, match_close(m, q, '(', ')') + 1)
                    if m[q] == '{':
                        end = match_close(m, q, '{', '}') + 1
                        body = None  # chains are kept or dropped whole
                    else:
                        end = m.index(';', q) + 1
                        body = None
                if w == 'do':
                    end = m.index(';', end) + 1
                    body = None
                res.append((i, end, hdr_end, *(body or (None, None))))
                i = skip_ws(m, end); continue
        # simple statement: ends at ';' at depth 0
        d = 0; j = i
        while j < b:
            ch = m[j]
            if ch in '({[': d += 1
            elif ch in ')}]': d -= 1
            elif ch == ';' and d == 0: break
            j += 1
        res.append((i, j + 1, None, None, None))
        i = skip_ws(m, j + 1)
    return res


def members(m, a, b):
    """Members of a class body m[a:b]: (start, end, kind, name, body_open, body_close)."""
    res = []
    i = skip_ws(m, a)
    while i < b:
        # annotations
        j = i
        d = 0; k = j
        while k < b:
            ch = m[k]
            if ch == '(': d += 1
            elif ch == ')': d -= 1
            elif d == 0 and ch in ';{=': break
            k += 1
        if k >= b: break
        head = m[i:k]
        if m[k] == ';':
            res.append((i, k + 1, 'field', ident(head), None, None)); i = skip_ws(m, k + 1); continue
        if m[k] == '=':
            d = 0; q = k
            while q < b:
                ch = m[q]
                if ch in '({[': d += 1
                elif ch in ')}]': d -= 1
                elif ch == ';' and d == 0: break
                q += 1
            res.append((i, q + 1, 'field', ident(head), None, None)); i = skip_ws(m, q + 1); continue
        e = match_close(m, k, '{', '}')
        if re.search(r'\b(class|interface|enum|record)\b', head):
            kind = 'type'
        elif '(' in head:
            kind = 'method'
        else:
            kind = 'init'
        name = ''
        if kind == 'method':
            mm = re.search(r'(\w+)\s*\([^()]*(\([^()]*\)[^()]*)*\)\s*(throws [\w., ]+)?\s*$', head)
            name = mm.group(1) if mm else ''
        res.append((i, e + 1, kind, name, k, e))
        i = skip_ws(m, e + 1)
    return res


def ident(head):
    head = re.sub(r'@\w+(\([^)]*\))?', ' ', head)
    ids = re.findall(r'[A-Za-z_]\w*', head)
    return ids[-1] if ids else ''


def trim(src):
    s = src
    for _ in range(12):
        m = mask(s)
        cls = re.search(r'\b(class|record|interface)\s+\w+[^{]*\{', m)
        if not cls: return s, 'NOCLASS'
        a = cls.end(); b = match_close(m, a - 1, '{', '}')
        mem = members(m, a, b)
        # taint: names whose definition text has a seed, fixpoint
        tainted_names, taint_methods = set(), set()
        changed = True
        while changed:
            changed = False
            for (x, y, kind, name, bo, bc) in mem:
                text, mt = s[x:y], m[x:y]
                hit = bool(SEED_LIT.search(text) or SEED_CALL.search(mt) or refs(mt, tainted_names, taint_methods))
                if kind == 'field' and hit and name and name not in tainted_names:
                    tainted_names.add(name); changed = True
                if kind == 'method' and name and name not in taint_methods:
                    sig = m[x:bo]
                    if returns_value(sig) and not re.search(r'@\w', sig):
                        body_t, body_m = s[bo:bc], m[bo:bc]
                        if SEED_LIT.search(body_t) or SEED_CALL.search(body_m) or refs(body_m, tainted_names, taint_methods):
                            taint_methods.add(name); changed = True
        edits = []
        for (x, y, kind, name, bo, bc) in mem:
            if kind != 'method' or name in taint_methods: continue
            edits += strip_block(s, m, bo + 1, bc, set(tainted_names), taint_methods)
        if edits:
            s = apply(s, edits); continue
        # cleanup pass
        m = mask(s)
        cls = re.search(r'\b(class|record|interface)\s+\w+[^{]*\{', m)
        a = cls.end(); b = match_close(m, a - 1, '{', '}')
        mem = members(m, a, b)
        rm = []
        for (x, y, kind, name, bo, bc) in mem:
            sig = m[x:bo] if bo else m[x:y]
            if kind == 'method' and re.search(r'@(Test|ParameterizedTest)', sig):
                if not m[bo + 1:bc].strip(): rm.append((x, y))
                continue
            if kind not in ('method', 'field') or not name or name == 'main' or re.search(r'@\w', sig):
                continue
            if kind == 'method' and re.match(r'\s*(public\s+)?' + re.escape(name) + r'\s*\(', re.sub(r'(private|public|protected)\s+', '', sig)):
                continue  # constructor
            if not re.search(r'\b' + re.escape(name) + r'\b', s[:x] + s[y:]):
                rm.append((x, y))
        if rm:
            s = apply(s, [(x, y, '') for x, y in rm]); continue
        break
    s = clean_imports(s)
    tests = len(re.findall(r'@(Test|ParameterizedTest)\b', mask(s)))
    return s, ('EMPTY' if tests == 0 else 'OK')


def returns_value(sig):
    head = re.sub(r'@\w+(\([^)]*\))?', ' ', sig)
    return not re.search(r'\bvoid\b', head)


def refs_names(mt, names):
    return any(re.search(r'\b' + re.escape(n) + r'\b', mt) for n in names)


def refs(mt, names, methods):
    return refs_names(mt, names) or any(re.search(r'\b' + re.escape(n) + r'\s*\(', mt) for n in methods)


def strip_block(s, m, a, b, tainted, methods):
    edits = []
    stmts = statements(m, a, b)
    for (x, y, hdr, bo, bc) in stmts:
        text, mt = s[x:y], m[x:y]
        decl = re.match(r'\s*(final\s+)?[\w<>\[\],.? ]+?\s+(\w+)\s*=', mt)
        if hdr is not None:
            header_t, header_m = s[x:hdr], m[x:hdr]
            if SEED_LIT.search(header_t) or SEED_CALL.search(header_m) or refs(header_m, tainted, methods):
                edits.append((x, y, '')); continue
            if bo is not None:
                inner = strip_block(s, m, bo + 1, bc, tainted, methods)
                edits += inner
                continue
            if SEED_LIT.search(text) or SEED_CALL.search(mt) or refs(mt, tainted, methods):
                edits.append((x, y, ''))
            continue
        if SEED_LIT.search(text) or SEED_CALL.search(mt) or refs(mt, tainted, methods):
            if decl: tainted.add(decl.group(2))
            edits.append((x, y, ''))
    return edits


def extend_ws(s, y):
    while y < len(s) and s[y] in ' \t': y += 1
    if y < len(s) and s[y] == '\r': y += 1
    if y < len(s) and s[y] == '\n': y += 1
    return y


def apply(s, edits):
    out = s
    for x, y, rep in sorted({(x, y, r) for x, y, r in edits}, key=lambda e: -e[0]):
        # also take the line's leading indent and trailing newline when the statement owns the line
        ls = out.rfind('\n', 0, x) + 1
        if out[ls:x].strip() == '':
            x2 = ls
            y2 = extend_ws(out, y)
            out = out[:x2] + rep + out[y2:]
        else:
            out = out[:x] + rep + out[y:]
    return re.sub(r'\n{3,}', '\n\n', out)


def clean_imports(s):
    m = mask(s)
    body_start = 0
    for mm in re.finditer(r'^import .*;\s*$', s, re.M): body_start = mm.end()
    body = m[body_start:]
    lines = []
    for line in s[:body_start].split('\n'):
        mm = re.match(r'import (static )?([\w.]+)\.(\w+|\*);', line.strip())
        if mm and mm.group(3) != '*' and not re.search(r'\b' + mm.group(3) + r'\b', body):
            continue
        lines.append(line)
    return re.sub(r'\n{3,}', '\n\n', '\n'.join(lines) + s[body_start:])


files = [l.strip() for l in open(listfile, encoding='utf-8') if l.strip()]
apply_mode = out == '--apply'
for rel in files:
    p = os.path.join(T, rel)
    src = open(p, encoding='utf-8', newline='').read()
    crlf = '\r\n' in src
    src_n = src.replace('\r\n', '\n')
    try:
        new, status = trim(src_n)
    except Exception as e:  # leave the file alone
        print(f'ERROR {rel} {e}'); continue
    before = len(re.findall(r'@(Test|ParameterizedTest)\b', mask(src_n)))
    after = len(re.findall(r'@(Test|ParameterizedTest)\b', mask(new)))
    left_pins = len(SEED_LIT.findall(new))
    print(f'{status} {rel} tests {before}->{after} lines {src_n.count(chr(10))}->{new.count(chr(10))} seeds_left {left_pins}')
    if crlf: new = new.replace('\n', '\r\n')
    dst = p if apply_mode else os.path.join(out, rel)
    if not apply_mode: os.makedirs(os.path.dirname(dst), exist_ok=True)
    if status == 'OK' or not apply_mode:
        open(dst, 'w', encoding='utf-8', newline='').write(new)
