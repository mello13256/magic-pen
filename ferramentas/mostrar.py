"""Escreve as fotos e o .jar no registro do build, em texto, para dar para ver sem baixar nada."""
import base64, glob, io, sys, tarfile
buf = io.BytesIO(); R = sys.argv[1] if len(sys.argv) > 1 else 'run'
with tarfile.open(fileobj=buf, mode='w:gz') as t:
    for f in sorted(glob.glob(R + '/screenshots/*.png')):
        from PIL import Image
        b = io.BytesIO(); Image.open(f).convert('RGB').resize((960, 540), Image.LANCZOS).save(b, 'JPEG', quality=82)
        i = tarfile.TarInfo(f.split('/')[-1][:-4] + '.jpg'); i.size = b.tell(); b.seek(0); t.addfile(i, b)
    for f in glob.glob('build/libs/*.jar') + glob.glob(R + '/crash-reports/*'): t.add(f, f.split('/')[-1])
s = base64.b64encode(buf.getvalue()).decode()
print('INICIO-PACOTE'); [print('P:' + s[i:i + 4000]) for i in range(0, len(s), 4000)]; print('FIM-PACOTE')
