# deaths.py LEVEL file players... : how each lost night ends, from the Z lines (hits on him)
import sys,collections as C
lev,f=sys.argv[1:3];pl=sys.argv[3:]
g=lambda i:'guard' if i<103 else 'S' if i<107 else 'SE' if i<112 else 'W'
Z=C.defaultdict(list);E={}
for l in open(f):
    q=l.split()
    if len(q)<4 or q[1]!=lev:continue
    if q[0]=='Z':
        # Z lev name seed tick rel step by id cause | dist v seen v ever v blind v | stance guard | act v ...
        d=dict(t=int(q[4]),a=int(q[5]),step=q[6],by=int(q[8]),cause=q[9])
        d.update(zip(q[10:18:2],q[11:18:2]));d['stance'],d['guard']=q[18],q[19];d.update(zip(q[20::2],q[21::2]));Z[q[2],q[3]].append(d)
    if q[0]=='E':E[q[2],q[3]]=q
tot=C.defaultdict(C.Counter)
for (p,s),e in sorted(E.items(),key=lambda x:(pl.index(x[0][0]) if x[0][0] in pl else 99,x[0][1])):
    if p not in pl or e[4]!='DEAD':continue
    z=Z[p,s];k=len(z)-1
    while k>0 and z[k]['t']-z[k-1]['t']<=300:k-=1
    st=z[k:];last=z[-1];c=C.Counter(g(d['by'])+str(d['by']) for d in st)
    print(p,s,'at',round(last['a']/30),'s',last['step'],'| last fight',round((last['t']-st[0]['t'])/30,1),'s hits',len(st),dict(c),'dist',st[0]['dist'],'->',last['dist'],'| seen',sum(d['seen']=='true' for d in st),'never',sum(d['ever']=='false' for d in st),'blind',sum(d['blind']=='true' for d in st),'|',dict(C.Counter(d['guard'] for d in st)),'moves',sum(d['moves']=='true' for d in st),'reload',sum(d['act']=='Reload' for d in st),'| last: rounds',last['rounds'],'left',last['left'],'s since my shot',round(int(last['sinceMyShot'])/30,1),'act',last['act'],'aimsAt',last['aimsAt'],'seeing him',last['seeing'],'visible',last['visible'],'me',last['me'],'foe',last['foe'],'hp after first hit',st[0]['hp'])
    t=tot[p];t['n']+=1;t['hits']+=len(st)
    for d in st:
        t['by_'+g(d['by'])]+=1;t['seen']+=d['seen']=='true';t['neverseen']+=d['ever']=='false';t['blind']+=d['blind']=='true';t['g_'+d['guard']]+=1;t['moves']+=d['moves']=='true';t['reload']+=d['act']=='Reload';t['empty']+=d['rounds']=='0';t['lit']+=d['lit']=='true';t['multi']+=int(d['seeing'])>1
for p in tot:print(p,dict(tot[p]))
