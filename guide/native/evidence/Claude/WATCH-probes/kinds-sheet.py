from PIL import Image,ImageDraw
import numpy as np,glob,re,os
V='/tmp/claude-0/s/823205661381/scratchpad/motion10/'
K=['0soldier']+sorted({os.path.basename(f).split('-')[1] for f in glob.glob(V+'far-*')}-{'0soldier'})
def L(f,s=None,m=0):
    i=Image.open(V+f+'.png').convert('RGB'); return i.resize(s,m) if s else i
P=Image.new('RGB',(12*300,3*300))
for c in range(12):
    for r,a in enumerate((25,90,180)): P.paste(L('head-%02d-%d'%(c+1,a),(300,300),3),(c%12*300,r*300))
P.crop((0,0,1800,900)).save(V+'heads1.jpg',quality=88);P.crop((1800,0,3600,900)).save(V+'heads2.jpg',quality=88)
for d in(20,40):
    P=Image.new('RGB',(13*176,6*212));D=ImageDraw.Draw(P)
    for c,k in enumerate(K):
        for r,(p,a) in enumerate((p,a) for p in('far','out') for a in(0,90,180)):
            im=L('%s-%s-%d-%d'%(p,k,d,a)); 
            z=2.2; P.paste(im.resize((176,212),0),(c*176,r*212))
        D.text((c*176+3,2),k,fill=(200,0,0))
    P.save(V+'player%d.png'%d)
# true-size strip x2 nothing; overlap of outlines
def mask(k,d,a): return np.asarray(L('out-%s-%d-%d'%(k,d,a)))[:,:,0]<128
for d in(20,40):
    for a in(0,90,180):
        print('dist',d,'from',a,'height px',{k[:6]:int(np.ptp(np.where(mask(k,d,a))[0])+1) for k in K})
        M=[mask(k,d,a) for k in K]
        for i in range(13):
            o=sorted(((M[i]^M[j]).sum()/((M[i]|M[j]).sum()),K[j]) for j in range(13) if j!=i)[:2]
            print('  %-14s nearest'%K[i],['%s %.2f'%(n,x) for x,n in o])
for d in(20,):
    for a in(0,180):
        print('mean colour',a,{k[:7]:tuple(int(v) for v in np.asarray(L('far-%s-%d-%d'%(k,d,a)))[mask(k,d,a)].mean(0)) for k in K})
ts=[50,53,56,59,62,112,116,122,150]; tf=[182,185,188,191,194,197,200,205,212,229]
for part,ks in((1,range(1,7)),(2,range(7,13))):
  for nm,tt in(('run',ts),('fall',tf)):
    P=Image.new('RGB',(len(tt)*230,6*230));D=ImageDraw.Draw(P)
    for r,k in enumerate(ks):
        for c,t in enumerate(tt): P.paste(L('move-%02d-%d-%d'%(k,110,t),(230,230),3),(c*230,r*230)); D.text((c*230+3,r*230+3),'%d t%d'%(k,t),fill=(255,255,0))
    P.save(V+'%s%d.jpg'%(nm,part),quality=88)
