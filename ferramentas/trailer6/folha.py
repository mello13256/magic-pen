import subprocess,sys
from PIL import Image,ImageDraw
a,b,st,W,C,out=float(sys.argv[1]),float(sys.argv[2]),float(sys.argv[3]),int(sys.argv[4]),int(sys.argv[5]),sys.argv[6]; f=sys.argv[7] if len(sys.argv)>7 else '/tmp/tv/video.mp4'; H=W*9//16
r=subprocess.check_output(['ffmpeg','-v','error','-ss',str(a),'-t',str(b-a),'-i',f,'-vf',f"select='not(mod(n\\,{round(st*30)}))',scale={W}:{H}",'-fps_mode','vfr','-f','rawvideo','-pix_fmt','rgb24','-'])
n=len(r)//(W*H*3); S=Image.new('RGB',(W*C,H*((n+C-1)//C)))
for i in range(n):
    g=Image.frombytes('RGB',(W,H),r[i*W*H*3:(i+1)*W*H*3]); ImageDraw.Draw(g).text((3,1),f'{a+i*st:.1f}',fill=(255,255,0)); S.paste(g,((i%C)*W,i//C*H))
S.save(out,quality=86)
