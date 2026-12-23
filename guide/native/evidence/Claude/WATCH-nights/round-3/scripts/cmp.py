# cmp.py file : wins/deaths/health/rounds by player and half, plus kept rounds, flat, movement, in-step starts
import sys,collections as C,statistics as T
R=C.defaultdict(list);J=C.defaultdict(C.Counter);I=C.defaultdict(list);RR=C.defaultdict(list)
for f in sys.argv[1:]:
  for l in open(f):
    q=l.split()
    if not q:continue
    if q[0] in('RANGROOT','JAWAN','COMMANDO','SHERDIL'):R[q[1]].append(q)
    elif q[0]=='J':J[q[2]][q[-1]]+=1
    elif q[0]=='I':I[q[2]].append(q)
    elif q[0]=='R':RR[q[2]].append(q)
for p,r in R.items():
    n=len(r);h=[C.Counter(q[3] for q in r if (int(q[2])<=120)==b) for b in(True,False)]
    g=lambda i:sum(float(q[i]) for q in r)/n
    s=lambda i:sum(int(q[i]) for q in I[p])
    st=[int(x.split(':')[1]) for q in I[p] if q[-1]!='-' for x in q[-1].split(';')]
    b=sum(q[-2]=='true' for q in RR[p]);bh=sum(q[-2]=='true' and q[-1]=='true' for q in RR[p]);ah=sum(q[-2]!='true' and q[-1]=='true' for q in RR[p])
    print(f"{p:11} n{n} {dict(h[0])} {dict(h[1])} lost {g(7):.0f} aimed {(len(RR[p])-b)/n:.1f}({ah/n:.1f}) blind {b/n:.1f}({bh/n:.2f}) kept {J[p]['false']/n:.2f} neverfired {100*g(10)/max(.01,g(9)):.0f}% of {g(9):.1f} silent {sum(q[5]=='0' for q in r)}"+(f" moving {100*s(7)/max(1,s(5)):.0f}% open&still {100*s(9)/max(1,s(5)):.0f}% flat {100*s(11)/max(1,s(5)):.1f}% starts3+/night {len(st)/n:.1f} max {max(st or[0])} of4+ {sum(x>=4 for x in st)} of6+ {sum(x>=6 for x in st)}" if I[p] else ''))
