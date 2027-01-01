from PIL import Image,ImageDraw,ImageFont,ImageFilter
W,H=1920,1080; T='/tmp/tv/ttf/'
def F(n,s): return ImageFont.truetype(T+n+'.ttf',s)
def largura(t,f,tr): return sum(f.getlength(c) for c in t)+tr*(len(t)-1)
def escreve(d,x,y,t,f,cor,tr=0):
    if tr==0: d.text((x,y),t,font=f,fill=cor,anchor='ls'); return
    for c in t: d.text((x,y),c,font=f,fill=cor,anchor='ls'); x+=f.getlength(c)+tr
CREME=(244,238,224,255); VERDE=(122,222,176,255)
def sombra(im,r=14,k=1.0,dy=3):
    a=im.getchannel('A'); s=Image.new('RGBA',im.size,(0,0,0,0)); b=a.filter(ImageFilter.GaussianBlur(r)).point(lambda v:min(255,int(v*2.4*k))); b2=a.filter(ImageFilter.GaussianBlur(3)).point(lambda v:min(255,int(v*1.3)))
    from PIL import ImageChops
    m=ImageChops.lighter(b,b2); m=ImageChops.offset(m,0,dy); s.paste((6,5,10,255),(0,0),m); s.putalpha(m.point(lambda v:int(v*.82))); return Image.alpha_composite(s,im)
def quadro(kind,t):
    im=Image.new('RGBA',(W,H),(0,0,0,0)); d=ImageDraw.Draw(im)
    if kind=='n':
        f=F('feli',74); escreve(d,(W-largura(t,f,1))/2,940,t,f,CREME,1); return sombra(im,24,1.9)
    if kind=='p':
        f=F('feli',78); escreve(d,(W-largura(t,f,1))/2,566,t,f,CREME,1); return im
    if kind=='b':
        f=F('cz7',46); escreve(d,(W-largura(t,f,3))/2,1010,t,f,CREME,3); return sombra(im,26,1.6)
    if kind=='l':
        a,b=t; f=F('cz7',72); y=890 if b else 950
        escreve(d,120,y,a,f,CREME,2)
        if b:
            d.rectangle((122,y+24,122+84,y+27),fill=VERDE); g=F('spi',46); escreve(d,122,y+80,b,g,(222,232,222,255),.5)
        return sombra(im,22,1.7)
    if kind=='k':
        a,b=t; f=F('cz9',168); w=largura(a,f,18); escreve(d,(W-w)/2,920 if b else 960,a,f,CREME,18)
        if b: g=F('spi',62); escreve(d,(W-largura(b,g,1))/2,1003,b,g,(214,246,230,255),1)
        return sombra(im,26,1.5)
