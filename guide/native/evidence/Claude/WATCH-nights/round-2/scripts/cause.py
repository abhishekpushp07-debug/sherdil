import sys,collections as C
from statistics import median
L=['RANGROOT','JAWAN','COMMANDO','SHERDIL'];P=['yard','staysUp','charges','shelfPlayer','varies','waits','bursts','moves']
M=C.defaultdict(list);R=C.defaultdict(list)
for l in open(sys.argv[1]):
    q=l.split()
    if q[0]=='M':M[q[2],q[1]].append(q)
    if q[0]=='R':R[q[2],q[1]].append(q)
def show(name,rs):
    c=C.Counter(r[6] for r in rs);n=len(rs)
    print(name,n,' '.join(f"{k}={v}({100*v//n}%)" for k,v in sorted(c.items(),key=lambda x:int(x[0].split('_')[0]) if x[0][0].isdigit() else 0)))
for p in P:
    for l in L:
        if M[p,l]:show(f"{p} {l}",M[p,l])
S=[r for p in P if p not in('charges','waits') for l in L for r in M[p,l]]
show('ALL FOUR SHOOTERS',S)
grp=lambda i:'S' if i<107 else 'SE' if i<112 else 'W'
for g in('S','SE','W'):show(' group '+g,[r for r in S if grp(int(r[4]))==g])
for w in sorted({r[6] for r in S}):
    s=[r for r in S if r[6]==w]
    print(w,'n',len(s),'dist med %.1f min %.1f max %.1f'%(median(float(r[8]) for r in s),min(float(r[8]) for r in s),max(float(r[8]) for r in s)),'ticks after my 1st shot med',median(int(r[12]) for r in s),'after he saw med',median(int(r[14]) for r in s),'cover known',sum(r[22]=='true' for r in s),C.Counter(r[19] for r in s).most_common(3),C.Counter(r[20] for r in s).most_common(3),'neverShotAt',sum(r[12]=='-1' for r in s))
print('ROUNDS: hits per round')
for p in P:
    for l in L:
        s=R[p,l]
        if s:
            b=[r for r in s if r[11]=='true'];o=[r for r in s if r[11]!='true'];h=lambda x:sum(r[-1]=='true' for r in x)
            print(p,l,'rounds',len(s),'hits',h(s),'%.0f%%'%(100*h(s)/len(s)),'dist med %.1f'%median(float(r[6]) for r in s),'blind',len([r for r in s if r[-2]=='true']), 'by guard',{g:(h([r for r in s if r[10]==g]),len([r for r in s if r[10]==g])) for g in sorted({r[10] for r in s})})
