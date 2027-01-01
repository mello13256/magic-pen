import subprocess,sys,os,hashlib,json
sys.path.insert(0,'/tmp/tv')
from edl import S,B
from concurrent.futures import ThreadPoolExecutor
CRF=sys.argv[1] if len(sys.argv)>1 else '19'; D='/tmp/tv/s/'; SO=set(sys.argv[2].split(',')) if len(sys.argv)>2 else None
ENC=['-c:v','libx264','-preset','medium','-crf',CRF,'-pix_fmt','yuv420p','-r','30','-g','60','-video_track_timescale','15360','-color_primaries','bt709','-color_trc','bt709','-colorspace','bt709','-an']
TV='scale=out_color_matrix=bt709:out_range=tv,format=yuv420p'
def faz(k):
    x=S[k]; n=x['b']*B; dur=n/30; o=f'{D}{k:03d}.mp4'; h=hashlib.md5(json.dumps([x,CRF,VER,VT if x.get('tx') else 0],sort_keys=True,default=str).encode()).hexdigest()
    if os.path.exists(o) and os.path.exists(o+'.h') and open(o+'.h').read()==h and not SO: return
    tmp=f'{D}{k:03d}.tmp.mp4'; tx=x.get('tx'); tx=tx if isinstance(tx,list) else [tx] if tx else []
    if x['n'] in('titulo','fim'):
        import numpy as np,titulo
        if x['n']=='titulo':
            p=subprocess.Popen(['ffmpeg','-y','-v','error','-f','rawvideo','-pix_fmt','rgb24','-s','1920x1080','-r','30','-i','-','-vf',TV]+ENC+[tmp],stdin=subprocess.PIPE)
            for i in range(n): p.stdin.write(titulo.abre(i/30,dur).tobytes())
        else:
            r=subprocess.Popen(['ffmpeg','-v','error','-i','/tmp/hd/6z_titulo.mp4','-vf','eq=gamma=1.18:saturation=1.15:contrast=1.05,vignette=PI/6.4,tpad=stop_mode=clone:stop=60','-frames:v',str(n),'-f','rawvideo','-pix_fmt','rgb24','-'],stdout=subprocess.PIPE)
            p=subprocess.Popen(['ffmpeg','-y','-v','error','-f','rawvideo','-pix_fmt','rgb24','-s','1920x1080','-r','30','-i','-','-vf',TV]+ENC+[tmp],stdin=subprocess.PIPE)
            for i in range(n):
                g=np.frombuffer(r.stdout.read(1920*1080*3),np.uint8).reshape(1080,1920,3).astype(np.float32); t=i/30; c,a=titulo.fecha(t); y=g*(1-a[...,None])+c; y*=min(1,t/.8)*min(1,max(0,(dur-t)/.7)); p.stdin.write(np.clip(y,0,255).astype(np.uint8).tobytes())
            r.kill()
        p.stdin.close(); assert p.wait()==0
    else:
        g=x['gr']; cmd=['ffmpeg','-y','-v','error']
        if x['n']=='preto': cmd+=['-f','lavfi','-t',f'{dur}','-i','color=c=0x050408:s=1920x1080:r=30']; v='[0:v]format=gbrp'
        else:
            cmd+=['-i',f"/tmp/hd/{x['n']}.mp4"]; i0=round(x['i']*30)
            v=f"[0:v]trim=start_frame={i0}:end_frame={i0+n},setpts=PTS-STARTPTS,tpad=stop_mode=clone:stop=30,trim=end_frame={n}"
            z=x.get('z',1.); sh=x.get('sh'); cx,cy=x.get('cx',.5),x.get('cy',.5)
            if sh is not None or z!=1:
                zz=z*(1.05 if sh is not None else 1); w=int(1920*zz/2)*2; hh=int(1080*zz/2)*2; A=x.get('shf',26)
                j=f"+if(gte(t,{sh}),{A}*exp(-(t-{sh})*5)*sin((t-{sh})*{{}}),0)" if sh is not None else ''
                v+=f",scale={w}:{hh}:flags=lanczos,crop=1920:1080:x='clip((iw-1920)*{cx}{j.format(61)},0,iw-1920)':y='clip((ih-1080)*{cy}{j.format(47)},0,ih-1080)'"
            v+=f",eq=gamma={g['g']}:saturation={g['s']}:contrast={g['c']},vignette=PI/6.4"
            if x.get('fl'): v+=",fade=in:st=0:d=0.28:color=white"
        if x.get('fi'): v+=f",fade=in:st=0:d={x['fi']}"
        v+='[v0]'; fc=[v]
        for j,(kd,t,f,d,o2) in enumerate(tx):
            png=f"/tmp/tv/p/{hashlib.md5(repr((kd,t)).encode()).hexdigest()[:10]}.png"
            if not os.path.exists(png): import texto; q=texto.quadro(kd,t); q.save(png+f'.{k}.png'); os.replace(png+f'.{k}.png',png)
            cmd+=['-loop','1','-framerate','30','-t',f'{dur}','-i',png]; a,b=x['cut'][j] if 'cut' in x else (0,dur)
            fa=f',fade=in:st={f}:d={d}:alpha=1' if d>0 else ''; fb=f',fade=out:st={b-o2:.3f}:d={o2}:alpha=1' if o2>0 else ''
            fc.append(f"[{j+1}:v]format=rgba{fa}{fb}[t{j}]"); fc.append(f"[v{j}][t{j}]overlay=format=gbrp:shortest=1[v{j+1}]")
        e=f"[v{len(tx)}]"+(f"fade=out:st={dur-x['fo']:.3f}:d={x['fo']}," if x.get('fo') else '')+TV+'[out]'
        cmd+=['-filter_complex',';'.join(fc+[e]),'-map','[out]','-frames:v',str(n)]+ENC+[tmp]; r=subprocess.run(cmd,capture_output=True,text=True)
        if r.returncode: print(k,x['n'],r.stderr[-600:]); raise SystemExit(1)
    os.replace(tmp,o); open(o+'.h','w').write(h)
VER=4; VT=2
if __name__=='__main__':
    ks=[k for k in range(len(S)) if not SO or str(k) in SO or S[k]['n'] in SO]
    with ThreadPoolExecutor(2) as ex: list(ex.map(faz,ks))
    if not SO:
        open(D+'l.txt','w').write(''.join(f"file '{D}{k:03d}.mp4'\n" for k in range(len(S))))
        subprocess.check_call(['ffmpeg','-y','-v','error','-f','concat','-safe','0','-i',D+'l.txt','-c','copy','/tmp/tv/video.mp4'])
        print(subprocess.check_output(['ffprobe','-v','error','-count_packets','-show_entries','stream=nb_read_packets,duration','-of','csv=p=0','/tmp/tv/video.mp4'],text=True),os.path.getsize('/tmp/tv/video.mp4')/1e6)
