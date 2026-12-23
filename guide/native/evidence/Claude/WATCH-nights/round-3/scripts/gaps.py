# gaps.py LEVEL file : from the L lines, during the first 210 s of the attack: overlapping fire, gaps without a warning or a round, his shots in them
import sys,collections as C,statistics as T
lev,f=sys.argv[1:3];S={};cur=None
for l in open(f):
    q=l.split()
    if not q:continue
    if q[0] in('RANGROOT','JAWAN','COMMANDO','SHERDIL'):cur=(q[1],q[2],int(q[4])-int(q[-2].split(',')[-1]) if q[-2].split(',')[-1]!='null' else 0) if q[0]==lev else None;S.setdefault(cur,[])
    elif q[0]=='L' and cur:S[cur].append(q)
P=C.defaultdict(lambda:C.defaultdict(list))
for (p,s,_end),L in ((k,v) for k,v in S.items() if k):
    end=min(6300,_end);busy=C.defaultdict(set);mine=[];first=None
    for q in L:
        t=int(q[2])
        if not 0<=t<end:continue
        if q[3]=='WARNING' and int(q[4])>102:
            for u in range(t,t+16):busy[u].add(q[4])
        elif q[3]=='ROUND_FROM':
            for u in range(t,t+4):busy[u].add(q[4])
        elif q[3]=='HE_FIRES_AT':mine.append(t)
    X=P[p];ts=sorted(busy)
    if not ts:X['silent'].append(1);continue
    two=sum(len(v)>1 for v in busy.values());X['two'].append(two);X['one'].append(len(busy))
    g=[b-a-1 for a,b in zip(ts,ts[1:]) if b-a>1];X['gaps']+=g;X['n'].append(len(g))
    X['mine'].append(len(mine));X['ingap'].append(sum(t not in busy and ts[0]<t<ts[-1] for t in mine));X['mineduring'].append(sum(ts[0]<=t<=ts[-1] for t in mine))
for p,X in P.items():
    if not X['two']:print(p,'silent',len(X['silent']));continue
    g=sorted(x/30 for x in X['gaps']);q=lambda a:g[min(len(g)-1,int(a*len(g)))] if g else 0
    print(f"{p:11} nights with fire {len(X['two'])} | overlap {100*sum(X['two'])/sum(X['one']):.0f}% of the time under warning or fire | gaps a night {len(g)/len(X['two']):.1f} s: 10% {q(.1):.1f} 25% {q(.25):.1f} median {q(.5):.1f} 75% {q(.75):.1f} | gaps under 0.6 s {100*sum(x<.6 for x in g)/max(1,len(g)):.0f}% 0.6-2 {100*sum(.6<=x<2 for x in g)/max(1,len(g)):.0f}% 2-10 {100*sum(2<=x<10 for x in g)/max(1,len(g)):.0f}% longer {100*sum(x>=10 for x in g)/max(1,len(g)):.0f}% | his rounds in gaps {100*sum(X['ingap'])/max(1,sum(X['mineduring'])):.0f}% of {sum(X['mineduring'])/len(X['two']):.0f}")
