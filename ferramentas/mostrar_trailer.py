"""Escreve as cenas filmadas no registro do build, em texto."""
import base64, glob, io, tarfile
buf = io.BytesIO()
with tarfile.open(fileobj=buf, mode='w') as t:
    for f in sorted(glob.glob('run/trailer/*.*')) + glob.glob('run/crash-reports/*'): t.add(f, f.split('/')[-1])
s = base64.b64encode(buf.getvalue()).decode()
print('INICIO-PACOTE'); [print('P:' + s[i:i + 4000]) for i in range(0, len(s), 4000)]; print('FIM-PACOTE')
