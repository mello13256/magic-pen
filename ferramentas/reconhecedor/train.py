import sys;sys.path.insert(0,'/tmp/rec')
from rec import *
from multiprocessing import Pool
K=['F','G','R','V','T','L','S','A','M','H','seta','!laco','!coroa','none']; MP={'trap':'A'}
def job(a):
    seed,n,hard=a; r=np.random.default_rng(seed); X=[];Y=[]
    for _ in range(n):
        c=C[r.integers(len(C))]
        if c=='none' and r.random()<.3: c='R'
        X.append(feat(synth(c,r,hard*r.uniform(.4,1.5) if c!='!coroa' else .7)).astype('f4')); Y.append(K.index(MP.get(c,c)))
    return X,Y
def aug(a):
    seed,l,n=a; r=np.random.default_rng(seed); X=[];Y=[]
    for c,_,p in l:
        for j in range(n):
            q=p if j==0 else warp(dense(p,120),r,r.uniform(.2,.9))
            if j and r.random()<.5: q=q[::-1]
            if j: m=int(np.exp(r.uniform(2.7,4.7))); q=q[np.unique(np.linspace(0,len(q)-1,m).astype(int))]
            X.append(feat(q).astype('f4')); Y.append(K.index(MP.get(c,c)))
    return X,Y
if __name__=='__main__':
    R=real(); te=[x for x in R if x[1] in('s02','s05','s09','qd0')]; tr=[x for x in R if x not in te] if 0 else [x for x in R if x[1] not in('s02','s05','s09','qd0')]
    rare=[x for x in tr if x[0] in('R','V')]*6
    with Pool(2) as P:
        a=P.map(job,[(i,4000,1.) for i in range(22)]); b=P.map(aug,[(100+i,(tr+rare)[i::8],6) for i in range(8)]); t=P.map(job,[(900+i,2500,1.15) for i in range(2)]); u=P.map(aug,[(0,te,1)])
    f=lambda z:(np.concatenate([x for x,_ in z]),np.concatenate([y for _,y in z]))
    np.savez('/tmp/rec/d.npz',*f(a),*f(b),*f(t),*f(u)); print([len(x) for x in f(a)+f(b)+f(t)+f(u)])
    # arquivos para comparar com o reconhecedor antigo
    r=np.random.default_rng(77)
    with open('/tmp/rec/test.txt','w') as o:
        for c,_,p in te:
            if c in 'FGRVTLSAMH': o.write(c+'|real|'+';'.join(f'{x:.3f},{y:.3f}' for x,y in p)+'\n')
        for i in range(3000):
            c='FGRVTLSAMH'[i%10]; o.write(c+'|sint|'+';'.join(f'{x*20:.3f},{y*20:.3f}' for x,y in synth(c,r,1.15*r.uniform(.4,1.5)))+'\n')
