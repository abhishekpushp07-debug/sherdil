import sys,collections as C
L=['RANGROOT','JAWAN','COMMANDO','SHERDIL'];P=['yard','staysUp','charges','shelfPlayer','varies','waits','bursts','moves','rises']
def med(v):v=sorted(v);return v[len(v)//2] if len(v)%2 else (v[len(v)//2-1]+v[len(v)//2])/2
for f in sys.argv[1:]:
    D=C.defaultdict(list)
    for l in open(f):
        q=l.split()
        if len(q)in(18,20) and q[0] in L:D[q[1],q[0]].append(q)
    print('==',f)
    for p in P:
        for l in L:
            r=D[p,l]
            if not r:continue
            n=len(r);g=lambda i:[float(x[i]) for x in r];e=C.Counter(x[3] for x in r);b=C.Counter()
            for x in r:
                for y in (x[19] if len(x)>19 and x[19]!='-' else '').split(';'):
                    if y:b[y.split('=')[0]]+=int(y.split('=')[1])
            print(f"{p:12}{l:9} n{n:3} rounds {sum(g(5))/n:5.1f} warn {sum(g(6))/n:5.1f} lost med {med(g(7)):5.1f} mean {sum(g(7))/n:5.1f} max {max(g(7)):5.1f} | dead {e['DEAD']} hut {e['HUT']} held {e['HELD']} to {e['TIMEOUT']} | foes dead {sum(g(9)):.0f} no round {sum(g(10)):.0f} | far {max(g(13)):.0f} distinct {len({x[15] for x in r})} nights-with-rounds {sum(x>0 for x in g(5))} unhurt {sum(x==0 for x in g(7))} surr {sum(g(16)):.0f} {dict(b)}")
