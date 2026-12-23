import sys,collections as C,statistics as T
N='/tmp/claude-0/s/823205661381/scratchpad/breaker-cases/night/'
for f in sys.argv[1:]:
    E={};U={};X=C.defaultdict(list);Z=C.defaultdict(list);J=C.defaultdict(list)
    for l in open(N+f+'.txt'):
        q=l.split()
        if not q:continue
        if q[0]=='E':E[q[2],int(q[3])]=(q[4],q[5],int(q[7])/30)
        if q[0]=='U':U[q[2],int(q[3])]=dict(zip(q[4::2],q[5::2]))
        if q[0]=='X':X[q[2]].append((int(q[4]),int(q[6]),int(q[8]),q[9] if len(q)>9 else ''))
        if q[0]=='Z':Z[q[2],int(q[3])].append(q)
        if q[0]=='JAWAN':J[q[1]].append(q)
    for p in J:
        ks=[k for k in E if k[0]==p];n=len(ks);e=[E[k] for k in ks];u=[U[k] for k in ks]
        h=[C.Counter(E[k][0] for k in ks if (k[1]<=120)==b) for b in(True,False)]
        wy=[k for k in ks if E[k][0]=='DEAD' and E[k][1] in('Collect','Mark')]
        g=lambda q:q[q.index('gait')+1]
        way=[q for k in ks for q in Z[k] if q[6] in('Collect','Mark')]
        print(f,p,n,dict(h[0]),dict(h[1]),'| deaths',dict(C.Counter(v[1] for v in e if v[0]=='DEAD')),'at s',sorted(round(v[2]) for v in e if v[0]=='DEAD'),'| lost',round(T.mean(float(q[7]) for q in J[p])),'enemies killed',round(T.mean(float(q[9]) for q in J[p]),1))
        print('    hut lowest median',T.median(float(x['hutlow']) for x in u),'min',min(float(x['hutlow']) for x in u),'damaged',sum(float(x['hutlow'])<100 for x in u),'fell',sum(x['fell']=='true' for x in u),'| West within 15 m in',sum(x['westnear']!='-1' for x in u),'| West alive at end of defence',C.Counter(x['westatend'] for x in u),'all',round(T.mean(int(x['allatend']) for x in u if x['allatend']!='-1'),1))
        print('    devices fired',C.Counter(x[0] for x in X[p]),'men killed',{d:sum(x[2] for x in X[p] if x[0]==d) for d in(1,2)},C.Counter(y for x in X[p] for y in x[3].split(',') if y),'times s',{d:T.median([x[1]/30 for x in X[p] if x[0]==d]or[0]) for d in(1,2)})
        print('    trench: sent',sum(x['sent']!='-1' for x in u),'reached',sum(x['trench']!='-1' for x in u),'at s median',T.median([int(x['trench'])/30 for x in u if x['trench']!='-1']or[0]),'sent at',T.median([int(x['sent'])/30 for x in u if x['sent']!='-1']or[0]),'| hits on the way',len(way),dict(C.Counter(g(q) for q in way)),'deaths there',len(wy),'last hit sprinting',sum(g(Z[k][-1])=='SPRINT' for k in wy))
