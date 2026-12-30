"""Troca os nomes internos do Forge (m_123_, f_123_) pelos nomes oficiais do Minecraft no código."""
import io, json, pathlib, re, sys, urllib.request, zipfile

def get(u): return urllib.request.urlopen(urllib.request.Request(u, headers={'User-Agent': 'glyphmagic-build'})).read()

src = pathlib.Path('src/main/java')
tok = re.compile(r'\b[mf]_\d+_')
used = {t for f in src.rglob('*.java') for t in tok.findall(f.read_text('utf8'))}
if not used: print('nada a traduzir'); sys.exit()
man = json.loads(get('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'))
ver = json.loads(get(next(v['url'] for v in man['versions'] if v['id'] == '1.20.1')))
moj = get(ver['downloads']['client_mappings']['url']).decode().splitlines()
z = zipfile.ZipFile(io.BytesIO(get('https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_config/1.20.1/mcp_config-1.20.1.zip')))
tsrg = z.read('config/joined.tsrg').decode().splitlines()
cls = {}
for l in moj:
    if l and l[0] not in ' #': a, b = l[:-1].split(' -> '); cls[a] = b.replace('.', '/')
P = dict(void='V', int='I', long='J', float='F', double='D', boolean='Z', byte='B', short='S', char='C')
def d(t):
    n = 0
    while t.endswith('[]'): t = t[:-2]; n += 1
    return '[' * n + (P.get(t) or 'L' + cls.get(t, t.replace('.', '/')) + ';')
name = {}; cur = None
for l in moj:
    if not l or l[0] == '#': continue
    if l[0] != ' ': cur = l[:-1].split(' -> ')[1].replace('.', '/'); continue
    left, obf = l.strip().split(' -> '); left = left.split(':')[-1]; ret, rest = left.split(' ', 1)
    if '(' in rest:
        nm, args = rest[:-1].split('('); name[cur, obf, '(' + ''.join(d(a) for a in args.split(',') if a) + ')' + d(ret)] = nm
    else: name[cur, obf, None] = rest
out = {}; cur = None
for l in tsrg[1:]:
    if l.startswith('\t\t'): continue
    p = l.split()
    if not l.startswith('\t'): cur = p[0]; continue
    if len(p) >= 3 and p[1].startswith('('): k = (cur, p[0], p[1]); s = p[2]
    else: k = (cur, p[0], None); s = p[1]
    if s in used and k in name: out[s] = name[k]
miss = used - set(out); print('traduzidos', len(out), 'faltando', sorted(miss))
for f in src.rglob('*.java'):
    t = f.read_text('utf8'); n = tok.sub(lambda m: out.get(m[0], m[0]), t)
    if n != t: f.write_text(n, 'utf8')
