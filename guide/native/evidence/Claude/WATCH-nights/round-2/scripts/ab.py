# ab.py suffix: table A against B, prone times, deaths of `follows` by step
import sys,collections as C,statistics as T
suf=sys.argv[1]
P=['follows','yard','staysUp','shelfPlayer','varies','waits','bursts','moves','rises','open','shelf','tank'];L=['RANGROOT','JAWAN','COMMANDO','SHERDIL']
D=C.defaultdict(list);R=C.defaultdict(list);E=C.defaultdict(list);F=C.defaultdict(dict)
for c in 'AB':
    for l in open(f'night/ab{c}{suf}.txt'):
        q=l.split()
        if not q:continue
        if q[0] in L:D[q[1],q[0],c].append(q)
        elif q[0]=='R':R[q[2],q[1],c].append(q)
        elif q[0]=='E':E[q[2],q[1],c].append(q)
        elif q[0]=='F':F[q[2],q[1],c][q[3]]=q[4]
        elif q[0] not in 'HMTWLNDVC':print('?',l[:150].strip())
for p in P:
    for l in L:
        for c in 'AB':
            r=D[p,l,c]
            if not r:continue
            n=len(r);rr=R[p,l,c];a=[q for q in rr if q[-2]!='true'];b=[q for q in rr if q[-2]=='true'];h=lambda x:sum(q[-1]=='true' for q in x);g=lambda i:sum(float(q[i]) for q in r)
            ends=dict(C.Counter(q[3] for q in r));st=dict(C.Counter(q[5] for q in E[p,l,c] if q[4]=='DEAD'))
            pr=[tuple(map(int,x.split('=')[1].split(','))) for v in F[p,l,c].values() if v!='-' for x in v.split(';')]
            pr1=[x for x in pr if x[0]>=30]
            print(f"{p} {l} {c} n{n} {ends} {st if st else ''} lost {g(7)/n:.0f} aimed {len(a)/n:.1f}({h(a)}) blind {len(b)/n:.1f}({h(b)}) nofire {g(10):.0f}/{g(9):.0f}={100*g(10)/max(1,g(9)):.0f}% silent {sum(q[5]=='0' for q in r)} | prone>1s {len(pr1)/n:.1f} of {len(pr)/n:.1f}, total med {T.median(x[0] for x in pr1)/30 if pr1 else 0:.0f}s max {max([x[0] for x in pr]or[0])/30:.0f}s longest med {T.median(x[1] for x in pr1)/30 if pr1 else 0:.0f}s max {max([x[1] for x in pr]or[0])/30:.0f}s")
for l in L:
    for c in 'AB':
        for q in E['follows',l,c]:
            if q[4]!='WON':print(' '.join(q))
