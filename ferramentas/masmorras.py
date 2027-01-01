"""As masmorras gigantes da 6.0 e as arenas dos selos. python3 masmorras.py grava [ver] [nome]: grava os .nbt e confere se da para andar da entrada ate o bau e a porta."""
import math, os, sys, random, collections
import estruturas as E
from estruturas import S, circ, D, j
G = 'glyphmagic:'
class M(S):
    def __init__(s, seed): super().__init__(seed); s.e = []; s.go = None; s.goals = {}
    def air(s, x0, y0, z0, x1, y1, z1): s.box(x0, y0, z0, x1, y1, z1, 'air')
    def has(s, x, y, z): b = s.b.get((x, y, z)); return b is not None and b[0] != 'minecraft:air'
    def st(s, x, y, z, b, f, top=False): s.set(x, y, z, b, facing=f, half='top' if top else 'bottom', shape='straight', waterlogged='false')
    def slab(s, x, y, z, b, top=False): s.set(x, y, z, b, type='top' if top else 'bottom', waterlogged='false')
    def lamp(s, x, y, z, kind='soul_lantern', chain=0):
        for i in range(chain): s.set(x, y + 1 + i, z, 'chain', axis='y', waterlogged='false')
        s.set(x, y, z, kind, hanging='true' if chain else 'false', waterlogged='false')
    def door(s, x0, y0, z0, x1, y1, z1, seal, open_=False): s.box(x0, y0, z0, x1, y1, z1, lambda *q: G + 'porta_selo'); [s.set(*k, G + 'porta_selo', selo=seal, aberta='true' if open_ else 'false') for k in [(x, y, z) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1) for z in range(z0, z1 + 1)]]
    def ladder(s, x, z, y0, y1, f): [s.set(x, y, z, 'ladder', facing=f, waterlogged='false') for y in range(y0, y1 + 1)]
    def tower(s, cx, cz, r, y0, y1, f, trim, floor, step=6, roof=None, win=None, stairs=True, inner=True):
        """Torre redonda com andares e escada em caracol encostada na parede."""
        for y in range(y0, y1 + 1):
            s.disc(y, r, lambda x, z, d, y=y: (trim if (y - y0) % step == 0 else f) if not callable(trim if (y - y0) % step == 0 else f) else (trim if (y - y0) % step == 0 else f)(x, y, z), r0=r - 1.3, cx=cx, cz=cz)
            if inner: s.disc(y, r - 1.3, 'air', cx=cx, cz=cz)
        if inner:
            for y in range(y0, y1 + 1, step): s.disc(y, r - 1.3, floor, cx=cx, cz=cz)
            if stairs: # mastro no meio com escada de mao
                s.col(cx, cz, y0, y1, 'stripped_dark_oak_log'); s.ladder(cx, cz + 1, y0 + 1, y1, 'south')
        if win:
            for y in range(y0 + 3, y1 - 1, step):
                for k in range(4):
                    a = k * math.pi / 2 + (y // step) * .4; x, z = round(cx + math.cos(a) * (r - .4)), round(cz + math.sin(a) * (r - .4))
                    if s.has(x, y, z): s.set(x, y, z, win); s.set(x, y + 1, z, win)
        if roof: s.cone(cx, cz, r + 1.4, y1 + 1, int(r * 2.6), roof)
        else: s.crown(cx, cz, r + .6, y1 + 1, f)
    def cone(s, cx, cz, r, y, h, f):
        for i in range(h + 1):
            q = r * (1 - (i / h) ** 1.15); s.disc(y + i, q, (lambda x, z, d, i=i: f(x, i, z)) if callable(f) else f, r0=q - 1.7 if q > 2 else -1, cx=cx, cz=cz)
    def crown(s, cx, cz, r, y, f): # ameias
        s.disc(y, r, lambda x, z, d: f(x, y, z) if callable(f) else f, r0=r - 1.2, cx=cx, cz=cz)
        s.disc(y + 1, r, lambda x, z, d: (f(x, y, z) if callable(f) else f) if int((math.atan2(z, x) + math.pi) * r / 2.2) % 2 else None, r0=r - 1.2, cx=cx, cz=cz)
    def rampart(s, x0, z0, x1, z1, y0, y1, w, f, trim): # muralha com caminho em cima
        n = max(abs(x1 - x0), abs(z1 - z0)); L = math.hypot(x1 - x0, z1 - z0); nx, nz = -(z1 - z0) / L, (x1 - x0) / L
        for i in range(n * 2 + 1):
            px, pz = x0 + (x1 - x0) * i / (2 * n), z0 + (z1 - z0) * i / (2 * n)
            for k in range(-w * 2, w * 2 + 1):
                x, z = round(px + nx * k / 2), round(pz + nz * k / 2); e = abs(k) >= w * 2 - 1
                for y in range(y0, y1 + 1): s.set(x, y, z, trim if y in (y0 + 1, y1) and e else f(x, y, z))
                if e:
                    s.set(x, y1 + 1, z, f(x, y1, z))
                    if (i // 4) % 2: s.set(x, y1 + 2, z, f(x, y1, z))
                else: [s.set(x, y1 + h, z, 'air') for h in (1, 2, 3)]
    def banner(s, x, y, z, h, c='green_wool', c2='lime_wool'): [s.set(x, y - i, z, c2 if i in (0, h - 1) or i == h // 2 else c) for i in range(h)]
    def cage(s, x, y, z, mob): s.b[(x, y, z)] = ('minecraft:spawner', (), {'id': 'minecraft:mob_spawner', 'Delay': 40, 'MinSpawnDelay': 260, 'MaxSpawnDelay': 620, 'SpawnCount': 2, 'MaxNearbyEntities': 4, 'RequiredPlayerRange': 18, 'SpawnRange': 4, 'SpawnData': {'entity': {'id': mob}}})
def pal(s, *o):
    r = s.r; return lambda *q: o[min(len(o) - 1, int(r.random() ** 1.5 * len(o)))]
def stair_run(s, x, y, z, dx, dz, n, w, block, fill, up=1, clear=4):
    """Lance de escada: sobe (ou desce, up=-1) n degraus na direcao (dx, dz), largura 2w+1."""
    face = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}; f = face[(dx, dz)] if up > 0 else face[(-dx, -dz)]
    for i in range(n):
        for k in range(-w, w + 1):
            X, Y, Z = x + dx * i - dz * k, y + up * i, z + dz * i + dx * k; s.st(X, Y, Z, block, f)
            if fill: s.set(X, Y - 1, Z, fill() if callable(fill) else fill)
            for h in range(1, clear + 1): s.set(X, Y + h, Z, 'air')
    return x + dx * n, y + up * n, z + dz * n

# ================= FORTALEZA =================
def fortaleza():
    s = M(601); W = pal(s, 'deepslate_bricks', 'deepslate_bricks', 'cracked_deepslate_bricks', 'polished_blackstone_bricks', G + 'escoria_tijolos'); F = pal(s, 'deepslate_tiles', 'deepslate_tiles', 'cracked_deepslate_tiles', G + 'escoria_tijolos'); V = G + 'verdete_tijolos'; P = 'polished_deepslate'; R = 34
    s.box(-R - 3, -4, -R - 3, R + 3, -1, R + 3, pal(s, 'deepslate', 'cobbled_deepslate', 'stone')) # alicerce
    s.box(-R, 0, -R, R, 0, R, lambda x, y, z: s.mix('gravel', 'coarse_dirt', 'cobbled_deepslate', 'gravel') if abs(x) > 3 or z < 12 else F()); s.air(-R, 1, -R, R, 14, R)
    for a, b in (((-R, -R), (R, -R)), ((R, -R), (R, R)), ((R, R), (6, R)), ((-6, R), (-R, R)), ((-R, R), (-R, -R))): s.rampart(*a, *b, 0, 11, 2, W, V)
    for x, z in ((-R, -R), (R, -R), (R, R), (-R, R)):
        s.tower(x, z, 7, 0, 24, W, V, F, 8, roof=pal(s, 'oxidized_cut_copper', 'weathered_cut_copper'), win='iron_bars')
        dx, dz = -(x > 0) + (x < 0), -(z > 0) + (z < 0)
        for k in (4, 5, 6, 7): # portas da torre: patio e adarve
            for h in (1, 2, 3):
                s.set(x + dx * k, h, z + dz * k, 'air'); s.set(x + dx * k, h, z + dz * (k - 1), 'air'); s.set(x + dx * (k - 1), h, z + dz * k, 'air')
        for k in range(4, 9):
            for h in (12, 13, 14): s.set(x + dx * k, h, z, 'air'); s.set(x, h, z + dz * k, 'air')
        s.disc(12, 5.4, lambda q, w, d: None, cx=x, cz=z); s.lamp(x + dx * 2, 6, z, chain=1); s.lamp(x + dx * 2, 14, z, chain=1); s.cage(x + dx * 2, 9, z + dz * 2, G + 'sentinela'); s.chest(x - dx * 3, 17, z - dz * 3, 'masmorra')
    # portao
    for k in (-1, 1): s.tower(k * 8, R, 5, 0, 19, W, V, F, 9, win='iron_bars', stairs=False)
    s.box(-4, 0, R - 3, 4, 13, R + 3, W); s.air(-3, 1, R - 3, 3, 7, R + 3); s.box(-3, 8, R - 3, 3, 8, R + 3, V); [s.set(x, 7, R + 1, 'iron_bars') for x in range(-3, 4)]; s.box(-3, 0, R - 3, 3, 0, R + 3, F); s.banner(-5, 12, R + 4, 7); s.banner(5, 12, R + 4, 7)
    # canais de lava e a forja no patio
    for k in (-1, 1): s.box(k * 12 - 1, 0, -20, k * 12 + 1, 0, 22, lambda x, y, z, k=k: 'lava' if x == k * 12 else 'polished_blackstone'); [s.box(k * 12 - 1, 0, z, k * 12 + 1, 0, z + 1, 'polished_blackstone_bricks') for z in (-14, 0, 12)]
    for x, z in ((-22, 14), (22, 14), (-22, -16), (22, -16)): # galpoes
        s.box(x - 5, 0, z - 5, x + 5, 6, z + 5, W); s.air(x - 4, 1, z - 4, x + 4, 5, z + 4); s.box(x - 4, 0, z - 4, x + 4, 0, z + 4, 'spruce_planks'); q = -1 if x > 0 else 1; s.air(x + q * 5, 1, z - 1, x + q * 5, 3, z + 1); [s.box(x - 6 + i, 7 + i, z - 6, x + 6 - i, 7 + i, z + 6, pal(s, 'oxidized_cut_copper', 'weathered_cut_copper')) for i in range(4)]
        s.lamp(x, 4, z, 'lantern', 1); s.chest(x - q * 3, 1, z - 3, 'despensa' if z > 0 else 'masmorra'); [s.set(x - q * 4, 1, z + i, s.mix('barrel', 'crafting_table', 'smithing_table', 'anvil', 'furnace')) for i in (0, 1, 2, 3)]
        s.set(x - q * 4, 1, z + 1, 'barrel', facing='up', open='false')
    s.box(-29, 1, 0, -26, 2, 3, 'coal_block'); s.box(26, 1, 0, 29, 1, 3, 'raw_copper_block'); s.box(26, 2, 1, 28, 2, 2, 'raw_iron_block')
    # torre de menagem: quatro andares e tres chamines
    K = 15; s.box(-K, 0, -K, K, 34, K, W)
    for y in (0, 9, 18, 27): s.box(-K, y, -K, K, y, K, F); s.air(-K + 2, y + 1, -K + 2, K - 2, y + 7, K - 2); s.box(-K - 1, y, -K - 1, K + 1, y, -K - 1, V); s.box(-K - 1, y, K + 1, K + 1, y, K + 1, V); s.box(-K - 1, y, -K - 1, -K - 1, y, K + 1, V); s.box(K + 1, y, -K - 1, K + 1, y, K + 1, V)
    for k in range(-K, K + 1, 5):
        for a, b in ((k, -K - 1), (k, K + 1), (-K - 1, k), (K + 1, k)): s.col(a, b, 0, 35, lambda y: P if y % 9 else V)
        for y in (3, 12, 21, 30):
            for h in range(3): [s.set(*q, 'orange_stained_glass') for q in ((k + 2, y + h, -K), (k + 2, y + h, K), (-K, y + h, k + 2), (K, y + h, k + 2)) if abs(k + 2) < K - 1]; [s.set(*q, 'air') for q in ((k + 2, y + h, -K + 1), (k + 2, y + h, K - 1), (-K + 1, y + h, k + 2), (K - 1, y + h, k + 2)) if abs(k + 2) < K - 1]
    s.air(-2, 1, K - 1, 2, 5, K + 1); s.box(-3, 6, K + 1, 3, 6, K + 2, V); s.box(-K - 1, 35, -K - 1, K + 1, 35, K + 1, F); [s.box(a, 36, b, a + 1, 37, b + 1, W) for a in range(-16, 16, 4) for b in (-16, 15)]; [s.box(b, 36, a, b + 1, 37, a + 1, W) for a in range(-16, 16, 4) for b in (-16, 15)]
    for x, z, h in ((-8, -8, 16), (8, -8, 20), (0, 8, 12)):
        for y in range(36, 36 + h): s.disc(y, 3.4 if y < 36 + h - 2 else 4.2, lambda a, b, d, y=y: V if y % 6 == 0 else W() if d > 2 else 'magma_block', cx=x, cz=z) # so UMA fogueira por chamine: a fumaca dela aparece de qualquer distancia, e cem delas comiam o jogo
        s.set(x, 36 + h, z, 'campfire', facing='north', lit='true', signal_fire='true', waterlogged='false')
    # escadas entre os andares: uma em cada canto oposto
    side = 1
    for y in (0, 9, 18): stair_run(s, side * (K - 3), y + 1, 8, 0, -1, 9, 1, 'deepslate_brick_stairs', P); s.air(side * (K - 3) - 1, y + 9, -4, side * (K - 3) + 1, y + 12, 6) if False else None; [s.set(side * (K - 3) + k, y + 9, 8 - i, 'air') for i in range(4, 9) for k in (-1, 0, 1)]; side = -side
    # andar 1: salao dos ferreiros
    s.box(-4, 1, -13, 4, 6, -11, 'bricks'); s.box(-2, 2, -11, 2, 4, -11, 'air'); s.box(-2, 1, -12, 2, 1, -11, 'lava'); s.box(-3, 1, -10, 3, 1, -10, 'polished_blackstone_brick_slab') if False else None; [s.set(x, 1, -10, 'iron_bars') for x in range(-3, 4)]
    for x in (-8, 8): [s.col(x, z, 1, 8, lambda y: 'polished_basalt' if y not in (1, 8) else V) for z in (-6, 0, 6)]
    for x, z in ((-5, 0), (5, 0)): s.set(x, 1, z, 'anvil', facing='north'); s.set(x, 1, z + 2, 'smithing_table')
    s.cage(-10, 1, -10, G + 'fagulha'); s.chest(-12, 1, 0, 'masmorra', 'east'); s.lamp(0, 5, 3, chain=3); s.lamp(-8 + 4, 5, -4, chain=3)
    # andar 2: dormitorio e arsenal; 3: biblioteca; 4: o quarto do mestre, com a chave
    for z in range(-10, 11, 4): s.set(-5, 10, z, 'red_carpet'); s.box(-6, 10, z, -5, 10, z, 'spruce_slab') if False else s.box(-7, 10, z, -5, 10, z, 'hay_block')
    s.box(4, 10, -13, 4, 13, 2, W); s.air(4, 10, -4, 4, 12, -2); [s.set(x, 10, -12, 'armor_stand') if False else s.set(x, 10, -12, 'iron_block') for x in (7, 9, 11)]; s.chest(12, 10, -8, 'masmorra', 'west'); s.chest(12, 10, -6, 'masmorra', 'west'); s.cage(8, 10, -8, G + 'sentinela'); s.cage(-10, 10, 10, G + 'sentinela'); s.lamp(-3, 15, 0, chain=2); s.lamp(9, 15, -6, chain=2)
    for x in (-9, -4, 1, 6): s.box(x, 19, -11, x + 1, 22, 4, lambda *q: s.mix('bookshelf', 'bookshelf', 'dark_oak_planks')); s.air(x, 19, -4, x + 1, 21, -3)
    s.set(10, 19, 0, 'lectern', facing='south', has_book='false', powered='false'); s.chest(-12, 19, -12, 'masmorra'); s.cage(0, 19, 8, G + 'sentinela'); [s.lamp(x, 24, z, chain=2) for x in (-1, 9) for z in (-8, 8)]
    s.box(-K + 2, 28, -4, K - 2, 34, -4, W); s.air(-2, 28, -4, 2, 32, -4); s.box(-6, 28, -12, 6, 28, -7, V); s.box(-3, 29, -12, 3, 29, -10, P); s.chest(0, 30, -11, 'chave_caldeira'); s.goals['chave'] = (0, 30, -11); s.lamp(-3, 30, -11); s.lamp(3, 30, -11); s.cage(-9, 28, 2, G + 'fagulha'); s.cage(9, 28, 2, G + 'sentinela'); s.banner(-4, 33, -13, 5); s.banner(4, 33, -13, 5); s.lamp(0, 32, 4, chain=2)
    # embaixo: a camara do selo
    s.box(-13, -22, -14, 13, -4, 14, W); s.air(-11, -20, -12, 11, -8, 12); s.box(-11, -21, -12, 11, -21, 12, F)
    for x in (-4, 8):
        for z in (-8, 0, 8): s.box(x - 1, -20, z - 1, x + 1, -8, z + 1, lambda a, y, b: V if y in (-20, -9) else P)
    s.box(9, -21, -4, 11, -21, 4, 'lava')
    s.box(-6, -20, -13, 6, -8, -11, W); s.door(-2, -19, -12, 2, -13, -12, 0); s.box(-3, -20, -11, 3, -20, -10, V); s.box(-3, -12, -12, 3, -12, -11, V); [s.box(k * 3, -19, -12, k * 3, -13, -11, V) for k in (-1, 1)]; s.air(-2, -19, -11, 2, -13, -11); s.goals['porta'] = (0, -19, -11)
    # escadaria de descida: um lance so, encostado na parede, aberto para a camara
    stair_run(s, -8, 0, 11, 0, -1, 21, 1, 'deepslate_brick_stairs', P, -1, 5); s.go = (0, 1, R + 3)
    s.cage(6, -20, 6, G + 'fagulha'); s.cage(4, -20, -4, G + 'fagulha'); s.chest(10, -20, 10, 'masmorra', 'west'); s.chest(8, -20, 11, 'masmorra', 'north'); [s.lamp(x, -11, z, chain=2) for x in (0, 5) for z in (-4, 6)]
    return s

# ================= NAVIOS =================
def casco(s, L, B, y0, y1, wood, trim, stern=.72):
    """Casco de madeira: devolve meia-largura(z, y). Proa em -z."""
    def half(z, y):
        q = (z + L) / (2 * L); q = min(max(q, 0), 1); h = (y - y0) / (y1 - y0)
        plan = (1 - (1 - min(1, q / .36)) ** 2.0) ** .55 if q < .36 else 1 if q < .72 else 1 - (1 - stern) * ((q - .72) / .28) ** 1.6
        sec = (max(0, min(1, h * 1.18)) ** .42); return B * plan * (.18 + .82 * sec) * (1 if h > 0 else .5)
    keel = lambda z: y0 + max(0, round(((-L * .62 - z) / (L * .38)) ** 2 * (y1 - y0) * .8)) if z < -L * .62 else y0
    for z in range(-L, L + 1):
        for y in range(keel(z), y1 + 1):
            w = half(z, y)
            if w < .6: s.set(0, y, z, trim); continue
            W = int(w); inner = min(half(z, y - 1) if y > keel(z) else -1, half(z - 1, y), half(z + 1, y)) - 1.05
            for x in range(-W, W + 1):
                if abs(x) > inner or y == keel(z) or z == L: s.set(x, y, z, trim if (y1 - y) % 6 == 0 and abs(x) >= W - 1 else wood())
                else: s.set(x, y, z, 'air')
        if keel(z) <= y1: s.set(0, keel(z) - 1, z, trim)
    return half, keel
def vela(s, x0, x1, y0, y1, z, belly, f, hole=0.):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            u, v = (x - x0) / (x1 - x0) * 2 - 1, (y - y0) / (y1 - y0); q = belly * (1 - u * u) * math.sin(math.pi * min(1, v * .85 + .12))
            if hole and (math.sin(x * .55 + y * .3) + math.sin(y * .8 - x * .35 + z) > 2 - hole * 2.4 or v < .12 and s.r.random() < hole): continue
            s.set(x, y, round(z - q), f(x, y))
def galeao():
    s = M(602); wood = pal(s, 'dark_oak_planks', 'dark_oak_planks', 'spruce_planks', 'mangrove_planks'); T = 'stripped_dark_oak_wood'; DK = pal(s, 'spruce_planks', 'spruce_planks', 'oak_planks'); L, B, Y0, Y1 = 44, 11, -9, 9
    half, keel = casco(s, L, B, Y0, Y1, wood, T)
    def deck(y, z0, z1, f):
        for z in range(z0, z1 + 1):
            w = int(half(z, y) - 1.0)
            if y > keel(z): [s.set(x, y, z, f()) for x in range(-w, w + 1)]
    deck(-6, -L, L, DK); deck(1, -L, L, DK); deck(8, -L, L, DK)
    for z in range(-L, L + 1): # amurada
        w = int(half(z, Y1))
        for x in (-w, w):
            if w > 0: s.set(x, 10, z, T if z % 4 == 0 else 'dark_oak_fence') if z % 4 else s.set(x, 10, z, T)
            if w > 0: s.set(x, 11, z, 'dark_oak_slab', type='bottom', waterlogged='false')
    # castelo de popa: tres pavimentos com janelas acesas
    for k, (y, z0) in enumerate(((9, 22), (15, 27), (21, 33))):
        for z in range(z0, L + 1 + k):
            w = int(half(min(z, L), Y1)) + (1 if k else 0)
            for yy in range(y, y + 6):
                for x in range(-w, w + 1):
                    edge = abs(x) == w or z in (z0, L + k); s.set(x, yy, z, (T if (yy - y) in (0, 5) or abs(x) == w and z % 5 == 0 else wood()) if edge else 'air')
            [s.set(x, y + 5, z, DK()) for x in range(-w, w + 1)]; [s.set(x, y - 1, z, DK()) for x in range(-w, w + 1)]
            if z % 5 in (2, 3) and z < L: [s.set(q * w, y + h, z, 'yellow_stained_glass') for q in (-1, 1) for h in (2, 3)]
        w = int(half(L, Y1)); [s.set(x, y + h, L + k, 'yellow_stained_glass') for x in range(-w + 1, w) for h in (2, 3) if x % 3]; s.air(-1, y, z0, 1, y + 2, z0)
        for z in range(z0, L + 1 + k):
            w = int(half(min(z, L), Y1)) + 1
            for x in (-w, w): s.set(x, y + 6, z, T if z % 3 == 0 else 'dark_oak_fence')
    for x in (-3, 3): s.lamp(x, 28, 45, 'lantern'); s.set(x, 27, 45, T)
    s.lamp(0, 30, 46, 'lantern'); s.set(0, 29, 46, T); s.set(0, 28, 46, T); s.set(0, 27, 46, T)
    # castelo de proa e gurupes
    for z in range(-L + 4, -28):
        w = int(half(z, Y1)); [s.set(x, 13, z, DK()) for x in range(-w, w + 1)]; [s.set(q * w, y, z, wood()) for q in (-1, 1) for y in (10, 11, 12, 13)]; [s.set(q * w, 14, z, T if z % 3 == 0 else 'dark_oak_fence') for q in (-1, 1)]
    stair_run(s, 4, 9, -24, 0, -1, 5, 0, 'spruce_stairs', 'spruce_planks', 1, 3)
    for i in range(20): s.ball(0, 13 + i * .55, -L + 3 - i, .9, T)
    s.ball(0, 9, -L - 2, 1.6, 'gold_block'); s.spire(0, -L - 3, 9, 4, 1.2, 'gold_block', (0, -.4)) # carranca
    # mastros e velas rasgadas
    sail = lambda x, y: ('light_gray_wool' if s.r.random() < .12 else 'white_wool') if (y // 5) % 2 else ('white_wool' if s.r.random() < .12 else 'light_gray_wool')
    for z, h, w in ((-22, 38, 11), (2, 48, 14), (19, 32, 9)):
        for y in range(-8, h + 9): s.disc(y, 1.1 if y < h * .6 else .4, 'stripped_spruce_log', cx=0, cz=z)
        for k, y in enumerate((14, 14 + (h - 14) // 2 + 1)):
            ww = w - k * 3; H = (h - 14) // 2 - 2; s.box(-ww - 1, y + H, z - 1, ww + 1, y + H, z - 1, 'stripped_spruce_wood'); vela(s, -ww, ww, y, y + H - 1, z - 2, 4.5 - k, sail, .10 if z != 2 else .20)
        s.disc(h, 2.6, DK, cx=0, cz=z); s.disc(h + 1, 2.6, 'dark_oak_fence', r0=1.8, cx=0, cz=z); s.banner(0, h + 9, z + 1, 1); [s.set(0, h + 8 - i // 6, z + 1 + i, 'green_wool') for i in range(9)]
        for q in (-1, 1): # enxarcias
            for i in range(0, h - 9): s.set(q * round((B + .5) * (1 - i / (h - 6)) + .6), 10 + i, z + 2, 'cobweb') if False else s.set(q * round(B * (1 - i / (h - 5)) + .8), 10 + i, z + 2, 'chain', axis='y', waterlogged='false') if i % 1 == 0 else None
    s.ladder(0, 4, 9, 47, 'south'); s.cut(0, 48, 4); s.set(0, 48, 4, 'ladder', facing='south', waterlogged='false'); s.chest(1, 49, 0, 'galeao')
    for z in (-22, 2, 19): s.set(0, 9, z, 'stripped_spruce_log', axis='y')
    # conveses de dentro: canhoes, redes, carga
    for z in range(-24, 25, 6):
        w = int(half(z, 3))
        for q in (-1, 1):
            s.set(q * w, 3, z, 'air'); s.set(q * (w - 1), 2, z, 'polished_blackstone'); s.set(q * (w - 2), 2, z, 'polished_blackstone'); s.set(q * (w - 1), 3, z, 'blackstone_wall'); s.set(q * w, 3, z, 'blackstone_wall'); s.set(q * (w - 3), 2, z, 'dark_oak_trapdoor', facing='north', half='bottom', open='false', powered='false', waterlogged='false')
        s.lamp(0, 6, z + 3, 'lantern', 1); s.lamp(3, -1, z + 3, 'lantern', 1)
    for (x, z) in ((-6, -12), (6, -9), (-6, 7), (6, 10), (-5, 28), (6, 30)):
        for a, b, h in ((0, 0, 2), (1, 0, 1), (0, 1, 1)): [s.set(x + a, -5 + k, z + b, s.mix('barrel', 'dark_oak_planks', 'hay_block', 'barrel')) for k in range(h)]
    for k, v in list(s.b.items()):
        if v[0] == 'minecraft:barrel' and not v[1]: s.b[k] = (v[0], (('facing', 'up'), ('open', 'false')), None)
    s.chest(-6, 2, -27, 'galeao'); s.chest(6, 2, 27, 'galeao', 'north'); s.chest(5, -5, -20, 'galeao', 'west'); s.chest(-7, -5, 14, 'galeao', 'east'); s.chest(-4, 2, 33, 'despensa', 'north'); s.chest(3, 14, -36, 'galeao'); s.chest(5, 9, 41, 'galeao', 'north')
    s.cage(5, 2, -14, G + 'sentinela'); s.cage(-5, 2, 14, G + 'sentinela'); s.cage(0, -5, -14, G + 'lanterna'); s.cage(-4, -5, 22, G + 'lanterna'); s.cage(5, 9, 33, G + 'sentinela'); s.cage(4, 15, 36, G + 'sentinela')
    # escadas: conves -> canhoes -> porao, e popa
    for (x, y, z) in ((4, 9, -4), (-4, 2, 0)):
        for i in range(7): [s.set(x + k, y - 1 - i, z + i, 'spruce_stairs', facing='north', half='bottom', shape='straight', waterlogged='false') for k in (0, 1)]; [s.set(x + k, y - 1 - i + h, z + i, 'air') for k in (0, 1) for h in (1, 2, 3, 4)]
    for y, z in ((9, 30), (15, 35)): stair_run(s, -6, y, z, 0, 1, 6, 0, 'spruce_stairs', None, 1, 3); [s.set(-6 + k, y + 5, z + i, 'air') for i in range(2, 6) for k in (0,)]
    s.box(-6, 14, 21, -6, 14, 21, DK()) if False else None
    stair_run(s, 7, 9, 15, 0, 1, 6, 0, 'spruce_stairs', None, 1, 3) if False else None
    # camarote do capitao: mapa, trono e a chave
    s.box(-3, 21, 40, 3, 21, 43, 'red_wool'); s.set(0, 21, 41, 'cartography_table'); s.set(-2, 21, 41, 'lectern', facing='north', has_book='false', powered='false'); s.chest(2, 21, 43, 'chave_fundo', 'north'); s.goals['chave'] = (2, 21, 43); s.lamp(0, 24, 40, 'lantern', 1); s.cage(-4, 21, 37, G + 'sentinela')
    # porao de proa: a porta do selo
    s.box(-6, -6, -30, 6, 1, -30, wood); s.door(-1, -5, -30, 1, -1, -30, 1); [s.set(q * 2, y, -30, G + 'nacar_tijolos') for q in (-1, 1) for y in range(-5, 1)]; s.box(-2, 0, -30, 2, 0, -30, G + 'nacar_tijolos'); s.box(-3, -6, -29, 3, -6, -25, G + 'nacar_tijolos'); s.lamp(-3, -5, -28); s.lamp(3, -5, -28); s.goals['porta'] = (0, -5, -29)
    s.go = (0, 9, 8); return s
def nau():
    s = M(603); wood = pal(s, 'birch_planks', 'birch_planks', 'stripped_birch_wood', 'oak_planks'); T = 'waxed_oxidized_cut_copper'; DK = pal(s, 'oak_planks', 'birch_planks'); AU = 'gold_block'; L, B, Y0, Y1 = 36, 9, -10, 6
    half, keel = casco(s, L, B, Y0, Y1, wood, T, .66)
    for y in (-5, 1, 6):
        for z in range(-L, L + 1):
            w = int(half(z, y) - 1.0)
            if y > keel(z): [s.set(x, y, z, DK()) for x in range(-w, w + 1)]
    for z in range(-L, L + 1):
        w = int(half(z, Y1))
        if w > 0: [(s.set(q * w, 7, z, T if z % 4 == 0 else 'birch_fence'), s.set(q * w, 8, z, 'lantern', hanging='false', waterlogged='false') if z % 12 == 0 else None) for q in (-1, 1)]
    # dois baloes de pano verde com armacao dourada
    cloth = lambda x, y, z: AU if abs(z) % 13 == 0 else ('green_wool' if (math.atan2(y, x) * 4 / math.pi) % 2 < 1 else 'white_wool')
    for cz, (rx, ry, rz) in ((-15, (12, 10, 19)), (17, (11, 9, 17))):
        for x in range(-rx, rx + 1):
            for y in range(-ry, ry + 1):
                for z in range(-rz, rz + 1):
                    d = math.sqrt((x / rx) ** 2 + (y / ry) ** 2 + (z / rz) ** 2)
                    if 1 - 1.25 / min(rx, ry) < d <= 1.02: s.set(x, 32 + y, cz + z, cloth(x, y, z))
        for q in (-1, 1):
            for z in range(-10, 11, 5):
                w = int(half(cz + z, Y1))
                for i in range(18): s.set(round(q * (w + (rx * .72 - w) * i / 17)), 8 + i, cz + z, 'chain', axis='y', waterlogged='false')
        s.disc(21, 2, T, cx=0, cz=cz); s.set(0, 22, cz, 'campfire', facing='north', lit='true', signal_fire='false', waterlogged='false')
    # asas de lona e lemes
    for q in (-1, 1):
        for i in range(16):
            for k in range(0, 15 - i // 2):
                y = round(2 + i * .55 + math.sin(k * .5) * .4); s.set(q * (B + i), y, -6 + k + i // 2, AU if i in (0, 15) or k % 7 == 0 else s.mix('white_wool', 'white_wool', 'light_gray_wool'))
        for i in range(9): s.box(q * (5 + i // 3), 0 + i, L + i // 2, q * (5 + i // 3), 0 + i, L + 6 + i // 2, 'green_wool' if i % 3 else AU)
    for i in range(12): s.box(0, 1 + i, L - 1, 0, 1 + i, L + 5 + i // 3, 'white_wool' if i % 4 else AU)
    for a in range(24): # helice
        q = a * math.pi / 12; [s.set(round(math.cos(q) * r), round(-3 + math.sin(q) * r), L + 3, T if r == 6 else ('oak_planks' if a % 6 == 0 else 'air')) for r in range(1, 7) if r == 6 or a % 6 == 0]
    s.box(0, -3, L - 6, 0, -3, L + 4, 'waxed_copper_block')
    # cabine de vitral na popa, com a porta
    for z in range(16, L - 1):
        w = int(half(z, Y1)) - 1
        for y in range(7, 14):
            for x in range(-w, w + 1):
                e = abs(x) == w or z in (16, L - 2); s.set(x, y, z, (AU if y in (7, 13) or abs(x) == w and z % 4 == 0 else G + 'vitral' if 8 < y < 12 else wood()) if e else 'air')
        for k in range(w + 1): [s.set(q * (w - k), 14 + k // 2, z, T) for q in (-1, 1)]
        [s.set(x, 13, z, DK()) for x in range(-w, w + 1)]
    s.air(-1, 7, 16, 1, 9, 16); s.box(-4, 6, 26, 4, 6, 33, G + 'alabastro_tijolos'); s.box(-4, 7, L - 4, 4, 12, L - 4, G + 'alabastro_tijolos'); s.door(-1, 7, L - 4, 1, 11, L - 4, 2); s.goals['porta'] = (0, 7, L - 5); s.lamp(-3, 7, L - 6, 'lantern'); s.lamp(3, 7, L - 6, 'lantern'); s.cage(-3, 7, 21, G + 'estilhaco'); s.chest(3, 7, 19, 'masmorra', 'west')
    # cesto do vigia entre os baloes: a chave la em cima
    s.col(0, -L + 34, 7, 41, 'stripped_birch_log'); s.disc(42, 3.2, DK, cx=0, cz=-2); s.disc(43, 3.2, 'birch_fence', r0=2.4, cx=0, cz=-2); s.ladder(0, -1, 7, 42, 'south'); s.chest(0, 43, -3, 'chave_zenite', 'south'); s.goals['chave'] = (0, 43, -3); s.cage(0, 49, -2, G + 'estilhaco'); s.lamp(2, 43, -3, 'lantern')
    for y in range(20, 46):
        for x in range(-1, 2):
            for z in (-1, 0):
                if (x, y, z) in s.b and s.b[(x, y, z)][0] in ('minecraft:green_wool', 'minecraft:white_wool', 'minecraft:gold_block'): s.set(x, y, z, 'air')
    # porao e meio: carga, camas, canhoes de vento
    for (x, y, z) in ((3, 7, -8), (-4, 2, -4)):
        n = 5 if y == 7 else 6
        for i in range(n): [s.set(x + k, y - 1 - i, z + i, 'birch_stairs', facing='north', half='bottom', shape='straight', waterlogged='false') for k in (0, 1)]; [s.set(x + k, y - 1 - i + h, z + i, 'air') for k in (0, 1) for h in (1, 2, 3, 4)]
    for z in range(-18, 25, 7): s.lamp(0, 4, z, 'lantern', 1); s.lamp(0, -1, z, 'lantern', 1)
    for x, z in ((-5, -14), (5, -12), (-5, 10), (5, 13)): s.box(x, 2, z, x, 3, z + 1, 'hay_block'); s.set(x, -4, z, 'barrel', facing='up', open='false')
    s.chest(5, 2, 6, 'masmorra', 'west'); s.chest(-5, 2, 18, 'masmorra', 'east'); s.chest(3, -4, -10, 'masmorra', 'west'); s.chest(-3, -4, 16, 'despensa', 'east'); s.chest(0, 7, -30, 'masmorra'); s.cage(4, 2, 0, G + 'sentinela'); s.cage(-4, 2, 14, G + 'sentinela'); s.cage(0, -4, 6, G + 'sentinela'); s.cage(0, 7, -20, G + 'estilhaco')
    s.ball(0, 5, -L - 1, 1.5, AU); s.spire(0, -L - 2, 5, 7, 1.3, AU, (0, -.6)); s.go = (0, 7, 5); return s
# ================= CATEDRAL =================
def catedral():
    s = M(604); A = pal(s, G + 'alabastro_tijolos', G + 'alabastro_tijolos', G + 'alabastro', 'calcite'); AU = 'gold_block'; Q = 'smooth_quartz'; ST = pal(s, 'stone', 'stone', 'andesite', 'calcite', 'tuff'); VI = G + 'vitral'; R = 40
    n1 = lambda x, z: math.sin(x * .21) * 2 + math.cos(z * .17 + 1) * 2 + math.sin((x + z) * .11) * 2
    for x in range(-R, R + 1): # a ilha: prato de grama e raiz de pedra
        for z in range(-R, R + 1):
            d = math.hypot(x * 1.05, z * .93)
            if d < R - 2 + n1(x, z) * .6:
                q = max(0., 1 - d / R); dep = int(3 + 26 * q ** 1.25 + n1(x * 1.7, z * 1.3) * q * 1.6 + 5 * abs(math.sin(x * .5) * math.cos(z * .45)) * q)
                for y in range(-dep, 0): s.set(x, y, z, 'dirt' if y >= -3 else ST())
                s.set(x, 0, z, 'grass_block')
    X, Z0, Z1, H = 9, -24, 22, 22
    s.box(-X - 7, 0, Z0 - 2, X + 7, 0, Z1 + 2, A); s.box(-3, 0, Z1, 3, 0, 36, A)
    for z in range(Z0, Z1 + 1): # nave e corredores
        for y in range(1, H + 1):
            for x in range(-X, X + 1):
                e = abs(x) == X or z in (Z0, Z1); s.set(x, y, z, A() if e else 'air')
        for y in range(1, 11): [s.set(q * (X + 6), y, z, A()) for q in (-1, 1)]; [s.set(q * (X + k), y, z, 'air' if z not in (Z0, Z1) else A()) for q in (-1, 1) for k in range(1, 6)]
        for k in range(0, 7): [s.set(q * (X + k), 11 + (6 - k) // 2, z, 'waxed_oxidized_cut_copper') for q in (-1, 1)]
        for k in range(X + 2): [s.set(q * (X + 1 - k), H + 1 + round(k * 1.35), z, 'waxed_oxidized_cut_copper') for q in (-1, 1)]; [s.set(q * (X + 1 - k), H + 1 + round(k * 1.35) - 1, z, 'waxed_oxidized_cut_copper') for q in (-1, 1)]
        if z in (Z0, Z1): [s.box(-X + k, H + 1 + round(k * 1.35), z, X - k, H + 2 + round(k * 1.35), z, A) for k in range(X)]
    for z in range(Z0 + 5, Z1 - 1, 8): # arcadas, janelas e arcobotantes
        for q in (-1, 1):
            s.box(q * X - (q > 0), 1, z - 3, q * X + (q < 0), 7, z + 3, lambda *k: 'air'); [s.set(q * X, y, z + a, 'air') for a in range(-3, 4) for y in range(1, 9 - abs(a) // 2)]
            for a in range(-2, 3):
                for y in range(13, 20 - abs(a)): s.set(q * X, y, z + a, VI)
                for y in range(3, 8 - abs(a)): s.set(q * (X + 6), y, z + a, VI)
            s.box(q * X, 0, z + 4, q * X, H, z + 4, Q); s.col(q * (X - 1), z + 4, 1, H, lambda y: 'quartz_pillar' if y not in (1, H) else AU)
            for i in range(8): s.box(q * (X + 1 + i), 19 - i, z + 4, q * (X + 1 + i), 20 - i, z + 4, A)
            s.col(q * (X + 8), z + 4, 0, 13, lambda y: A()); s.spire(q * (X + 8), z + 4, 14, 5, 1, Q)
        s.lamp(0, 13, z, 'lantern', 9)
    for x in range(-X + 1, X): # abobada
        y = H - round((abs(x) / X) ** 2.2 * 5); [s.set(x, y, z, Q if z % 8 == 1 else A()) for z in range(Z0 + 1, Z1)]
    for q in (-1, 1): # torres da fachada
        s.tower(q * (X + 5), Z1 - 1, 6, 0, 40, A, AU, 'smooth_quartz', 10, roof=pal(s, 'waxed_oxidized_cut_copper', 'waxed_weathered_cut_copper'), win=VI)
        [s.set(q * (X + 5) - q * k, h, Z1 - 1 - d, 'air') for k in (0, 1) for d in (4, 5, 6, 7) for h in (1, 2, 3)]; s.set(q * (X + 5), 36, Z1 - 1, 'bell', attachment='ceiling', facing='north', powered='false'); s.cage(q * (X + 8), 21, Z1 - 1, G + 'estilhaco'); s.chest(q * (X + 5), 31, Z1 - 4, 'masmorra'); s.lamp(q * (X + 2), 1, Z1 + 1, 'lantern')
    s.air(-2, 1, Z1 - 1, 2, 6, Z1 + 1); s.air(-1, 7, Z1, 1, 7, Z1)
    for x in range(-8, 9): # rosacea
        for y in range(-8, 9):
            d = math.hypot(x, y)
            if d < 6.4: s.set(x, 16 + y, Z1, AU if abs(d - 6) < .5 or abs(d - 2) < .45 or (abs(x) < .5 or abs(y) < .5 or abs(abs(x) - abs(y)) < .5) and d > 2 else VI)
            if d < 7.4 and d >= 6.4: s.set(x, 16 + y, Z1 + 1, Q)
    # abside, altar e o bau da ampulheta; o vitral atras com um anjo
    s.box(-6, 1, Z0 + 1, 6, 1, Z0 + 8, Q); s.box(-4, 2, Z0 + 1, 4, 2, Z0 + 5, Q); s.box(-2, 3, Z0 + 2, 2, 3, Z0 + 3, AU); s.chest(0, 4, Z0 + 2, 'catedral'); s.goals['chave'] = (0, 4, Z0 + 2); [s.lamp(x, 3, Z0 + 4, 'lantern') for x in (-4, 4)]
    for x in range(-7, 8):
        for y in range(5, 21): s.set(x, y, Z0, VI if (x * .8) ** 2 + ((y - 12) * .75) ** 2 < 36 else A())
    [s.set(x, 2, Z0 + 6, 'quartz_stairs', facing='north', half='bottom', shape='straight', waterlogged='false') for x in range(-4, 5)]; [s.set(x, 1, Z0 + 9, 'quartz_stairs', facing='north', half='bottom', shape='straight', waterlogged='false') for x in range(-6, 7)]
    for z in range(-12, 16, 3): [s.st(q * k, 1, z, 'birch_stairs', 'south') for q in (-1, 1) for k in range(3, 7)]
    s.box(-1, 0, -14, 1, 0, 36, lambda *q: 'red_wool' if q[2] < Z1 else A()); s.cage(-12, 1, -8, G + 'sentinela'); s.cage(12, 1, 6, G + 'sentinela'); s.cage(0, 10, -4, G + 'estilhaco'); s.cage(0, 12, 12, G + 'estilhaco'); s.chest(-13, 1, -20, 'masmorra', 'east'); s.chest(13, 1, -20, 'masmorra', 'west'); s.chest(-13, 1, 8, 'despensa', 'east')
    for x, z in ((-28, 8), (28, -6), (-24, -20), (25, 18)): # arvores
        s.col(x, z, 1, 6, 'cherry_log'); s.ball(x, 9, z, 3.6, lambda *q: 'cherry_leaves' if s.r.random() < .86 else None) if False else [s.set(x + a, 8 + b, z + c, 'cherry_leaves', distance='1', persistent='true', waterlogged='false') for a in range(-4, 5) for b in range(-2, 4) for c in range(-4, 5) if a * a + b * b * 2.4 + c * c < 15 + s.r.random() * 4]
    for _ in range(260):
        x, z = s.r.randint(-R, R), s.r.randint(-R, R)
        if s.b.get((x, 0, z), ('',))[0] == 'minecraft:grass_block' and (x, 1, z) not in s.b: s.set(x, 1, z, s.mix('oxeye_daisy', 'white_tulip', 'grass', 'grass', 'fern', 'pink_tulip'))
    for x, y, z, r in ((-46, 6, 12, 4), (-52, 12, 20, 2.6), (47, -4, -14, 4), (52, 4, -4, 2.4), (6, -8, 50, 5), (-14, -14, 54, 3)): # pedras soltas
        [s.set(x + a, y + b, z + c, 'grass_block' if b == 0 else ST()) for a in range(-6, 7) for b in range(-6, 1) for c in range(-6, 7) if a * a + b * b * .7 + c * c < r * r]
    s.go = (0, 1, 34); return s
# ================= CASTELO =================
def castelo():
    s = M(605); W = pal(s, 'stone_bricks', 'stone_bricks', 'cracked_stone_bricks', 'polished_andesite', G + 'verdete_tijolos'); V = G + 'verdete_tijolos'; RF = pal(s, 'oxidized_cut_copper', 'oxidized_cut_copper', 'weathered_cut_copper'); F = pal(s, 'polished_deepslate', 'deepslate_tiles'); P = 'polished_andesite'; R = 44
    s.disc(-1, R + 6, pal(s, 'stone', 'cobblestone', 'mossy_cobblestone')); [s.disc(-k, R + 6 - k, pal(s, 'stone', 'cobblestone', 'andesite')) for k in (2, 3, 4)]
    s.disc(0, R + 5, lambda x, z, d: s.mix('grass_block', 'grass_block', 'moss_block', 'coarse_dirt') if abs(x) > 3 or z < 20 else F()); [s.disc(y, R + 5, 'air') for y in range(1, 15)]
    C = [(round(math.sin(k * math.pi / 4 + math.pi / 8) * R), round(math.cos(k * math.pi / 4 + math.pi / 8) * R)) for k in range(8)]
    for k in range(8): # muralha de oito lados
        a, b = C[k], C[(k + 1) % 8]
        if k == 7: m = ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2); s.rampart(*a, -7, a[1], 0, 13, 2, W, V); s.rampart(7, b[1], *b, 0, 13, 2, W, V)
        else: s.rampart(*a, *b, 0, 13, 2, W, V)
    for k, (x, z) in enumerate(C):
        h = 26 if k % 2 else 32; s.tower(x, z, 6, 0, h, W, V, F, 8, roof=RF, win='iron_bars'); d = math.hypot(x, z); ux, uz = -x / d, -z / d
        for i in (3, 4, 5, 6, 7):
            for w in (-1, 0, 1): [s.set(round(x + ux * i - uz * w), h_, round(z + uz * i + ux * w), 'air') for h_ in (1, 2, 3)]
        for q in (-1, 1): # adarve
            o = C[(k + q) % 8]; L = math.hypot(o[0] - x, o[1] - z); vx, vz = (o[0] - x) / L, (o[1] - z) / L
            for i in range(3, 9): [s.set(round(x + vx * i - vz * w), h_, round(z + vz * i + vx * w), 'air') for w in (-.5, .5) for h_ in (14, 15, 16)]
        s.disc(8, 4.6, F, cx=x, cz=z); s.set(x, 8, z + 1, 'ladder', facing='south', waterlogged='false'); s.set(x, 16, z + 1, 'ladder', facing='south', waterlogged='false'); s.lamp(x + round(ux * 2), 6, z + round(uz * 2), chain=1)
        if k % 2 == 0: s.cage(x + round(ux * 2), 9, z + round(uz * 2), G + 'sentinela')
        z < -30 or s.chest(x - round(ux * 3), 17, z - round(uz * 3), 'masmorra' if k % 2 else 'despensa')
    gz = C[0][1]
    for q in (-1, 1): s.tower(q * 9, gz, 5, 0, 22, W, V, F, 8, roof=RF, win='iron_bars', stairs=False)
    s.box(-5, 0, gz - 3, 5, 17, gz + 3, W); s.air(-3, 1, gz - 3, 3, 8, gz + 3); s.box(-3, 0, gz - 3, 3, 0, gz + 8, F); s.box(-3, 9, gz - 3, 3, 9, gz + 3, V); [s.set(x, 8, gz + 1, 'iron_bars') for x in range(-3, 4)]; [s.banner(q * 4, 16, gz + 4, 9) for q in (-1, 1)]; s.box(-3, 0, 20, 3, 0, gz, F)
    # palacio: nave do trono (z -34..12), alta, com contrafortes e telhado
    X, Z0, Z1, H = 13, -34, 12, 24
    s.box(-X, 0, Z0, X, H, Z1, W); s.air(-X + 2, 1, Z0 + 2, X - 2, H - 1, Z1 - 2); s.box(-X + 2, 0, Z0 + 2, X - 2, 0, Z1 - 2, lambda x, y, z: 'red_nether_bricks' if False else ('green_wool' if abs(x) <= 1 else 'polished_deepslate' if (x + z) % 2 else 'polished_andesite'))
    for k in range(X + 2):
        y = H + 1 + round(k * 1.2); s.box(-X - 1 + k, y, Z0 - 1, -X - 1 + k, y + 1, Z1 + 1, RF); s.box(X + 1 - k, y, Z0 - 1, X + 1 - k, y + 1, Z1 + 1, RF); [s.box(-X - 1 + k, y, z, X + 1 - k, y + 1, z, W) for z in (Z0, Z1)]
    for z in range(Z0, Z1 + 1, 1): [s.set(0, H + 3 + round((X + 1) * 1.2) + (1 if z % 4 == 0 else 0), z, 'gold_block' if z % 4 == 0 else V)]
    for z in range(Z0 + 5, Z1 - 1, 7):
        for q in (-1, 1):
            [s.set(q * X, y, z + a, 'lime_stained_glass' if (y + a) % 3 else 'green_stained_glass') for a in (-1, 0, 1) for y in range(6, 20 - abs(a))]; [s.set(q * (X - 1), y, z + a, 'air') for a in (-1, 0, 1) for y in range(6, 20 - abs(a))]
            s.box(q * X, 0, z + 3, q * (X + 2), 20, z + 4, W); s.spire(q * (X + 2), z + 3, 21, 5, 1.2, V)
            s.box(q * 8 - 1, 1, z + 3, q * 8 + 1, H - 1, z + 4, lambda x, y, z_: V if y in (1, 2, H - 1, H - 2) else P); s.banner(q * 8, 18, z + 2, 9); s.lamp(q * 8, 4, z + 2, chain=0) if False else None
        s.lamp(0, 14, z, 'soul_lantern', 9); s.lamp(-4, 16, z + 3, 'soul_lantern', 7); s.lamp(4, 16, z + 3, 'soul_lantern', 7)
    s.air(-3, 1, Z1 - 2, 3, 9, Z1 + 1); s.air(-2, 10, Z1 - 1, 2, 10, Z1); s.box(-4, 0, Z1, 4, 0, 22, F); [s.box(q * 4, 0, Z1 + 1, q * 5, 12, Z1 + 2, V) for q in (-1, 1)]
    # o estrado do trono
    for i in range(3): s.box(-8 + i * 2, 1 + i, Z0 + 2, 8 - i * 2, 1 + i, Z0 + 14 - i * 3, F if i < 2 else V); [s.st(x, 1 + i, Z0 + 15 - i * 3, 'polished_deepslate_stairs', 'north') for x in range(-8 + i * 2, 9 - i * 2)]
    s.air(-X + 2, 4, Z0 + 2, X - 2, 14, Z0 + 14); s.set(0, 4, Z0 + 6, G + 'altar_selo', chefe='3'); s.goals['trono'] = (0, 4, Z0 + 7)
    s.box(-2, 4, Z0 + 3, 2, 12, Z0 + 3, V); s.box(-1, 4, Z0 + 4, 1, 4, Z0 + 4, 'gold_block'); [s.box(q * 2, 4, Z0 + 3, q * 2, 14 + 0, Z0 + 4, V) for q in (-1, 1)]; s.ring(0, 12, Z0 + 3, 4, 'gold_block', 0, 0, 1); s.ring(0, 12, Z0 + 3, 2.4, G + 'verdete_bloco', 0, 0, 1); s.set(0, 12, Z0 + 3, 'sea_lantern')
    # alas laterais de dois andares
    for q in (-1, 1):
        x0, x1 = (15, 30) if q > 0 else (-30, -15); s.box(x0, 0, -26, x1, 17, 2, W); [s.air(x0 + 1, y + 1, -25, x1 - 1, y + 7, 1) for y in (0, 8)]; s.box(x0 + 1, 8, -25, x1 - 1, 8, 1, 'dark_oak_planks'); s.box(x0 + 1, 0, -25, x1 - 1, 0, 1, F)
        for k in range(8): s.box(x0 - 1 + k, 18 + k, -27, x1 + 1 - k, 18 + k, 3, RF); 
        for k in range(7): s.air(x0 + 1 + k, 18 + k, -25, x1 - 1 - k, 18 + k, 1)
        s.box(x0 + 1, 17, -25, x1 - 1, 17, 1, 'dark_oak_planks')
        for z in range(-23, 1, 6): [s.set(x1 if q > 0 else x0, y + h, z + a, 'yellow_stained_glass') for y in (2, 10) for h in (1, 2, 3) for a in (0, 1)]
        a, b = (X - 1, x0) if q > 0 else (x1, -X + 1); s.air(min(a, b), 1, -4, max(a, b), 4, -2); s.box(min(a, b), 0, -4, max(a, b), 0, -2, F); [s.lamp((x0 + x1) // 2, y, z, 'lantern', 1) for y in (6, 14) for z in (-20, -10, -1)]
        sx = x1 - 2 if q > 0 else x0 + 2; stair_run(s, sx, 1, -8, 0, -1, 8, 1, 'dark_oak_stairs', 'dark_oak_planks'); [s.set(sx + k, 8, -8 - i, 'air') for k in (-1, 0, 1) for i in range(3, 8)]
        c = (x0 + x1) // 2
        if q < 0: # biblioteca em baixo, alquimia em cima
            for z in range(-24, -9, 4): s.box(x0 + 5, 1, z, x1 - 3, 4, z, lambda *k: s.mix('bookshelf', 'bookshelf', 'chiseled_bookshelf') if False else 'bookshelf'); s.air(c, 1, z, c + 1, 3, z)
            s.set(c, 1, -3, 'lectern', facing='south', has_book='false', powered='false'); s.set(c + 3, 1, -3, G + 'mesa_gravacao', facing='north'); s.chest(x1 - 2, 1, -24, 'castelo', 'south'); s.cage(c, 1, -14, G + 'sentinela'); s.chest(x1 - 2, 9, -23, 'masmorra', 'west'); [s.set(x1 - 2, 9, z, 'brewing_stand', has_bottle_0='false', has_bottle_1='false', has_bottle_2='false') for z in (-18, -16)]; s.cage(c, 9, -4, G + 'fagulha')
        else: # salao de banquete e quartos
            s.box(c - 1, 1, -20, c + 1, 1, -8, 'dark_oak_planks'); [s.st(c + k, 1, z, 'dark_oak_stairs', 'west' if k < 0 else 'east') for k in (-3, 3) for z in range(-20, -7, 2)]; [s.set(c, 2, z, 'candle', candles='3', lit='true', waterlogged='false') for z in (-18, -14, -10)]; s.chest(c, 1, -24, 'despensa'); s.chest(x0 + 2, 9, -23, 'castelo', 'south'); s.cage(c, 9, -16, G + 'sentinela'); s.cage(c, 1, 0, G + 'sentinela'); [s.box(x0 + 2, 9, z, x0 + 4, 9, z + 1, 'green_wool') for z in (-16, -10, -4)]
    # as quatro torres do palacio e a agulha do rei
    for x, z, h in ((-16, 14, 38), (16, 14, 38), (-17, -36, 44), (17, -36, 44)): s.tower(x, z, 5.4, 0, h, W, V, F, 9, roof=RF, win='lime_stained_glass'); s.cage(x + 2, h - 8, z, G + 'sentinela') if h == 44 else None; s.chest(x, (h // 9) * 9 + 1 if (h // 9) * 9 + 1 < h - 2 else ((h // 9) - 1) * 9 + 1, z - 3, 'masmorra'); [s.set(x - (x > 0) + (x < 0), 1, z, 'air')]
    for x, z in ((-16, 14), (16, 14)): [s.set(x + a, h, z + 4 + b, 'air') for a in (-1, 0, 1) for b in (0, 1, 2) for h in (1, 2, 3)]
    for q in (-1, 1): [s.set(q * k, h, -31 + a, 'air') for k in range(11, 17) for a in (0, 1) for h in (1, 2, 3)]; [s.set(q * k, 0, -31 + a, F()) for k in range(11, 17) for a in (0, 1)]; [s.set(q * k, h, -31 - a, 'air') for k in (16, 17) for a in range(0, 3) for h in (1, 2, 3)]
    s.tower(0, -38, 7, 0, 58, W, V, F, 10, roof=RF, win='lime_stained_glass', inner=False); s.ball(0, 78, -38, 2.4, G + 'verdete_bloco'); s.ball(0, 78, -38, 1.2, 'sea_lantern'); s.ring(0, 78, -38, 5, 'gold_block', .3, 1, .2); s.ring(0, 78, -38, 7, 'gold_block', -.4, 1, .3)
    # patio: fonte, estatuas, arvores secas
    s.disc(1, 4, lambda x, z, d: V if d > 3 else 'water', cz=28); s.disc(0, 4, F, cz=28); s.col(0, 28, 1, 5, P); s.set(0, 6, 28, 'sea_lantern')
    for q in (-1, 1):
        for z in (18, 24, 32, 38): s.box(q * 6, 1, z, q * 6, 2, z, 'chiseled_stone_bricks'); s.col(q * 6, z, 3, 6, lambda y: V if y < 6 else 'carved_pumpkin') if False else s.col(q * 6, z, 3, 5, lambda y: V); s.lamp(q * 6, 6, z)
        for x, z in ((24, 22), (30, 10), (20, 34)): s.spire(q * x, z, 1, 11, 1, 'dark_oak_log', (q * .15, .1)); [s.set(q * x + round(math.cos(a) * r), 9 + r // 2, z + round(math.sin(a) * r), 'dark_oak_fence') for a in (.4, 1.9, 3.2, 4.7) for r in range(1, 5)]
    s.go = (0, 1, gz + 6); return s
# ================= ARENAS =================
def arena(i):
    s = M(700 + i); H = 30; TOP = 30
    if i == 0: FL = pal(s, G + 'escoria_tijolos', G + 'escoria_tijolos', 'polished_blackstone_bricks', G + 'escoria'); ED = 'gilded_blackstone'; UN = pal(s, G + 'escoria', 'blackstone', 'basalt'); GL = 'magma_block'; PI = pal(s, 'polished_basalt', G + 'escoria_tijolos')
    elif i == 1: FL = pal(s, G + 'nacar_tijolos', G + 'nacar_tijolos', G + 'nacar', 'dark_prismarine'); ED = 'prismarine_bricks'; UN = pal(s, G + 'nacar', G + 'lodo_seco', 'prismarine'); GL = 'sea_lantern'; PI = pal(s, G + 'nacar_tijolos', 'dark_prismarine')
    else: FL = pal(s, G + 'alabastro_tijolos', G + 'alabastro_tijolos', G + 'alabastro', 'smooth_quartz'); ED = 'gold_block'; UN = pal(s, G + 'alabastro', 'calcite', G + 'alabastro'); GL = G + 'vitral'; PI = pal(s, 'quartz_pillar', G + 'alabastro_tijolos')
    for y in range(1, TOP + 1): # limpa o ceu da arena e do caminho
        s.disc(y, 29.5, 'air'); s.box(-5 - y // 6, y, 27, 5 + y // 6, y, 75, 'air') if y < 16 else None
    for y in range(-12, 0): # raiz
        k = -y; r = 28 - (k * .8 if i != 2 else k * 1.9); s.disc(y, r, UN)
        if i != 2: s.box(-4 + k // 5, y, 27, 4 - k // 5, y, 74, UN)
        else: [s.set(x, y, z, UN()) for z in range(27, 75) for x in range(-4, 5) if k < 2 + 4 * abs(math.sin(z * .22)) - abs(x) * .5]
    s.disc(0, 28, lambda x, z, d: ED if d > 27 or abs(d - 12) < .5 else GL if abs(d - 20) < .5 and int(math.degrees(math.atan2(z, x)) / 7.5) % 2 or abs(d - 5) < .5 else FL())
    if i == 2: # o chao em quatro cores
        for (x, y, z), v in list(s.b.items()):
            d = math.hypot(x, z)
            if y == 0 and 12.6 < d < 19.4 and (x + z) % 3 == 0: s.set(x, y, z, ('red', 'light_blue', 'yellow', 'lime')[int((math.atan2(z, x) + math.pi) / (math.pi / 2)) % 4] + '_stained_glass'); s.set(x, -1, z, 'sea_lantern')
    s.box(-3, 0, 27, 3, 0, 74, FL); [s.box(q * 3, 0, 28, q * 3, 0, 74, ED) for q in (-1, 1)]; [s.set(q * 3, 1, z, ED if z % 6 else GL) for q in (-1, 1) for z in range(29, 72, 3)]
    n = 12 if i != 1 else 10
    for k in range(n): # coroa de colunas
        a = 2 * math.pi * (k + .5) / n; x, z = round(math.cos(a) * 26), round(math.sin(a) * 26)
        if abs(x) < 6 and z > 0: continue
        h = (12, 9, 15)[i] + (k * 5) % 6; broken = k % 4 == 2 and i != 2
        for y in range(1, h - (5 if broken else 0)): s.disc(y, 1.6, lambda a_, b_, d, y=y: GL if y % 6 == 3 and d > 1.2 else PI(), cx=x, cz=z)
        if i == 0 and not broken: s.disc(h, 2.4, 'polished_blackstone_bricks', cx=x, cz=z); s.set(x, h + 1, z, 'netherrack'); s.set(x, h + 2, z, 'fire', age='0', east='false', north='false', south='false', up='false', west='false')
        elif i == 1: s.spire(x, z, max(1, h - (5 if broken else 0)), 7, 1.7, PI, (-math.cos(a) * .55, -math.sin(a) * .55)); s.set(x, 1, z, GL)
        elif i == 2: s.disc(h, 2.2, 'gold_block', cx=x, cz=z); b = 2 * math.pi * (k + 1.5) / n; X, Z = math.cos(b) * 26, math.sin(b) * 26; [s.set(x + (X - x) * t / 16, h + 1 + math.sin(math.pi * t / 16) * 4, z + (Z - z) * t / 16, G + 'vitral' if t % 4 else 'gold_block') for t in range(17)] if not (abs(X) < 6 and Z > 0) else None
    if i == 0:
        for k in range(4): a = math.pi / 4 + k * math.pi / 2; x, z = round(math.cos(a) * 16), round(math.sin(a) * 16); s.disc(0, 2.4, lambda p, q, d: 'polished_blackstone_bricks' if d > 1.6 else 'lava', cx=x, cz=z); s.disc(-1, 2.4, 'polished_blackstone', cx=x, cz=z)
        for q in (-1, 1): s.box(q * 9 - 2, 1, -31 + 0, q * 9 + 2, 20, -28, PI); s.box(q * 9 - 1, 21, -30, q * 9 + 1, 24, -29, 'magma_block')
        s.box(-7, 1, -30, 7, 16, -29, PI); [s.set(x, y, -28, 'magma_block') for x in range(-5, 6) for y in range(2, 14) if (x / 5.2) ** 2 + ((y - 6) / 7) ** 2 < 1]
    if i == 1: # costelas gigantes e um navio partido
        for k in range(5):
            for q in (-1, 1):
                for t in range(22): a = t / 21 * 2.5; s.ball(q * (24 - (1 - math.cos(a)) * 9), math.sin(a) * 17, -20 + k * 9, .9, 'bone_block')
        [s.ball(0, 17 + math.sin(z * .2), z, 1.2, 'bone_block') for z in range(-26, 21)]
    if i == 2: s.ring(0, 20, -29, 9, 'gold_block', 0, 0, 1, .7); [s.set(x, 20 + y, -29, G + 'vitral') for x in range(-8, 9) for y in range(-8, 9) if math.hypot(x, y) < 8.3]; s.box(-1, 1, -30, 1, 11, -29, 'quartz_pillar')
    s.disc(1, 0.4, 'air'); s.set(0, 1, 0, G + 'altar_selo', chefe=str(i)); s.goals['altar'] = (0, 1, 2)
    # portico da volta, no fim do caminho
    s.disc(0, 7, lambda x, z, d: ED if d > 6 else FL(), cz=68); [s.disc(-k, 7 - k * .7, UN, cz=68) for k in range(1, 7)]; [s.disc(y, 7, 'air', cz=68) for y in range(1, 10)]
    s.box(-3, 1, 73, 3, 7, 73, PI); s.door(-1, 1, 73, 1, 5, 73, i, True); s.box(-4, 1, 74, 4, 8, 74, PI); [s.box(q * 4, 1, 73, q * 4, 9, 74, ED) for q in (-1, 1)]; s.box(-4, 9, 73, 4, 9, 74, ED); s.go = (0, 1, 66); return s

ONDE = dict(fortaleza=('chao', 30, 14, 60218841), castelo=('chao', 0, 0, 0), galeao=('mar', 26, 11, 18827361), nau=('ceu', 32, 15, 44901278), catedral=('ceu', 40, 20, 93317705))
def gravar(n, s):
    if n.startswith('arena'): s.b = {k: v for k, v in s.b.items() if k[2] >= -30 and abs(k[0]) <= 30}; lo = [-30, -12, -30]; hi = [30, max(k[1] for k in s.b), max(k[2] for k in s.b)]
    else: ks = list(s.b); lo = [min(k[i] for k in ks) for i in range(3)]; hi = [max(k[i] for k in ks) for i in range(3)]
    pal, idx, blocks = [], {}, []
    for k in sorted(s.b, key=lambda k: (k[1], k[2], k[0])):
        b, p, t = s.b[k]
        if (b, p) not in idx: idx[(b, p)] = len(pal); pal.append({'Name': b, **({'Properties': dict(p)} if p else {})})
        e = {'pos': [k[i] - lo[i] for i in range(3)], 'state': idx[(b, p)]}
        if t: e['nbt'] = t
        blocks.append(e)
    import gzip
    root = {'DataVersion': 3465, 'size': [hi[i] - lo[i] + 1 for i in range(3)], 'palette': pal, 'blocks': blocks, 'entities': []}
    with open(D + f'structures/{n}.nbt', 'wb') as f: f.write(gzip.compress(b'\x0a\0\0' + E.tag(root)[1], 9, mtime=0))
    if n in ONDE:
        m, a, b, salt = ONDE[n]
        j(D + f'worldgen/structure/{n}.json', {'type': 'glyphmagic:gigante', 'biomes': '#glyphmagic:masmorra_' + m, 'step': 'surface_structures', 'spawn_overrides': {}, 'terrain_adaptation': 'none', 'molde': f'glyphmagic:{n}', 'lugar': m, 'origem': [-lo[0], -lo[1], -lo[2]]})
        if a: j(D + f'worldgen/structure_set/{n}.json', {'structures': [{'structure': f'glyphmagic:{n}', 'weight': 3}] + ([{'structure': 'glyphmagic:castelo', 'weight': 2}] if n == 'fortaleza' else []), 'placement': {'type': 'minecraft:random_spread', 'spacing': a, 'separation': b, 'salt': salt}})
    return os.path.getsize(D + f'structures/{n}.nbt') // 1024
def biomas():
    import json
    for n in ('santuarios', 'torres', 'cidadela', 'lugares'):
        p = D + f'worldgen/structure_set/{n}.json'; o = json.load(open(p)); o['placement']['exclusion_zone'] = {'other_set': 'glyphmagic:fortaleza', 'chunk_count': 5}; j(p, o)
    mc = lambda *n: ['minecraft:' + x for x in n]
    chao = mc('plains', 'sunflower_plains', 'desert', 'savanna', 'snowy_plains', 'forest', 'flower_forest', 'birch_forest', 'dark_forest', 'taiga', 'snowy_taiga', 'old_growth_pine_taiga', 'old_growth_spruce_taiga', 'meadow', 'cherry_grove', 'swamp', 'badlands')
    j(D + 'tags/worldgen/biome/masmorra_chao.json', {'replace': False, 'values': chao}); j(D + 'tags/worldgen/biome/masmorra_mar.json', {'replace': False, 'values': ['#minecraft:is_ocean']}); j(D + 'tags/worldgen/biome/masmorra_ceu.json', {'replace': False, 'values': ['#minecraft:is_overworld']})

LUZ = {'lantern': 15, 'soul_lantern': 10, 'sea_lantern': 15, 'lava': 15, 'magma_block': 3, 'glowstone': 15, 'campfire': 15, 'shroomlight': 15, 'candle': 9, 'soul_campfire': 10, 'end_rod': 14, 'torch': 14, 'vitral': 8, 'soul_fire': 10, 'fire': 15}
VAZA = ('air', 'glass', 'vitral', 'bars', 'chain', 'lantern', 'carpet', 'candle', 'ladder', 'fence', 'banner', 'slab', 'stairs', 'lectern', 'chest', 'spawner', 'anvil', 'bell', 'campfire', 'bed', 'altar_selo')
def acende(s, kind='lantern', minimo=6, passo=1):
    """Ninguem merece andar no breu: poe lanternas no chao, encostadas na parede, ate todo canto coberto ter alguma luz."""
    nome = lambda k: s.b[k][0].split(':')[1] if k in s.b else 'air'
    fechado = {k for k in s.b if not any(v in nome(k) for v in VAZA)}
    alto = {}
    for x, y, z in fechado: alto[(x, z)] = max(alto.get((x, z), -99), y)
    luz = {}
    def espalha(fonte):
        fila = collections.deque()
        for k, l in fonte:
            if luz.get(k, 0) < l: luz[k] = l; fila.append(k)
        while fila:
            k = fila.popleft(); l = luz[k] - 1
            if l <= 0: continue
            for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                q = (k[0] + d[0], k[1] + d[1], k[2] + d[2])
                if q not in fechado and q in s.b and luz.get(q, 0) < l: luz[q] = l; fila.append(q)
    espalha([(k, LUZ[nome(k)]) for k in s.b if nome(k) in LUZ])
    ar = lambda x, y, z: nome((x, y, z)) == 'air' and (x, y, z) in s.b
    chao = [(x, y, z) for (x, y, z) in s.b if ar(x, y, z) and ar(x, y + 1, z) and (x, y - 1, z) in fechado and y < alto.get((x, z), -99) and nome((x, y - 1, z)) not in LUZ]
    chao.sort(key=lambda k: (k[1], (k[0] * 7 + k[2] * 13) % 29, k)); n = 0
    escada = {k for k in s.b if 'stairs' in nome(k) or 'ladder' in nome(k) or 'porta_selo' in nome(k) or 'chest' in nome(k)}
    for x, y, z in chao:
        if luz.get((x, y, z), 0) >= minimo: continue
        lado = [((x + a, y, z + b) in fechado, ar(x - a, y, z - b) and ar(x - 2 * a, y, z - 2 * b)) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        if not any(p and livre for p, livre in lado) or any((x + a, y + c, z + b) in escada for a in (-1, 0, 1) for b in (-1, 0, 1) for c in (-1, 0, 1)): continue
        s.set(x, y, z, kind, hanging='false', waterlogged='false'); espalha([((x, y, z), LUZ[kind])]); n += 1
    esc = sum(luz.get(k, 0) < 3 for k in chao); print('   lanternas postas', n, 'chao escuro', esc, 'de', len(chao)); return s

TODAS = {'fortaleza': fortaleza, 'galeao': galeao, 'nau': nau, 'catedral': catedral, 'castelo': castelo, **{'arena_' + n: (lambda i=i: arena(i)) for i, n in enumerate(('caldeira', 'fundo', 'zenite'))}}
if __name__ == '__main__':
    import ver as V
    for n in [a for a in sys.argv[1:] if a not in ('ver', 'grava')] or TODAS:
        s = TODAS[n](); n.startswith('arena') or acende(s, 'lantern', 7 if n in ('fortaleza', 'castelo') else 5); ks = list(s.b); print(n, 'blocos', len(ks), 'tamanho', [max(k[i] for k in ks) - min(k[i] for k in ks) + 1 for i in range(3)], 'min', [min(k[i] for k in ks) for i in range(3)])
        if s.go: r, seen = V.andar(s, s.go, s.goals); chests = {f'bau{i}': k for i, k in enumerate(k for k, v in s.b.items() if v[0].endswith('chest'))}; q = V.andar(s, s.go, chests)[0]; print('   chega:', r, 'baus', sum(q.values()), 'de', len(q), [chests[k] for k, v in q.items() if not v][:8], 'pisou', len(seen))
        if 'grava' in sys.argv: print('   ', gravar(n, s), 'KB'); biomas()
        if 'ver' in sys.argv: os.makedirs('/tmp/previa', exist_ok=True); V.ver(s, f'/tmp/previa/{n}.jpg'); V.ver(s, f'/tmp/previa/{n}_corte.jpg', angs=((90, 16),), cut=lambda x, y, z: x <= 0)
