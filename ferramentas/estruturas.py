"""Desenha as estruturas do mod bloco a bloco e grava os .nbt, os JSON de geracao e as texturas dos altares."""
import json, math, os, random, sys, gzip, struct
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/')
D, A = R + 'data/glyphmagic/', R + 'assets/glyphmagic/'
RUNES = ['fogo', 'gelo', 'raio', 'vento', 'terra', 'luz', 'sombra', 'arcano', 'nulo']
COL = [(255,106,20),(79,195,255),(108,140,255),(95,224,180),(192,138,78),(255,203,79),(138,70,230),(228,63,203),(235,235,245)]

class S:
    def __init__(s, seed): s.b = {}; s.r = random.Random(seed)
    def set(s, x, y, z, b, **p): s.b[(round(x), round(y), round(z))] = (b if ':' in b else 'minecraft:' + b, tuple(sorted((k, str(v)) for k, v in p.items())), None)
    def mix(s, *o): return s.r.choice(o)
    def disc(s, y, r, f, r0=-1, cx=0, cz=0):
        for x in range(-int(r) - 1, int(r) + 2):
            for z in range(-int(r) - 1, int(r) + 2):
                d = math.hypot(x, z)
                if r0 < d <= r + .3: b = f(x, z, d) if callable(f) else f; b and s.set(cx + x, y, cz + z, b)
    def col(s, x, z, y0, y1, f):
        for y in range(y0, y1 + 1): s.set(x, y, z, f(y) if callable(f) else f)
    def box(s, x0, y0, z0, x1, y1, z1, f):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1): s.set(x, y, z, f(x, y, z) if callable(f) else f)
    def ball(s, cx, cy, cz, r, f, hollow=False):
        q = int(r) + 1
        for x in range(-q, q + 1):
            for y in range(-q, q + 1):
                for z in range(-q, q + 1):
                    d = math.sqrt(x*x + y*y + z*z)
                    if d <= r + .2 and (not hollow or d > r - 1): s.set(cx + x, cy + y, cz + z, f(x, y, z) if callable(f) else f)
    def spire(s, x, z, y, h, r, f, lean=(0, 0)):
        for i in range(h):
            k = r * (1 - i / h); q = int(k) + 1
            for a in range(-q, q + 1):
                for b in range(-q, q + 1):
                    if math.hypot(a, b) <= k + .25: s.set(x + a + lean[0] * i, y + i, z + b + lean[1] * i, f(y + i) if callable(f) else f)
    def ring(s, cx, cy, cz, r, f, nx=0, ny=1, nz=0, w=.6):  # anel solto no ar, inclinado
        n = math.sqrt(nx*nx + ny*ny + nz*nz); nx, ny, nz = nx/n, ny/n, nz/n; q = int(r) + 2
        for x in range(-q, q + 1):
            for y in range(-q, q + 1):
                for z in range(-q, q + 1):
                    h = x*nx + y*ny + z*nz; d = math.sqrt(max(0, x*x + y*y + z*z - h*h))
                    if abs(h) < w and abs(d - r) < w: s.set(cx + x, cy + y, cz + z, f(x, y, z) if callable(f) else f)
    def altar(s, rune, y): s.set(0, y, 0, 'glyphmagic:altar', runa=rune)
    def base(s, r, y, *b):
        for i in range(1, 5): s.disc(y - i, r - i * .7, lambda x, z, d: s.mix(*b))
def circ(n, r, off=0):
    for i in range(n): a = 2 * math.pi * i / n + off; yield round(math.cos(a) * r), round(math.sin(a) * r), a

def steps(s, r, floor, edge, accent):  # plataforma redonda em degraus
    s.base(r + 1, 0, *floor)
    s.disc(0, r, lambda x, z, d: s.mix(*edge) if d > r - 1.2 else s.mix(*floor)); s.disc(1, r - 2.2, lambda x, z, d: s.mix(*edge) if d > r - 3.4 else s.mix(*floor))
    s.disc(1, 4.6, lambda x, z, d: accent if 3.5 < d else s.mix(*floor)); s.disc(2, 2.2, lambda x, z, d: s.mix(*edge)); s.disc(2, 1.0, accent)
    for i in range(4): # escadarias
        a = i * math.pi / 2; dx, dz = round(math.cos(a)), round(math.sin(a))
        for w in(-1, 0, 1):
            f = {(1,0):'west',(-1,0):'east',(0,1):'north',(0,-1):'south'}[(dx,dz)]
            s.set(dx * (r + 1) - dz * w, 0, dz * (r + 1) + dx * w, STAIR[0], facing=f, half='bottom', shape='straight', waterlogged='false')
            s.set(dx * (round(r - 2.2) + 1) - dz * w, 1, dz * (round(r - 2.2) + 1) + dx * w, STAIR[0], facing=f, half='bottom', shape='straight', waterlogged='false')
            for k in range(1, 4):
                for h in(1, 2, 3): s.b.pop((dx * (r + k) - dz * w, h, dz * (r + k) + dx * w), None)
STAIR = ['stone_brick_stairs']

def fogo():
    s = S(1); STAIR[0] = 'polished_blackstone_brick_stairs'
    steps(s, 11, ('polished_blackstone_bricks',)*4 + ('cracked_polished_blackstone_bricks','blackstone'), ('chiseled_polished_blackstone','gilded_blackstone','polished_blackstone'), 'magma_block')
    for x, z, a in circ(8, 9, math.pi/8):
        s.spire(x, z, 1, 9 + s.r.randrange(4), 1.7, lambda y: 'magma_block' if s.r.random() < .16 else s.mix('basalt','smooth_basalt','blackstone'), (-math.cos(a) * .28, -math.sin(a) * .28))
    for x, z, a in circ(4, 6.5, math.pi/4):
        s.disc(1, 1.4, 'polished_blackstone_bricks', cx=x, cz=z); s.disc(2, 1.4, lambda q, w, d: 'polished_blackstone_wall' if d > .6 else None, cx=x, cz=z); s.set(x, 2, z, 'netherrack'); s.set(x, 3, z, 'fire', age=0, east='false', north='false', south='false', up='false', west='false')
        s.set(x, 1, z, 'shroomlight')
    s.ring(0, 11, 0, 4, lambda *q: s.mix('gilded_blackstone','magma_block','polished_blackstone_bricks'), .25, 1, .1); s.ball(0, 11, 0, 1.6, lambda *q: s.mix('shroomlight','magma_block'))
    s.altar(0, 3); return s
def gelo():
    s = S(2); STAIR[0] = 'prismarine_brick_stairs'
    steps(s, 11, ('packed_ice','packed_ice','snow_block'), ('blue_ice','packed_ice'), 'sea_lantern')
    for i, (x, z, a) in enumerate(circ(10, 9.4, .3)):
        s.spire(x, z, 0, 8 + s.r.randrange(9), 1.9 + s.r.random() * .8, lambda y: s.mix('blue_ice','packed_ice','packed_ice','light_blue_stained_glass'), (math.cos(a) * .22, math.sin(a) * .22))
        if i % 3 == 0: s.spire(x * .8, z * .8, 1, 5, 1.2, lambda y: s.mix('blue_ice','light_blue_stained_glass'), (-math.cos(a) * .3, -math.sin(a) * .3))
    s.ball(0, 13, 0, 2.6, lambda *q: s.mix('blue_ice','light_blue_stained_glass','packed_ice'), True); s.ball(0, 13, 0, 1, 'sea_lantern')
    for x, z, a in circ(6, 3, .2): s.col(x, z, 8 + s.r.randrange(2), 11, lambda y: 'packed_ice')
    s.altar(1, 3); return s
def raio():
    s = S(3); STAIR[0] = 'waxed_cut_copper_stairs'
    steps(s, 11, ('waxed_cut_copper','waxed_cut_copper','waxed_exposed_cut_copper'), ('waxed_oxidized_cut_copper','waxed_weathered_cut_copper'), 'lapis_block')
    for x, z, a in circ(6, 8.6):
        for y in range(1, 13): s.disc(y, 1.4 if y in(1,2,6,10) else .9, lambda q, w, d, y=y: 'waxed_copper_block' if y in(1,2,6,10) else ('waxed_oxidized_copper' if y % 2 else 'blue_stained_glass'), cx=x, cz=z)
        s.set(x, 13, z, 'sea_lantern'); s.set(x, 14, z, 'lightning_rod', facing='up', powered='false', waterlogged='false'); s.set(x, 15, z, 'lightning_rod', facing='up', powered='false', waterlogged='false')
    s.ring(0, 10, 0, 8.6, lambda *q: s.mix('waxed_cut_copper','waxed_exposed_copper','waxed_oxidized_copper'), w=.7); s.ring(0, 14, 0, 4, 'waxed_copper_block', .3, 1, .2); s.ball(0, 14, 0, 1.4, lambda *q: s.mix('sea_lantern','blue_stained_glass'))
    s.altar(2, 3); return s
def vento():
    s = S(4); STAIR[0] = 'smooth_quartz_stairs'
    steps(s, 11, ('calcite','smooth_quartz','calcite','diorite'), ('quartz_bricks','chiseled_quartz_block'), 'verdant_froglight')
    for i, (x, z, a) in enumerate(circ(8, 9, math.pi/8)):
        h = 9 + i % 2 * 2; s.col(x, z, 1, h, 'quartz_pillar'); s.disc(h + 1, 1.4, 'smooth_quartz', cx=x, cz=z); s.disc(1, 1.4, 'smooth_quartz', cx=x, cz=z)
        for k in range(1, 4): s.set(x + math.cos(a) * k * .9, h + 1 + k, z + math.sin(a) * k * .9, s.mix('white_wool','lime_stained_glass'))
        s.set(x, h - 1, z, 'verdant_froglight')
    for k, (y, r) in enumerate(((8, 6.5), (12, 5), (16, 3.4), (19, 2))): s.ring(0, y, 0, r, lambda *q: s.mix('white_wool','white_stained_glass','lime_stained_glass','calcite'), math.sin(k * 2) * .35, 1, math.cos(k * 2) * .35)
    s.altar(3, 3); return s
def terra():
    s = S(5); STAIR[0] = 'mossy_stone_brick_stairs'
    steps(s, 11, ('mossy_stone_bricks','stone_bricks','moss_block','cobblestone','mossy_cobblestone'), ('stone_bricks','mossy_cobblestone'), 'ochre_froglight')
    P = list(circ(8, 9.2, math.pi/8)); st = lambda *q: s.mix('stone','andesite','mossy_cobblestone','stone','tuff')
    for x, z, a in P:
        for w in(0, 1):
            s.col(x + round(-math.sin(a) * w), z + round(math.cos(a) * w), 1, 7, lambda y: st())
            s.col(x + round(math.cos(a)) + round(-math.sin(a) * w), z + round(math.sin(a)) + round(math.cos(a) * w), 1, 6, lambda y: st())
    for i in range(0, 8, 2): # lintéis de dolmen
        (x0, z0, _), (x1, z1, _) = P[i], P[(i + 1) % 8]
        for k in range(0, 21):
            for o in(0, 1): s.set(x0 + (x1 - x0) * k / 20, 8 + o * (1 if 3 < k < 17 else 0), z0 + (z1 - z0) * k / 20, st())
    for x, z, a in circ(5, 5.8, .5): s.spire(x, z, 1, 4, 1.3, lambda y: s.mix('raw_copper_block','dripstone_block','brown_terracotta')); s.set(x, 5, z, 'shroomlight')
    for _ in range(40):
        x, z = s.r.randint(-10, 10), s.r.randint(-10, 10)
        t = max([y for (a, y, b) in s.b if a == x and b == z] or [-9])
        if t >= 0 and math.hypot(x, z) > 3.5: s.set(x, t + 1, z, s.mix('moss_carpet','azalea','flowering_azalea','moss_carpet'))
    s.altar(4, 3); return s
def luz():
    s = S(6); STAIR[0] = 'quartz_stairs'
    steps(s, 11, ('smooth_quartz','quartz_block'), ('gold_block','quartz_bricks','quartz_bricks'), 'glowstone')
    for x, z, a in circ(12, 8.8): s.col(x, z, 1, 8, lambda y: 'gold_block' if y in(1, 8) else 'quartz_pillar'); s.set(x, 9, z, 'smooth_quartz')
    s.ring(0, 9, 0, 8.8, 'quartz_bricks', w=.75); s.ring(0, 10, 0, 8.4, 'gold_block', w=.6)
    for x in range(-9, 10):
        for z in range(-9, 10):
            for y in range(0, 10):
                d = math.sqrt(x*x + z*z + (y*1.05)**2)
                if 7.3 < d <= 8.3 and y > 0: s.set(x, y + 10, z, 'gold_block' if (x == 0 or z == 0 or abs(x) == abs(z)) else s.mix('yellow_stained_glass','white_stained_glass'))
    s.b = {k: v for k, v in s.b.items() if not (k[1] >= 17 and math.hypot(k[0], k[2]) < 2.2)}
    s.ring(0, 18, 0, 2.6, 'gold_block'); s.ball(0, 13, 0, 1.3, 'glowstone')
    s.altar(5, 3); return s
def sombra():
    s = S(7); STAIR[0] = 'deepslate_tile_stairs'
    steps(s, 11, ('deepslate_tiles','deepslate_tiles','cracked_deepslate_tiles','sculk'), ('deepslate_bricks','polished_deepslate'), 'crying_obsidian')
    for x, z, a in circ(9, 9.6): # garras que se fecham em cima
        for i in range(15):
            q = i / 14; r = 9.6 * (1 - q ** 2.3 * .78); w = 1.5 * (1 - q) + .3
            s.ball(math.cos(a + q * .5) * r, 1 + i, math.sin(a + q * .5) * r, w, lambda *e: s.mix('deepslate','cobbled_deepslate','sculk','obsidian') )
    for x, z, a in circ(5, 6, .4): s.col(x, z, 2, 3, 'polished_deepslate_wall'); s.set(x, 4, z, 'soul_lantern', hanging='false', waterlogged='false')
    s.ball(0, 12, 0, 1.6, lambda *q: s.mix('crying_obsidian','sculk','pearlescent_froglight'))
    s.altar(6, 3); return s
def arcano():
    s = S(8); STAIR[0] = 'purpur_stairs'
    steps(s, 11, ('purpur_block','purpur_block','amethyst_block'), ('purpur_pillar','magenta_glazed_terracotta','purpur_pillar'), 'pearlescent_froglight')
    for i, (x, z, a) in enumerate(circ(8, 10, .2)):
        h = 5 + (i * 5) % 9; s.ball(x, h, z, 1.6, lambda q, w, e: s.mix('end_stone','purpur_block') if w <= 0 else s.mix('amethyst_block','amethyst_block','budding_amethyst')); s.set(x, h + 2, z, 'amethyst_cluster', facing='up', waterlogged='false'); s.set(x, h - 2, z, 'pearlescent_froglight')
        s.col(round(x * .8), round(z * .8), 1, 3 + i % 3, 'purpur_pillar'); s.set(round(x * .8), 4 + i % 3, round(z * .8), 'end_rod', facing='up')
    s.ring(0, 11, 0, 7.4, lambda *q: s.mix('purpur_pillar','magenta_stained_glass','amethyst_block'), .5, 1, 0); s.ring(0, 11, 0, 5.4, lambda *q: s.mix('purple_stained_glass','amethyst_block'), -.4, 1, .5); s.ring(0, 11, 0, 3.4, 'pearlescent_froglight', 0, .5, 1)
    s.altar(7, 3); return s
def torre():
    s = S(9); wall = lambda *q: s.mix('stone_bricks','stone_bricks','stone_bricks','mossy_stone_bricks','cracked_stone_bricks')
    s.base(7, 0, 'stone_bricks', 'cobblestone')
    for y in range(0, 27):
        r = 6 if y < 20 else 7
        s.disc(y, r, lambda x, z, d: ('purple_terracotta' if y in(9, 19) else wall()), r0=r - 1)
        if y in(0, 9, 19): s.disc(y, r - 1, lambda x, z, d: s.mix('dark_oak_planks','spruce_planks'))
        if y % 9 in(4, 5): 
            for x, z, a in circ(8, r): s.set(x, y, z, 'purple_stained_glass')
    for y in range(20, 23):
        for x, z, a in circ(8, 7, math.pi / 8): s.b.pop((x, y, z), None)
    for i in range(12): s.disc(27 + i, 8.2 * (1 - i / 12), lambda x, z, d: s.mix('purple_concrete','purple_terracotta','purple_concrete'), r0=8.2 * (1 - i / 12) - 1.8)
    s.set(0, 39, 0, 'amethyst_block'); s.set(0, 40, 0, 'end_rod', facing='up')
    for z in range(5, 8):
        for x in(-1, 0, 1):
            for y in(1, 2, 3): s.b.pop((x, y, z), None)
    s.set(0, 4, 6, 'chiseled_stone_bricks')
    for f in(0, 9): # estantes e escada em caracol
        for x, z, a in circ(20, 4.6):
            if not (z > 3 and abs(x) < 2) and f == 9 or f == 0 and z < 3: s.col(x, z, f + 1, f + 3, 'bookshelf')
        for i in range(10):
            a = i * .62 + math.pi * .2; x, z = round(math.cos(a) * 3), round(math.sin(a) * 3)
            for k in(0, 1): s.set(round(math.cos(a) * (2.4 + k)), f + i, round(math.sin(a) * (2.4 + k)), 'dark_oak_slab', type='top', waterlogged='false')
            for h in(1, 2, 3):
                for k in(0, 1):
                    q = (round(math.cos(a) * (2.4 + k)), f + i + h, round(math.sin(a) * (2.4 + k)))
                    if q in s.b and s.b[q][0].endswith('planks'): s.b.pop(q)
        s.col(0, 0, f + 1, f + 8, 'dark_oak_log'); s.set(0, f + 5, 1, 'lantern', hanging='false', waterlogged='false')
    for x, z in((-4, 0), (4, 0), (0, -4)): s.set(x, 20, z, 'chest', facing='south', type='single', waterlogged='false')
    for k in((-4, 20, 0), (4, 20, 0), (0, 20, -4)): b = s.b[k]; s.b[k] = (b[0], b[1], {'id': 'minecraft:chest', 'LootTable': 'glyphmagic:chests/torre'})
    s.set(0, 20, 0, 'enchanting_table'); s.set(0, 25, 0, 'pearlescent_froglight'); s.set(2, 20, 2, 'lectern', facing='north', has_book='false', powered='false')
    return s
def cidadela():
    s = S(10); STAIR[0] = 'polished_blackstone_brick_stairs'; fl = ('polished_blackstone_bricks','polished_blackstone_bricks','cracked_polished_blackstone_bricks','obsidian')
    steps(s, 22, fl, ('obsidian','crying_obsidian','polished_blackstone'), 'crying_obsidian')
    G = ['shroomlight','blue_ice','lapis_block','verdant_froglight','raw_copper_block','glowstone','crying_obsidian','pearlescent_froglight']
    s.disc(1, 14, lambda x, z, d: G[int((math.atan2(z, x) + math.pi) / (2 * math.pi) * 8) % 8] if abs(d - 13.6) < .6 else None, r0=12)
    for i, (x, z, a) in enumerate(circ(8, 17.5, math.pi / 8)): # monolitos partidos, um por runa
        h = 13 + (i * 7) % 6
        for y in range(1, h):
            if y in(h - 5, h - 4): continue
            t = 0 if y < h - 4 else .8
            s.box(round(x + t * math.cos(a)) - 1, y, round(z + t * math.sin(a)) - 1, round(x + t * math.cos(a)) + 1, y, round(z + t * math.sin(a)) + 1, lambda p, q, w, x=x, z=z: G[i] if (y % 4 == 2 and (p, w) != (x, z)) else s.mix('blackstone','polished_blackstone','obsidian'))
        s.spire(x + .8 * math.cos(a), z + .8 * math.sin(a), h, 3, 1.2, G[i])
    for i, (x, z, a) in enumerate(circ(24, 23)):
        if i % 6 == 0: continue
        s.col(x, z, -2, 5 + (i * 5) % 7, lambda y: s.mix('blackstone','polished_blackstone_bricks','basalt')); 
    s.ring(0, 20, 0, 12, lambda *q: s.mix('obsidian','crying_obsidian','polished_blackstone'), .2, 1, .15, .8); s.ring(0, 24, 0, 8, lambda *q: s.mix('obsidian','purple_stained_glass'), -.3, 1, .2); s.ball(0, 22, 0, 2.6, lambda *q: s.mix('crying_obsidian','obsidian','black_concrete'))
    for _ in range(26):
        a, r = s.r.random() * 6.28, 14 + s.r.random() * 9; s.ball(round(math.cos(a) * r), 15 + s.r.randrange(14), round(math.sin(a) * r), .6 + s.r.random(), lambda *q: s.mix('blackstone','obsidian','polished_blackstone'))
    s.altar(8, 3); return s

ALL = dict(fogo=fogo, gelo=gelo, raio=raio, vento=vento, terra=terra, luz=luz, sombra=sombra, arcano=arcano, torre=torre, cidadela=cidadela)

# ---- NBT na unha ----
def tag(v):
    if isinstance(v, bool): return 1, struct.pack('>b', v)
    if isinstance(v, int): return 3, struct.pack('>i', v)
    if isinstance(v, str): b = v.encode(); return 8, struct.pack('>H', len(b)) + b
    if isinstance(v, dict):
        o = b''
        for k, x in v.items(): t, d = tag(x); n = k.encode(); o += bytes([t]) + struct.pack('>H', len(n)) + n + d
        return 10, o + b'\0'
    if isinstance(v, (list, tuple)):
        p = [tag(x) for x in v]; return 9, bytes([p[0][0] if p else 0]) + struct.pack('>i', len(p)) + b''.join(d for _, d in p)
def save(name, s):
    ks = list(s.b); lo = [min(k[i] for k in ks) for i in range(3)]; hi = [max(k[i] for k in ks) for i in range(3)]
    pal, idx, blocks = [], {}, []
    for k in sorted(ks, key=lambda k: (k[1], k[2], k[0])):
        b, p, n = s.b[k]
        if (b, p) not in idx: idx[(b, p)] = len(pal); pal.append({'Name': b, **({'Properties': dict(p)} if p else {})})
        e = {'pos': [k[i] - lo[i] for i in range(3)], 'state': idx[(b, p)]}
        if n: e['nbt'] = n
        blocks.append(e)
    os.makedirs(D + 'structures', exist_ok=True)
    root = {'DataVersion': 3465, 'size': [hi[i] - lo[i] + 1 for i in range(3)], 'palette': pal, 'blocks': blocks, 'entities': []}
    with open(D + f'structures/{name}.nbt', 'wb') as f: f.write(gzip.compress(b'\x0a\0\0' + tag(root)[1], mtime=0))
    return [-v for v in lo], root['size'], len(blocks)
def j(path, o):
    os.makedirs(os.path.dirname(path), exist_ok=True); json.dump(o, open(path, 'w'), ensure_ascii=False, indent=1)

def main():
    info = {}
    for n, f in ALL.items(): info[n] = save(n, f()); print(n, info[n])
    for n in ALL:
        j(D + f'worldgen/template_pool/{n}.json', {'fallback': 'minecraft:empty', 'elements': [{'weight': 1, 'element': {'element_type': 'minecraft:single_pool_element', 'location': f'glyphmagic:{n}', 'projection': 'rigid', 'processors': 'minecraft:empty'}}]})
        # o piso fica no nivel do chao: desce a parte da fundacao
        j(D + f'worldgen/structure/{n}.json', {'type': 'minecraft:jigsaw', 'biomes': '#glyphmagic:santuarios', 'step': 'surface_structures', 'spawn_overrides': {}, 'terrain_adaptation': 'beard_thin', 'start_pool': f'glyphmagic:{n}', 'size': 1, 'start_height': {'absolute': -info[n][0][1]}, 'project_start_to_heightmap': 'WORLD_SURFACE_WG', 'max_distance_from_center': 80, 'use_expansion_hack': False})
    j(D + 'worldgen/structure_set/santuarios.json', {'structures': [{'structure': f'glyphmagic:{n}', 'weight': 1} for n in RUNES[:8]], 'placement': {'type': 'minecraft:random_spread', 'spacing': 26, 'separation': 12, 'salt': 71423381}})
    j(D + 'worldgen/structure_set/torres.json', {'structures': [{'structure': 'glyphmagic:torre', 'weight': 1}], 'placement': {'type': 'minecraft:random_spread', 'spacing': 30, 'separation': 14, 'salt': 55190237}})
    j(D + 'worldgen/structure_set/cidadela.json', {'structures': [{'structure': 'glyphmagic:cidadela', 'weight': 1}], 'placement': {'type': 'minecraft:random_spread', 'spacing': 70, 'separation': 40, 'salt': 90817263}})
    j(D + 'tags/worldgen/biome/santuarios.json', {'values': ['#minecraft:is_forest', '#minecraft:is_taiga', '#minecraft:is_savanna', '#minecraft:is_hill', '#minecraft:is_badlands'] + ['minecraft:' + b for b in ('plains', 'sunflower_plains', 'desert', 'snowy_plains', 'meadow', 'cherry_grove', 'sparse_jungle')]})
    orb = lambda i, w: {'type': 'minecraft:item', 'name': 'glyphmagic:magic_orb', 'weight': w, 'functions': [{'function': 'minecraft:set_nbt', 'tag': '{Magia:"%s"}' % i}, {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 3}}]}
    j(D + 'loot_tables/chests/torre.json', {'type': 'minecraft:chest', 'pools': [{'rolls': 2, 'entries': [orb(i, w) for i, w in (('L', 8), ('FF', 6), ('GG', 6), ('RR', 6), ('VL', 4), ('FV', 4), ('GS', 3), ('SA', 2), ('FFF', 2), ('LLL', 2), ('RSA', 1), ('FSA', 1))]},
        {'rolls': {'type': 'minecraft:uniform', 'min': 3, 'max': 6}, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:' + n, 'weight': w, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': m}}]} for n, w, m in (('book', 8, 4), ('lapis_lazuli', 10, 9), ('amethyst_shard', 10, 8), ('experience_bottle', 6, 4), ('diamond', 3, 2), ('golden_apple', 3, 1), ('ender_pearl', 5, 3))]}]})
    # altares: textura por runa
    from PIL import Image, ImageDraw, ImageFilter
    import random as rr
    os.makedirs(A + 'textures/block', exist_ok=True); os.makedirs(A + 'models/block', exist_ok=True)
    def pts(i):
        c, s = math.cos, math.sin
        return [[(.5,.15),(.88,.82),(.12,.82),(.5,.15)], [(.15,.75),(.5,.2),(.85,.75)], [(.65,.1),(.3,.52),(.7,.48),(.35,.9)], [(.15,.75),(.85,.25)], [(.2,.2),(.8,.2),(.8,.8),(.2,.8),(.2,.2)],
            [(.5+.34*c(a/12*2*math.pi),.5+.34*s(a/12*2*math.pi)) for a in range(13)], [(.5+.04*k*c(k*.72),.5+.04*k*s(k*.72)) for k in range(11)], [(.5+.36*s(a/16*2*math.pi),.5+.24*s(a/8*2*math.pi)) for a in range(17)], [(.25,.25),(.75,.75),(.5,.5),(.75,.25),(.25,.75)]][i]
    for i, n in enumerate(RUNES):
        q = rr.Random(i)
        for face in('lado', 'topo'):
            im = Image.new('RGB', (32, 32)); px = im.load()
            for x in range(32):
                for y in range(32): g = 34 + q.randrange(14) + (12 if x in(0, 31) or y in(0, 31) else 0) - (14 if x in(2, 29) or y in(2, 29) else 0); px[x, y] = (g, int(g * .92), int(g * 1.15))
            L = Image.new('RGB', (128, 128)); d = ImageDraw.Draw(L); p = [(14 + a * 100, 14 + b * 100) for a, b in pts(i)]
            d.line(p, fill=COL[i], width=11, joint='curve')
            if face == 'topo': d.ellipse((8, 8, 120, 120), outline=COL[i], width=5)
            glow = L.filter(ImageFilter.GaussianBlur(9)); L = L.resize((32, 32), Image.LANCZOS); glow = glow.resize((32, 32), Image.LANCZOS); k = L.load(); w = glow.load()
            for x in range(32):
                for y in range(32): px[x, y] = tuple(min(255, int(px[x, y][c] * .9 + k[x, y][c] * 1.1 + w[x, y][c] * .8)) for c in range(3))
            im.save(A + f'textures/block/altar_{n}_{face}.png')
        j(A + f'models/block/altar_{n}.json', {'parent': 'block/block', 'textures': {'particle': f'glyphmagic:block/altar_{n}_lado', 's': f'glyphmagic:block/altar_{n}_lado', 't': f'glyphmagic:block/altar_{n}_topo'}, 'elements': [
            {'from': [1, 0, 1], 'to': [15, 4, 15], 'faces': {f: {'uv': [0, 12, 16, 16] if f not in('up', 'down') else [0, 0, 16, 16], 'texture': '#s'} for f in('north', 'south', 'east', 'west', 'up', 'down')}},
            {'from': [4, 4, 4], 'to': [12, 10, 12], 'faces': {f: {'uv': [4, 6, 12, 12], 'texture': '#s'} for f in('north', 'south', 'east', 'west')}},
            {'from': [0, 10, 0], 'to': [16, 16, 16], 'faces': {f: {'uv': [0, 0, 16, 6] if f not in('up', 'down') else [0, 0, 16, 16], 'texture': '#t' if f == 'up' else '#s'} for f in('north', 'south', 'east', 'west', 'up', 'down')}}]})
    j(A + 'blockstates/altar.json', {'variants': {f'runa={i}': {'model': f'glyphmagic:block/altar_{n}'} for i, n in enumerate(RUNES)}})
    j(A + 'models/item/altar.json', {'parent': 'glyphmagic:block/altar_arcano'})

if __name__ == '__main__': main()
