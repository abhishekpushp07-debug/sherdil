# why.py file player... : what he was doing when each round hit him, and by whom, whole night (Z lines), wins and deaths apart
import sys,collections as C
f=sys.argv[1]
g=lambda i:'guard' if i<103 else 'S' if i<107 else 'SE' if i<112 else 'W'
end={};Z=C.defaultdict(list)
rows=[l.split() for l in open(f) if l[:2] in('Z ','E ')]
for q in rows:
    if q[0]=='E':end[q[2],q[3]]=q[4]
    else:Z[q[2],q[3]].append(q)
for p in sys.argv[2:]:
    n=[k for k in end if k[0]==p]
    act=C.Counter();who=C.Counter();ph=C.Counter();fr=C.Counter();first=[]
    for k in n:
        for q in Z[k]:
            d=dict(zip(q[20::2],q[21::2]));s=int(d['sinceMyShot'])
            a='reloading' if d['act']=='Reload' else 'empty' if d['rounds']=='0' else 'running/walking, not firing' if d['moves']=='true' and s>10 else 'moving and firing' if d['moves']=='true' else 'ducked' if q[19]=='DUCKED' else 'still, firing' if s<=20 else 'still, not firing'
            act[a]+=1;who[g(int(q[8]))]+=1;ph[q[6]]+=1
    t=sum(act.values())
    print(p,'nights',len(n),dict(C.Counter(end[k] for k in n)),'hits/night',round(t/len(n),1),{a:f'{100*c/t:.0f}%' for a,c in act.most_common()},dict(who),dict(ph))
