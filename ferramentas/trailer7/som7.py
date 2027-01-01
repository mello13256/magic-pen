import sys; sys.path.insert(0,'/tmp/t7')
from amostra import *
from edl import S as CUT,TOT
from scipy.ndimage import uniform_filter1d,maximum_filter1d,minimum_filter1d
from scipy.signal import lfilter
B=.6; N=int((TOT*B)*SR); mus=np.load('/tmp/t7/musica.npy')[:N]
E={}
for f in sorted(glob.glob('/tmp/hd7/sons_*.txt')):
    for l in open(f):
        q=l.split()
        if len(q)>=8: E.setdefault(q[1],[]).append((int(q[2]),q[3].replace(':','+').replace('/','+'),*map(float,q[4:8])))
C={}
def som(n,p):
    k=(n,round(p,2))
    if k not in C:
        f='/tmp/hd7/'+n
        if not os.path.exists(f): C[k]=None; return
        x=load(f); 
        if abs(p-1)>.01: t=np.arange(0,len(x)-1,p); i=t.astype(int); fr=(t-i)[:,None].astype('f4'); x=x[i]*(1-fr)+x[np.minimum(i+1,len(x)-1)]*fr
        C[k]=x
    return C[k]
sfx=np.zeros((N+SR*4,2),'f4'); sub=np.zeros((N+SR*4,2),'f4'); falta=set(); tot=0
FORA=('elytra','+step+','fire+fire','damage+hit','+idle','+say','ambient+cave','+loop')
for k,c in enumerate(CUT):
    n=c['n']; i0=round(c['i']*30); fr=c['b']*18; t0=c['q']*B; last={}; ultimo=k+1>=len(CUT) or CUT[k+1]['n'] in('titulo','fim','preto')
    for f,p,v,pi,d,s in sorted(E.get(n,[])):
        if f<i0 or f>=i0+fr or any(q in p for q in FORA): continue
        x=som(p,pi)
        if x is None: falta.add(p); continue
        g=min(1.5,v)**.8*max(.10,1-d/(20*max(1,v)+12)); ln=last.get(p[:-5],-9); g*=.45 if f-ln<3 else .7 if f-ln<8 else 1; last[p[:-5]]=f
        t=t0+(f-i0)/30; L=int(min(len(x),((t0+fr/30-t)+(1.4 if ultimo else .45))*SR)); y=x[:L].copy(); r=min(len(y),int(.35*SR)); y[-r:]*=np.linspace(1,0,r)[:,None]; a=(np.clip(s*.75,-1,1)+1)*np.pi/4; i=int(t*SR); y=y*np.array([np.cos(a),np.sin(a)],'f4')*1.41*g; sfx[i:i+len(y)]+=y; tot+=1
        if any(q in p for q in('explode','thunder','anvil_land','sonic_boom','impact')) and g>.3:
            m=int(.7*SR); u=np.arange(m)/SR; z=np.sin(2*np.pi*(44*u+2.2*(1-np.exp(-u*22))))*np.exp(-u*6.5)*np.minimum(1,u*400)*min(1,g)*.55; sub[i:i+m]=np.maximum(np.abs(sub[i:i+m]),0)*0+sub[i:i+m]*.5+np.c_[z,z]
print('sons',tot,'faltam',falta); sfx=sfx[:N]; sub=sub[:N]
def ir(d,br,seed):
    r=np.random.default_rng(seed); n=int(d*SR); t=np.arange(n)/SR; x=r.normal(0,1,(n,2))*np.exp(-6.9*t/d)[:,None]; x=sosfilt(butter(1,br,'low',fs=SR,output='sos'),x,axis=0); x=sosfilt(butter(2,220,'high',fs=SR,output='sos'),x,axis=0); return (x/np.sqrt((x**2).sum(0))).astype('f4')
H=ir(1.5,4200,7); w=np.stack([fftconvolve(sfx[:,c],H[:,c])[:N] for c in(0,1)],1).astype('f4'); sfx=np.tanh(sfx*1.1)+.16*w
# volumes
rm=lambda x:np.sqrt(np.convolve((x**2).mean(1),np.ones(SR)/SR,'same')); mus=sosfilt(butter(2,32,'high',fs=SR,output='sos'),mus,axis=0).astype('f4')
mus=mus/np.percentile(rm(mus),90)*.17; q=rm(sfx); sfx=sfx/np.percentile(q[q>1e-4],90)*.15
# a musica abre espaco para os golpes
e=maximum_filter1d(np.abs(sfx+sub).max(1),int(.03*SR)); e=uniform_filter1d(e,int(.12*SR)); duck=1-.42*np.clip((e-.10)/.35,0,1); out=mus*duck[:,None]+sfx*1.0+sub*.30
def comp(x,th=.28,ra=2.2):
    l=np.sqrt(uniform_filter1d((x**2).mean(1),int(.05*SR)))+1e-6; g=np.where(l>th/2,(l/(th/2))**(1/ra-1),1); g=uniform_filter1d(g,int(.08*SR)); return x*g[:,None]
out=comp(out)
def lim(x,c=.89,la=.004):
    p=np.abs(x).max(1); n=int(la*SR); g=np.minimum(1,c/np.maximum(p,1e-9)); g=minimum_filter1d(g,2*n+1); g=uniform_filter1d(g,2*n+1); return x*g[:,None]
import subprocess
def lufs(x): sf.write('/tmp/t7/_t.wav',x,SR,subtype='FLOAT'); r=subprocess.run(['ffmpeg','-v','info','-i','/tmp/t7/_t.wav','-af','ebur128=peak=true','-f','null','-'],capture_output=True,text=True).stderr; r=r[r.index('Summary'):]; return float(re.search(r'I:\s+(-?[\d.]+)',r)[1]),float(re.search(r'Peak:\s+(-?[\d.]+)',r)[1]),float(re.search(r'LRA:\s+(-?[\d.]+)',r)[1])
g=1.
for _ in range(5): y=lim(out*g); L=lufs(y); g*=10**((-13.5-L[0])/20)
y=lim(out*g); n=int(.02*SR); y[:n]*=np.linspace(0,1,n)[:,None]; r=int(1.0*SR); y[-r:]*=np.linspace(1,0,r)[:,None]**1.3; print('LUFS pico LRA',lufs(y)); sf.write('/tmp/t7/som.wav',y.astype('f4'),SR,subtype='PCM_24')
m=rm(mus*duck[:,None]); s_=rm(sfx)
for c in CUT[::3]: i=int((c['q']+c['b']/2)*B*SR); print(c['n'],'musica %.0f dB efeitos %.0f dB'%(20*np.log10(m[i]+1e-6),20*np.log10(s_[i]+1e-6)))
