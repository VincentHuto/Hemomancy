import csv,sys
rows=list(csv.DictReader(open(sys.argv[1],encoding='utf-8')))
def a(r): return int(r['pos'])+int(r['neg'])
def table(rs,cols,heads):
    print('| '+' | '.join(heads)+' |'); print('|'+'---|'*len(heads))
    for r in rs: print('| '+' | '.join(c(r) for c in cols)+' |')
    print()
f=lambda r:'`'+r['file']+'`'
print('Paths are under `src/test/java/com/vincenthuto/hemomancy/`.\n')
print('### A1. Delete: guards for retired code only\n')
table([r for r in rows if r['cat']=='DELETE-retired'],[f,lambda r:r['tests'],lambda r:str(a(r))],['File','Tests','Pins'])
print('### A2. Delete: every class it reads is exercised by another test\n')
table([r for r in rows if r['cat']=='DELETE-covered'],[f,lambda r:r['tests'],lambda r:str(a(r)),lambda r:' + '.join(x for x,k in (('GameTest','gametest'),('unit','logic')) if r[k])],['File','Tests','Pins','Covered by'])
def sug(r):
    if r['pure_target']: return 'rewrite against '+', '.join('`'+c+'`' for c in r['pure_target'].split())
    if r['file'].startswith('client/'): return 'delete (review clients check the look)'
    return 'delete unless it pins a bug fix'
R=[r for r in rows if r['cat']=='REPLACE']
R.sort(key=lambda r:(0 if r['pure_target'] else 1 if not r['file'].startswith('client/') else 2, r['file']))
print('### B. Delete or rewrite: no other test touches what it reads\n')
table(R,[f,lambda r:r['tests'],lambda r:str(a(r)),sug],['File','Tests','Pins','Suggestion'])
Tr=[r for r in rows if r['cat']=='TRIM']
dom=sorted([r for r in Tr if a(r)>int(r['other_asserts'])],key=lambda r:-a(r))
mix=sorted([r for r in Tr if a(r)<=int(r['other_asserts'])],key=lambda r:-a(r))
print('### C1. Trim: mostly pins (cut the pin lines; delete the file if nothing is left)\n')
table(dom,[f,lambda r:r['tests'],lambda r:str(a(r)),lambda r:r['other_asserts'],lambda r:r['data']],['File','Tests','Pins','Real asserts','Data reads'])
print('### C2. Trim: mostly real checks with a few pins (cut the pin lines)\n')
table(mix,[f,lambda r:r['tests'],lambda r:str(a(r)),lambda r:r['other_asserts']],['File','Tests','Pins','Real asserts'])
