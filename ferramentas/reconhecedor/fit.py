import numpy as np,sys
sys.path.insert(0,'/tmp/rec'); from train import K
d=np.load('d.npz'); Xa,Ya,Xb,Yb,Xs,Ys,Xr,Yr=[d[f'arr_{i}'] for i in range(8)]; X=np.r_[Xa,Xb]; Y=np.r_[Ya,Yb]; mu,sd=X.mean(0),X.std(0)+.05; N=lambda x:(x-mu)/sd
r=np.random.default_rng(0); H=72; nc=len(K); n=X.shape[1]; W=[r.normal(0,1/np.sqrt(n),(n,H)),r.normal(0,1/np.sqrt(H),(H,H)),r.normal(0,1/np.sqrt(H),(H,nc))]; B=[np.zeros(H),np.zeros(H),np.zeros(nc)]; Pm=[*W,*B]; M=[np.zeros_like(p) for p in Pm]; V=[np.zeros_like(p) for p in Pm]; Z=N(X).astype('f4'); T=np.eye(nc)[Y]*.94+.06/nc
def fw(x): a=np.maximum(0,x@W[0]+B[0]); b=np.maximum(0,a@W[1]+B[1]); return a,b,b@W[2]+B[2]
def sm(z): z=z-z.max(1,keepdims=True); e=np.exp(z); return e/e.sum(1,keepdims=True)
t=0; E=26; bs=256
for ep in range(E):
    o=r.permutation(len(Z)); lr=2e-3*(1+np.cos(np.pi*ep/E))/2+2e-5
    for i in range(0,len(o)-bs,bs):
        k=o[i:i+bs]; x=Z[k]*(r.random((bs,n))>.05); a=np.maximum(0,x@W[0]+B[0]); da=(r.random(a.shape)>.1)/.9; a=a*da; b=np.maximum(0,a@W[1]+B[1]); p=sm(b@W[2]+B[2]); g=(p-T[k])/bs; gW2=b.T@g; gb=(g@W[2].T)*(b>0); gW1=a.T@gb; ga=(gb@W[1].T)*(a>0)*da; gW0=x.T@ga; t+=1
        for j,(q,gr) in enumerate(zip(Pm,[gW0,gW1,gW2,ga.sum(0),gb.sum(0),g.sum(0)])):
            if j<3: gr=gr+1e-5*q
            M[j]=.9*M[j]+.1*gr; V[j]=.999*V[j]+.001*gr*gr; q-=lr*(M[j]/(1-.9**t))/(np.sqrt(V[j]/(1-.999**t))+1e-8)
def rep(nm,Xt,Yt):
    z=fw(N(Xt))[2]; z[:,[K.index('!laco'),K.index('!coroa')]]-=1e3*(~np.isin(Yt,[11,12]))[:,None]; p=sm(z); y=p.argmax(1); ten=Yt<10; print(nm,'total %.2f%%'%(100*(y==Yt).mean()),'so as dez %.2f%%'%(100*(y==Yt)[ten].mean()),'trocadas por outra runa %.2f%%'%(100*((y!=Yt)&(y<11))[ten].mean()))
    print('  ',' '.join(f'{K[c]}:{100*(y[Yt==c]==c).mean():.1f}' for c in range(nc) if (Yt==c).any())); bad={}
    for a,b in zip(Yt[y!=Yt],y[y!=Yt]): bad[K[a]+'>'+K[b]]=bad.get(K[a]+'>'+K[b],0)+1
    print('  ',sorted(bad.items(),key=lambda q:-q[1])[:12])
rep('gente',Xr,Yr); rep('sintetico',Xs,Ys); np.savez('net.npz',mu=mu,sd=sd,W0=W[0],W1=W[1],W2=W[2],B0=B[0],B1=B[1],B2=B[2])
