import numpy as np, glob, re, json, sys, math
C=list('FGRVTLSAMH')+['trap','seta','!laco','!coroa','none']
def dense(p,n=160):
    p=np.asarray(p,float); d=np.hypot(*np.diff(p,axis=0).T); s=np.r_[0,np.cumsum(d)]
    if s[-1]<1e-9: return np.repeat(p[:1],n,0)
    t=np.linspace(0,s[-1],n); return np.c_[np.interp(t,s,p[:,0]),np.interp(t,s,p[:,1])]
def base(c,r):
    U=r.uniform; closed=False
    if c=='F':
        a=U(.25,.75); p=[(a,0),(1,U(.85,1.05)),(0,U(.85,1.05)),(a,0)]; closed=True
        if r.random()<.25: p=[(x,1-y) for x,y in p]
    elif c=='G':
        h=U(.55,1.9); a=U(.35,.65); p=[(0,h),(a,0),(1,h*U(.8,1.2))]
        if r.random()<.45: p=[(x,-y) for x,y in p]
    elif c=='R':
        k=r.random()
        if k<.5: m=U(.0,.35); p=[(U(.5,.8),0),(U(0,.2),.5+m/2),(U(.8,1),.5-m/2),(U(.2,.5),1)]
        elif k<.68: p=[(0,0),(1,U(-.1,.1)),(U(0,.1),1),(1,1)]
        else:
            n=r.integers(3,7); h=U(.35,1.1); p=[(i/n*U(.97,1.03),(i%2)*h*U(.85,1.1)) for i in range(n+1)]
        if r.random()<.5: p=[(-x,y) for x,y in p]
        if r.random()<.25: p=[(y,x) for x,y in p]
    elif c=='V': a=U(0,2*math.pi); b=U(-.07,.07); p=[(0,0),(.5*math.cos(a)-b*math.sin(a),.5*math.sin(a)+b*math.cos(a)),(math.cos(a),math.sin(a))]
    elif c=='T': w=U(.6,1.6); p=[(0,0),(w,0),(w,1),(0,1),(0,0)]; closed=True
    elif c=='L':
        t=np.linspace(0,2*math.pi*U(.93,1.1),60); w=U(.7,1.4); p=np.c_[np.cos(t)*w,np.sin(t)*(1+U(-.12,.12)*t/6.3)]; closed=True
    elif c=='S':
        n=U(1.45,3.6); t=np.linspace(0,1,120); a=t*n*2*math.pi; q=U(.0,.14); R=q+(1-q)*t**U(.75,1.2); p=np.c_[np.cos(a)*R,np.sin(a)*R]
    elif c=='A':
        t=np.linspace(0,2*math.pi,90); h=U(.4,1.1); p=np.c_[np.sin(t)*(1+U(-.18,.18)*np.sign(np.sin(t))),h*.5*np.sin(2*t)]; closed=True
        if r.random()<.2: p=p[:,::-1]
    elif c=='M':
        d=U(.7,1.6)
        if r.random()<.55: t=np.linspace(math.pi,0,24); p=[(-1,-d)]+[(math.cos(a),math.sin(a)*U(.8,1)) for a in t]+[(1,-d*U(.85,1.15))]
        else: o=U(-.12,.12); p=[(-1-o,-d),(-1,.8),(1,.8),(1+o,-d*U(.85,1.15))]
        k=r.random(); p=np.array(p)
        if k<.25: p=-p
        elif k<.42: p=p[:,::-1]
        elif k<.59: p=p[:,::-1]*[-1,1]
    elif c=='H': a=-math.pi/2+np.arange(6)*math.pi*4/5; p=np.c_[np.cos(a),np.sin(a)]; closed=True
    elif c=='trap':
        w=U(.55,1.3); i=U(0,.15); p=np.array([(0,0),(w,0),(i,1),(w-i*U(0,1),1),(0,0)]); closed=True
        if r.random()<.35: p=p[:,::-1]
    elif c=='seta':
        h=U(.25,.5); p=np.array([(0,0),(1,0),(1-h,-h*U(.7,1.2)),(1,0),(1-h,h*U(.7,1.2))]); a=r.choice([0,90,180,270,45,-45,135,-135]); a=math.radians(a); p=p@np.array([[math.cos(a),math.sin(a)],[-math.sin(a),math.cos(a)]])
    elif c=='!laco':
        t=np.linspace(-1,1,60)*U(3.6,4.3); k=U(.9,1.5); p=np.c_[t*U(.15,.32)-np.sin(t)*.9*k*np.exp(-(t/3.2)**2),-np.cos(t)*.9*np.exp(-(t/4)**2)*1.]
        if r.random()<.6: # o desenho que o livro mostra
            p=np.array([(0,1),(.2,.75),(.5,.45),(.68,.2),(.62,.03),(.5,0),(.38,.03),(.32,.2),(.5,.45),(.8,.75),(1,1)])*[U(.7,1.5),1]; p[3:8,0]=p[3:8].mean(0)[0]+(p[3:8,0]-p[3:8].mean(0)[0])*U(.8,1.7)
    elif c=='!coroa': m=U(.4,.7); p=[(0,1),(0,0),(.27,m),(.5,U(-.1,.1)),(.73,m),(1,0),(1,1),(0,1)]; closed=True
    else:
        k=r.random()
        if k<.5: n=r.integers(4,9); p=np.cumsum(r.normal(0,1,(n,2)),0); q=dense(p,120); w=r.integers(5,25); p=np.c_[np.convolve(q[:,0],np.ones(w)/w,'valid'),np.convolve(q[:,1],np.ones(w)/w,'valid')]
        elif k<.7: t=np.linspace(0,U(1.6,3)*2*math.pi,100); p=np.c_[t*.35,np.sin(t)]
        else: p=r.uniform(0,1,(r.integers(5,10),2))
    return np.asarray(p,float),closed
def warp(p,r,hard=1.):
    """rotacao, proporcao, tremida larga e poucos pontos: a mao de verdade no mouse"""
    a=math.radians(r.normal(0,11*hard)); p=p-p.mean(0); s=np.abs(p).max()+1e-9; p=p/s
    p=p*np.exp(r.normal(0,.14*hard,2)); p[:,0]+=p[:,1]*r.normal(0,.09*hard); p=p@np.array([[math.cos(a),math.sin(a)],[-math.sin(a),math.cos(a)]])
    n=len(p); t=np.linspace(0,1,n)
    for f in (1,2,3): p=p+np.outer(np.sin(2*math.pi*(f*t+r.random())),r.normal(0,.045*hard/f,2))
    p=p+r.normal(0,.008*hard,p.shape); return p
def synth(c,r,hard=1.):
    p,cl=base(c,r); q=dense(p,200)
    if cl:
        if r.random()<.55: k=r.integers(200); q=np.r_[q[k:],q[1:k+1]]
        e=int(r.normal(0,11*hard)); q=q[:200+e] if e<0 else np.r_[q,q[1:1+e]]
    elif c!='V':
        pass
    if r.random()<.5: q=q[::-1]
    w=int(abs(r.normal(0,9*hard)))*2+1
    if w>1: z=np.pad(q,((w//2,w//2),(0,0)),'edge'); q=np.c_[np.convolve(z[:,0],np.ones(w)/w,'valid'),np.convolve(z[:,1],np.ones(w)/w,'valid')]
    q=warp(q,r,hard)
    if c!='V' and r.random()<.2: h=r.normal(0,.07,2); q=np.r_[q[:1]+h,q] if r.random()<.5 else np.r_[q,q[-1:]+h]
    n=int(np.exp(r.uniform(math.log(14),math.log(140)))); i=np.unique(np.linspace(0,len(q)-1,n).astype(int)); return q[i]
def real():
    """gestos de gente: (classe, pessoa, pontos)"""
    M=dict(triangle='F',caret='G',v='G',rectangle='T',circle='L',star='H',delete_mark='trap',arrow='seta',pigtail='!laco',left_sq_bracket='M',right_sq_bracket='M',question_mark='none',left_curly_brace='none',right_curly_brace='none',x='none'); o=[]
    for f in glob.glob('/tmp/rec/s1/data/templates/*/*/*.xml'):
        n=re.sub(r'\d+\.xml$','',f.split('/')[-1])
        if n in M:
            x=open(f,encoding='utf-8-sig').read(); o.append((M[n],f.split('/')[-3],np.array(re.findall(r'X="(-?\d+)" Y="(-?\d+)"',x),float)))
    Q=dict(triangle='F',lightning='R',zigzag='R',line='V',square='T',circle='L',star='H',hourglass='trap')
    for n,c in Q.items():
        for i,l in enumerate(open(f'/tmp/rec/qd/public/sketches/{n}.ndjson')):
            try: d=json.loads(l)
            except Exception: continue
            g=d['drawing']
            if d.get('recognized') and len(g)==1 and not (n=='lightning' and len(g[0][0])>40 and math.hypot(g[0][0][0]-g[0][0][-1],g[0][1][0]-g[0][1][-1])<40): o.append((c,'qd%d'%(i%5),np.c_[g[0][0],g[0][1]].astype(float)))
    return o
G=6
def feat(p):
    p=np.asarray(p,float); lo,hi=p.min(0),p.max(0); s=max((hi-lo).max(),1e-6); p=(p-(lo+hi)/2)/s+.5; asp=(hi-lo).min()/s
    L=np.hypot(*np.diff(p,axis=0).T).sum(); q=dense(p,65); d=np.diff(q,axis=0); m=(q[1:]+q[:-1])/2; a=np.arctan2(d[:,1],d[:,0])
    f=np.zeros((4,G,G)); o=(a%math.pi)/(math.pi/4); oi=np.floor(o).astype(int); of=o-oi; x=np.clip(m*(G-1),0,G-1-1e-6); xi=np.floor(x).astype(int); xf=x-xi
    for b,bw in ((oi%4,1-of),((oi+1)%4,of)):
        for dx in (0,1):
            for dy in (0,1): np.add.at(f,(b,xi[:,1]+dy,xi[:,0]+dx),bw*(xf[:,0] if dx else 1-xf[:,0])*(xf[:,1] if dy else 1-xf[:,1]))
    f=np.sqrt(f/64*G)
    def turn(k): v=q[k:]-q[:-k]; b=np.arctan2(v[:,1],v[:,0]); z=b[k:]-b[:-k]; return (z+math.pi)%(2*math.pi)-math.pi
    t1=turn(1); t4=turn(4); ab=np.abs(t4); pk=[]; z=ab.copy()
    for _ in range(7): i=int(z.argmax()); pk.append(z[i]/math.pi); z[max(0,i-5):i+6]=0
    h=np.histogram(ab/math.pi,8,(0,1.0001))[0]/len(ab); c=q.mean(0); r=np.hypot(*(q-c).T); ang=np.arctan2(q[:,1]-c[1],q[:,0]-c[0]); w=((np.diff(ang)+math.pi)%(2*math.pi)-math.pi)
    sm=t1; area=abs((q[:-1,0]*q[1:,1]-q[1:,0]*q[:-1,1]).sum()+q[-1,0]*q[0,1]-q[0,0]*q[-1,1])/2
    g=[asp,np.hypot(*(q[0]-q[-1])),min(L,12)/6,np.abs(sm).sum()/(2*math.pi)/3,abs(sm.sum())/(2*math.pi),abs(w.sum())/(2*math.pi)/2,r.min()/max(r.max(),1e-6),r.std()*3,area,4*math.pi*area/max((L+np.hypot(*(q[0]-q[-1])))**2,1e-6)]
    e=np.zeros((G,G))
    for pt in (q[0],q[-1]):
        y=np.clip(pt*(G-1),0,G-1-1e-6); i=np.floor(y).astype(int); u=y-i
        for dx in (0,1):
            for dy in (0,1): e[i[1]+dy,i[0]+dx]+=(u[0] if dx else 1-u[0])*(u[1] if dy else 1-u[1])
    return np.r_[f.ravel(),e.ravel(),g,pk,h]
