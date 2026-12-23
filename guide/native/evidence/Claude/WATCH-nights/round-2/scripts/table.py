import sys,collections as C
suf=sys.argv[1]
P=['yard','staysUp','shelfPlayer','varies','waits','bursts','moves'];L=['RANGROOT','JAWAN','COMMANDO','SHERDIL']
D=C.defaultdict(list);R=C.defaultdict(list);H=C.defaultdict(C.Counter)
for c in '1234':
    for l in open(f'night/col{c}{suf}.txt'):
        q=l.split()
        if not q:continue
        if q[0] in L:D[q[1],q[0],c].append(q)
        elif q[0]=='R':R[q[2],q[1],c].append(q)
        elif q[0]=='H' and len(q)>4:
            for y in q[4].split(';'):k,v=y.split('=');H[c][k]+=int(v)
        elif q[0]=='W':print('col',c,l.strip())
for p in P:
    for l in L:
        for c in '1234':
            r=D[p,l,c]
            if not r:continue
            n=len(r);rr=R[p,l,c];a=[q for q in rr if q[-2]!='true'];b=[q for q in rr if q[-2]=='true'];h=lambda x:sum(q[-1]=='true' for q in x);g=lambda i:sum(float(q[i]) for q in r)
            print(f"{p} {l} c{c} n{n} aimed {len(a)/n:.1f} ({h(a)}/{len(a)}) blind {len(b)/n:.1f} ({h(b)}/{len(b)}) warn {g(6)/n:.1f} lost {g(7)/n:.0f} dead {sum(q[3]=='DEAD' for q in r)} other {sum(q[3] not in('DEAD','HELD') for q in r)} nofire {g(10):.0f}/{g(9):.0f} silent {sum(q[5]=='0' for q in r)}")
for c in H:print('told col',c,dict(H[c].most_common(12)))
