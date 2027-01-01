import sys; sys.path.insert(0,'/tmp/tv')
from texto import *
import texto
BR=(255,255,255,255); CZ=(214,216,228,255)
def quadro(kind,t):
    im=Image.new('RGBA',(W,H),(0,0,0,0)); d=ImageDraw.Draw(im); a,b=t
    if kind=='s':
        f=F('bc6',66); y=922 if b else 964; d.text((112,y),a,font=f,fill=BR,anchor='ls')
        if b: d.text((113,y+54),b,font=F('b5',43),fill=CZ,anchor='ls')
        return sombra(im,18,1.1,2)
    f=F('bc7',150); escreve(d,(W-largura(a,f,10))/2,975,a,f,BR,10); return sombra(im,24,1.2)
