import os, re, sys, csv, collections

root = sys.argv[1]
os.chdir(root)
T = 'src/test/java/com/vincenthuto/hemomancy'
G = 'src/gameTest/java'


def walk(d):
    for dp, _, fs in os.walk(d):
        for f in fs:
            if f.endswith('.java'):
                yield os.path.join(dp, f).replace(os.sep, '/')


def txt(p):
    return open(p, encoding='utf-8', errors='replace').read()


STR = re.compile(r'"(?:\\.|[^"\\\n])*"')
CMT = re.compile(r'//[^\n]*|/\*.*?\*/', re.S)
WORD = re.compile(r'\b[A-Z]\w+\b')


def code_only(s):
    s = CMT.sub('', s)
    s = STR.sub('""', s)
    return re.sub(r'^\s*(import|package) .*$', '', s, flags=re.M)


main_names = {os.path.basename(p)[:-5] for p in walk('src/main/java')}
gt_words = set()
for p in walk(G):
    gt_words |= {w for w in WORD.findall(code_only(txt(p))) if w in main_names}

files = [p for p in walk(T) if '/support/' not in p and '/architecture/' not in p]
JAVA_READ = re.compile(r'"([^"\n]*?/)?([A-Z]\w+)\.java"')

# logic coverage: main classes called from code (not strings) by any test that reads no .java source
logic_words = set()
info = {}
for p in files:
    s = txt(p)
    own = os.path.basename(p)[:-5]
    refs = {w for w in WORD.findall(code_only(s)) if w in main_names and w != own}
    info[p] = (s, refs)
    if not JAVA_READ.search(s):
        logic_words |= refs

rows = []
for p in files:
    s, refs = info[p]
    javas = JAVA_READ.findall(s)
    if not javas:
        continue
    read_classes = sorted({j[1] for j in javas})
    data = len(re.findall(r'\.(json|png|ogg|mcmeta|nbt)"', s))
    tests = len(re.findall(r'@(Test|ParameterizedTest)\b', s))
    pos = len(re.findall(r'assertContains\(|assertShowsEnglish\(|assertTrue\([^;]*?\.contains\(', s))
    neg = len(re.findall(r'assertNotContains\(|assertFalse\([^;]*?\.contains\(', s))
    scans_java = bool(re.search(r'Files\.(walk|list)\(', s)) and bool(re.search(r'mainJava|src/main/java|SOURCE', s))
    gt = [c for c in read_classes if c in gt_words]
    lg = [c for c in read_classes if c in logic_words]
    unc = [c for c in read_classes if c not in gt_words and c not in logic_words and c in main_names]
    gone = [c for c in read_classes if c not in main_names]
    calls = sorted(refs)
    reflect = bool(re.search(r'Class\.forName|getDeclaredField|getDeclaredMethod', s))
    others = len(re.findall(r'assert(Equals|NotEquals|Same|Null|NotNull|Throws|ArrayEquals|InOrder)\(', s))
    pure_target = [c for c in read_classes if re.search(r'(Rules|Tuning|Geometry|Layout|Table|Spec)$', c)]
    if calls or data or reflect:
        cat = 'TRIM'
    elif scans_java:
        cat = 'MOVE'
    elif pos == 0 and neg > 0:
        cat = 'DELETE-retired'
    elif not unc:
        cat = 'DELETE-covered'
    else:
        cat = 'REPLACE'
    rows.append(dict(cat=cat, file=p[len(T) + 1:], tests=tests, pos=pos, neg=neg,
                     reads=' '.join(read_classes), gametest=' '.join(gt), logic=' '.join(lg),
                     uncovered=' '.join(unc), gone=' '.join(gone), calls=' '.join(calls), data=data, other_asserts=others, pure_target=' '.join(pure_target)))

with open(sys.argv[2], 'w', newline='', encoding='utf-8') as f:
    w = csv.DictWriter(f, fieldnames=list(rows[0]))
    w.writeheader()
    w.writerows(sorted(rows, key=lambda r: (r['cat'], r['file'])))
c, t, a = collections.Counter(), collections.Counter(), collections.Counter()
for r in rows:
    c[r['cat']] += 1; t[r['cat']] += r['tests']; a[r['cat']] += r['pos'] + r['neg']
for k in sorted(c):
    print(f"{k:16} files {c[k]:4} tests {t[k]:4} asserts {a[k]:5}")
print('total', len(rows), sum(t.values()))
