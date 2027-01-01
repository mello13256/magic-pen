"""Animacoes dos chefes e da sentinela, em quadros-chave. Grava os JSON que o jogo le e desenha tiras em /tmp/previa.
Cada chave: (tique, curva, {parte: (giroX, giroY, giroZ[, x, y, z[, tamanho]])}) em graus, somados a pose de descanso.
Curvas: s macia, i acelera (golpe), o freia, b passa do ponto e volta, l reta, e treme ate parar.
_maoE: (peso, altura) gruda a mao esquerda na arma. Os pes procuram o chao sozinhos; y da raiz vira altura do pulo."""
import sys, json, math, os
import numpy as np
from molde import R, previa
CURVA = dict(s=0, i=1, o=2, b=3, l=4, e=5)
def curva(c, x):
    x = min(1, max(0, x))
    if c == 0: return x * x * (3 - 2 * x)
    if c == 1: return x ** 3
    if c == 2: return 1 - (1 - x) ** 3
    if c == 3: return 1 + 2.70158 * (x - 1) ** 3 + 1.70158 * (x - 1) ** 2
    if c == 5: return 1 - math.cos(x * 4.5 * math.pi) * (1 - x) ** 2
    return x
def v7(v): v = list(map(float, v)); return v + [0.] * (7 - len(v))
def dois(**k): # mesma coisa nos dois lados, espelhada
    o = {}
    for n, v in k.items(): v = v7(v); o[n + 'D'] = v; o[n + 'E'] = [v[0], -v[1], -v[2], -v[3], v[4], v[5], v[6]]
    return o
class Anim:
    def __init__(s, nome, parado={}, **cfg): s.nome, s.parado, s.acts, s.cfg = nome, {k: v7(v) for k, v in parado.items()}, {}, cfg
    def act(s, id, dur, *ks):
        tr = {}
        for t, c, ps in ks:
            for p, v in ps.items(): tr.setdefault(p, []).append([t, CURVA[c]] + v7(v))
        for p, k in tr.items():
            k.sort(key=lambda q: q[0]); z = s.parado.get(p, v7(()))
            if k[0][0] > 0: k.insert(0, [0, 0] + z)
            if k[-1][0] < dur: k.append([dur, 0] + [(z[i] + 360 * round((k[-1][2 + i] - z[i]) / 360) if i < 3 else z[i]) for i in range(7)])
        s.acts[str(id)] = dict(d=dur, p=tr); return s
    def pose(s, id, t):
        out = {k: list(v) for k, v in s.parado.items()}; a = s.acts.get(str(id))
        for p, k in (a['p'] if a else {}).items():
            i = 0
            while i < len(k) - 2 and k[i + 1][0] <= t: i += 1
            A, Z = k[i], k[min(i + 1, len(k) - 1)]; q = curva(Z[1], (t - A[0]) / max(1e-6, Z[0] - A[0])); out[p] = [A[2 + j] + (Z[2 + j] - A[2 + j]) * q for j in range(7)]
        return out
    def save(s): os.makedirs(R + 'animacoes', exist_ok=True); json.dump(dict(parado=s.parado, **s.cfg, atos=s.acts), open(R + f'animacoes/{s.nome}.json', 'w'), separators=(',', ':'))
# ---- contas da previa: as mesmas do Motion.java ----
def rot(a, b, c):
    a, b, c = [math.radians(v) for v in (a, b, c)]; X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]]); Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]]); Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]]); return Z @ Y @ X
def euler(m): return [math.degrees(v) for v in (math.atan2(m[2, 1], m[2, 2]), math.asin(max(-1, min(1, -m[2, 0]))), math.atan2(m[1, 0], m[0, 0]))]
def mats(m, pose, ate=None):
    M = {}
    for p in m.parts.values(): q = pose.get(p['n'], [0.] * 7); k = np.eye(4); k[:3, :3] = rot(*(p['rot'][i] + q[i] for i in range(3))) * (1 + q[6]); k[:3, 3] = [p['at'][i] + q[3 + i] for i in range(3)]; M[p['n']] = (M[p['pai']] if p['pai'] else np.eye(4)) @ k
    return M
def fecha(a, m, pose): # chao e mao esquerda
    if 'pes' in a.cfg:
        raiz = a.cfg['raiz']; q = pose.setdefault(raiz, [0.] * 7); up = q[4]; q[4] = 0; M = mats(m, pose); low = max((M[c] @ np.array([0, y, z, 1]))[1] for c, y, z in a.cfg['pes']); q[4] = 24 - low + up
    h = pose.get('_maoE')
    if h and h[0] > .01:
        arma = a.cfg['arma']; M = mats(m, pose); T = np.linalg.inv(M['tronco']); alvo = (T @ M[arma] @ np.array([0, h[1], 0, 1]))[:3]; b, f = m.parts['bracoE'], m.parts['antebE']; S = np.array(b['at']); cx, A = f['at'][0], f['at'][1]; B = a.cfg['mao']; d = alvo - S; D = np.linalg.norm(d); L = math.hypot(cx, 0); D = max(abs(A - B) + .3, min(A + B - .05, D))
        g = math.acos(max(-1, min(1, (A * A + B * B - D * D) / (2 * A * B)))); ex = -(math.pi - g); hand = np.array([cx, A + B * math.cos(ex), B * math.sin(ex)]); u = hand / np.linalg.norm(hand); v = d / max(1e-6, np.linalg.norm(d)); ax = np.cross(u, v); c = u @ v; K = np.array([[0, -ax[2], ax[1]], [ax[2], 0, -ax[0]], [-ax[1], ax[0], 0]]); Q = np.eye(3) + K + K @ K / (1 + max(c, -.98))
        e = euler(Q); w = h[0]
        for n, v2 in (('bracoE', e), ('antebE', [math.degrees(ex), 0, 0])):
            q = pose.setdefault(n, [0.] * 7)
            for i in range(3): df = (v2[i] - m.parts[n]['rot'][i] - q[i] + 180) % 360 - 180; q[i] += df * w
    return pose
def tira(a, ms, id, ts, path, ang=(40,), S=300, mid=None, zoom=1., size=None):
    from PIL import Image, ImageDraw
    W = Image.new('RGB', (S * len(ts), S * len(ang)))
    for i, t in enumerate(ts):
        pose = fecha(a, ms[0], a.pose(id, t)); d = {k: dict(rot=v[:3], at=v[3:6]) for k, v in pose.items() if k[0] != '_'}
        previa([(m, d, (0, 0, 0)) for m in ms], '/tmp/previa/_q.png', angles=ang, S=S, mid=mid, zoom=zoom, size=size); im = Image.open('/tmp/previa/_q.png')
        for j in range(len(ang)): W.paste(im.crop((j * S, 0, j * S + S, S)), (i * S, j * S))
        ImageDraw.Draw(W).text((i * S + 4, 4), f'{a.nome} {id} t{t}', fill=(255, 255, 0))
    W.save(path, quality=88)

# ---- Rei Azinhavre: golpes de espada com o corpo inteiro ----
AR, KN = 'arco', 'joelho'
rei = Anim('rei', dict(bracoD=(-18, -8, 14), antebD=(-58, 0, 0), espada=(14, 0, -6), bracoE=(4, 0, -12), antebE=(-22, 0, 0), tronco=(3, 14, 0), cabeca=(0, -14, 0), pernaD=(6, 0, 4), canelaD=(8, 0, 0), pernaE=(-12, 0, -4), canelaE=(12, 0, 0)), raiz='raiz', arma='espada', mao=5.6, pes=[[c, 6.2, z] for c in ('canelaD', 'canelaE') for z in (-3., 2.4)], rastro=[['lamina', 0, 9, 0, 0, 30, 0]])
base2 = dict(pernaD=(20, 0, 6), canelaD=(18, 0, 0), pernaE=(-34, 0, -6), canelaE=(30, 0, 0))
rei.act(1, 54,
    # 1: de cima para baixo, cruzando
    (5, 's', dict(tronco=(-12, 42, 4), cabeca=(4, -38, 0), bracoD=(-158, 12, 26), antebD=(-62, 0, 0), espada=(0, 0, 0), bracoE=(-62, -14, 0), antebE=(-30, 0, 0), lamina=(0, 0, 0), raiz=(0, 8, 0), **base2)),
    (7, 'l', dict(bracoD=(-164, 14, 28), tronco=(-14, 46, 4))),
    (9, 'i', dict(tronco=(26, -44, -6), cabeca=(-8, 40, 0), bracoD=(-62, -46, 0), antebD=(-10, 0, 0), espada=(44, 0, -20), bracoE=(34, 0, -34), antebE=(-46, 0, 0), raiz=(6, -10, 0), pernaD=(-48, 0, 4), canelaD=(34, 0, 0), pernaE=(34, 0, -6), canelaE=(16, 0, 0))),
    (13, 'o', dict(tronco=(28, -54, -7), bracoD=(-46, -58, 0), espada=(40, 0, -26))),
    # 2: volta na horizontal, da esquerda para a direita, com o fio deitado
    (20, 's', dict(tronco=(8, -64, 0), cabeca=(0, 54, 0), bracoD=(-84, -62, 0), antebD=(-64, 0, 0), espada=(140, 0, 0), lamina=(0, -90, 0), raiz=(0, -14, 0))),
    (22, 'l', dict(tronco=(8, -68, 0))),
    (25, 'i', dict(tronco=(10, 58, 0), cabeca=(0, -50, 0), bracoD=(-86, 62, 0), antebD=(-6, 0, 0), espada=(82, 0, 0), bracoE=(-30, 0, -70), antebE=(-20, 0, 0), raiz=(2, 14, 0), pernaD=(30, 0, 8), canelaD=(20, 0, 0), pernaE=(-46, 0, -6), canelaE=(36, 0, 0))),
    (29, 'o', dict(tronco=(10, 70, 0), bracoD=(-80, 78, 0), lamina=(0, -90, 0))),
    # 3: pula e desce com as duas maos
    (35, 's', dict(raiz=(-10, 0, 0, 0, -11, 0), tronco=(-26, 0, 0), cabeca=(18, 0, 0), bracoD=(-176, -14, 0), antebD=(-62, 0, 0), espada=(56, 0, 0), lamina=(0, 0, 0), _maoE=(1, -3.4), pernaD=(-62, 0, 4), canelaD=(86, 0, 0), pernaE=(-16, 0, -4), canelaE=(70, 0, 0))),
    (38, 'l', dict(raiz=(-12, 0, 0, 0, -13, 0), tronco=(-30, 0, 0))),
    (40.5, 'i', dict(raiz=(10, 0, 0, 0, 0, 0), tronco=(46, 0, 0), cabeca=(-34, 0, 0), bracoD=(-66, -16, 0), antebD=(-6, 0, 0), espada=(26, 0, 0), pernaD=(-74, 0, 6), canelaD=(66, 0, 0), pernaE=(34, 0, -6), canelaE=(40, 0, 0))),
    (43, 'e', dict(tronco=(42, 0, 0), bracoD=(-60, -16, 0))),
    (47, 's', dict(tronco=(40, 0, 0), bracoD=(-60, -16, 0), _maoE=(1, -3.4))))
rei.act(2, 40, # encolhe, some, e sai numa estocada
    (7, 's', dict(raiz=(6, 0, 0), tronco=(44, -18, 0), cabeca=(10, 0, 0), bracoD=(-40, -30, 0), antebD=(-96, 0, 0), espada=(40, 0, 0), bracoE=(-58, 34, 0), antebE=(-90, 0, 0), pernaD=(-70, 0, 8), canelaD=(104, 0, 0), pernaE=(-40, 0, -8), canelaE=(98, 0, 0))),
    (10, 'o', dict(raiz=(0, 12, 0), tronco=(14, 52, 0), cabeca=(-4, -50, 0), bracoD=(46, 0, 22), antebD=(-104, 0, 0), espada=(28, 0, 0), bracoE=(-90, 20, 0), antebE=(-4, 0, 0), pernaD=(28, 0, 8), canelaD=(50, 0, 0), pernaE=(-62, 0, -6), canelaE=(62, 0, 0))),
    (21, 's', dict(tronco=(16, 64, 0), bracoD=(56, 0, 24), espada=(20, 0, 0), cabeca=(-4, -60, 0))),
    (23, 'i', dict(raiz=(10, -10, 0), tronco=(20, -50, 0), cabeca=(-14, 46, 0), bracoD=(-96, -6, 0), antebD=(0, 0, 0), espada=(60, 0, 0), bracoE=(44, 0, -40), antebE=(-20, 0, 0), pernaD=(-78, 0, 4), canelaD=(58, 0, 0), pernaE=(44, 0, -4), canelaE=(14, 0, 0))),
    (26, 'b', dict(bracoD=(-92, -4, 0), tronco=(22, -56, 0))),
    (31, 's', dict(bracoD=(-90, -4, 0), tronco=(20, -52, 0))))
rei.act(3, 34, # a mao esquerda desenha um circulo e empurra a magia
    (3, 's', dict(tronco=(-2, -24, 0), cabeca=(0, 22, 0), bracoE=(-96, -34, 0), antebE=(-18, 0, 0), bracoD=(20, 0, 30), antebD=(-30, 0, 0), espada=(-30, 0, 0))),
    (7, 's', dict(bracoE=(-134, 6, 0), antebE=(-14, 0, 0))), (11, 's', dict(bracoE=(-92, 40, 0))), (14, 's', dict(bracoE=(-54, 2, 0))),
    (19, 's', dict(tronco=(-8, 44, 0), cabeca=(0, -40, 0), bracoE=(-24, 0, -40), antebE=(-122, 0, 0), pernaD=(24, 0, 6), canelaD=(20, 0, 0), pernaE=(-28, 0, -6), canelaE=(34, 0, 0))),
    (22, 'i', dict(tronco=(18, -46, 0), cabeca=(-10, 42, 0), bracoE=(-98, 8, 0), antebE=(0, 0, 0), bracoD=(44, 0, 40), espada=(-34, 0, 0), pernaD=(38, 0, 6), canelaD=(10, 0, 0), pernaE=(-58, 0, -4), canelaE=(46, 0, 0))),
    (25, 'e', dict(bracoE=(-94, 8, 0))), (28, 's', dict(tronco=(6, 4, 0), bracoE=(-50, 0, -20), antebE=(-96, 0, 0))), (30.5, 'i', dict(tronco=(16, -44, 0), bracoE=(-98, 8, 0), antebE=(0, 0, 0))))
cr = dict(pernaD=(-88, 0, 8), canelaD=(92, 0, 0), pernaE=(12, 0, -6), canelaE=(82, 0, 0))
rei.act(4, 70, # ergue com a ponta para baixo e crava no chao, de joelho
    (6, 's', dict(raiz=(0, 0, 0, 0, -6, 0), tronco=(-22, 0, 0), cabeca=(-8, 0, 0), bracoD=(-168, -12, 0), antebD=(-36, 0, 0), espada=(-66, 0, 0), _maoE=(1, -3.4), pernaD=(-46, 0, 6), canelaD=(66, 0, 0), pernaE=(-10, 0, -6), canelaE=(46, 0, 0))),
    (7.5, 'l', dict(tronco=(-26, 0, 0), raiz=(0, 0, 0, 0, -7, 0))),
    (10, 'i', dict(raiz=(0, 0, 0), tronco=(34, 0, 0), cabeca=(14, 0, 0), bracoD=(-72, -14, 0), antebD=(-34, 0, 0), espada=(-198, 0, 0), _maoE=(1, -3.4), **cr)),
    (16, 's', dict(tronco=(24, 0, 0), cabeca=(-34, 0, 0), bracoD=(-66, -14, 0), espada=(-194, 0, 0))),
    *[k for q in (26, 42, 58) for k in ((q - 4, 's', dict(tronco=(18, 0, 0), cabeca=(-28, 0, 0))), (q, 'i', dict(tronco=(36, 0, 0), cabeca=(-44, 0, 0))), (q + 4, 's', dict(tronco=(26, 0, 0), cabeca=(-36, 0, 0))))],
    (60, 's', dict(bracoD=(-66, -14, 0), antebD=(-34, 0, 0), espada=(-194, 0, 0), raiz=(0, 0, 0), _maoE=(1, -3.4), **cr)))
rei.act(5, 66, # sobe do chao e rege as espadas com a lamina apontada para o ceu
    (8, 'o', dict(raiz=(-4, 0, 0, 0, -9, 0), tronco=(-16, 20, 0), cabeca=(-20, -16, 0), bracoD=(-176, 0, 12), antebD=(-6, 0, 0), espada=(92, 0, 0), bracoE=(-34, 0, -62), antebE=(-24, 0, 0), pernaD=(-34, 0, 4), canelaD=(58, 0, 0), pernaE=(8, 0, -4), canelaE=(30, 0, 0))),
    *[(t, 's', dict(raiz=(-4, 0, 0, 0, -10 - 2 * (i % 2), 0), bracoD=(-172 - 8 * (i % 2), 0, 12 + 10 * (i % 2)), tronco=(-16 - 5 * (i % 2), 20 - 14 * (i % 2), 0), espada=(92, 0, 0))) for i, t in enumerate(range(14, 52, 6))],
    (53, 's', dict(raiz=(-8, 0, 0, 0, -13, 0), tronco=(-26, 26, 0), bracoD=(-196, 0, 10), antebD=(-40, 0, 0), espada=(60, 0, 0), cabeca=(-10, -20, 0))),
    (57, 'i', dict(raiz=(6, 0, 0), tronco=(38, -30, 0), cabeca=(-26, 26, 0), bracoD=(-58, -30, 0), antebD=(-6, 0, 0), espada=(38, 0, 0), bracoE=(40, 0, -40), pernaD=(-60, 0, 6), canelaD=(60, 0, 0), pernaE=(34, 0, -6), canelaE=(40, 0, 0))))
bola = dict(tronco=(46, 0, 0), cabeca=(44, 0, 0), bracoD=(-70, -52, 0), antebD=(-92, 0, 0), espada=(20, 0, 0), bracoE=(-70, 52, 0), antebE=(-100, 0, 0), pernaD=(-104, 0, 6), canelaD=(118, 0, 0), pernaE=(-96, 0, -6), canelaE=(112, 0, 0))
X = dict(tronco=(-34, 0, 0), cabeca=(-34, 0, 0), bracoD=(-54, 0, 96), antebD=(-10, 0, 0), espada=(84, 0, 0), bracoE=(-54, 0, -96), antebE=(-10, 0, 0), pernaD=(24, 0, 22), canelaD=(22, 0, 0), pernaE=(10, 0, -22), canelaE=(30, 0, 0))
rei.act(6, 90, # fecha em volta do selo, gira cada vez mais rapido e abre de uma vez
    (16, 's', dict(raiz=(0, 60, 0, 0, -12, 0), **bola)), (66, 'i', dict(raiz=(0, 1440, 0, 0, -18, 0))), (69, 's', dict(raiz=(0, 1440, 0, 0, -18, 0), **{**bola, 'tronco': (54, 0, 0), 'cabeca': (50, 0, 0)})),
    (72, 'o', dict(raiz=(-10, 1440, 0, 0, -16, 0), **X)), (80, 's', dict(raiz=(-8, 1440, 0, 0, -12, 0), **X)))
rei.act(10, 44, # rugido: encolhe, estoura, e roda a espada na mao antes de voltar
    (8, 's', dict(tronco=(38, 0, 0), cabeca=(26, 0, 0), bracoD=(-66, -46, 0), antebD=(-84, 0, 0), espada=(30, 0, 0), bracoE=(-66, 46, 0), antebE=(-92, 0, 0), pernaD=(-50, 0, 10), canelaD=(70, 0, 0), pernaE=(-34, 0, -10), canelaE=(66, 0, 0))),
    (10, 'l', dict(tronco=(42, 0, 0), bracoD=(-68, -50, 0), antebD=(-88, 0, 0), espada=(30, 0, 0), bracoE=(-68, 50, 0), antebE=(-96, 0, 0), cabeca=(30, 0, 0))), (12.5, 'o', dict(**{**X, 'pernaD': (-16, 0, 22), 'canelaD': (26, 0, 0), 'pernaE': (-10, 0, -22), 'canelaE': (24, 0, 0)})),
    *[(14 + i * 2, 'l', dict(tronco=(-34 + 4 * (i % 2), 0, 2.5 * (-1) ** i), cabeca=(-36 + 6 * (i % 2), 0, 0))) for i in range(9)],
    (30, 's', dict(bracoD=(-54, 0, 92), antebD=(-10, 0, 0), espada=(84, 0, 0), bracoE=(-50, 0, -90), antebE=(-12, 0, 0))),
    (34, 's', dict(tronco=(0, 20, 0), cabeca=(0, -16, 0), bracoD=(-70, 20, 10), antebD=(-26, 0, 0), espada=(20, 0, 0), bracoE=(0, 0, -20), antebE=(-20, 0, 0))), (42, 's', dict(espada=(-346, 0, -6))))
kn = dict(pernaD=(-62, 0, 8), canelaD=(106, 0, 0), pernaE=(4, 0, -6), canelaE=(88, 0, 0))
rei.act(9, 90, # tonto: recua, cai de joelho e se segura na espada fincada
    (5, 'o', dict(raiz=(-10, 0, 6), tronco=(-26, 20, 8), cabeca=(-24, 0, 10), bracoD=(-50, 0, 60), antebD=(-20, 0, 0), espada=(20, 0, 0), bracoE=(-50, 0, -66), antebE=(-20, 0, 0), pernaD=(30, 0, 8), canelaD=(30, 0, 0), pernaE=(-24, 0, -8), canelaE=(8, 0, 0))),
    (13, 'i', dict(raiz=(0, 0, 0), tronco=(36, -12, 0), cabeca=(34, 0, 0), bracoD=(-74, -16, 0), antebD=(-36, 0, 0), espada=(-182, 0, 0), bracoE=(-20, 0, -10), antebE=(-14, 0, 0), **kn)),
    *[(22 + i * 13, 's', dict(tronco=(30 + 10 * (i % 2), -12, 3 * (i % 2)), cabeca=(40 - 8 * (i % 2), 0, 6 * (-1) ** i), bracoE=(-16 - 8 * (i % 2), 0, -12))) for i in range(4)],
    (68, 's', dict(raiz=(0, 0, 0), bracoD=(-74, -16, 0), antebD=(-36, 0, 0), espada=(-182, 0, 0), **kn)), (76, 's', dict(tronco=(20, 0, 0), cabeca=(-14, 0, 0), pernaD=(-50, 0, 8), canelaD=(62, 0, 0), pernaE=(20, 0, -6), canelaE=(50, 0, 0))))
rei.act(11, 40, # fim: larga tudo, abre os bracos e a luz sai pelo peito
    (4, 'o', dict(raiz=(-8, 0, 0), tronco=(-20, 0, 6), cabeca=(-30, 0, 12), bracoD=(-20, 0, 40), antebD=(-30, 0, 0), espada=(40, 0, 0), bracoE=(-20, 0, -40), antebE=(-30, 0, 0))),
    (13, 'i', dict(raiz=(0, 0, 0), tronco=(30, 0, 0), cabeca=(36, 0, 0), bracoD=(-10, 0, 8), antebD=(-10, 0, 0), espada=(70, 0, 0), bracoE=(-10, 0, -8), antebE=(-10, 0, 0), pernaD=(6, 0, 8), canelaD=(88, 0, 0), pernaE=(6, 0, -8), canelaE=(88, 0, 0))),
    (26, 's', dict(raiz=(-6, 0, 0, 0, -9, 0), tronco=(-44, 0, 0), cabeca=(-50, 0, 0), bracoD=(10, 0, 84), antebD=(-16, 0, 0), espada=(80, 0, 0), bracoE=(10, 0, -84), antebE=(-16, 0, 0), pernaD=(20, 0, 8), canelaD=(50, 0, 0), pernaE=(26, 0, -8), canelaE=(44, 0, 0))),
    (40, 's', dict(raiz=(-10, 0, 0, 0, -18, 0), tronco=(-50, 0, 0), cabeca=(-54, 0, 0), bracoD=(10, 0, 92), antebD=(-16, 0, 0), espada=(80, 0, 0), bracoE=(10, 0, -92), antebE=(-16, 0, 0), pernaD=(20, 0, 8), canelaD=(50, 0, 0), pernaE=(26, 0, -8), canelaE=(44, 0, 0))))

# ---- Sentinela: alabarda sempre com a ponta para o inimigo ----
sent = Anim('sentinela', dict(bracoD=(-14, 0, 12), antebD=(-76, 0, 0), alabarda=(0, 0, 0), bracoE=(0, 0, -6), antebE=(-8, 0, 0)), raiz='raiz', arma='alabarda', mao=5.0, pes=[[c, 6.6, z] for c in ('canelaD', 'canelaE') for z in (-3.2, 2.4)], rastro=[['haste', 0, 15, 0, 0, 27, 0]])
emg = dict(tronco=(10, 38, 0), cabeca=(-4, -36, 0), bracoD=(30, 0, 18), antebD=(-82, 0, 0), alabarda=(18, 0, 0), _maoE=(1, 11.), pernaD=(20, 0, 6), canelaD=(22, 0, 0), pernaE=(-32, 0, -6), canelaE=(34, 0, 0))
luta = lambda k: {**emg, **k}
def golpe(id, *ks): sent.act(id, 24, (0, 's', emg), *ks, (24, 's', emg))
sent.act('luta', 1, (0, 's', emg), (1, 's', emg))
sent.act('guarda', 1, *[(t, 's', dict(tronco=(12, 10, 0), cabeca=(4, -8, 0), bracoD=(-66, 14, 0), antebD=(-50, 0, 0), alabarda=(0, 84, 0), _maoE=(1, -11.), pernaD=(24, 0, 8), canelaD=(32, 0, 0), pernaE=(-38, 0, -8), canelaE=(44, 0, 0))) for t in (0, 1)])
golpe(1, (6, 's', luta(dict(tronco=(4, 62, 0), cabeca=(-2, -58, 0), bracoD=(58, 0, 20), antebD=(-96, 0, 0), alabarda=(8, 0, 0), _maoE=(1, 13.)))), (7.5, 'l', luta(dict(tronco=(3, 66, 0), cabeca=(-2, -62, 0), bracoD=(62, 0, 20), antebD=(-98, 0, 0), alabarda=(6, 0, 0), _maoE=(1, 13.)))), # estocada
    (10, 'i', luta(dict(raiz=(8, 0, 0), tronco=(20, -34, 0), cabeca=(-14, 32, 0), bracoD=(-78, -10, 0), antebD=(-6, 0, 0), alabarda=(54, 0, 0), _maoE=(1, 5.), pernaD=(-66, 0, 4), canelaD=(52, 0, 0), pernaE=(40, 0, -6), canelaE=(14, 0, 0)))), (13, 'b', luta(dict(raiz=(8, 0, 0), tronco=(20, -38, 0), cabeca=(-14, 36, 0), bracoD=(-76, -10, 0), antebD=(-8, 0, 0), alabarda=(54, 0, 0), _maoE=(1, 5.), pernaD=(-66, 0, 4), canelaD=(52, 0, 0), pernaE=(40, 0, -6), canelaE=(14, 0, 0)))))
golpe(2, (6.5, 's', luta(dict(raiz=(-6, 0, 0, 0, -5, 0), tronco=(-24, 8, 0), cabeca=(14, -8, 0), bracoD=(-164, -8, 0), antebD=(-44, 0, 0), alabarda=(46, 0, 0), _maoE=(1, -8.), pernaD=(-44, 0, 4), canelaD=(70, 0, 0), pernaE=(-6, 0, -4), canelaE=(50, 0, 0)))), # machadada
    (10, 'i', luta(dict(raiz=(8, 0, 0), tronco=(44, 0, 0), cabeca=(-32, 0, 0), bracoD=(-70, -14, 0), antebD=(-10, 0, 0), alabarda=(48, 0, 0), _maoE=(1, -8.), pernaD=(-66, 0, 6), canelaD=(60, 0, 0), pernaE=(34, 0, -6), canelaE=(34, 0, 0)))), (14, 'e', luta(dict(raiz=(6, 0, 0), tronco=(40, 0, 0), cabeca=(-30, 0, 0), bracoD=(-66, -14, 0), antebD=(-10, 0, 0), alabarda=(48, 0, 0), _maoE=(1, -8.), pernaD=(-66, 0, 6), canelaD=(60, 0, 0), pernaE=(34, 0, -6), canelaE=(34, 0, 0)))))
golpe(3, (6.5, 's', luta(dict(raiz=(0, 24, 0), tronco=(6, 62, 0), cabeca=(0, -74, 0), bracoD=(-76, 40, 0), antebD=(-34, 0, 0), alabarda=(92, 0, 0), haste=(0, 90, 0), _maoE=(.9, -8.)))), # varrida
    (11, 'i', luta(dict(raiz=(4, -24, 0), tronco=(12, -62, 0), cabeca=(-4, 74, 0), bracoD=(-78, -48, 0), antebD=(-4, 0, 0), alabarda=(72, 0, 0), haste=(0, 90, 0), _maoE=(.9, -8.), pernaD=(-50, 0, 6), canelaD=(44, 0, 0), pernaE=(34, 0, -6), canelaE=(20, 0, 0)))), (14, 'o', luta(dict(raiz=(4, -28, 0), tronco=(12, -72, 0), cabeca=(-4, 84, 0), bracoD=(-70, -56, 0), antebD=(-10, 0, 0), alabarda=(72, 0, 0), haste=(0, 90, 0), _maoE=(.9, -8.), pernaD=(-50, 0, 6), canelaD=(44, 0, 0), pernaE=(34, 0, -6), canelaE=(20, 0, 0)))))

# ---- Morvane: cada golpe comeca nas pernas ----
mor = Anim('morvane', dict(tronco=(4, 0, 0), bracoD=(-8, 0, 7), maoD=(-14, 0, 0), bracoE=(-8, 0, -7), maoE=(-22, 0, 0)), raiz='quadril', pes=[[c, 10., z] for c in ('canelaD', 'canelaE') for z in (-9., 6.)], rastro=[['marreta', 0, 5, -15, 0, 5, 15], ['garra0b', 0, -4, 0, 0, 7, 0], ['garra1b', 0, -4, 0, 0, 7, 0]])
mor.act(1, 46, # gira o quadril, ergue o malho atras da cabeca e desaba
    (8, 's', dict(quadril=(0, 22, 0), tronco=(-8, 26, 6), cabeca=(6, -40, 0), bracoD=(-70, 0, 30), maoD=(-50, 0, 0), bracoE=(-46, 0, -20), maoE=(-50, 0, 0), pernaD=(22, 0, 0), canelaD=(18, 0, 0), pernaE=(-26, 0, 0), canelaE=(24, 0, 0))),
    (17, 'o', dict(quadril=(-4, 26, 0), tronco=(-30, 30, 8), cabeca=(26, -44, 0), bracoD=(-196, 0, 14), maoD=(-46, 0, 0), bracoE=(-86, 0, -12), maoE=(-10, 0, 0), pernaD=(18, 0, 0), canelaD=(34, 0, 0), pernaE=(-52, 0, 0), canelaE=(56, 0, 0))),
    (20.5, 'l', dict(tronco=(-34, 32, 9), bracoD=(-202, 0, 14))),
    (24, 'i', dict(quadril=(12, -14, 0), tronco=(54, -26, -4), cabeca=(-36, 24, 0), bracoD=(-78, -10, 0), maoD=(-4, 0, 0), bracoE=(40, 0, -44), maoE=(-20, 0, 0), pernaD=(-58, 0, 0), canelaD=(62, 0, 0), pernaE=(36, 0, 0), canelaE=(26, 0, 0))),
    (28, 'e', dict(tronco=(48, -24, -4), bracoD=(-70, -10, 0))), (34, 's', dict(tronco=(50, -24, -4), bracoD=(-72, -10, 0), cabeca=(-40, 24, 0))),
    (39, 's', dict(quadril=(0, 0, 0), tronco=(8, -8, 0), bracoD=(-56, 0, 12), maoD=(-60, 0, 0), bracoE=(-10, 0, -20))))
def pisa(t, lado): # ergue o joelho ate o peito e afunda o pe
    o = 'E' if lado == 'D' else 'D'; k = -1 if lado == 'D' else 1
    return [(t - 5, 'o', {'quadril': (-4, 0, k * 7), 'tronco': (-22, 0, k * 10), 'cabeca': (14, 0, 0), 'perna' + lado: (-104, 0, 0), 'canela' + lado: (84, 0, 0), 'perna' + o: (8, 0, 0), 'canela' + o: (0, 0, 0), 'bracoD': (-126, 0, 44), 'maoD': (-46, 0, 0), 'bracoE': (-126, 0, -44), 'maoE': (-46, 0, 0)}),
            (t, 'i', {'quadril': (8, 0, 0), 'tronco': (32, 0, 0), 'cabeca': (-26, 0, 0), 'perna' + lado: (-40, 0, 0), 'canela' + lado: (46, 0, 0), 'perna' + o: (-4, 0, 0), 'canela' + o: (44, 0, 0), 'bracoD': (-34, 0, 30), 'maoD': (-10, 0, 0), 'bracoE': (-34, 0, -30), 'maoE': (-10, 0, 0)}), (t + 4, 'e', {'tronco': (26, 0, 0)})]
mor.act('2.1', 52, *pisa(16, 'D')); mor.act('2.2', 52, *pisa(16, 'D'), *pisa(30, 'E')); mor.act('2.3', 52, *pisa(16, 'D'), *pisa(30, 'E'), *pisa(42, 'D'))
sopro = dict(quadril=(6, 0, 0), cabeca=(-24, 0, 0), pernaD=(-34, 0, 0), canelaD=(38, 0, 0), pernaE=(20, 0, 0), canelaE=(24, 0, 0))
mor.act(3, 66, # puxa o ar com o corpo todo, planta os bracos e cospe
    (12, 's', dict(quadril=(-6, 0, 0), tronco=(-36, 0, 0), cabeca=(-20, 0, 0), bracoD=(34, 0, 52), maoD=(-34, 0, 0), bracoE=(34, 0, -52), maoE=(-34, 0, 0), queixo=(-10, 0, 0), boca=(0, 0, 0, 0, 0, 1.5), pernaD=(14, 0, 0), canelaD=(18, 0, 0), pernaE=(-24, 0, 0), canelaE=(30, 0, 0))),
    (14, 'l', dict(tronco=(-39, 0, 0))), (17, 'i', dict(tronco=(30, 0, 0), bracoD=(-26, 0, 62), maoD=(-40, 0, 0), bracoE=(-26, 0, -62), maoE=(-40, 0, 0), queixo=(64, 0, 0), boca=(0, 0, 0, 0, 0, -3), **sopro)),
    *[(19 + i * 2, 'l', dict(tronco=(30 - 3 * (i % 2), 0, 1.6 * (-1) ** i), queixo=(64 - 8 * (i % 2), 0, 0))) for i in range(20)], (58, 'l', dict(bracoD=(-26, 0, 62), maoD=(-40, 0, 0), bracoE=(-26, 0, -62), maoE=(-40, 0, 0), boca=(0, 0, 0, 0, 0, -3), **sopro)))
mor.act(4, 60, # agacha e bombeia: a cada aperto sai uma leva pelas chamines
    (6, 's', dict(quadril=(8, 0, 0), tronco=(44, 0, 0), cabeca=(-30, 0, 0), bracoD=(-20, 0, 34), maoD=(-86, 0, 0), bracoE=(-20, 0, -34), maoE=(-86, 0, 0), pernaD=(-50, 0, 0), canelaD=(68, 0, 0), pernaE=(-26, 0, 0), canelaE=(62, 0, 0))),
    *[k for t in range(12, 50, 8) for k in ((t, 'i', dict(tronco=(52, 0, 0), bracoD=(4, 0, 24), maoD=(-110, 0, 0), bracoE=(4, 0, -24), maoE=(-110, 0, 0), cabeca=(-38, 0, 0))), (t + 3, 'b', dict(tronco=(34, 0, 0), bracoD=(-34, 0, 48), maoD=(-60, 0, 0), bracoE=(-34, 0, -48), maoE=(-60, 0, 0), cabeca=(-24, 0, 0))))],
    (52, 's', dict(quadril=(8, 0, 0), pernaD=(-50, 0, 0), canelaD=(68, 0, 0), pernaE=(-26, 0, 0), canelaE=(62, 0, 0))))
tres = dict(quadril=(20, 0, 0), tronco=(52, 0, 0), cabeca=(-62, 0, 0))
mor.act(6, 44, # cava o chao como um touro e sai de cabeca
    *[k for t in (4, 10) for k in ((t - 2, 's', dict(pernaE=(-30, 0, 0), canelaE=(40, 0, 0))), (t + 2, 'i', dict(pernaE=(46, 0, 0), canelaE=(50, 0, 0))))],
    (5, 's', dict(bracoD=(-96, 0, 16), maoD=(-14, 0, 0), bracoE=(-90, 0, -24), maoE=(-10, 0, 0), pernaD=(-60, 0, 0), canelaD=(56, 0, 0), **tres)), (14, 's', dict(quadril=(14, 0, 0), tronco=(44, 0, 0), cabeca=(-50, 0, 0), pernaE=(30, 0, 0), canelaE=(70, 0, 0))),
    (17, 'i', dict(quadril=(22, 0, 0), tronco=(48, 0, 0), cabeca=(-58, 0, 0), bracoD=(58, 0, 26), maoD=(-24, 0, 0), bracoE=(58, 0, -26), maoE=(-24, 0, 0), pernaD=(-10, 0, 0), canelaD=(20, 0, 0), pernaE=(-10, 0, 0), canelaE=(20, 0, 0))),
    *[(20 + i * 3, 's', dict(quadril=(22, 0, 6 * (-1) ** i), tronco=(48, 8 * (-1) ** i, 0), pernaD=(-10 - 46 * (-1) ** i, 0, 0), pernaE=(-10 + 46 * (-1) ** i, 0, 0), canelaD=(36 + 20 * (-1) ** i, 0, 0), canelaE=(36 - 20 * (-1) ** i, 0, 0))) for i in range(6)],
    (38, 'o', dict(quadril=(-12, 0, 0), tronco=(-16, 0, 0), cabeca=(-4, 0, 0), bracoD=(-76, 0, 40), maoD=(-30, 0, 0), bracoE=(-76, 0, -40), maoE=(-30, 0, 0), pernaD=(-46, 0, 0), canelaD=(20, 0, 0), pernaE=(-30, 0, 0), canelaE=(30, 0, 0))))
bate = lambda l, t: [(t - 1.5, 'o', {'braco' + l: (-50, (30 if l == 'D' else -30), 30 if l == 'D' else -30), 'mao' + l: (-70, 0, 0)}), (t, 'i', {'braco' + l: (-58, (-34 if l == 'D' else 34), 0), 'mao' + l: (-104, 0, 0), 'tronco': (-6, -12 if l == 'D' else 12, 0)})]
mor.act(10, 44, *bate('E', 3), *bate('D', 5.5), *bate('E', 8), (10, 's', dict(tronco=(26, 0, 0), cabeca=(20, 0, 0), bracoD=(-60, -20, 10), bracoE=(-60, 20, -10))),
    (12.5, 'o', dict(quadril=(-6, 0, 0), tronco=(-40, 0, 0), cabeca=(-36, 0, 0), bracoD=(-46, 0, 104), maoD=(-50, 0, 0), bracoE=(-46, 0, -104), maoE=(-50, 0, 0), queixo=(60, 0, 0), boca=(0, 0, 0, 0, 0, -2), pernaD=(-20, 0, 12), canelaD=(26, 0, 0), pernaE=(-12, 0, -12), canelaE=(24, 0, 0))),
    *[(14 + i * 2, 'l', dict(tronco=(-40 + 4 * (i % 2), 0, 3 * (-1) ** i), cabeca=(-36 + 6 * (i % 2), 4 * (-1) ** i, 0), queixo=(60 - 10 * (i % 2), 0, 0))) for i in range(9)],
    (33, 's', dict(quadril=(0, 0, 0), bracoD=(-46, 0, 98), maoD=(-50, 0, 0), bracoE=(-46, 0, -98), maoE=(-50, 0, 0), boca=(0, 0, 0, 0, 0, -2))), (38, 'i', dict(tronco=(26, 0, 0), cabeca=(-14, 0, 0), bracoD=(-30, 0, 20), bracoE=(-30, 0, -20), pernaD=(-30, 0, 0), canelaD=(40, 0, 0), pernaE=(-10, 0, 0), canelaE=(34, 0, 0))))
cai = dict(pernaD=(-70, 0, 6), canelaD=(88, 0, 0), pernaE=(14, 0, -4), canelaE=(72, 0, 0))
mor.act(9, 90, # perde o folego: cambaleia, cai de joelho e escora no malho
    (5, 'o', dict(quadril=(-8, 0, 6), tronco=(-22, 0, 10), cabeca=(-20, 0, 8), bracoD=(-40, 0, 60), maoD=(-30, 0, 0), bracoE=(-60, 0, -70), maoE=(-20, 0, 0), pernaD=(26, 0, 0), canelaD=(20, 0, 0), pernaE=(-26, 0, 0), canelaE=(6, 0, 0), queixo=(30, 0, 0))),
    (13, 'i', dict(quadril=(4, 0, 0), tronco=(40, 6, 4), cabeca=(40, 0, 0), bracoD=(-74, 0, 14), maoD=(-4, 0, 0), bracoE=(-36, 0, -10), maoE=(-16, 0, 0), queixo=(56, 0, 0), boca=(0, 0, 0, 0, 0, -2), **cai)),
    *[(22 + i * 11, 's', dict(tronco=(40 - 9 * ((i + 1) % 2), 6, 4), cabeca=(44 - 10 * ((i + 1) % 2), 0, 0), queixo=(56 - 22 * (i % 2), 0, 0), bracoE=(-36 + 10 * (i % 2), 0, -12))) for i in range(5)],
    (70, 's', dict(quadril=(4, 0, 0), bracoD=(-74, 0, 14), maoD=(-4, 0, 0), maoE=(-16, 0, 0), boca=(0, 0, 0, 0, 0, -2), **cai)), (78, 's', dict(tronco=(30, 0, 0), cabeca=(-20, 0, 0), pernaD=(-54, 0, 0), canelaD=(60, 0, 0), pernaE=(20, 0, 0), canelaE=(40, 0, 0))))
mor.act(11, 40, (5, 'o', dict(tronco=(-30, 0, -8), cabeca=(-30, 0, -10), bracoD=(-50, 0, 80), bracoE=(-50, 0, -80), queixo=(50, 0, 0))), (16, 'i', dict(quadril=(0, 0, 0), tronco=(20, 0, 0), cabeca=(20, 0, 0), bracoD=(-20, 0, 20), bracoE=(-20, 0, -20), pernaD=(4, 0, 6), canelaD=(84, 0, 0), pernaE=(4, 0, -6), canelaE=(84, 0, 0))),
    (30, 'i', dict(quadril=(40, 0, 0), tronco=(46, 0, 10), cabeca=(30, 0, 14), bracoD=(-96, 0, 30), maoD=(0, 0, 0), bracoE=(-90, 0, -40), maoE=(0, 0, 0), queixo=(60, 0, 0))), (40, 's', dict(quadril=(40, 0, 0), tronco=(46, 0, 10), cabeca=(30, 0, 14), bracoD=(-96, 0, 30), maoD=(0, 0, 0), bracoE=(-90, 0, -40), maoE=(0, 0, 0), queixo=(60, 0, 0), pernaD=(4, 0, 6), canelaD=(84, 0, 0), pernaE=(4, 0, -6), canelaE=(84, 0, 0))))

# ---- Serafel: as asas contam o golpe ----
def asas(frente=0, sobe=0, dobra=0, fecho=0): # frente<0 envolve o corpo; sobe abre para cima; dobra fecha a ponta
    o = {}
    for j, k in enumerate((1., .8, .55)): o.update(dois(**{})); o[f'asaD{j}'] = (0, frente * (1.1 - .15 * j), sobe * k); o[f'asaE{j}'] = (0, -frente * (1.1 - .15 * j), -sobe * k); o[f'asaD{j}b'] = (0, dobra, fecho); o[f'asaE{j}b'] = (0, -dobra, -fecho)
    return o
ser = Anim('serafel', dict(bracoD=(-14, 0, 10), maoD=(-28, 0, 0), bracoE=(-14, 0, -10), maoE=(-28, 0, 0), tronco=(4, 0, 0)), rastro=[['asaD0r3', 0, 2, 0, 0, 15, 0], ['asaE0r3', 0, 2, 0, 0, 15, 0], ['asaD1r3', 0, 4, 0, 0, 16, 0], ['asaE1r3', 0, 4, 0, 0, 16, 0]])
lanca = []
for i in range(9): # um braco chama a lanca enquanto o outro sobe
    t = 6 + i * 5; a, b = ('D', 'E') if i % 2 == 0 else ('E', 'D'); k = 1 if a == 'D' else -1
    lanca.append((t, 'i', {'tronco': (16, -22 * k, -5 * k), 'cabeca': (-6, 18 * k, 0), 'braco' + a: (-44, -14 * k, 6 * k), 'mao' + a: (0, 0, 0), 'braco' + b: (-168, 0, -22 * k), 'mao' + b: (-34, 0, 0), **asas(8 if i % 2 else -6, 24 if i % 2 else -4, 0, 10 if i % 2 else -10)}))
ser.act(1, 52, (3, 's', dict(tronco=(-10, 20, 4), bracoD=(-172, 0, 18), maoD=(-40, 0, 0), bracoE=(-30, 0, -40), **asas(4, 26, 0, 8))), *lanca)
casulo = dict(tronco=(26, 0, 0, 0, 4, 0), cabeca=(34, 0, 0), bracoD=(-76, -44, 0), maoD=(-70, 0, 0), bracoE=(-76, 44, 0), maoE=(-70, 0, 0), halo=(0, 0, -60), **asas(-62, -14, -34, -18)); aberto = dict(cabeca=(-20, 0, 0), bracoD=(-40, 0, 92), maoD=(-12, 0, 0), bracoE=(-40, 0, -92), maoE=(-12, 0, 0), **asas(18, 34, 6, 30))
ser.act(2, 96, # fecha num casulo de vidro e abre como uma flor, girando com os raios
    (16, 's', casulo), (22, 's', {**casulo, 'tronco': (32, 0, 0, 0, 6, 0)}), (26, 'o', dict(tronco=(-16, 0, 0, 0, -6, 0), **aberto)), (32, 's', dict(tronco=(-6, 60, 0, 0, -3, 0), halo=(0, 0, 0))), (84, 'l', dict(tronco=(-6, 660, 0, 0, -3, 0), halo=(0, 0, 720))), (88, 'o', dict(tronco=(-4, 720, 0), halo=(0, 0, 720), **aberto)))
ser.act(4, 84, # ergue os bracos e as asas devagar, segura, e fecha tudo de uma vez quando o chao quebra
    (6, 's', dict(tronco=(14, 0, 0), cabeca=(20, 0, 0), bracoD=(-10, 0, 20), bracoE=(-10, 0, -20), **asas(-20, -20, 0, -10))), (40, 's', dict(tronco=(-18, 0, 0, 0, -6, 0), cabeca=(-26, 0, 0), bracoD=(-150, 0, 34), maoD=(-10, 0, 0), bracoE=(-150, 0, -34), maoE=(-10, 0, 0), halo=(0, 0, 180, 0, 0, 0, .35), **asas(14, 44, 0, 34))),
    (50, 's', dict(tronco=(-24, 0, 0, 0, -9, 0), bracoD=(-166, 0, 30), bracoE=(-166, 0, -30), halo=(0, 0, 240, 0, 0, 0, .5), **asas(18, 50, 0, 38))), (54, 'i', dict(tronco=(36, 0, 0, 0, 6, 0), cabeca=(-20, 0, 0), bracoD=(-36, -10, 10), maoD=(0, 0, 0), bracoE=(-36, 10, -10), maoE=(0, 0, 0), halo=(0, 0, 360), **asas(-34, -24, -10, -14))), (60, 'e', dict(tronco=(30, 0, 0, 0, 5, 0), **asas(-30, -20, -8, -12))), (66, 's', dict(halo=(0, 0, 360), cabeca=(-16, 0, 0))))
ser.act(5, 48, # bate forte para subir, dobra as asas e desce girando como uma broca
    (5, 's', asas(0, 40, 0, 20)), (8, 'i', dict(tronco=(-10, 0, 0, 0, -4, 0), **asas(-4, -40, 0, -24))), (13, 's', asas(0, 40, 0, 20)), (16, 'i', asas(-4, -40, 0, -24)), (18, 's', dict(tronco=(-22, 0, 0, 0, -6, 0), cabeca=(30, 0, 0), bracoD=(-20, 0, 60), bracoE=(-20, 0, -60), **asas(6, 46, 0, 30))),
    (22, 's', dict(tronco=(164, 0, 0), cabeca=(-20, 0, 0), bracoD=(-176, 0, 4), maoD=(0, 0, 0), bracoE=(-176, 0, -4), maoE=(0, 0, 0), **asas(74, -46, 20, -30))), (33, 'l', dict(tronco=(164, 1080, 0), cabeca=(-20, 0, 0), bracoD=(-176, 0, 4), bracoE=(-176, 0, -4), **asas(74, -46, 20, -30))),
    (35.5, 'o', dict(tronco=(34, 1080, 0, 0, 8, 0), cabeca=(-34, 0, 0), bracoD=(-50, 0, 50), bracoE=(-50, 0, -50), **asas(10, 20, 0, 34))), (40, 's', dict(tronco=(24, 1080, 0, 0, 5, 0), cabeca=(-20, 0, 0), **asas(8, 12, 0, 20))))
ser.act(10, 44, (8, 's', casulo), (10, 'l', {**casulo, 'tronco': (34, 0, 0, 0, 6, 0)}), (12.5, 'o', dict(tronco=(-22, 0, 0, 0, -6, 0), halo=(0, 0, 60, 0, 0, 0, .3), **aberto)), *[(14 + i * 2, 'l', asas(18 - 5 * (i % 2), 38 - 8 * (i % 2), 6, 30 - 10 * (i % 2))) for i in range(9)], (32, 's', dict(tronco=(-18, 0, 0, 0, -5, 0), halo=(0, 0, 180, 0, 0, 0, .2), cabeca=(-20, 0, 0), bracoD=(-40, 0, 86), bracoE=(-40, 0, -86))))
ser.act(9, 90, # perde a cor: as asas pesam, um braco pende, a aureola entorta
    (4, 'o', dict(tronco=(-20, 0, 10), cabeca=(-24, 0, 12), bracoD=(-50, 0, 70), bracoE=(-50, 0, -70), **asas(16, 40, 0, 20))), (13, 'i', dict(tronco=(38, 0, 8, 0, 8, 0), cabeca=(40, 0, 10), bracoD=(-20, 0, 6), maoD=(-6, 0, 0), bracoE=(-70, 40, 0), maoE=(-76, 0, 0), halo=(24, 0, -16), **asas(-10, -44, 0, -34))),
    *[(24 + i * 11, 's', dict(tronco=(38 - 8 * (i % 2), 0, 8 - 6 * (i % 2), 0, 8 - 2 * (i % 2), 0), cabeca=(40 - 8 * (i % 2), 0, 10), halo=(24, 0, -16 + 8 * (i % 2)), **asas(-10, -44 + 12 * (i % 2), 0, -34 + 8 * (i % 2)))) for i in range(5)], (72, 's', dict(bracoD=(-20, 0, 6), maoD=(-6, 0, 0), bracoE=(-70, 40, 0), maoE=(-76, 0, 0))), (80, 'b', dict(tronco=(-8, 0, 0, 0, -3, 0), cabeca=(-16, 0, 0), halo=(0, 0, 0), **asas(8, 30, 0, 20))))

if __name__ == '__main__':
    import modelos as MD
    os.makedirs('/tmp/previa', exist_ok=True); ALL = {k: v for k, v in globals().items() if isinstance(v, Anim)}
    for a in ALL.values(): a.save(); print(a.nome, {k: v['d'] for k, v in a.acts.items()})
    if len(sys.argv) > 2: # animacoes.py rei 1:0,5,7,8,9 ...
        a = [q for q in ALL.values() if q.nome == sys.argv[1]][0]; f = getattr(MD, a.nome); ms = [f()] + ([MD.armadura_rei()] if a.nome == 'rei' else [])
        for m in ms: m.paint()
        mid = dict(rei=(0, 6, 0), sentinela=(0, 6, 0), morvane=(0, -14, 0), serafel=(0, 2, 0)).get(a.nome)
        L = []
        for arg in sys.argv[2:]: id, ts = arg.split(':'); L.append(f'/tmp/previa/{a.nome}_{len(L)}.jpg'); tira(a, ms, id, [float(t) for t in ts.split(',')], L[-1], ang=(48,), S=300, mid=mid, size=dict(morvane=46, serafel=44).get(a.nome, 30))
        from PIL import Image
        I = [Image.open(x) for x in L]; W = Image.new('RGB', (max(i.width for i in I), sum(i.height for i in I))); y = 0
        for i in I: W.paste(i, (0, y)); y += i.height
        W.save('/tmp/previa/folha.jpg', quality=88)
