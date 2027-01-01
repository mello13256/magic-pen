import numpy as np,glob,os,re,soundfile as sf
from scipy.signal import resample_poly,fftconvolve,butter,sosfilt
SR=48000; V='/tmp/lib/vsco/'; O='/tmp/lib/sso/Sonatina Symphonic Orchestra/Samples/Chorus/'
PC={'C':0,'D':2,'E':4,'F':5,'G':7,'A':9,'B':11}
def load(p):
    x,r=sf.read(p,always_2d=True,dtype='float32')
    if x.shape[1]==1: x=np.repeat(x,2,1)
    x=x[:,:2]
    if r!=SR: g=np.gcd(r,SR); x=resample_poly(x,SR//g,r//g,axis=0).astype('f4')
    e=np.abs(x).max(1); pk=e.max()+1e-9; i=np.argmax(e>pk*.03); return x[max(0,i-int(.004*SR)):]
def f0(x):
    a=x[int(.08*SR):int(.08*SR)+16384].mean(1)
    if len(a)<8000: a=x[:16384].mean(1)
    a=a*np.hanning(len(a)); S=np.abs(np.fft.rfft(a,1<<17)); hz=np.fft.rfftfreq(1<<17,1/SR); best=0;bf=0
    for m in range(24,90):
        for c in(-30,-15,0,15,30):
            f=440*2**((m-69+c/100)/12); s=sum(S[max(0,int(k*f*(1<<17)/SR)-3):int(k*f*(1<<17)/SR)+4].max()*.84**k for k in range(1,9)) - .5*sum(S[int((k+.5)*f*(1<<17)/SR)] for k in range(0,8))*.84
            if s>best: best,bf=s,m+c/100
    return bf
class Inst:
    def __init__(s,pat,oct=1,vel=None,pan=0.,g=1.,rel=.12):
        s.z={}; s.pan,s.g,s.rel=pan,g,rel; s.c={}; s.rr=0
        for p in sorted(glob.glob(pat)):
            m=re.search(r'[_-]([A-Ga-g]#?)(\d)[_.]',os.path.basename(p).replace(' ','_')+'_')
            if not m: continue
            v=re.search(r'_v(\d)',p); v=int(v.group(1)) if v else 1
            n=PC[m.group(1)[0].upper()]+('#' in m.group(1))+12*(int(m.group(2))+1+oct); s.z.setdefault(n,{}).setdefault(v,[]).append(p)
    def raw(s,n,vel):
        k=min(s.z,key=lambda q:abs(q-n)+(.3 if q<n else 0)); vs=sorted(s.z[k]); v=vs[min(len(vs)-1,int(vel*len(vs)))]; l=s.z[k][v]; s.rr+=1; p=l[s.rr%len(l)]; key=(p,n)
        if key not in s.c:
            x=load(p); r=2**((n-k)/12); 
            if n!=k: t=np.arange(0,len(x)-1,r); i=t.astype(int); f=(t-i)[:,None].astype('f4'); x=x[i]*(1-f)+x[np.minimum(i+1,len(x)-1)]*f
            s.c[key]=x/ (np.sqrt((x[:int(.5*SR)]**2).mean())+1e-9)*.1
        return s.c[key]
def one(p):
    x=load(p); return x/(np.abs(x).max()+1e-9)
