import sys; sys.path.insert(0,'/tmp/t7')
from amostra import *
B=.6; BARS=48; N=int((BARS*4*B+5)*SR); rs=np.random.default_rng(5)
S=lambda p,**k: Inst(V+p,**k)
vs=S('Strings/Violin Section/Spic/*.wav',pan=-.45); va=S('Strings/Viola Section/spic/*.wav',pan=.15); ce=S('Strings/Cello Section/spic/*.wav',pan=.35); cb=S('Strings/Solo Contrabass/Spic/*.wav',pan=.3)
VS=S('Strings/Violin Section/susVib/*.wav',pan=-.4,rel=.35); VA=S('Strings/Viola Section/susvib/*.wav',pan=.15,rel=.35); CE=S('Strings/Cello Section/susvib/*.wav',pan=.35,rel=.4); CB=S('Strings/Solo Contrabass/SusVib/*.wav',pan=.3,rel=.4)
HO=S('Brass/F Horn/sus/*.wav',pan=-.25,rel=.25); hs=S('Brass/F Horn/stac/*.wav',pan=-.25); TB=S('Brass/Tenor Trombone/sus/*.wav',pan=.25,rel=.22); ts=S('Brass/Tenor Trombone/stac/*.wav',pan=.25); TU=S('Brass/Tuba/sus/*.wav',pan=.1,rel=.25)
for q in(HO,hs): q.z={k:v for k,v in q.z.items() if k>36}
HA=S('Strings/Harp/*.wav',oct=0,pan=-.1,rel=1.2); TV=S('Strings/Violin Section/Trem/*.wav',pan=-.35,rel=.3); TC=S('Strings/Cello Section/trem/*.wav',pan=.3,rel=.3); GL=S('Percussion/Glock/*.wav',pan=.3,rel=1.5); GL.z={k:v for k,v in GL.z.items() if k<90}
FE=Inst(O+'chorus-female*.wav',0,pan=-.15,rel=.5); MA=Inst(O+'chorus-male*.wav',0,pan=.15,rel=.5)
dry={k:np.zeros((N,2),'f4') for k in('cordas','metais','coro','perc','harpa')}
def put(bus,t,x,g=1.,pan=0.):
    i=int(t*SR); 
    if i<0: x=x[-i:]; i=0
    n=min(len(x),N-i); 
    if n>0: a=(pan+1)*np.pi/4; dry[bus][i:i+n]+=x[:n]*g*np.array([np.cos(a),np.sin(a)],'f4')*1.41
def nt(bus,I,b,d,n,v=.8,g=1.,at=0.,tr=0):
    """b: batida, d: duracao em batidas, v: forca 0..1, at: subida em s"""
    x=I.raw(n+tr,min(.99,v)); L=int((d*B+I.rel)*SR); x=x[:L].copy(); r=min(len(x),int(I.rel*SR)); x[-r:]*=np.linspace(1,0,r)[:,None]**1.6
    if at: k=min(len(x),int(at*SR)); x[:k]*=(np.linspace(0,1,k)[:,None]**1.3)
    put(bus,b*B+rs.normal(0,.004),x,g*(.35+.75*v)*I.g,I.pan)
def sw(bus,I,b,d,n,v0,v1,g=1.,tr=0): # nota longa que cresce
    x=I.raw(n+tr,.7); L=int((d*B+I.rel)*SR); x=x[:L].copy(); x*=np.linspace(v0,v1,len(x))[:,None]**1.5; r=min(len(x),int(I.rel*SR)); x[-r:]*=np.linspace(1,0,r)[:,None]; put(bus,b*B,x,g,I.pan)
P='/tmp/lib/vsco/'; E_=P+'VSCO 1 Percussion/drums/other/ethnic/giant/'; cache={}
def hit(p,b,g=1.,pan=0.,sp=1.,cut=None,bus='perc'):
    k=(p,sp)
    if k not in cache:
        x=one(p)
        if sp!=1: t=np.arange(0,len(x)-1,sp); i=t.astype(int); x=x[i]
        cache[k]=x
    x=cache[k]
    if cut: x=x[:int(cut*SR)].copy(); x[-2000:]*=np.linspace(1,0,min(2000,len(x)))[:,None]
    put(bus,b*B+(rs.normal(0,.003) if g<.9 else 0),x,g,pan)
MAL=[E_+f'mallet/EthnicLargeMallet_hit_{q}.wav' for q in('ff_1','ff_2','f_1')]; STK=[E_+f'sticks/EthnicLargeSticks_hit_{q}.wav' for q in('f_1','f_2','mf_1','mf_2')]; BD=[P+f'Percussion/BDrumNewhit_v{v}_rr{r}_Sum.wav' for v in(5,6,7) for r in(1,2)]
CR=[P+f'Percussion/cymbal-crash1_ff_rr{i}.wav' for i in(1,2)]; GO=P+'VSCO 1 Percussion/varMetal/Gong/gong_hit_ff.wav'; SW=P+'VSCO 1 Percussion/varMetal/Cymbals/susp/susp_hit_softmall_roll2_cresc.wav'; AN=P+'Percussion/Anvil_Hit1_v2_Sum.wav'; BR=P+'Percussion/BrakeDrum1_Hammer_v2_Sum.wav'; SN=[P+f'Percussion/Snare2-HitSN_v{v}_rr{r}_Sum.wav' for v in(3,5,7) for r in(1,2)]
c_=[0]
def sub(b,g=1.,f=47.,d=.9):
    t=np.arange(int(d*SR))/SR; x=np.sin(2*np.pi*(f*t+14*(1-np.exp(-t*26))/26*3))*np.exp(-t*4.2/d)*np.minimum(1,t*300); put('perc',b*B,np.c_[x,x].astype('f4'),g*.5)
def boom(b,g=1.,s=True):
    c_[0]+=1; hit(MAL[c_[0]%3],b,.62*g,-.1); hit(BD[c_[0]%6],b,.55*g,.1); s and sub(b,.8*g)
def tk(b,g=.4): c_[0]+=1; hit(STK[c_[0]%4],b,g*.55,.35 if c_[0]%2 else -.35)
def sn(b,g=.5): c_[0]+=1; hit(SN[min(5,int(g*6))//2*2+c_[0]%2],b,g*.5,.12)
def big(b,g=1.): boom(b,1.15*g); hit(CR[c_[0]%2],b,.34*g,.2); hit(GO,b,.3*g,-.2); sub(b,1.1*g,38,1.8)
def rise(b,d=4,g=.5): # prato que cresce e termina em b
    x=one(SW); e=np.argmax(np.convolve(np.abs(x).max(1)[::100],np.ones(20)/20,'same'))*100; L=int(d*B*SR); x=x[max(0,e-L):e].copy(); x*=np.linspace(0,1,len(x))[:,None]**2; put('perc',b*B-len(x)/SR,x,g*.55)
D=dict(Dm=(50,53,57),Bb=(46,50,53),C=(48,52,55),F=(53,57,60),Gm=(55,58,62),A=(57,61,64),Am=(57,60,64)); R=dict(Dm=38,Bb=34,C=36,F=41,Gm=43,A=45,Am=45)
def fold(n,lo): 
    while n<lo: n+=12
    while n>=lo+12: n-=12
    return n
def osti(b,ch,g=1.,tr=0,hi=False,v=.7):
    r,t,f=D[ch]; r=fold(r,38); s=[r,r+12,f if f>r else f+12,r]; s=[r,r,r+7,r,r+12,r,fold(t,r),r,r,r+7,r,r,r+12,r,r+7,r]
    ac={0,3,6,10,12}
    for i,n in enumerate(s):
        k=v+(.25 if i in ac else -.2); nt('cordas',ce,b+i/4,.22,n,k,.95*g,tr=tr); i%2==0 and nt('cordas',cb,b+i/4,.3,fold(r,28),k,.8*g,tr=tr); nt('cordas',va,b+i/4,.22,n+12,k-.05,.7*g,tr=tr)
        if hi: nt('cordas',vs,b+i/4,.22,fold(s[i],57)+12,k-.1,.62*g,tr=tr)
def chord(b,d,ch,g=1.,tr=0,brass=True,choir=True,strings=True,v=.8):
    r=R[ch]; T=D[ch]
    if brass: nt('metais',TU,b,d,fold(r,30),v,.9*g,.03,tr); nt('metais',TB,b,d,fold(T[0],46),v,.8*g,.03,tr); nt('metais',TB,b,d,fold(T[2],50),v,.62*g,.03,tr); nt('metais',HO,b,d,fold(T[1],53),v,.55*g,.03,tr)
    if strings: nt('cordas',CB,b,d,fold(r,30),v,.9*g,.05,tr); nt('cordas',CE,b,d,fold(r,38)+7 if ch!='A' else 52,v,.5*g,.05,tr); [nt('cordas',VA,b,d,fold(n,57),v,.42*g,.05,tr) for n in T]; [nt('cordas',VS,b,d,fold(n,69),v,.34*g,.05,tr) for n in T]
    if choir: nt('coro',MA,b,d,fold(r,43),v,.75*g,.08,tr); nt('coro',MA,b,d,fold(T[2],50),v,.6*g,.08,tr); nt('coro',FE,b,d,fold(T[0],69),v,.55*g,.08,tr); nt('coro',FE,b,d,fold(T[1],69),v,.5*g,.08,tr)
TEMA=[[(0,1.5,62),(1.5,1.5,69),(3,.5,67),(3.5,.5,65)],[(0,1.5,64),(1.5,.5,65),(2,2,62)],[(0,1.5,62),(1.5,1.5,70),(3,.5,69),(3.5,.5,67)],[(0,1.5,67),(1.5,.5,64),(2,1,60),(3,1,64)],[(0,1.5,65),(1.5,1.5,69),(3,1,74)],[(0,1.5,72),(1.5,.5,69),(2,2,65)],[(0,1,70),(1,1,69),(2,1,67),(3,1,65)],[(0,2,64),(2,1,61),(3,1,64)]]
ACO=['Dm','Dm','Bb','C','Dm','F','Gm','A']
def tema(bar,i,g=1.,tr=0,hi=False):
    for b,d,n in TEMA[i]:
        nt('metais',HO,bar*4+b,d,n,.95,1.15*g,.01,tr); nt('metais',HO,bar*4+b+.01,d,n-12,.9,.6*g,.01,tr); nt('metais',TB,bar*4+b,d,n-12,.95,.75*g,.01,tr)
        if hi: nt('cordas',VS,bar*4+b,d,n+12,.9,1.05*g,.03,tr); nt('cordas',VA,bar*4+b,d,n,.9,.7*g,.03,tr)
def drums(bar,k=0,g=1.):
    b=bar*4
    for q in((0,1),(1.5,.7),(2.5,.85)) if k==0 else ((0,1),(.75,.7),(1.5,.8),(2.5,.9),(3.25,.7)): boom(b+q[0],q[1]*g)
    for i in range(16):
        if i%4: tk(b+i/4,(.28+.18*(i%4==2))*g)
    if k: sn(b+1,.75*g); sn(b+3,.8*g); [sn(b+3.5+i/8,(.3+.1*i)*g) for i in range(4)] if bar%2 else None
# ---- 0-3: silencio, desenho, estouro, titulo ----
HITB=5.0 # batida em que a bola de fogo estoura
sw('cordas',TC,0,HITB,38,.15,.6,.5); sw('cordas',TV,1,HITB-1,81,.05,.5,.35)
for b,n in((1,69),(2,74),(3,77),(3.5,76),(4,81)): nt('harpa',HA,b,3,n,.6,.9)
rise(HITB,3,.5); big(HITB,.8); nt('cordas',CB,HITB,5,38,.7,.9,.02); nt('cordas',CE,HITB,5,45,.6,.6,.05); nt('metais',TU,HITB,4,38,.7,.6,.02)
for b,d,n in((6.5,1.5,62),(8,1,69),(9,.5,67),(9.5,.5,65)): nt('cordas',CE,b,d,n,.7,.9,.05)
rise(10,3,.6); big(10,1.15); chord(10,6,'Dm',1.,v=.95); [nt('cordas',ce,10+q,.2,38+12*(i%2),.5+.06*i,.7) for i,q in enumerate(np.arange(2,6,.25))]; rise(16,4,.8); [tk(14+i/8,.15+.03*i) for i in range(16)]
# ---- 4-11: magias ----
for i in range(8):
    bar=4+i; osti(bar*4,ACO[i],1.,hi=i>3); drums(bar,1 if i>3 else 0); tema(bar,i,1.,hi=i>3); i>3 and chord(bar*4,4,ACO[i],.55,brass=False)
    if i in(0,4): big(bar*4)
rise(32,3,.5); rise(48,4,.7)
# ---- 12-15: reacao e armadilha ----
for i,ch in enumerate(('Dm','Bb','Gm','A')):
    b=48+i*4; big(b,.9) if i in(0,2) else boom(b); osti(b,ch,.8,v=.55); sw('cordas',TV,b,4,fold(D[ch][2],74),.3+.1*i,.6+.1*i,.5)
    for q in((0,.5,1.5,2,3) if i%2==0 else (0,.75,1.5,2.25,3,3.5)): [nt('metais',ts,b+q,.3,fold(n,46),.9,.9) for n in D[ch][:2]]; nt('metais',hs,b+q,.3,fold(D[ch][2],57),.9,.9)
    drums(12+i,i>1,.8)
rise(64,4,.6)
# ---- 16-18: a pagina ----
boom(64,.5); 
for i,ch in enumerate(('Dm','Bb','C')):
    b=64+i*4; T=D[ch]; ar=[fold(T[0],50),fold(T[2],50),fold(T[0],62),fold(T[1],62),fold(T[2],62),fold(T[0],74),fold(T[1],74),fold(T[2],74)]
    for j in range(8): nt('harpa',HA,b+j/2,2.5,ar[j] if j<8 else ar[7],.65,1.)
    nt('coro',FE,b,4,fold(T[0],69),.45,.6,.5); nt('coro',FE,b,4,fold(T[2],69),.45,.5,.5); nt('cordas',VA,b,4,fold(T[1],57),.35,.6,.4); nt('cordas',CE,b,4,fold(T[0],43),.35,.6,.4); nt('harpa',GL,b+1,2,fold(T[2],79),.6,.35); nt('harpa',GL,b+3,2,fold(T[0],79),.6,.3)
rise(76,4,.9); [tk(74+i/8,.12+.035*i) for i in range(16)]; sw('cordas',TV,72,4,76,.1,.9,.5)
# ---- 19-26: masmorras, dimensoes, chefes ----
for i,ch in enumerate(('Dm','Bb','F','C','Gm','Dm','Bb','A')):
    b=76+i*4; chord(b,4,ch,1.,v=.95); big(b,1. if i%2==0 else .7); osti(b,ch,.75,v=.55,hi=i>3)
    if i<4: [boom(b+q,.6) for q in(2,3)]; [tk(b+q/2,.3) for q in range(1,8)]
    else:
        drums(19+i,1,.9); [[nt('metais',ts,b+q,.25,fold(n,46),.97,1.) for n in D[ch]] for q in(0,.75,1.5,2.5,3)]
for (b,d,n) in ((76,3,74),(79,1,77),(80,3,77),(83,1,74),(84,3,72),(87,1,77),(88,4,76),(92,3,79),(95,1,77),(96,3,77),(99,1,81),(100,2,82),(102,2,81),(104,2,81),(106,2,85)): nt('cordas',VS,b,d,n,.9,1.1,.05); nt('cordas',VS,b,d,n-12,.85,.6,.05)
rise(108,4,.8)
# ---- 27-34: armas miticas ----
RI=[(0,38),(.5,38),(.75,41),(1.25,38),(1.5,43),(2,45),(2.5,43),(2.75,41),(3.25,38),(3.5,36)]
for i in range(8):
    b=108+i*4; up={2:-4,3:-2,6:-4,7:-2}.get(i,0); i in(0,4) and big(b)
    for q,n in RI: [nt('cordas',I,b+q,.3,n+o+up,.85,g) for I,o,g in((ce,0,1.1),(cb,0,.9),(va,12,.9),(vs,24,.55 if i>3 else 0)) if g]; nt('metais',ts,b+q,.22,n+8+up if 0 else n+12+up,.75,.55)
    drums(27+i,1,.95); hit(AN,b+1,.20,.4); hit(BR,b+3,.22,-.4); hit(AN,b+3,.16,.4)
    if i>3: [nt('metais',HO,b+q,d,n+up,.95,1.) for q,d,n in((0,1.5,62),(1.5,1,65),(2.5,1.5,67 if i%2==0 else 69))]; chord(b,4,{0:'Dm',1:'Dm',2:'Bb',3:'C'}[i%4],.45,brass=False)
rise(140,4,.6)
# ---- 35-40: o amuleto (35-36 suspenso; 37 explode um tom acima) ----
TR=2; boom(140,.9); hit(GO,140,.3)
nt('coro',MA,140,4,50,.6,1.1,.6); nt('coro',MA,140,4,45,.6,.8,.6); nt('coro',MA,144,4,52,.7,1.1,.3); nt('coro',MA,144,4,47,.7,.9,.3); nt('coro',FE,144,4,71,.6,.6,.8); sw('cordas',TC,140,8,40,.3,.8,.6); sw('cordas',TV,140,8,76,.05,.8,.5); [sub(140+q,.9,42,.5) for q in(1,1.35,3,3.35,5,5.35,6,6.35,7,7.35)]; [tk(146+i/8,.1+.035*i) for i in range(16)]; rise(148,7,1.)
for i in range(4): bar=37+i; osti(bar*4,ACO[i],1.,TR,True); drums(bar,1); tema(bar,i,1.1,TR,True); chord(bar*4,4,ACO[i],.75,TR,brass=i==0); i==0 and big(bar*4,1.2)
# ---- 41-44: o rei ----
for i in range(4): bar=41+i; osti(bar*4,ACO[4+i],1.05,TR,True,.8); drums(bar,1,1.1); tema(bar,4+i,1.2,TR,True); chord(bar*4,4,ACO[4+i],.9,TR); i in(0,2) and big(bar*4,1.1); hit(AN,bar*4+1,.16,.4); hit(AN,bar*4+3,.18,-.4)
rise(180,4,1.)
# ---- 45-47: fim ----
big(180,1.35); chord(180,11,'Dm',1.15,TR,v=.97); [nt('harpa',HA,182+i/2,4,n,.6,.9) for i,n in enumerate((52,59,64,67,71,76,79,83))]; [nt('harpa',GL,186+i,3,n,.6,.35) for i,n in enumerate((83,88))]
for b,d,n in((184,1.5,64),(185.5,1.5,71),(187,3,76)): nt('metais',HO,b,d,n-12 if n>72 else n,.6,.7,.05)
# ---- mistura ----
def ir(d,br,seed):
    r=np.random.default_rng(seed); n=int(d*SR); t=np.arange(n)/SR; x=r.normal(0,1,(n,2))*np.exp(-6.9*t/d)[:,None]; lo=sosfilt(butter(1,br,'low',fs=SR,output='sos'),x,axis=0); x=lo*np.minimum(1,t/.02)[:,None]; x=sosfilt(butter(2,180,'high',fs=SR,output='sos'),x,axis=0); return (x/np.sqrt((x**2).sum(0))).astype('f4')
H1,H2=ir(2.4,5200,1),ir(3.6,3800,2); W=dict(cordas=(1.0,.22,.10),metais=(.92,.20,.14),coro=(1.05,.2,.34),perc=(1.0,.10,.10),harpa=(1.0,.22,.28)); out=np.zeros((N,2),'f4'); stems={}
for k,(g,a,b) in W.items():
    x=dry[k]; x=x if k=='perc' else sosfilt(butter(2,38,'high',fs=SR,output='sos'),x,axis=0).astype('f4'); w=np.stack([a*fftconvolve(x[:,c],H1[:,c])[:N]+b*fftconvolve(x[:,c],H2[:,c])[:N] for c in(0,1)],1); print(k,'rms',np.sqrt((x**2).mean()),'pk',np.abs(x).max()); out+=(g*x+w*1.).astype('f4')
# o bumbo abre espaco
e=np.abs(dry['perc']).max(1); 
from scipy.ndimage import maximum_filter1d,uniform_filter1d
np.save('/tmp/t7/musica.npy',out); m=out/np.abs(out).max()*.9; sf.write('/tmp/t7/musica.wav',m,SR); print('pico',np.abs(out).max())
