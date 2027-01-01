import sys; sys.path.insert(0,'/tmp/tv')
from som import *
from edl import S,TOT
D=TOT*.6; M=Mix(D+.5); add=M.add
def bar(b,beat=0.): return b*BAR+beat*BEAT
AC={'Dm':(50,57,62,65,69),'Bb':(46,53,58,62,65),'F':(41,53,57,60,65),'C':(48,55,60,64,67),'Gm':(43,55,58,62,67),'A':(45,52,57,61,64),'Eb':(51,58,63,67,70),'Fm':(41,53,56,60,65),'Db':(49,56,61,65,68),'Ab':(44,56,60,63,68),'Cm':(48,55,60,63,67),'G':(43,55,59,62,67),'Em':(40,52,55,59,64),'D':(50,57,62,66,69),'B':(47,54,59,63,66),'Bm':(47,54,59,62,66),'Eb/G':(43,55,58,63,67)}
def pad(b,n,c,g=1.,br=1700,att=.5,oct=0):
    for i,x in enumerate(AC[c][1:]): add('pad',bar(b)-.06,strings(x+oct,n*BAR,br,att),g,(-.5,-.2,.2,.5)[i])
def low(b,n,c,g=1.):
    r=AC[c][0]; r=r-12 if r>45 else r; add('bass',bar(b),strings(r,n*BAR,700,.08),g*1.4)
def coro(b,n,c,g=1.,v='a',att=.35,oct=0):
    for i,x in enumerate(AC[c][1:]): add('coro',bar(b)-.08,choir(x+oct,n*BAR,v,att),g,(-.6,-.2,.25,.6)[i])
def ost(b,c,g=1.,pat=(0,2,3,2,1,2,3,2),div=2,oct=12,br=3200): # colcheias ou semicolcheias nas cordas
    a=AC[c]; n=int(4*div)
    for i in range(n):
        v=1. if i%div==0 else .68; add('ost',bar(b)+i*BEAT/div,stac(a[pat[i%len(pat)]]+oct if pat[i%len(pat)] else a[0]+12,.16,br),g*v,-.35 if i%2 else .35)
def grave(b,c,g=1.,div=2):
    r=AC[c][0]; r=r-12 if r>45 else r
    for i in range(4*div): add('bass',bar(b)+i*BEAT/div,bass(r if i%(2*div) else r,BEAT/div*.85),g*(1. if i%div==0 else .72))
def bat(b,lv=1,g=1.): # percussao: 1 passo largo, 2 corrida, 3 tudo
    t0=bar(b)
    if lv==1:
        for q,s,v in ((0,1.,1.),(1.5,.7,.5),(2,.85,.8),(3,.7,.5),(3.5,.7,.6)): add('perc',t0+q*BEAT,taiko(s,1.),g*v,-.2 if q%2 else .2)
    if lv>=2:
        for q in (0,2.5): add('perc',t0+q*BEAT,kick(),g*.95)
        for q in (1,3): add('perc',t0+q*BEAT,snare(),g*.62)
        for q,v in ((0,1.),(.75,.45),(1.5,.7),(2,.75),(2.75,.5),(3.5,.7)): add('perc',t0+q*BEAT,taiko(.8,1.),g*v*.8,.25)
        for i in range(8): add('hat',t0+i*BEAT/2,hat(1 if i%2 else 0),g*.6,.3)
    if lv>=3:
        for i in range(16): add('hat',t0+i*BEAT/4,hat(),g*(.8 if i%4==0 else .42),-.3)
        for q,n in ((3.25,55),(3.5,50),(3.75,45)): add('perc',t0+q*BEAT,tom(n),g*.8,(q-3.5)*1.6)
def mel(b,ns,g=1.,oct=0,corda=True,pn=False,co=False):
    for q,n,d in ns:
        if corda: add('mel',bar(b)+q*BEAT-.03,strings(n+oct,d*BEAT*.92,4200,.09),g*1.5,-.1); add('mel',bar(b)+q*BEAT-.03,strings(n+oct-12,d*BEAT*.92,2600,.09),g*1.0,.15)
        if co: add('coro',bar(b)+q*BEAT-.05,choir(n+oct-12,d*BEAT*.9,'a',.15),g*.9)
        if pn: add('piano',bar(b)+q*BEAT,piano(n+oct,3.2,.8),g)
TEMA=[(0,74,1.5),(1.5,69,.5),(2,74,1),(3,76,1),(4,77,2),(6,76,1),(7,74,1),(8,72,1.5),(9.5,69,.5),(10,72,1),(11,77,1),(12,76,2.5),(14.5,74,.5),(15,72,1)]
TEMB=[(0,81,1.5),(1.5,79,.5),(2,77,1),(3,76,1),(4,77,1.5),(5.5,74,.5),(6,70,2),(8,72,1),(9,77,1),(10,81,1),(11,84,1),(12,82,1),(13,81,1),(14,79,1),(15,76,1)]
def impacto(t,g=1.,n=38,br=True):
    add('fx',t,boom(3.6),g); add('perc',t,taiko(1.5,1.),g)
    if br: add('braam',t,braam(n,3.2),g*.95)
def subida(t1,d=2.4,g=1.,n=50): add('fx',t1-d,riser(d,n),g)
# ===== 1. prologo =====
add('amb',0,wind(14.,380),1.1); add('amb',11,wind(8.,520),1.3,.2)
for b,q,n,g in ((0,.6,74,.5),(1,0,62,.5),(1,1.5,69,.45),(1,2,74,.6),(1,3,76,.5),(2,0,77,.7),(2,2,76,.5),(2,3,74,.5),(3,0,70,.6),(3,1.5,69,.45),(3,2,70,.5),(3,3,72,.5),(4,0,69,.7),(4,.61*1,62,.35),(4,2,65,.5),(4,3,64,.5)): add('piano',bar(b,q),piano(n,4.,.55),g)
for b,c in ((1,'Dm'),(2,'Dm'),(3,'Gm'),(4,'A')): add('piano',bar(b),piano(AC[c][0]-12 if AC[c][0]>45 else AC[c][0],4.5,.5),.55)
pad(2,1,'Dm',.35,1100,1.2); pad(3,1,'Gm',.45,1100,.8); pad(4,1,'A',.5,1100,.8)
for b,c,g in ((5,'Dm',.75),(6,'Bb',.85),(7,'Gm',.9),(8,'A',1.)): pad(b,1,c,1.7*g,1700,.5); low(b,1,c,.8*g); coro(b,1,c,.55*g,'o',.8)
for b in (5,6,7,8): add('perc',bar(b),taiko(1.4,1.),.35+.08*(b-5)); add('perc',bar(b,2),taiko(1.,1.),.18+.06*(b-5))
for i in range(8): ost(7+i//4,('Gm','A')[i//4],.0)
for b,c in ((7,'Gm'),(8,'A')): ost(b,c,.16+.1*(b-7),div=2,oct=0,br=1500)
add('bass',bar(9),strings(26,BAR*.95,420,.3),1.3); add('perc',bar(9),taiko(1.5),.5); add('perc',bar(9,1),taiko(1.,1.),.25)
add('perc',bar(9,2),taiko(1.5),.5); add('perc',bar(9,3),taiko(1.,1.),.25); subida(bar(10),1.6,.5,45)
impacto(bar(10),1.05,38); add('voz',bar(10)+.05,roar(2.3,58),1.15); add('fx',bar(10),crack(1.2),.5)
for i,(n,c) in enumerate(((38,'Dm'),(36,'C'),(34,'Bb'))): # as tres portas
    b=11+i; add('perc',bar(b),taiko(1.5),.95); add('braam',bar(b),braam(n,2.2,.8),.62); add('fx',bar(b),metal(50-i*2),.9); pad(b,1,c,.5,1300,.2); add('fx',bar(b)-.5,whoosh(.7,.7),.5)
# cartao: silencio e um piano sem graca
for q,n in ((.5,62),(1,61),(1.5,60),(2.25,57)): add('piano',bar(14,q),piano(n,1.2,.4),.5); add('mel',bar(14,q),stac(n,.14,1400),.25)
t=bar(15); add('fx',t+.34,clank(74,.6),.9); add('fx',t+.42,bell(81,2.2),.8); add('fx',t+.5,rev(1.6,55),.45); add('fx',t+.85,lp(np.asarray(crack(1.1)),900),1.1)
add('bass',t,strings(38,BAR*3,520,.5),1.1); ost(15,'Dm',.22,oct=0,br=1700); ost(16,'Dm',.36,br=2200); ost(17,'A',.55,div=4,br=3000)
bat(16,1,.5); bat(17,1,.75); pad(16,1,'Dm',.6,1800); pad(17,1,'A',.8,2400); coro(17,1,'A',.5,'a',.9)
subida(bar(18),BAR*1.45,1.15,50); add('fx',bar(16)+2.92-.75,whoosh(1.4,.55,200,5200),1.5); add('fx',bar(16)+2.9,bell(86,2.),.45); add('fx',bar(18)-1.5,rev(1.5,62),.9)
# titulo
impacto(bar(18),1.3,38); add('perc',bar(18),taiko(1.8),1.); coro(18,2,'Dm',1.0,'a',.06); pad(18,2,'Dm',1.0,3400,.05); low(18,2,'Dm',1.); add('fx',bar(18),metal(62),.8)
add('mel',bar(18,2),strings(74,BEAT*1.5,4200,.1),1.3); add('mel',bar(18,3.5),strings(76,BEAT*.5,4200,.06),1.3); add('mel',bar(19),strings(77,BEAT*3,4200,.1),1.4)
for q in (3,3.25,3.5,3.75): add('perc',bar(19,q),tom(50-int((q-3)*12)),.8)
subida(bar(20),1.2,.7,57)
# ===== 2. magias e masmorras =====
for b,c in ((20,'Dm'),(21,'Bb'),(22,'F'),(23,'C')): bat(b,2,.9); ost(b,c,.8,div=4); grave(b,c,.9); pad(b,1,c,.45,2400,.05)
for b in (20,22): add('braam',bar(b),braam(AC[('Dm','','F')[b-20]][0]-12 if b==20 else 41,1.6,.8),.4)
PR=('Dm','Bb','F','C','Gm','Bb','Dm','A')
for i,c in enumerate(PR): b=24+i; bat(b,3 if i%4==3 else 2,.9); ost(b,c,.66,div=4 if i>3 else 2); grave(b,c,.9); pad(b,1,c,.7,2600,.05)
mel(24,TEMA,1.05); mel(28,TEMB,1.05,0,co=True)
for b in (24,26,28,30): add('fx',bar(b),boom(2.4),.42); add('fx',bar(b)-.5,whoosh(.8,.65),.7)
pad(32,1,'Gm',.9,1600,.1); coro(32,1,'Gm',.55,'o',.2); add('perc',bar(32),taiko(1.5),.8); low(32,1,'Gm',.8); add('fx',bar(32)-.5,whoosh(.8,.65),.7); ost(32,'Gm',.3,oct=0,br=1700)
for q,n in ((0,69),(.5,74),(1,76),(1.5,77),(2,81),(3,76)): add('piano',bar(33,q),piano(n,2.6,.6),.6)
pad(33,1,'A',.55,1400,.3); add('fx',bar(33)+.45,scribble(.5),.6); subida(bar(34),1.7,1.0,50); add('fx',bar(34)-1.5,rev(1.5,50),.7)
# ===== 3. os selos =====
SEL=((34,('Dm','Dm','Eb','Dm'),0,0),(38,('Fm','Fm','Db','C'),0,1),(42,('G','Eb/G','Cm','A'),0,2))
for b0,cs,_,k in SEL:
    impacto(bar(b0),.95,(38,41,43)[k]); add('fx',bar(b0)-.6,whoosh(1.,.6),.9)
    pad(b0,1,cs[0],.8,1900,.1); low(b0,1,cs[0],1.); coro(b0,1,cs[0],(.35,.55,.85)[k],('o','o','a')[k],.15); ost(b0,cs[0],.4,div=2,oct=0,br=1900)
    bat(b0,1,.8); impacto(bar(b0+1)+.0,.75,(38,41,43)[k]); add('perc',bar(b0+1,2),taiko(1.3),.7)
    for j in (1,2,3):
        b=b0+j; c=cs[j]; ost(b,c,.75,pat=(0,0,3,0,2,0,1,2),div=4); grave(b,c,1.); pad(b,1,c,.7,2500,.05); coro(b,1,c,(.25,.3,.7)[k],'a',.1)
        if j>1: bat(b,3,.95)
        else: bat(b,1,.9)
    r=AC[cs[2]][2]
    mel(b0+2,[(0,AC[cs[2]][4]+5,1.5),(1.5,AC[cs[2]][4]+4,.5),(2,AC[cs[2]][4],1),(3,AC[cs[2]][3],1),(4,AC[cs[3]][4]+1,1),(5,AC[cs[3]][4],1),(6,AC[cs[3]][3],1),(7,AC[cs[3]][2],1)],.95)
for i in range(8): add('perc',bar(46,i),taiko(1.1),.75+.05*i); add('braam',bar(46,i),braam(38+i//2,.62,1.),.42+.03*i); add('fx',bar(46,i)-.16,whoosh(.35,.5),.5)
for i in range(32): add('perc',bar(46)+i*BEAT/4,snare(),.12+.5*(i/32)**1.7)
for b,c in ((46,'Dm'),(47,'A')): ost(b,c,.8,div=4); grave(b,c,1.); coro(b,1,c,.6,'a',.1); pad(b,1,c,.8,2800,.05)
subida(bar(48),BAR*2,1.2,50); add('fx',bar(48),crack(1.2),.5); add('fx',bar(48),boom(2.6),.55)
# ===== 4. o amuleto =====
for q,n in ((.75,62),(1.5,69),(2.5,68)): add('piano',bar(48,q),piano(n,3.5,.5),.6)
T51=bar(51); add('bass',bar(49),strings(38,BAR*1.9,480,.8),1.0)
for i in range(4): add('perc',bar(49,i*2),taiko(1.2),.35+.1*i); add('perc',bar(49,i*2)+.22,taiko(.9,1.),.2+.06*i)
pad(49,1,'Dm',.45,1300,.8); pad(50,1,'Eb',.7,2100,.4); coro(50,.95,'Eb',.6,'a',1.); add('fx',bar(49)+.45,bell(86,3.),.5); add('fx',bar(49)+.6,bell(93,3.),.3); add('fx',bar(49)+1.0,whoosh(1.2,.6,300,5200),.7)
for i,dt in enumerate((1.55,1.8,2.15,2.45,2.7,2.95,3.3,3.55,3.9,4.15,4.35)): add('fx',bar(49)+dt+.5*0,clank(58+(i*5)%13,.35),.34+.03*i,(-.6,.5,-.2,.7)[i%4])
subida(T51,BAR*1.3,1.1,50); add('fx',T51-1.5,rev(1.5,62),.8); impacto(T51,1.3,38); coro(51,1,'Dm',.9,'a',.05); pad(51,1,'Dm',.8,3000,.05); low(51,1,'Dm',1.); add('fx',T51,crack(1.2),.5)
for b,c in ((52,'Dm'),(53,'Bb')): bat(b,1,1.); add('braam',bar(b),braam(AC[c][0]-12,2.3),.75); ost(b,c,.45,div=2,oct=0,br=2300); grave(b,c,.7); coro(b,1,c,.45,'o',.1)
for i in range(7): add('fx',bar(52)+.35+i*.62,clank(46+i%2*2,.4),.13+.045*i)
for i,c in enumerate(('Dm','Bb','F','C','Gm','A')): b=54+i; bat(b,3 if i%2 else 2,.95); ost(b,c,.75,div=4); grave(b,c,.95); pad(b,1,c,.7,2600,.05)
mel(54,TEMA,1.05,0,co=True); mel(58,[(0,79,1),(1,77,1),(2,74,1),(3,70,1),(4,73,1.5),(5.5,74,.5),(6,76,2)],1.05,0,co=True)
for i,c in enumerate(('Dm','F','Gm','A')): b=60+i; bat(b,1,1.); bat(b,2,.6); add('braam',bar(b),braam((38,41,43,45)[i],1.6,.9),.55); ost(b,c,.7,div=4); grave(b,c,.9); pad(b,1,c,.7,2600,.05); add('fx',bar(b)-.4,whoosh(.6,.65),.6)
mel(60,[(0,74,2),(2,77,2),(4,81,2),(6,79,2),(8,82,2),(10,81,1),(11,79,1),(12,76,3),(15,73,1)],1.0,0,co=True)
add('fx',bar(64)-.9,rev(.9,57),.5); add('fx',bar(64),boom(2.6),.55)
# ===== 5. o duelo =====
for q,n in ((.75,50),(1.5,56),(2.5,57)): add('piano',bar(64,q),piano(n,3.,.7),.7)
add('bass',bar(64,2),strings(38,BAR*2.4,480,1.),1.2)
for b in (65,66):
    for q in (0,2): add('perc',bar(b,q),taiko(1.3),.55); add('perc',bar(b,q)+.24,taiko(1.,1.),.32)
pad(65,1,'Dm',.45,1200,.5); pad(66,1,'Eb',.7,1900,.3); ost(66,'Eb',.35,div=4,oct=0,br=2000); subida(bar(67),BAR,1.1,50); add('fx',bar(65)+.1,clank(41,1.),.5); add('voz',bar(66)+1.25,roar(1.1,50),.35)
impacto(bar(67),1.15,38)
for i,c in enumerate(('Dm','Eb','Dm','Bb','Gm','A')):
    b=67+i; bat(b,3,1.); bat(b,1,.5); ost(b,c,.85,pat=(0,0,3,0,2,0,4,3),div=4); grave(b,c,1.05,4 if i>3 else 2); pad(b,1,c,.8,2900,.05); coro(b,1,c,.6,'a',.1)
    add('braam',bar(b),braam((38,39,38,34,43,45)[i],1.3),.5)
mel(67,[(0,74,.75),(.75,74,.25),(1,77,1),(2,76,1),(3,74,1),(4,75,1),(5,79,1),(6,77,1),(7,75,1),(8,81,1.5),(9.5,79,.5),(10,77,1),(11,76,1),(12,77,1),(13,74,1),(14,82,2),(16,81,1),(17,79,1),(18,77,1),(19,74,1),(20,76,1),(21,77,.5),(21.5,79,.5),(22,80,1),(23,81,1)],1.1,0,co=True)
for i in range(8): add('perc',bar(72,2)+i*BEAT/4,snare(),.25+.06*i)
subida(bar(73),BAR*.9,.9,50); T73=bar(73)
add('perc',T73,taiko(1.5),.9); add('fx',T73+.32,boom(3.6),1.2); add('fx',T73+.32,crack(1.2),.7); add('voz',T73+.35,roar(2.6,46),.95); add('braam',T73+.32,braam(38,3.4),.8)
coro(73,2,'Bb',.75,'a',.3); pad(73,2,'Bb',.75,2200,.3); low(73,2,'Bb',.9); add('fx',T73+.6,bell(81,3.),.4); add('amb',bar(74),wind(5.,420),.9); add('perc',bar(74),taiko(1.4),.5)
for i,n in enumerate((62,74,67,79,70)): add('fx',T73+2.1+i*.16,clank(n-8,.5),.35,(-.5,.4,-.1,.6,.2)[i])
# ===== 6. titulo final e a piada =====
pad(75,1,'F',.6,1500,.5); coro(75,1,'C',.35,'o',.8); add('fx',bar(75)+.3,scribble(1.5),.75)
for q,n in ((.5,69),(1.5,74),(2.5,76),(3.5,77)): add('piano',bar(75,q),piano(n,3.,.6),.6)
add('fx',bar(75)+1.8,bell(81,3.),.6); subida(bar(76),1.1,.7,50); impacto(bar(76),1.1,38)
for i,(c,n) in enumerate((('Dm',1),('Bb',1),('D',1))): b=76+i; pad(b,n,c,1.,3000,.08); low(b,n,c,1.); coro(b,n,c,.85,'a',.12); bat(b,1,.9 if i<2 else .0)
mel(76,[(0,74,1.5),(1.5,69,.5),(2,74,1),(3,76,1),(4,77,2),(6,76,1),(7,74,1),(8,78,4)],1.15,0,pn=True)
add('fx',bar(76,4*1),boom(2.),.35); add('perc',bar(78),taiko(1.6),.9); add('fx',bar(78),metal(62),.5)
# alegre, inocente
t0=bar(79,2); add('amb',t0,wind(8.6,520),1.3)
for b,c in ((0,'F'),(1,'C'),(2,'F'),(3,'C')):
    x=t0+b*BAR
    for q,i in ((0,0),(1,2),(1.5,3),(2,0),(3,2),(3.5,3)):
        if x+q*BEAT<bar(82,3.4): add('mel',x+q*BEAT,stac(AC[c][i]+(12 if i==0 else 0),.12,2200),.8 if i else .95,.2 if i else -.2)
for q,n in ((0,81),(.5,79),(1,77),(1.5,79),(2,81),(3,84),(4,79),(4.5,77),(5,76),(5.5,77),(6,79),(8,81),(8.5,79),(9,77),(9.5,74),(10,77),(11,72),(12,74)):
    if t0+q*BEAT<bar(82,2.2): add('piano',t0+q*BEAT,bell(n,.9),.55); add('mel',t0+q*BEAT,stac(n,.10,2600),.4)
J=t0; add('fx',J+1.0,whoosh(.6,.35,500,3000),.9)                     # joga fora
V=bar(81); add('fx',V+2.55,bell(93,1.6),.45); add('fx',V+2.9,zap(.5,1600),.16); add('fx',V+3.0,whoosh(1.75,.92,350,6000),1.3)
add('fx',V+4.52,clank(58,.5),1.2); add('perc',V+4.52,kick(),1.2); add('fx',bar(83),boom(1.6),.5); add('perc',bar(83),taiko(1.2),.9)
E=bar(83)+1.5; add('piano',E,piano(38,4.,.9),.9); add('piano',E,piano(50,4.,.8),.6); add('braam',E,braam(26,2.6,.8),.45); add('fx',E,bell(74,3.),.25)
# ===== efeitos por tomada =====
def fx(n,k,dt,x,g=1.,pan=0.): add('fx',[s['q'] for s in S if s['n']==n][k]*.6+dt,x,g,pan)
fx('6a_runa',0,.2,scribble(.7),.6); [fx('6a_runa',0,.35+i*.53,scribble(.45),.45,.2) for i in range(5)]; fx('6a_runa',0,3.0,bell(86,3.),.55); fx('6a_runa',0,3.0,bell(74,3.),.4)
for i,(dt,p,n) in enumerate(((.1,-.5,82),(.9,0,77),(1.7,.5,74))): fx('6a_runas',0,dt,scribble(.8),.55,p); fx('6a_runas',0,dt+.85,bell(n,2.4),.5,p)
fx('a3_dragao',0,.1,fire(1.3),1.1); fx('a3_dragao',0,.55,boom(1.6),.5); fx('b_RR',0,.2,zap(),1.); fx('b_RR',0,.2,crack(1.),1.1); fx('b_GA',0,.0,bell(88,1.5),.5); fx('b_GA',0,.0,zap(.5,900),.5)
fx('b_TT',0,.15,lp(np.asarray(crack(1.1)),1400),1.5); fx('b_FL',0,.2,fire(1.1),1.1); fx('b_FL',0,.2,zap(.8,1500),.7); fx('b_LA',0,.1,bell(84,2.),.5); fx('b_FR',0,.05,fire(1.2),.9); fx('b_AAA',0,.35,boom(1.8),.8)
fx('6b_sentinela',0,.35,whoosh(.45,.6,500,7000),1.3); fx('6b_sentinela',0,.62,clank(57,.8),1.1); fx('6b_sentinela',0,.62,boom(1.2),.5); fx('6b_forte_luta',0,.1,zap(),.9); fx('6b_forte_luta',0,.1,crack(.9),.9); fx('6b_forte_luta',0,1.0,ice(.9),.5)
fx('6b_galeao_luta',0,.15,fire(1.4),.9); fx('6b_galeao_luta',0,.15,zap(.7,1900),.6); fx('6b_galeao_luta',0,1.3,fire(1.4),.6); fx('6b_nau',0,0,wind(4.9,600),1.1); fx('6b_catedral',0,0,wind(3.5,500),.9); fx('6b_catedral_nave',0,.1,bell(62,3.),.7); fx('6b_catedral_nave',0,1.3,bell(57,3.),.6)
V2=lambda n,dt,x,g: add('voz',[s['q'] for s in S if s['n']==n][0]*.6+dt,x,g)
V2('6c_mor_rugido',.3,roar(2.,52),1.2); fx('6c_mor_rugido',0,.45,fire(1.6),.8); fx('6c_mor_rugido',0,.42,clank(45,1.),.8)
fx('6c_mor_malho',0,.1,whoosh(.5,.8,300,5000),1.1); fx('6c_mor_malho',0,.52,boom(1.8),1.); fx('6c_mor_malho',0,.54,clank(43,1.),.9); fx('6c_mor_malho',0,.55,fire(1.),.8); fx('6c_mor_sopro',0,0,fire(1.2),1.2); fx('6c_mor_sopro',0,0,zap(.9,1100),.6); fx('6c_mor_pisao',0,.38,lp(np.asarray(crack(1.1)),1200),1.5); fx('6c_mor_pisao',0,.38,boom(1.6),.8); fx('6c_mor_gelo',0,.15,ice(1.2),.9); fx('6c_mor_gelo',0,.3,crack(),.8)
V2('6c_nac_rugido',.55,roar(1.9,88),1.1); fx('6c_nac_rugido',0,.9,ice(1.2),.5); fx('6c_nac_jato',0,.15,zap(.9,2000),.7); fx('6c_nac_jato',0,.15,whoosh(1.,.2,600,7000),1.3); fx('6c_nac_espiral',0,0,whoosh(1.2,.5),1.); fx('6c_nac_mergulho',0,.2,boom(1.5),.8); fx('6c_nac_mergulho',0,.2,whoosh(1.,.15,500,7000),1.3); fx('6c_nac_bote',0,.35,whoosh(.7,.5,400,7000),1.4); V2('6c_nac_bote',.5,roar(.9,96),.7)
fx('6c_ser_rugido',0,.35,bell(86,3.),1.); fx('6c_ser_rugido',0,.42,bell(79,3.),.9); V2('6c_ser_rugido',.35,choir(67,1.4,'a',.1),1.6); fx('6c_ser_rugido',0,.45,ice(1.6),.9); fx('6c_ser_casulo',0,.1,rev(.5,72),.5); fx('6c_ser_casulo',0,.5,whoosh(.7,.25,600,8000),1.2); fx('6c_ser_casulo',0,.5,bell(91,1.5),.5); fx('6c_ser_raios',0,0,zap(.9,2600),.6); fx('6c_ser_mergulho',0,.6,ice(1.3),1.); fx('6c_ser_mergulho',0,.6,boom(1.2),.6); fx('6c_ser_vitral',0,.4,boom(1.4),.7); fx('6c_ser_vitral',0,.4,bell(84,2.),.6)
for n,dt,x,g in (('FF',.25,fire(1.2),1.2),('FF',.45,boom(1.2),.5),('GG',.1,whoosh(.5,.7),.9),('GG',.5,ice(.9),.9),('FV',0,fire(1.3),1.2),('FV',0,whoosh(1.2,.4),1.),('RR',.2,zap(),1.),('RR',.2,crack(1.),1.1),('LLL',.6,boom(1.6),.7),('LLL',.6,clank(70,1.),.9),('HHH',.1,lp(np.asarray(fire(1.2)),700),1.4),('AAA',.35,boom(1.8),.9),('FFF',.0,rev(.8,50),.6),('FFF',.8,boom(3.),1.),('FFF',.8,fire(1.6),1.3)): fx('6d_v_'+n,0,dt,x,g)
for i in range(6): fx('6d_v_VVV',0,.1+i*.16,clank(80+i*2,.3),.35,(-1)**i*.5); fx('6d_v_VVV',0,.05+i*.16,whoosh(.25,.5,900,8000),.6)
for i in range(5): fx('6d_elmo',0,i*.18,scribble(.3),.45)
fx('6d_elmo',0,.95,clank(60,.8),1.1); fx('6d_elmo',0,.95,bell(81,2.),.45)
fx('6e_fisga',0,.05,whoosh(.5,.3),1.); fx('6e_fisga',0,.2,clank(72,.5),.8); [fx('6e_fisga',0,.35+i*.09,clank(84,.2),.25) for i in range(6)]
fx('6e_malho',0,.1,whoosh(.6,.8),1.); fx('6e_malho',0,.55,boom(2.6),1.1); fx('6e_malho',0,.55,clank(45,1.),1.); fx('6e_malho',0,.6,fire(1.4),.7)
for dt in (.05,1.25): fx('6e_arco',0,dt,clank(79,.3),.6); fx('6e_arco',0,dt,whoosh(.45,.3,800,7000),1.); fx('6e_arco',0,dt+.25,ice(.6),.45)
fx('6e_ampulheta',0,.5,boom(2.),.8); fx('6e_ampulheta',0,.5,rev(1.5,62)[::-1],.6); [fx('6e_ampulheta',0,.55+i*.3,clank(91,.15),.5,(-1)**i*.4) for i in range(6)]
V2('6f_rugido',.2,roar(2.,50),1.1); fx('6f_rugido',0,.25,boom(2.),.8); fx('6f_rugido',0,.25,zap(.9,800),.5)
for dt,n in ((.20,66),(.92,63),(1.90,58)): fx('6f_corte1',0,max(0,dt-.22),whoosh(.45,.5,500,7000),1.3); fx('6f_corte1',0,dt,clank(n,.8),1.1)
fx('6f_corte1',0,1.92,boom(1.6),.8); fx('6f_estocada',0,.2,whoosh(.6,.7,500,7000),1.3); fx('6f_estocada',0,.66,clank(68,1.),1.1); fx('6f_estocada',0,.66,crack(.9),.7); fx('6f_dragao',0,.1,fire(1.2),1.1); fx('6f_dragao',0,.5,boom(1.4),.7)
fx('6f_crava',0,.1,clank(50,1.),1.); fx('6f_crava',0,.0,rev(.68,50),.5); fx('6f_crava',0,.68,boom(2.6),1.); fx('6f_crava',0,.70,zap(1.1,900),.8); fx('6f_crava',0,.72,crack(1.1),.8)
fx('6f_espada_luz',0,.0,whoosh(.9,.8,300,6000),1.3); fx('6f_espada_luz',0,.75,boom(2.6),1.); fx('6f_espada_luz',0,.75,clank(68,1.2),1.1)
for dt in (.1,.45,.9): fx('6f_ceu',0,dt,clank(66+int(dt*7)%9,.9),.8,dt-.5); fx('6f_ceu',0,dt,boom(1.),.4)
for dt in (.0,.35,.7): fx('6f_gira',0,dt,whoosh(.35,.5,500,7000),1.1)
fx('6f_gira',0,1.05,boom(1.8),.9); fx('6f_gira',0,1.05,crack(1.),.8)
G=dict(pad=.62,bass=1.0,coro=.75,ost=2.3,perc=1.15,hat=1.6,mel=1.0,piano=1.35,braam=.72,fx=.80,voz=.95,amb=.9)
X=dict(pad=(.35,.05),coro=(.5,.0),ost=(.16,.18),perc=(.16,.12),hat=(.06,.1),mel=(.3,.05),piano=(.38,.08),braam=(.25,.05),fx=(.22,.08),voz=(.35,.05),bass=(.03,.02),amb=(.1,0),)
if __name__=='__main__':
    import time; t=time.time(); y=master(M,X,G,'/tmp/tv/som.wav'); print(time.time()-t, y.shape[0]/SR)
    import som; print(' '.join(f'{i}:{v:.0f}' for i,v in enumerate(som.PRE))); n=int(BAR*SR); print(' '.join(f"{b}:{20*np.log10(np.sqrt((y[b*n:(b+1)*n]**2).mean())+1e-9):.0f}" for b in range(TOT//4)))
    for k,x in M.b.items(): print(k, round(20*np.log10(np.sqrt((x**2).mean())+1e-9),1), end=' | ')
