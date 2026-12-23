# press.py suffix level players... : how far flanks, rushes and grenades get, per night
import sys,collections as C
suf,lev=sys.argv[1:3]
for p in sys.argv[3:]:
    for c in 'AB':
        k=C.Counter();n=0
        for l in open(f'night/ab{c}{suf}.txt'):
            q=l.split()
            if q[:3]==['N',lev,p]:
                n+=1
                for x in (q[4:] or [''])[0].split(';'):
                    if not x:continue
                    a,b=x.split('=');k[a]+=float(b)
        if n:print(p,lev,c,'n',n,{a:round(b,0) for a,b in sorted(k.items())})
