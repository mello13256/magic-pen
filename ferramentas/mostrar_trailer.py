"""Escreve as cenas filmadas no registro do build, em texto."""
import base64, glob, io, tarfile
import json, os, re, shutil
# junta os sons do jogo que tocaram nas cenas: cada um com o quadro certo, para montar o audio depois
try:
    L = [l.split('TRAILER ')[1].strip() for l in open('run/trailer/som.log', errors='ignore') if 'TRAILER SOM ' in l]; os.remove('run/trailer/som.log')
    open('run/trailer/sons_%s.txt' % os.environ.get('TRAILER_I', '0'), 'w').write('\n'.join(L)); C = os.path.expanduser('~/.gradle/caches/forge_gradle/assets/'); I = json.load(open(sorted(glob.glob(C + 'indexes/*.json'))[-1]))['objects']
    for q in {l.split()[3] for l in L if len(l.split()) > 7}:
        n = q.replace(':', '/'); h = I.get(n, {}).get('hash')
        if h: shutil.copy(C + 'objects/' + h[:2] + '/' + h, 'run/trailer/' + n.replace('/', '+'))
except Exception as e: print('sem sons:', repr(e))
buf = io.BytesIO()
with tarfile.open(fileobj=buf, mode='w') as t:
    for f in sorted(glob.glob('run/trailer/*.*')) + glob.glob('run/crash-reports/*'): t.add(f, f.split('/')[-1])
s = base64.b64encode(buf.getvalue()).decode()
print('INICIO-PACOTE'); [print('P:' + s[i:i + 4000]) for i in range(0, len(s), 4000)]; print('FIM-PACOTE')
