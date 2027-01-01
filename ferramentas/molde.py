"""Molde: monta modelos de caixas, encaixa e pinta a textura (4 pontos por unidade) e desenha uma previa sem abrir o jogo."""
import json, math, os, random
import numpy as np
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/glyphmagic/')
K = 4 # pontos de textura por unidade do modelo
def rgb(h): return np.array([h >> 16 & 255, h >> 8 & 255, h & 255], float)
def ramp(*hs): return np.array([rgb(h) for h in hs])
def pick(r, t):
    t = np.clip(t, 0, .9999) * (len(r) - 1); i = t.astype(int); f = (t - i)[..., None]; return r[i] * (1 - f) + r[i + 1] * f
def grain(rs, w, h, cell):
    a = rs.rand(int(h / cell) + 3, int(w / cell) + 3); y, x = np.mgrid[0:h, 0:w] / cell; i, j = y.astype(int), x.astype(int); fy, fx = y - i, x - j; fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    return (a[i, j] * (1 - fx) + a[i, j + 1] * fx) * (1 - fy) + (a[i + 1, j] * (1 - fx) + a[i + 1, j + 1] * fx) * fy

def blur(g, n=1):
    for _ in range(n): g = (g * 2 + np.roll(g, 1, 0) + np.roll(g, -1, 0) + np.roll(g, 1, 1) + np.roll(g, -1, 1)) / 6
    return g
LETRAS = [((0, -1, 0, 1), (0, -1, 1, -.4), (0, -.1, 1, .5)), ((0, -1, 0, 1), (0, -.5, 1, -1), (0, .1, -1, -.4)), ((-.7, -1, -.7, 1), (-.7, -1, .8, -.1), (.8, -.1, -.7, .7)), ((0, -1, 0, 1), (-.9, -.3, .9, -.9)), ((0, -1, 0, 1), (0, -1, -1, -.3), (0, -1, 1, -.3)), ((-.8, -1, -.8, 1), (.8, -1, .8, 1), (-.8, -.4, .8, .4)), ((0, -1, 0, 1), (0, .9, 1, .2), (0, .9, -1, .2)), ((-.8, -1, .8, 1), (.8, -1, -.8, 1)), ((0, -1, 0, 1), (0, -1, .9, -.5), (.9, -.5, 0, 0)), ((-.6, 1, -.6, -1), (-.6, -1, .8, -.3), (.8, -.3, .8, 1))]
class Mat:
    """Pintura de uma face. r: rampa do escuro ao claro; glow: cor que brilha; luz: o que brilha; gravado: filete em relevo (rampa)."""
    def __init__(s, r, glow=None, luz=None, rough=.16, bevel=.26, rivet=False, stain=None, stripe=0, spec=.22, alpha=1., gravado=None, forca=1., metal=0.): s.metal = metal; s.r, s.glow, s.luz, s.rough, s.bevel, s.rivet, s.stain, s.stripe, s.spec, s.alpha, s.gravado, s.forca = r, glow, luz, rough, bevel, rivet, stain, stripe, spec, alpha, gravado, forca
    def paint(s, face, w, h, rs, k=4):
        y, x = np.mgrid[0:h, 0:w]; v = y / max(1, h - 1); e = np.minimum.reduce([x, w - 1 - x, y, h - 1 - y]); f = k / 4
        t = .54 - .24 * v + s.rough * (grain(rs, w, h, 7 * f) - .5) * 1.6 + s.rough * .8 * (grain(rs, w, h, 2.2 * f) - .5) + s.rough * .5 * (rs.rand(h, w) - .5) + {'cima': .20, 'baixo': -.26, 'frente': .03, 'tras': -.04, 'dir': -.07, 'esq': -.07}[face]
        if s.metal: # reflexo de metal polido: claro em cima, linha do horizonte escura, claro embaixo; levemente inclinado e so um fio de grao
            q = v + .16 * (x / max(1, w - 1) - .5) + .05 * (grain(rs, w, h, 16 * f) - .5); z = {'cima': .30, 'baixo': -.20}.get(face, 0)
            t = t + s.metal * (.30 * np.exp(-((q - .20) / .13) ** 2) - .26 * np.exp(-((q - .58) / .10) ** 2) + .20 * np.exp(-((q - .86) / .12) ** 2) + z * .4)
        if s.stripe: t = t + .10 * np.sign(np.sin(x * math.pi / (s.stripe * f))) * np.sign(np.sin(y * math.pi / (s.stripe * f) + x * .01) + .4)
        t = t + s.spec * np.exp(-((x / max(1, w) + v * .7 - .55) * 5) ** 2)
        n = max(1, round(f)); up = (x < n) | (y < n); dn = (x >= w - n) | (y >= h - n); t = t + np.where(up, s.bevel, np.where(dn, -s.bevel, 0)) + np.where((e >= n) & (e < 2 * n), -.07, 0)
        c = pick(s.r, t)
        if s.stain is not None: # patina nas quinas e escorrida
            q = np.clip(grain(rs, w, h, 9 * f) * 1.5 - .86 + np.where(e < 3 * f, .20, 0) + .12 * v, 0, 1)[..., None] * .8; c = c * (1 - q) + pick(s.stain, .3 + .5 * grain(rs, w, h, 3 * f)) * q
        g = np.zeros((h, w))
        if s.gravado is not None and min(w, h) > 6 * f: # filete duplo com cantos cortados e um losango no meio
            m = round(1.5 * k * .45 + 1); cut = np.abs(np.minimum(x, w - 1 - x) + np.minimum(y, h - 1 - y) - (2 * m + 1.4 * k * .5)) < .8 * n; lin = ((e >= m) & (e < m + n) & (np.minimum(x, w - 1 - x) + np.minimum(y, h - 1 - y) > 2 * m + .7 * k)) | (cut & (e >= m))
            d = np.abs(x - (w - 1) / 2) + np.abs(y - (h - 1) / 2) * .7; r = min(w, h) * .20
            if r > 2.5 * f: lin |= (np.abs(d - r) < .8 * n)
            sh = np.roll(np.roll(lin, n, 0), n, 1); c = np.where(sh[..., None], c * .45, c); c = np.where(lin[..., None], pick(s.gravado, .45 + .35 * (1 - v) + .3 * (rs.rand(h, w) - .5)), c)
        if s.rivet and w > 9 * f and h > 9 * f:
            q = round(3 * f)
            for a, d in ((q, q), (w - 1 - q, q), (q, h - 1 - q), (w - 1 - q, h - 1 - q)): z = np.hypot(x - a, y - d); c = np.where((z < 1.7 * f)[..., None], pick(s.r, np.clip(.75 - (x - a + y - d) * .16 / f, .15, .98)), c); c = np.where(((z >= 1.7 * f) & (z < 2.3 * f))[..., None], c * .5, c)
        if s.glow is not None and s.luz and (s.luz == 'cheio' or w > 4 * f and h > 4 * f):
            if s.luz == 'cheio': g = np.clip(.45 + .55 * grain(rs, w, h, 4 * f) + .35 * np.exp(-((x - w / 2) ** 2 + (y - h / 2) ** 2) / (.12 * w * h + 1)), 0, 1)
            elif s.luz == 'veias': q = grain(rs, w, h, 9 * f) + .45 * grain(rs, w, h, 4 * f); g = np.clip(1 - abs(q - .72) * 20 / f ** .5, 0, 1) * np.clip(grain(rs, w, h, 12 * f) * 2 - .5, 0, 1)
            elif s.luz == 'grade': g = np.where((x % round(5 * f) > f) & (e > f), .75 + .25 * grain(rs, w, h, 5 * f), 0) * (.6 + .4 * v)
            elif s.luz == 'meio': g = np.where((abs(x - (w - 1) / 2) < .8 * n) & (e > 2.5 * f), 1., 0)
            elif s.luz == 'ponto': g = np.where(np.abs(x - (w - 1) / 2) + np.abs(y - (h - 1) / 2) < min(w, h) * .16, 1., 0)
            elif s.luz == 'runas': # uma coluna de letras de haste e galho, todas da mesma familia, em traco fino
                N = max(1, round(h / (8 * f))); pen = max(1, round(f * .62))
                for i in range(N):
                    cy = (i + .5) * h / N; cx = (w - 1) / 2; q = min(2.7 * f, w / 2 - 1.8 * f, h / (2 * N) - 1.1 * f)
                    if q < f: continue
                    for a, b, c0, d in LETRAS[rs.randint(len(LETRAS))]:
                        for z in np.linspace(0, 1, int(26 * f)): X, Y = int(round(cx + (a + (c0 - a) * z) * q * .8)), int(round(cy + (b + (d - b) * z) * q)); X, Y = min(max(X, 0), w - pen), min(max(Y, 0), h - pen); g[Y:Y + pen, X:X + pen] = 1
        if s.luz == 'gema': # pedra lapidada: mesa clara no meio, quatro facetas de brilho diferente, vinco fino entre elas
            dx, dy = np.minimum(x, w - 1 - x) / max(1, w - 1) * 2, np.minimum(y, h - 1 - y) / max(1, h - 1) * 2; lado = np.where(dx < dy, np.where(x < w / 2, .42, .20), np.where(y < h / 2, .78, .10)); mesa = np.minimum(dx, dy) > .46
            q = np.where(mesa, .52 + .34 * (1 - v) - .16 * x / max(1, w), lado) + .10 * (grain(rs, w, h, 10 * f) - .5); vinco = np.abs(dx - dy) < 2.2 / min(w, h); q = q + np.where(vinco & ~mesa, .16, 0) + np.where(np.abs(np.minimum(dx, dy) - .46) < 1.6 / min(w, h), .22, 0) + .55 * np.exp(-(((x / w - .33) / .10) ** 2 + ((v - .28) / .07) ** 2))
            c = pick(s.r, np.clip(q, 0, 1)); return np.clip(c, 0, 255), np.clip(c * (.34 + .34 * np.clip(q, 0, 1)[..., None]) * s.forca, 0, 255), np.full((h, w), 255.)
        if s.luz == 'vitral': # cacos coloridos presos em chumbo
            n0 = max(3, int(w * h / (55 * f * f))); px, py = rs.rand(n0) * w, rs.rand(n0) * h; D = np.stack([np.hypot(x - a, (y - d) * .8) for a, d in zip(px, py)]); o = np.sort(D, 0); i = D.argmin(0); lead = (o[1] - o[0] < 1.1 * f) | (e < f); col = np.array([rgb(q) for q in s.glow])[rs.randint(0, len(s.glow), n0)][i]
            q = (.62 + .38 * grain(rs, w, h, 5 * f) + .25 * np.exp(-((x / w + v - .8) * 4) ** 2))[..., None]; c = np.where(lead[..., None], c * .6, np.clip(col * q, 0, 255)); return np.clip(c, 0, 255), np.where(lead[..., None], 0, np.clip(col * q * .62 * s.forca, 0, 255)), np.full((h, w), s.alpha * 255)
        if g.any():
            g = g * s.forca; halo = blur(g, round(2 * f)) * .8; m = np.clip(np.maximum(g, halo), 0, 1)[..., None]; white = np.clip(g - .72, 0, 1)[..., None] * 1.2; col = rgb(s.glow) * (1 - white) + 255 * white; c = c * (1 - m) + col * m; g = m * col / 255.
        else: g = np.zeros((h, w, 3))
        return np.clip(c, 0, 255), np.clip(g * 255, 0, 255), np.full((h, w), s.alpha * 255)

class Molde:
    def __init__(s, name, size=256, seed=1, k=4): s.name, s.size, s.parts, s.boxes, s.rs, s.k = name, size, {}, [], np.random.RandomState(seed), k
    def part(s, n, parent=None, at=(0, 0, 0), rot=(0, 0, 0)): s.parts[n] = dict(n=n, pai=parent, at=list(map(float, at)), rot=list(map(float, rot)), c=[]); return n
    def box(s, p, x, y, z, w, h, d, mat, inf=0., mir=False):
        b = dict(o=[x, y, z], s=[w, h, d], inf=inf, mir=mir, mat=mat); s.parts[p]['c'].append(b); s.boxes.append(b); return b
    def both(s, f): f('D', -1); f('E', 1) # direita do personagem = x negativo
    def pack(s):
        # caixas inteiras para o encaixe; o desenho usa medidas arredondadas para cima
        for b in s.boxes: w, h, d = [math.ceil(v * s.k - 1e-6) / s.k for v in b['s']]; b['t'] = (w, h, d); b['fw'], b['fh'] = 2 * (w + d) + .5, h + d + .5
        x = y = row = 0
        for b in sorted(s.boxes, key=lambda b: -b['fh']):
            if x + b['fw'] > s.size: x, y, row = 0, y + row, 0
            b['uv'] = [math.ceil(x * s.k) / s.k, math.ceil(y * s.k) / s.k]; x = b['uv'][0] + b['fw']; row = max(row, b['fh'])
        s.used = y + row; H = 1
        while H < s.used: H *= 2
        s.H = max(H, 16)
    def paint(s):
        s.pack(); im = np.zeros((s.H * s.k, s.size * s.k, 4)); gl = np.zeros((s.H * s.k, s.size * s.k, 4)); gl[..., 3] = 255
        for b in s.boxes:
            w, h, d = [max(1, int(round(v * s.k))) for v in b['t']]; u, v = [int(round(q * s.k)) for q in b['uv']]
            for n, (x0, y0, fw, fh) in {'cima': (u + d, v, w, d), 'baixo': (u + d + w, v, w, d), 'dir': (u, v + d, d, h), 'frente': (u + d, v + d, w, h), 'esq': (u + d + w, v + d, d, h), 'tras': (u + 2 * d + w, v + d, w, h)}.items():
                m = b['mat'].get(n, b['mat']['*']) if isinstance(b['mat'], dict) else b['mat']
                if m is None: continue
                c, g, a = m.paint(n, fw, fh, s.rs, s.k); im[y0:y0 + fh, x0:x0 + fw, :3] = c; im[y0:y0 + fh, x0:x0 + fw, 3] = a; gl[y0:y0 + fh, x0:x0 + fw, :3] = g
        s.tex, s.glow = Image.fromarray(im.astype('u1')), Image.fromarray(gl.astype('u1'))
    def save(s, pele=None): # pele: usa a textura de outro modelo com as mesmas caixas
        s.paint(); os.makedirs(R + 'modelos', exist_ok=True); os.makedirs(R + 'textures/entity', exist_ok=True)
        json.dump(dict(w=s.size, h=s.H, **({'pele': pele} if pele else {}), partes=[dict(n=p['n'], pai=p['pai'], at=p['at'], rot=p['rot'], c=[dict(o=b['o'], s=list(b['t']), uv=b['uv'], i=b['inf'], **({'m': 1} if b['mir'] else {})) for b in p['c']]) for p in s.parts.values()]), open(R + f'modelos/{s.name}.json', 'w'), separators=(',', ':'))
        if pele: return
        s.tex.save(R + f'textures/entity/{s.name}.png', optimize=True); s.glow.save(R + f'textures/entity/{s.name}_brilho.png', optimize=True)
        print(s.name, 'caixas', len(s.boxes), 'textura', s.size, 'x', s.H, 'usado', round(s.used))
    # ---- previa ----
    def quads(s, pose={}):
        def mat(at, rot):
            a, b, c = [math.radians(v) for v in rot]; X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]]); Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]]); Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
            m = np.eye(4); m[:3, :3] = Z @ Y @ X; m[:3, 3] = at; return m
        M, out = {}, []
        for p in s.parts.values():
            q = pose.get(p['n'], {}); M[p['n']] = (M[p['pai']] if p['pai'] else np.eye(4)) @ mat(np.array(p['at']) + np.array(q.get('at', (0, 0, 0))), np.array(p['rot']) + np.array(q.get('rot', (0, 0, 0))))
            for b in p['c']:
                x, y, z = [v - b['inf'] for v in b['o']]; w, h, d = b['t']; X, Y, Z = x + b['s'][0] + 2 * b['inf'], y + b['s'][1] + 2 * b['inf'], z + b['s'][2] + 2 * b['inf']; u, v = b['uv']
                if b['mir']: x, X = X, x
                F = {'dir': ([(x, y, Z), (x, y, z), (x, Y, z), (x, Y, Z)], (u, v + d, d, h), (-1, 0, 0)), 'frente': ([(x, y, z), (X, y, z), (X, Y, z), (x, Y, z)], (u + d, v + d, w, h), (0, 0, -1)), 'esq': ([(X, y, z), (X, y, Z), (X, Y, Z), (X, Y, z)], (u + d + w, v + d, d, h), (1, 0, 0)),
                     'tras': ([(X, y, Z), (x, y, Z), (x, Y, Z), (X, Y, Z)], (u + 2 * d + w, v + d, w, h), (0, 0, 1)), 'cima': ([(x, y, Z), (X, y, Z), (X, y, z), (x, y, z)], (u + d, v, w, d), (0, -1, 0)), 'baixo': ([(x, Y, z), (X, Y, z), (X, Y, Z), (x, Y, Z)], (u + d + w, v, w, d), (0, 1, 0))}
                for pts, (a, c, fw, fh), n in F.values(): out.append(([(M[p['n']] @ np.array([*q, 1]))[:3] for q in pts], [(a, c), (a + fw, c), (a + fw, c + fh), (a, c + fh)], M[p['n']][:3, :3] @ np.array(n)))
        return out

_ctx = None
def previa(ms, path, angles=(25, 205), S=700, zoom=1., mid=None, bg=(44, 48, 58), size=None):
    """ms: lista de (molde, pose, deslocamento). Desenha de alguns angulos lado a lado."""
    global _ctx
    import moderngl
    c = _ctx = _ctx or moderngl.create_context(standalone=True, backend='egl')
    pr = c.program(vertex_shader='#version 330\nin vec3 p;in vec2 t;in vec3 n;uniform mat4 M;out vec2 T;out vec3 N;void main(){gl_Position=M*vec4(p,1);T=t;N=n;}', fragment_shader='#version 330\nin vec2 T;in vec3 N;uniform sampler2D A,G;uniform vec3 V;out vec4 o;void main(){vec4 a=texture(A,T);if(a.a<.1)discard;vec3 n=normalize(N);float l=.42+.42*max(0,dot(n,normalize(vec3(.25,-1,-.7))))+.30*max(0,dot(n,normalize(vec3(-.6,-.5,.5))))+.16*max(0,dot(n,V));o=vec4(a.rgb*l+texture(G,T).rgb*1.0,1);}')
    fb = c.framebuffer([c.texture((S * 2, S * 2), 4)], c.depth_renderbuffer((S * 2, S * 2))); W = Image.new('RGB', (S * len(angles), S)); pts = np.array([np.array(q) + np.array(o) for m, ps, o in ms for f in m.quads(ps) for q in f[0]]); lo, hi = pts.min(0), pts.max(0); mid = (lo + hi) / 2 if mid is None else np.array(mid); size = size or np.linalg.norm(hi - lo) * .53 / zoom
    for k, ang in enumerate(angles):
        a, e = math.radians(ang), math.radians(14); f = np.array([math.sin(a) * math.cos(e), math.sin(e), math.cos(a) * math.cos(e)]); r = np.cross([0, 1, 0], f); r /= np.linalg.norm(r); u = np.cross(f, r)
        V = np.eye(4); V[0, :3] = r / size; V[1, :3] = -u / size; V[2, :3] = f / (size * 6); V[:3, 3] = -V[:3, :3] @ mid
        fb.use(); fb.clear(*[b / 255 for b in bg], 1, depth=1.); c.enable(moderngl.DEPTH_TEST)
        for m, ps, o in ms:
            D = []
            for q, t, n in m.quads(ps):
                for i in (0, 1, 2, 0, 2, 3): D += [*(np.array(q[i]) + np.array(o)), t[i][0] / m.size, t[i][1] / m.H, *n]
            T = [c.texture(i.size, 4, i.tobytes()) for i in (m.tex, m.glow)]
            for i, t in enumerate(T): t.filter = (moderngl.NEAREST, moderngl.NEAREST); t.use(i)
            pr['A'].value = 0; pr['G'].value = 1; pr['V'].value = tuple(-f); pr['M'].write(V.T.astype('f4').tobytes()); c.vertex_array(pr, [(c.buffer(np.array(D, 'f4').tobytes()), '3f 2f 3f', 'p', 't', 'n')]).render(moderngl.TRIANGLES)
        W.paste(Image.frombytes('RGB', (S * 2, S * 2), fb.read()).transpose(Image.FLIP_TOP_BOTTOM).resize((S, S), Image.LANCZOS), (k * S, 0))
    W.save(path, quality=92)
