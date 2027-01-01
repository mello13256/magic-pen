# logotipo: a runa se desenha em luz e o nome chega no impacto
import numpy as np,math,sys
from PIL import Image,ImageDraw,ImageFilter,ImageChops
from texto import *
rng=np.random.default_rng(3)
def brilho(a,cor,rs=((6,1.1),(22,.9),(60,.7))): # a: mascara L -> camada de luz aditiva (float)
    o=np.zeros((H//2,W//2,3),np.float32); s=a.resize((W//2,H//2),Image.BILINEAR)
    for r,k in rs: o+=np.asarray(s.filter(ImageFilter.GaussianBlur(r/2)),np.float32)[...,None]*k*np.array(cor,np.float32)
    return np.asarray(np.stack([np.asarray(Image.fromarray(np.clip(o[...,c],0,65535).astype(np.float32)).resize((W,H),Image.BILINEAR)) for c in range(3)],-1))
CX,CY,R=960,345,172
P=[(CX+R*math.sin(2*math.pi*k*2/5),CY-R*math.cos(2*math.pi*k*2/5)) for k in range(6)]
def estrela(q):
    m=Image.new('L',(W,H),0); d=ImageDraw.Draw(m); n=q*5; pt=P[0]
    for i in range(5):
        if n<=i: break
        u=min(1,n-i); a,b=P[i],P[i+1]; pt=(a[0]+(b[0]-a[0])*u,a[1]+(b[1]-a[1])*u); d.line((a,pt),fill=255,width=7); 
        for c in (a,pt): d.ellipse((c[0]-3,c[1]-3,c[0]+3,c[1]+3),fill=255)
    return m,pt
def letras():
    m=Image.new('L',(W,H),0); d=ImageDraw.Draw(m); f=F('cz9',178); t='GLYPH MAGIC'; escreve(d,(W-largura(t,f,14))/2,742,t,f,255,14); return m
def seis():
    m=Image.new('L',(W,H),0); d=ImageDraw.Draw(m); f=F('cz7',92); t='6.0'; w=largura(t,f,16); escreve(d,(W-w)/2,868,t,f,255,16)
    d.rectangle((W/2-w/2-290,836,W/2-w/2-50,839),fill=200); d.rectangle((W/2+w/2+50,836,W/2+w/2+290,839),fill=200); return m
def anel(r0=430):
    S=1100; m=Image.new('L',(S,S),0); d=ImageDraw.Draw(m); c=S/2
    for r,w in ((r0,3),(r0+62,3),(r0-26,1)): d.ellipse((c-r,c-r,c+r,c+r),outline=150,width=w)
    g=np.random.default_rng(11)
    for k in range(24):
        t=Image.new('L',(60,60),0); e=ImageDraw.Draw(t); p=[(int(g.integers(12,48)),int(g.integers(12,48))) for _ in range(4)]; e.line(p,fill=150,width=3); t=t.rotate(-k*15,resample=Image.BICUBIC); a=math.radians(k*15); r=r0+31; m.paste(t,(int(c+r*math.sin(a)-30),int(c-r*math.cos(a)-30)),t)
    return m
LT,SE,AN=letras(),seis(),anel()
OURO=np.array((1.,.93,.78)); VD=np.array((.36,1.,.70)); AZ=np.array((.72,.86,1.))
LTg,SEg=brilho(LT,OURO),brilho(SE,VD); EST,_=estrela(1); ESg=brilho(EST,(.45,.75,1.)); ANg=None
LTa,SEa,ESa=[np.asarray(x,np.float32)/255 for x in (LT,SE,EST)]
# degrade dourado nas letras
yy=np.linspace(0,1,H)[:,None]; gr=np.clip((yy-.565)/.125,0,1)[...,None]; LC=(np.array((255,250,236))*(1-gr)+np.array((206,172,112))*gr)
NP=150; px=rng.uniform(0,W,NP); py=rng.uniform(0,H,NP); ps=rng.uniform(.6,2.4,NP); pv=rng.uniform(14,60,NP); pf=rng.uniform(0,6,NP); pc=rng.random(NP)<.55
def brasas(t,k):
    m=[Image.new('L',(W//2,H//2),0) for _ in (0,1)]
    for i in range(NP):
        y=(py[i]-pv[i]*t)%H; x=(px[i]+18*math.sin(t*.8+pf[i]))%W; b=int(255*k*(.5+.5*math.sin(t*2.2+pf[i]*3))); r=ps[i]; ImageDraw.Draw(m[int(pc[i])]).ellipse((x/2-r/2-.5,y/2-r/2-.5,x/2+r/2+.5,y/2+r/2+.5),fill=b)
    o=0
    for j,c in ((0,(255,196,110)),(1,(110,255,190))):
        s=m[j]; g=ImageChops.add(s,s.filter(ImageFilter.GaussianBlur(3)).point(lambda v:min(255,v*3))).resize((W,H),Image.BILINEAR); o=o+np.asarray(g,np.float32)[...,None]/255*np.array(c,np.float32)
    return o
def zoom(a,k): # recorte subpixel em torno do centro
    im=Image.fromarray(np.clip(a,0,255).astype(np.uint8)); return np.asarray(im.transform((W,H),Image.AFFINE,(1/k,0,W/2*(1-1/k),0,1/k,H/2*(1-1/k)),Image.BICUBIC),np.float32)
def gira(ang,k):
    a=AN.rotate(ang,resample=Image.BICUBIC); m=Image.new('L',(W,H),0); m.paste(a,(CX-550,H//2-550-0)); x=np.asarray(m,np.float32)/255; y=np.asarray(m.resize((W//2,H//2)).filter(ImageFilter.GaussianBlur(6)).resize((W,H)),np.float32)/255; return (x*.55+y*.8)[...,None]*np.array((70,200,140),np.float32)*k
def abre(t,dur=4.8): # impacto em t=0
    f=np.exp(-t*2.2); bg=np.zeros((H,W,3),np.float32); X,Y=np.meshgrid(np.linspace(-1,1,W),np.linspace(-1,1,H)); v=np.exp(-(X*X*1.3+Y*Y*2.2)); bg+=v[...,None]*np.array((26,16,48),np.float32)*(1+1.5*f)
    bg+=gira(-t*5,min(1,.35+t*.25)*(1+f)); bg+=brasas(t,.9)
    L=bg*(1-LTa[...,None])+LC*LTa[...,None]; L=L*(1-SEa[...,None])+np.array((150,240,196))*SEa[...,None]; L=L*(1-ESa[...,None])+np.array((240,248,255))*ESa[...,None]
    L=L+LTg*(.20+1.1*f)+SEg*(.30+.9*f)+ESg*(.65+1.0*f)
    L=zoom(L,1+.10*np.exp(-t*13)+.006*t); L=L+255*1.15*np.exp(-t*10)
    if t>dur-.35: L=L*max(0,(dur-t)/.35)
    return np.clip(L,0,255).astype(np.uint8)
def fecha(t): # alfa sobre o castelo: a estrela se desenha, o nome acende; rgba premultiplicado
    q=min(1,max(0,(t-.3)/1.5)); m,pt=estrela(q*q*(3-2*q)); M=np.asarray(m,np.float32)/255; eg=ESg if q>=1 else brilho(m,(.45,.75,1.)); f=np.exp(-max(0,t-2.4)*2.0) if t>=2.4 else 0; on=1. if t>=2.4 else 0.
    fx=np.exp(-max(0,t-1.8)*2.5) if t>=1.8 else 0
    sh=min(1,max(0,(t-.1)/1.2))*.50; A=np.full((H,W),sh,np.float32); C=np.zeros((H,W,3),np.float32)
    def por(a,c):
        nonlocal A,C; a3=a[...,None]; C=C*(1-a3)+c*a3; A=A*(1-a)+a
    por(M,np.array((240,248,255),np.float32)); por(LTa*on,LC); por(SEa*on,np.array((150,240,196),np.float32))
    G=eg*(.75+1.0*fx)+(LTg*(.22+1.1*f)+SEg*(.3+.9*f))*on
    if 0<q<1: d=Image.new('L',(W,H),0); ImageDraw.Draw(d).ellipse((pt[0]-9,pt[1]-9,pt[0]+9,pt[1]+9),fill=255); G=G+brilho(d,(.6,1.,.8),((4,2.),(16,2.4),(40,3.)))
    G=G+brasas(t,.7*min(1,t/2))+255*1.0*(np.exp(-(t-2.4)*9) if t>=2.4 else 0)
    C=C+G
    for t0,y,tx,fo,s,cor,tr in ((4.8,960,'5 masmorras  ·  3 mundos novos  ·  4 chefes  ·  5 itens míticos','cz5',38,(240,234,220),1),(6.6,1022,'Minecraft 1.20.1  ·  Forge  ·  criado por Meln','spi',34,(160,232,198),.5)):
        k=min(1,max(0,(t-t0)/.5))
        if k>0:
            m=Image.new('L',(W,H),0); g=F(fo,s); escreve(ImageDraw.Draw(m),(W-largura(tx,g,tr))/2,y,tx,g,255,tr); a=np.asarray(m,np.float32)/255*k; por(a,np.array(cor,np.float32))
    return np.clip(C,0,255).astype(np.uint8),A
