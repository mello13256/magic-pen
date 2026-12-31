"""Desenha as texturas e escreve os JSON da 5.0: itens, blocos, receitas, saques, etiquetas, idioma e a dimensao."""
import json, math, os, random
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/')
A, D, M, F = R + 'assets/glyphmagic/', R + 'data/glyphmagic/', R + 'data/minecraft/', R + 'data/forge/'
G = 'glyphmagic:'
def j(path, o):
    os.makedirs(os.path.dirname(path), exist_ok=True); json.dump(o, open(path, 'w'), ensure_ascii=False, indent=1)
def rgb(h): return (h >> 16 & 255, h >> 8 & 255, h & 255)
def mix(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))
def save(im, path): os.makedirs(os.path.dirname(A + 'textures/' + path), exist_ok=True); im.save(A + 'textures/' + path + '.png')
def new(w=16, h=16): return Image.new('RGBA', (w, h), (0, 0, 0, 0))
def ramp(*hs): return [rgb(h) for h in hs]
def shade(cols, t): # t de 0 (escuro) a 1 (claro)
    t = max(0, min(.9999, t)) * (len(cols) - 1); i = int(t); return mix(cols[i], cols[i + 1], t - i)

# ---- paletas: contorno, escuro, medio, claro, brilho, acento ----
GEAR = {'runita': ramp(0x141B4A, 0x2B47A8, 0x4A7CE8, 0x8CC4FF, 0xEAF8FF, 0xB478FF), 'estelita': ramp(0x4A2C0C, 0x9A6420, 0xE0A83C, 0xFFE08A, 0xFFFBE4, 0x5FE0D8), 'nulita': ramp(0x08060E, 0x1C1630, 0x3A2E5C, 0x6A56A0, 0xC8B4FF, 0xE01A48)}
STICK = {'runita': ramp(0x2A1A10, 0x5A3A1E, 0x8A6034), 'estelita': ramp(0x1C1430, 0x3C2C60, 0x6A50A0), 'nulita': ramp(0x0A0810, 0x5C5468, 0xB8AEC8)}
# o contorno, a..d metal do escuro ao brilho, x acento, 1..3 cabo
TOOL = {
'espada': '''
.............ooo
............odco
...........odcbo
..........odcbo.
.........odcbo..
........odcbo...
.......odcbo....
......odcbo.....
.oo..odcbo......
.oxoodcbo.......
..oxocbo........
..ooxoo.........
..32oxo.........
.32.ooxo........
x2....oo........
xx..............''',
'picareta': '''
.....ooooo......
....occddcoo....
.....oobbccdo...
........o3bcdo..
.........32obco.
........32.oxco.
.......32...obdo
......32....obco
.....32.....obco
....32.......obo
...32........oo.
..32............
.32.............
32..............
2...............
................''',
'machado': '''
................
........ooo.....
.......odcboo...
......odccbb3...
......occxb32...
......obbb32bo..
.......oo32cbo..
........32obo...
.......32..o....
......32........
.....32.........
....32..........
...32...........
..32............
.32.............
.2..............''',
'pa': '''
................
...........oooo.
..........occddo
.........obxccdo
.........obbcco.
.........o3bbo..
.........32oo...
........32......
.......32.......
......32........
.....32.........
....32..........
...32...........
.332............
.32.............
................''',
'enxada': '''
................
......oooo......
.....occdcoo....
......oobbcxo...
........o3bco...
.........32o....
........32......
.......32.......
......32........
.....32.........
....32..........
...32...........
..32............
.32.............
32..............
2...............''',
'capacete': '''
................
................
.....oooooo.....
....occddcco....
...ocdddccbbo...
...ocdccxcbbo...
..obccbxxxbbao..
..obcbboxobbao..
..obbooooooaao..
..obbo....oaao..
..obbo....oaao..
...oo......oo...
................
................
................
................''',
'peitoral': '''
................
..ooo......ooo..
.ocddo....obbbo.
.ocdccooooccbbo.
.obccdccccccbao.
.obbccccxccbbao.
..oobccxxxcbao..
...obbccxccbo...
...obcccccbbo...
...obbcccbbao...
...obbccbbbao...
...oabbbbbaao...
...oaabbbaaao...
....oooooooo....
................
................''',
'calca': '''
................
...oooooooooo...
...ocddxxccbo...
...ocdccccbbo...
...obcccbbbao...
...obccoobbao...
...obcbo.obao...
...obcbo.obao...
...obbbo.obao...
...obbbo.obao...
...obbao.obao...
...obbao.oaao...
...oxxao.oxxo...
....ooo...oo....
................
................''',
'bota': '''
................
................
................
................
..oooo....oooo..
..ocdo....ocbo..
..ocbo....obbo..
..oxxo....oxxo..
..obbo....obao..
..obbo....obao..
.ocbbo....obbao.
ocdbbo....obbbao
oabbao....oabbao
.oooo......oooo.
................
................'''}
def sprite(txt, pal, st):
    im = new(); k = dict(zip('oabcd', pal[:5])); k['x'] = pal[5]; k.update(dict(zip('123', st)))
    for y, l in enumerate(txt.strip('\n').split('\n')):
        for x, c in enumerate(l[:16]):
            if c in k: im.putpixel((x, y), k[c] + (255,))
    return im
def grid(txt, cols):
    im = new(); 
    for y, l in enumerate(txt.strip('\n').split('\n')):
        for x, c in enumerate(l[:16]):
            if c in cols: im.putpixel((x, y), rgb(cols[c]) + (255,))
    return im

def armor_layer(pal, two, seed):
    """64x32 no desenho padrao: placas com rebite, borda clara e um acento."""
    im = new(64, 32); r = random.Random(seed)
    def box(u, v, w, h, d, parts=None, bottom=True):
        faces = [(u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + d + w + d, v + d, w, h)]
        for fi, (x0, y0, fw, fh) in enumerate(faces):
            if parts and fi not in parts: continue
            for x in range(fw):
                for y in range(fh):
                    e = x in (0, fw - 1) or y in (0, fh - 1)
                    t = .62 - .45 * y / max(1, fh) + (.22 if (x + y) % 5 == 0 else 0) + r.random() * .10 - (.25 if e else 0)
                    c = shade(pal[:5], t)
                    if fi == 3 and abs(x - (fw - 1) / 2) <= .6 and fh > 4 and y in (fh // 2 - 1, fh // 2): c = pal[5]
                    if (fi == 3 or fi == 5) and y == fh - 2 and x % 3 == 1: c = pal[4]
                    im.putpixel((x0 + x, y0 + y), c + (255,))
    if not two:
        box(0, 0, 8, 8, 8, (0, 2, 3, 4, 5)) # capacete
        for x in range(9, 15):
            for y in range(11, 16): im.putpixel((x, y), (0, 0, 0, 0)) # abertura do rosto
        for x in (11, 12):
            im.putpixel((x, 11), pal[5] + (255,)); im.putpixel((x, 12), pal[3] + (255,))
        box(16, 16, 8, 12, 4); box(40, 16, 4, 12, 4)
        for x in range(40, 56):
            for y in range(28, 32): im.putpixel((x, y), (0, 0, 0, 0)) # mao de fora
        box(0, 16, 4, 12, 4)
        for x in range(0, 16):
            for y in range(16, 26): im.putpixel((x, y), (0, 0, 0, 0)) # so o cano da bota
    else:
        box(0, 16, 4, 12, 4); box(16, 16, 8, 12, 4)
        for x in range(16, 40):
            for y in range(16, 27): im.putpixel((x, y), (0, 0, 0, 0))
        for x in range(0, 16):
            for y in range(29, 32): im.putpixel((x, y), (0, 0, 0, 0))
    return im

# ---- blocos ----
def tile(f): # f(x, y, rnd) -> cor
    im = Image.new('RGBA', (16, 16)); 
    for x in range(16):
        for y in range(16): im.putpixel((x, y), tuple(f(x, y)) + (255,))
    return im
def noise(seed, cell=4): # ruido suave que emenda nas bordas
    r = random.Random(seed); n = 16 // cell; g = [[r.random() for _ in range(n)] for _ in range(n)]
    def f(x, y):
        a, b = x / cell, y / cell; i, k = int(a), int(b); u, v = a - i, b - k; u = u*u*(3-2*u); v = v*v*(3-2*v)
        q = lambda p, s: g[p % n][s % n]
        return (q(i, k)*(1-u) + q(i+1, k)*u)*(1-v) + (q(i, k+1)*(1-u) + q(i+1, k+1)*u)*v
    return f
PAPER = ramp(0x8E7C5E, 0xBCA880, 0xD8C8A0, 0xEADFC0, 0xF8F2DE); INK = ramp(0x0A0814, 0x171226, 0x261D3E, 0x3A2E5C, 0x5A4890)
STONE = ramp(0x565656, 0x6E6E6E, 0x7F7F7F, 0x8F8F8F, 0xA0A0A0); DEEP = ramp(0x2A2A30, 0x3A3A40, 0x4A4A50, 0x58585E, 0x6A6A70)
def shale(seed=3): # folhas empilhadas
    n, r = noise(seed), random.Random(seed); row = [r.random() for _ in range(16)]
    return lambda x, y: shade(PAPER, .42 + .30 * (n(x, y) - .5) + .28 * (row[(y + (1 if n(x, 3) > .55 else 0)) % 16] - .5) - (.22 if row[y] > .82 and (x * 7 + y * 3) % 11 > 2 else 0))
def rocky(pal, seed): n, n2 = noise(seed), noise(seed + 9, 2); return lambda x, y: shade(pal, .15 + .45 * n(x, y) + .35 * n2(x, y))
def bricks(pal, seed):
    r = random.Random(seed); tone = {(a, b): r.random() * .25 for a in range(5) for b in range(4)}
    n2 = noise(seed + 5, 2)
    def f(x, y):
        b = y // 4; q = (x + (4 if b % 2 else 0)) % 16
        if y % 4 == 3 or q % 8 == 7: return shade(pal, .08)
        return shade(pal, .42 + tone[(q // 8, b)] + (.16 if y % 4 == 0 else 0) + .18 * (n2(x, y) - .5))
    return f
def carved(pal, seed, glow): # moldura com um simbolo
    base = rocky(pal, seed); s = {(5,4),(6,4),(7,4),(8,4),(9,4),(10,4),(5,5),(10,5),(10,6),(9,7),(8,8),(7,8),(6,9),(5,10),(5,11),(6,11),(7,11),(8,11),(9,11),(10,11),(10,10)}
    def f(x, y):
        e = min(x, y, 15 - x, 15 - y)
        if e == 0: return shade(pal, .75)
        if e == 1: return shade(pal, .12)
        if glow is not None and (x, y) in s: return rgb(glow)
        return base(x, y)
    return f
def ore(base, pal, seed, spots):
    r = random.Random(seed); im = tile(base)
    for (cx, cy) in spots:
        for (dx, dy, t) in ((0,0,.95),(1,0,.7),(0,1,.6),(-1,0,.75),(0,-1,.85),(1,1,.35),(-1,1,.4),(1,-1,.6)):
            if abs(dx) + abs(dy) == 2 and r.random() < .35: continue
            x, y = (cx + dx) % 16, (cy + dy) % 16; im.putpixel((x, y), shade(pal, t) + (255,))
        for (dx, dy) in ((2,0),(0,2),(-2,1),(1,2)):
            x, y = (cx + dx) % 16, (cy + dy) % 16; p = im.getpixel((x, y)); im.putpixel((x, y), mix(p[:3], (0, 0, 0), .35) + (255,))
    return im
def metal(pal, seed):
    n = noise(seed)
    def f(x, y):
        e = min(x, y, 15 - x, 15 - y)
        if x == 0 or y == 0: return shade(pal[:5], .95)
        if x == 15 or y == 15: return shade(pal[:5], .12)
        if (x, y) in ((3,3),(12,3),(3,12),(12,12)): return pal[5]
        return shade(pal[:5], .72 - .35 * (x + y) / 30 + .16 * (n(x, y) - .5) + (.12 if (x - y) % 7 == 0 else 0))
    return f
def gemblock(pal, seed):
    r = random.Random(seed); pts = [(r.random() * 16, r.random() * 16, r.random()) for _ in range(9)]
    def f(x, y):
        d = sorted((min(abs(x - a), 16 - abs(x - a)) ** 2 + min(abs(y - b), 16 - abs(y - b)) ** 2, t) for a, b, t in pts)
        return shade(pal[:5], .2 + .6 * d[0][1] + (.35 if d[1][0] - d[0][0] < 3.5 else 0))
    return f

RUNES = ['fogo', 'gelo', 'raio', 'vento', 'terra', 'luz', 'sombra', 'arcano', 'metal', 'sangue']
RCOL = [0xFF6A14, 0x4FC3FF, 0x6C8CFF, 0x5FE0B4, 0xC08A4E, 0xFFCB4F, 0x9A55F6, 0xE43FCB, 0xA9C3DE, 0xF0304A]
def rpts(i):
    c, s = math.cos, math.sin
    return [[(.5,.12),(.88,.84),(.12,.84),(.5,.12)], [(.12,.78),(.5,.18),(.88,.78)], [(.66,.08),(.28,.54),(.72,.46),(.34,.92)], [(.12,.8),(.88,.2)], [(.17,.17),(.83,.17),(.83,.83),(.17,.83),(.17,.17)],
        [(.5+.36*c(a/14*2*math.pi),.5+.36*s(a/14*2*math.pi)) for a in range(15)], [(.5+.042*k*c(k*.72),.5+.042*k*s(k*.72)) for k in range(11)], [(.5+.4*s(a/18*2*math.pi),.5+.26*s(a/9*2*math.pi)) for a in range(19)],
        [(.16,.1)] + [(.5-.34*c(a/9*math.pi),.52+.36*s(a/9*math.pi)) for a in range(10)] + [(.84,.1)], [(.5+.44*s(a*4/5*math.pi),.53-.44*c(a*4/5*math.pi)) for a in range(6)]][i]
def engraved(base, i, on, size=32, k=.72):
    from PIL import ImageDraw, ImageFilter
    im = tile(base).resize((size, size), Image.NEAREST).convert('RGB'); L = Image.new('RGB', (size * 4,) * 2); d = ImageDraw.Draw(L); q = size * 4
    p = [((a - .5) * k * q + q / 2, (b - .5) * k * q + q / 2) for a, b in rpts(i)]
    c = rgb(RCOL[i]); c = c if on else mix(c, (30, 24, 44), .55)
    d.line(p, fill=c, width=int(q * .075), joint='curve'); glow = L.filter(ImageFilter.GaussianBlur(q * .06)).resize((size, size), Image.LANCZOS); L = L.resize((size, size), Image.LANCZOS)
    a, b, g = im.load(), L.load(), glow.load()
    for x in range(size):
        for y in range(size): a[x, y] = tuple(min(255, int(a[x, y][n] * (.95 if on else .8) + b[x, y][n] * (1.1 if on else .8) + g[x, y][n] * (.9 if on else .15))) for n in range(3))
    return im

def textures():
    for g, p in GEAR.items():
        for t, txt in TOOL.items(): save(sprite(txt, p, STICK[g]), f'item/{g}_{t}')
        save(armor_layer(p, False, 5), f'models/armor/{g}_layer_1'); save(armor_layer(p, True, 6), f'models/armor/{g}_layer_2')
    # materiais
    GEM = '''
................
.......oo.......
......oddo......
.....oddcco.....
....oddcccbo....
....odccxcbo....
...odccxxcbbo...
...odccxccbbo...
...occcxcbbao...
...occcccbbao...
....occcbbao....
....obccbbao....
.....obbbao.....
......obao......
.......oo.......
................'''
    DUSTY = '''
................
................
................
................
.......d........
.....o.co.x.....
....obcdcbo.....
...obcxccdbo....
..oobcccbccbo...
..obcdcbbcxbbo..
.obbccxccbccbao.
.oabbcccdccbbao.
..oaabbbbbbaao..
...oooooooooo...
................
................'''
    RAW = '''
................
................
.....oooo.......
....ocddcoo.....
...ocdccbbco....
..ocdccbbxcbo...
..odcbbccbbbo...
.ocxbbcdcbbaao..
.obbbccccbxbao..
.oabbbccbbbbao..
..oabxbbbbaao...
..ooabbbaaoo....
....ooooooo.....
................
................
................'''
    INGOT = '''
................
................
................
................
.......oooooo...
.....ooddddcco..
...ooddddcccbbo.
..oddddcccbbbao.
.occccccbbbbaao.
.obxbbbbbbbaaao.
.oabbbbbxbaaao..
.oaaabbbbaaoo...
..oooaaaoo......
.....ooo........
................
................'''
    SHARD = '''
................
..........oo....
.........odco...
........odcbo...
...oo..odcbo....
..odco.ocxbo....
..ocbboocbbo....
...obxbobbao....
...oabbooao.....
....oabo.o..oo..
.....oo....oxbo.
...........obao.
......oo....oo..
.....ocbo.......
......oo........
................'''
    save(sprite(GEM, GEAR['runita'], []), 'item/runita'); save(sprite(DUSTY, GEAR['runita'], []), 'item/po_runita'); save(sprite(RAW, GEAR['estelita'], []), 'item/estelita_bruta')
    save(sprite(INGOT, GEAR['estelita'], []), 'item/estelita_lingote'); save(sprite(RAW, GEAR['nulita'], []), 'item/nulita_fragmento'); save(sprite(INGOT, GEAR['nulita'], []), 'item/nulita_lingote')
    save(sprite(SHARD, ramp(0x3A0A2A, 0x8A1E5A, 0xE0409A, 0xFF9AD8, 0xFFF0FA, 0xFFE070), []), 'item/fragmento_instavel')
    save(grid('''
................
................
....oooooo......
..oorrrrrroo....
.orrRRRRrrrro...
.orRRrrrRRrro...
orrRrwwwwrRrdo..
orRrrwrrrrrRdo..
orRrrwwwrrrRdo..
orRrrrrrwrrRdo..
orrRrwwwrrRrdo..
.orRRrrrRRrdo...
.orrrRRRrrddo...
..oorrrrdddoo...
....oooooo.oo...
................''', dict(o=0x3A060E, r=0xB81E30, R=0xE0485A, w=0xFFD8A0, d=0x7A1020)), 'item/lacre')
    save(grid('''
................
......kkk.......
......kKk.......
......ooo.......
......gwo.......
.....ogwgo......
....og..ggo.....
...oppPPppgo....
...opPPlPppo....
...oPlPPPPpo....
...opPPPlPpo....
...opPPPPPdo....
...oppPPPddo....
....oppdddo.....
.....ooooo......
................''', dict(k=0x5A3A1E, K=0x8A6034, o=0x2A2340, g=0xBFD0E8, w=0xFFFFFF, p=0x4A2CA0, P=0x7A4CE8, l=0xD8C0FF, d=0x2A1660)), 'item/frasco_tinta')
    save(grid('''
.............oo.
...........oowwo
..........owwPwo
.........owwPwo.
........owPPwwo.
.......owwPwwo..
......owwPwwo...
......owPwwo....
.....owwPwwo....
.....owPwwo.....
....owPwoo......
....oPwo........
...ogoo.........
..ogo...........
.oio............
.ii.............''', dict(o=0x3A2A5A, w=0xF4EEFF, P=0xB08CFF, g=0xE8C27A, i=0x7A3CF0)), 'item/pena_margem')
    # reliquias: medalhao com a runa
    from PIL import ImageDraw
    for i, n in enumerate(RUNES):
        im = Image.new('RGBA', (128, 128), (0, 0, 0, 0)); d = ImageDraw.Draw(im); c = rgb(RCOL[i])
        d.ellipse((10, 14, 118, 122), fill=(30, 20, 46, 255), outline=rgb(0xE8C27A) + (255,), width=11); d.ellipse((24, 28, 104, 108), outline=mix(c, (0, 0, 0), .45) + (255,), width=5)
        d.ellipse((52, 0, 76, 24), outline=rgb(0xE8C27A) + (255,), width=8)
        d.line([(64 + (a - .5) * 62, 68 + (b - .5) * 62) for a, b in rpts(i)], fill=mix(c, (255, 255, 255), .25) + (255,), width=10, joint='curve'); save(im.resize((32, 32), Image.LANCZOS), f'item/reliquia_{n}')
    # blocos
    sp = [(3, 4), (10, 2), (12, 9), (5, 11), (8, 7)]
    save(ore(rocky(STONE, 11), GEAR['runita'][:5], 1, sp), 'block/runita_minerio'); save(ore(rocky(DEEP, 12), GEAR['runita'][:5], 1, sp), 'block/runita_minerio_ardosia')
    save(ore(shale(), GEAR['estelita'][:5], 2, [(4, 3), (11, 5), (6, 10), (13, 12)]), 'block/estelita_minerio'); save(ore(rocky(INK, 14), ramp(0x4A0A24, 0xA01440, 0xE01A48, 0xFF6A8A, 0xFFE0E8), 3, [(5, 5), (11, 10), (4, 12)]), 'block/nulita_minerio')
    save(tile(gemblock(GEAR['runita'], 4)), 'block/runita_bloco'); save(tile(metal(GEAR['estelita'], 5)), 'block/estelita_bloco'); save(tile(metal(GEAR['nulita'], 6)), 'block/nulita_bloco')
    save(tile(shale()), 'block/folhelho'); save(tile(bricks(PAPER, 7)), 'block/folhelho_tijolos'); save(tile(carved(PAPER, 8, 0x7A4CE8)), 'block/folhelho_entalhado')
    save(tile(rocky(INK, 21)), 'block/tinta_seca'); save(tile(bricks(INK, 22)), 'block/tinta_seca_tijolos')
    # relvas: topo rabiscado, lado com franja
    DRAFT = ramp(0xB8B088, 0xD8D0A8, 0xECE6C8, 0xF8F4E2, 0xFFFFFF); IG = ramp(0x241648, 0x3A2478, 0x5434A8, 0x7A52D8, 0xB090FF); BL = ramp(0xC4C0CC, 0xD8D4DE, 0xE8E6EC, 0xF4F2F8, 0xFFFFFF)
    for name, pal, seed, pen in (('relva_rascunho', DRAFT, 31, 0x8A7CB8), ('relva_tinta', IG, 32, 0xE0C8FF), ('po_apagado', BL, 33, 0xD0B8C8)):
        n, n2, r = noise(seed), noise(seed + 3, 2), random.Random(seed); s = set()
        for _ in range(3): # rabiscos
            x, y = r.randrange(16), r.randrange(16)
            for _ in range(7): s.add((x % 16, y % 16)); x += r.choice((1, 1, 0)); y += r.choice((-1, 0, 1))
        top = lambda x, y: mix(shade(pal, .25 + .35 * n(x, y) + .3 * n2(x, y)), rgb(pen), .55 if (x, y) in s and name != 'po_apagado' else .25 if (x, y) in s else 0)
        save(tile(top), f'block/{name}'); base = shale(); fr = [2 + r.randrange(4) for _ in range(16)]
        save(tile(lambda x, y: top(x, y) if y < fr[x] else mix(base(x, y), (0, 0, 0), .25 if y == fr[x] else 0)), f'block/{name}_lado')
    BARK = ramp(0x120C22, 0x1E1436, 0x2E2050, 0x44307A, 0x6A4CB0); WOOD = ramp(0x3A2A5E, 0x54408A, 0x6E56AC, 0x8A70C8, 0xA890E0)
    rb = random.Random(41); col = [rb.random() for _ in range(16)]; nb = noise(42, 2)
    save(tile(lambda x, y: shade(BARK, .15 + .5 * col[(x + (1 if nb(x, y) > .7 else 0)) % 16] + .3 * nb(x, y)) if not (x in (5, 11) and (y * 3 + x) % 7 < 2) else rgb(0xB090FF)), 'block/tronco_tinta')
    save(tile(lambda x, y: shade(BARK, .5) if min(x, y, 15 - x, 15 - y) == 0 else shade(WOOD, .25 + .5 * (int(max(abs(x - 7.5), abs(y - 7.5))) % 2) + .2 * nb(x, y))), 'block/tronco_tinta_topo')
    save(tile(lambda x, y: shade(WOOD, .05) if y % 4 == 3 else shade(WOOD, .45 + .28 * nb(x // 2, y) + (.12 if y % 4 == 0 else 0) - (.3 if x == (3 if y // 4 % 2 else 11) else 0))), 'block/tabuas_tinta')
    LV = ramp(0x3A1A68, 0x5C2C9A, 0x8240C0, 0xAC60E0, 0xE0A0FF); im = new(); nl = noise(51, 2); rl = random.Random(52)
    for x in range(16):
        for y in range(16):
            if rl.random() < .90: im.putpixel((x, y), shade(LV, .22 + .45 * nl(x, y) + rl.random() * .18) + (255,))
    save(im, 'block/folhas_tinta')
    im = new(); rg = random.Random(61) # capim: rabiscos em pe
    for k in range(6):
        x = 2 + k * 2.4; b = rg.uniform(-.25, .25); h = rg.randrange(7, 14)
        for y in range(h): xx = int(x + b * y + math.sin(y * .9 + k) * .9) % 16; im.putpixel((xx, 15 - y), shade(ramp(0x4A3C78, 0x7A68B0, 0xB8A8E8), y / h) + (255,))
    save(im, 'block/capim_rabisco')
    save(grid('''
................
................
.......oooo.....
......ovVVvo....
......oVwVVo....
......oVVVvo....
.......oVVvo....
........oVo.....
.......oVo......
......soo.......
.......s........
.......s..s.....
....s..s.s......
.....s.ss.......
......ss........
.......s........''', dict(o=0x4A0A3A, v=0xB02890, V=0xF060C8, w=0xFFF0C0, s=0x5A4890)), 'block/flor_virgula')
    save(grid('''
................
.....ll.........
....lLLl.ll.....
....lLwLlLLl....
.....lLLlLwl....
..ll..ll.ll.....
.lLLl..s........
.lwLl.ss..ll....
..lls.s..lLLl...
.....ss.slLwl...
......sss.ll....
......ss........
......s.........
.....ss.........
.....s..........
.....s..........''', dict(l=0x54208E, L=0xA050E0, w=0xF4B8FF, s=0x3A2478)), 'block/muda_tinta')
    n = noise(71)
    save(tile(lambda x, y: rgb(0x3A2A5A) if min(x, y, 15 - x, 15 - y) == 0 else shade(ramp(0x5AA8F0, 0x9AD8FF, 0xE8FAFF), .95 - .09 * math.hypot(x - 7.5, y - 7.5) + .2 * n(x, y))), 'block/lampada_runica')
    # mesa: tampo com circulo, lado com moldura
    def tabletop(x, y):
        d = math.hypot(x - 7.5, y - 7.5)
        if min(x, y, 15 - x, 15 - y) == 0: return rgb(0xE8C27A)
        if 4.6 < d < 5.8 or d < 1.2: return rgb(0x8CC4FF)
        if (x in (7, 8) or y in (7, 8)) and d < 4.6: return rgb(0x5A7CE8)
        return shade(INK, .3 + .3 * n(x, y))
    save(tile(tabletop), 'block/mesa_gravacao_topo'); lado = bricks(INK, 73)
    save(tile(lambda x, y: rgb(0xE8C27A) if y in (3, 4) and x % 5 != 2 else rgb(0x8CC4FF) if 8 <= y <= 12 and abs(x - 7.5) + abs(y - 10) < 2.6 else lado(x, y)), 'block/mesa_gravacao_lado')
    # brasa: pedestal e fogo dentro, tres estados
    for i, pal in enumerate((ramp(0x3A1E10, 0x7A3A18, 0xC86A28, 0xFFB84A, 0xFFF0C0), ramp(0x4A0A0A, 0xA01E18, 0xF04A28, 0xFFA03A, 0xFFF6D0), ramp(0x4A3A10, 0xA07A20, 0xF0C040, 0xFFE88A, 0xFFFFF0))):
        n3 = noise(80 + i, 2); save(tile(lambda x, y: shade(pal, .25 + .65 * n3(x, y) - .04 * abs(x - 7.5) + (.25 if (x + y * 2) % 9 == 0 else 0))), f'block/brasa_{i}')
    # ancora
    na = noise(91, 2)
    for on in (0, 1): save(tile(lambda x, y: rgb(0xE8C27A) if min(x, y, 15 - x, 15 - y) == 1 else rgb(0xB48CFF if on else 0x6A4CB0) if abs(abs(x - 7.5) - abs(y - 7.5)) < 1 and max(abs(x - 7.5), abs(y - 7.5)) < 5 else shade(INK, .15 + .5 * na(x, y))), f'block/ancora_{on}')
    base = carved(ramp(0x4A4458, 0x5E5870, 0x78708C, 0x908AA4, 0xB0AAC0), 95, None)
    for i, nme in enumerate(RUNES):
        for on in (0, 1): save(engraved(base, i, on), f'block/pedestal_{nme}_{on}')
    # altares novos no mesmo estilo dos antigos
    dark = lambda s: (lambda x, y, r=noise(s, 2): tuple(int(v * (34 + 16 * r(x, y) + (12 if min(x, y, 15 - x, 15 - y) == 0 else 0))) for v in (1, .92, 1.15)))
    save(engraved(dark(9), 8, 1, 32, .74), 'block/altar_metal_lado'); save(engraved(dark(9), 8, 1, 32, .74), 'block/altar_metal_topo'); save(engraved(dark(10), 9, 1, 32, .8), 'block/altar_sangue_lado'); save(engraved(dark(10), 9, 1, 32, .8), 'block/altar_sangue_topo')
    for nme, a, b in (('escriba', 0xE8C27A, 0x4B3AA8), ('revisor', 0xF6F0E4, 0xE01A34)):
        dk = dark(12); f = lambda x, y: rgb(b) if abs((15 - x) - y) < 1.2 and 2 < x < 13 else rgb(a) if 4 <= y <= 11 and y % 3 == 1 and 3 < x < 12 else dk(x, y)
        save(tile(f), f'block/altar_{nme}_lado'); save(tile(f), f'block/altar_{nme}_topo')
    creatures()

def creatures():
    def fill(im, u, v, w, h, d, f): # faces de uma caixa: f(face, x, y, fw, fh)
        for n, (x0, y0, fw, fh) in {'cima': (u + d, v, w, d), 'baixo': (u + d + w, v, w, d), 'dir': (u, v + d, d, h), 'frente': (u + d, v + d, w, h), 'esq': (u + d + w, v + d, d, h), 'tras': (u + 2 * d + w, v + d, w, h)}.items():
            for x in range(fw):
                for y in range(fh):
                    c = f(n, x, y, fw, fh)
                    if c and x0 + x < im.width and y0 + y < im.height: im.putpixel((x0 + x, y0 + y), c + (255,))
    # borrao
    im, ey = new(64, 64), new(64, 64); r = random.Random(3); INKY = ramp(0x07050E, 0x120C22, 0x1E1636, 0x32265A, 0x6A56B0)
    ink = lambda s: (lambda n, x, y, fw, fh, q=noise(s, 4), z=noise(s + 1, 2): shade(INKY, .15 + .45 * q(x % 16, y % 16) + .25 * z(x % 16, y % 16) + (.3 if n == 'cima' else 0) - .12 * y / fh))
    for a in ((0, 0, 14, 12, 14), (0, 26, 10, 4, 10), (40, 26, 4, 3, 4), (0, 42, 3, 9, 4), (16, 42, 3, 9, 4)): fill(im, *a, ink(a[0] + a[1] + 1))
    face = '''
..............
..WW......WW..
.WWWW....WWWW.
.WWkW....WkWW.
..WW......WW..
..............
.M.M.M..M.M.M.
.MMMMMMMMMMMM.
..MtMMtMMtMM..
...MMMMMMMM...
..............
..............'''.strip('\n').split('\n')
    for y, l in enumerate(face):
        for x, c in enumerate(l):
            p = (14 + x, 14 + y)
            if c == 'W': im.putpixel(p, (240, 232, 255, 255)); ey.putpixel(p, (200, 170, 255, 255))
            if c == 'k': im.putpixel(p, (10, 6, 20, 255))
            if c == 'M': im.putpixel(p, (122, 60, 240, 255)); ey.putpixel(p, (90, 40, 190, 255))
            if c == 't': im.putpixel(p, (255, 255, 255, 255)); ey.putpixel(p, (220, 210, 255, 255))
    save(im, 'entity/borrao'); save(ey, 'entity/borrao_olhos')
    # traca
    im, ey = new(64, 32), new(64, 32); n = noise(7, 2)
    fill(im, 0, 0, 3, 3, 9, lambda f, x, y, w, h: shade(PAPER, .2 + .4 * n(x, y) + (.3 if x % 3 == 0 else 0))); fill(im, 24, 0, 4, 4, 3, lambda f, x, y, w, h: shade(PAPER, .5 + .3 * n(x, y)))
    for x in (0, 3):
        for y in (1, 2): im.putpixel((27 + x, 3 + y), (150, 90, 255, 255)); ey.putpixel((27 + x, 3 + y), (170, 110, 255, 255))
    for y in range(3): im.putpixel((38 + y, 3 + (2 - y)), (90, 74, 60, 255))
    for x in range(12): # asa: textura em (12,14) por causa da profundidade 12
        for y in range(12):
            q = 11 - x; d = math.hypot(q / 12, (y - 5) / 7)
            if d < 1.02 - .12 * (y % 3 == 0):
                c = shade(PAPER, .75 - .4 * d + .2 * n(x, y)); c = mix(c, rgb(0x5A3CA0), .7) if .32 < math.hypot((q - 7) / 3.2, (y - 4) / 3.2) < 1 else c; c = mix(c, rgb(0x5A4890), .4) if y % 4 == 1 and q > 1 else c
                im.putpixel((12 + x, 14 + y), c + (255,)); im.putpixel((24 + x, 14 + y), c + (255,))
    save(im, 'entity/traca'); save(ey, 'entity/traca_olhos')
    # copista
    im, ey = new(64, 64), new(64, 64); ROBE = ramp(0x120E22, 0x221A3E, 0x32285A, 0x46397A, 0x6A5AA8); GOLD = rgb(0xE8C27A); n = noise(9, 2)
    robe = lambda f, x, y, w, h: GOLD if y == h - 2 and f not in ('cima', 'baixo') else shade(ROBE, .2 + .35 * n(x, y) + (.25 if x % 4 == 0 else 0) - .15 * y / h)
    fill(im, 0, 34, 10, 14, 7, robe); fill(im, 34, 0, 8, 12, 5, lambda f, x, y, w, h: GOLD if f == 'frente' and x in (3, 4) else shade(ROBE, .3 + .4 * n(x, y))); fill(im, 36, 34, 3, 11, 4, robe); fill(im, 50, 34, 3, 11, 4, robe)
    fill(im, 0, 0, 8, 8, 8, lambda f, x, y, w, h: shade(ramp(0x0A0814, 0x1A1430, 0x2A2248), .3 + .4 * n(x, y))) # rosto de tinta
    fill(im, 0, 17, 8, 8, 8, lambda f, x, y, w, h: None if f == 'baixo' or f == 'frente' and 1 <= x <= 6 and y >= 2 else GOLD if f == 'frente' else shade(ROBE, .35 + .4 * n(x, y) + (.2 if f == 'cima' else 0)))
    for x in (1, 2, 5, 6):
        for y in (3, 4): im.putpixel((8 + x, 8 + y), (255, 224, 140, 255)); ey.putpixel((8 + x, 8 + y), (255, 214, 120, 255))
    fill(im, 34, 18, 2, 2, 4, lambda f, x, y, w, h: shade(PAPER, .5 + .3 * n(x, y))); fill(im, 48, 18, 1, 12, 3, lambda f, x, y, w, h: (30, 20, 60) if y > 10 else (244, 238, 255) if (x + y) % 4 else (176, 140, 255))
    fill(im, 0, 56, 8, 2, 6, lambda f, x, y, w, h: ((246, 240, 224) if y % 2 or x in (0, 3, 4, 7) else (120, 104, 160)) if f == 'cima' else (90, 40, 60))
    save(im, 'entity/copista'); save(ey, 'entity/copista_olhos')
    # tsuru
    im = new(64, 32); n = noise(13, 2); pap = lambda f, x, y, w, h: shade(ramp(0xC8C0AC, 0xE8E2D2, 0xF8F6EE, 0xFFFFFF), .3 + .5 * n(x, y) + (.2 if f == 'cima' else 0) - (.35 if (x + y) % 5 == 0 else 0))
    fill(im, 0, 0, 4, 4, 7, pap); fill(im, 22, 0, 1, 8, 2, pap); fill(im, 28, 0, 1, 1, 3, lambda *a: (224, 64, 90)); fill(im, 22, 10, 1, 7, 2, pap)
    for x in range(11):
        for y in range(9):
            q = 10 - x
            if y < 9 - q * .72:
                c = shade(ramp(0xD0C8B4, 0xF0ECE0, 0xFFFFFF), .4 + .5 * n(x, y) - (.3 if abs(y - (9 - q * .72) / 2) < .6 else 0)); c = (224, 64, 90) if q > 8 else c
                im.putpixel((9 + x, 20 + y), c + (255,)); im.putpixel((20 + x, 20 + y), c + (255,))
    save(im, 'entity/dobradura')

# ---- modelos e estados ----
CUBES = ['runita_minerio', 'runita_minerio_ardosia', 'estelita_minerio', 'nulita_minerio', 'runita_bloco', 'estelita_bloco', 'nulita_bloco', 'folhelho', 'folhelho_tijolos', 'folhelho_entalhado', 'tinta_seca', 'tinta_seca_tijolos', 'tabuas_tinta', 'folhas_tinta', 'lampada_runica']
FLAT = ['runita', 'po_runita', 'estelita_bruta', 'estelita_lingote', 'nulita_fragmento', 'nulita_lingote', 'fragmento_instavel', 'lacre', 'frasco_tinta', 'pena_margem'] + ['reliquia_' + r for r in RUNES]
HAND = [f'{g}_{t}' for g in GEAR for t in ('espada', 'picareta', 'machado', 'pa', 'enxada')]
WEAR = [f'{g}_{t}' for g in GEAR for t in ('capacete', 'peitoral', 'calca', 'bota')]
def models():
    b = lambda n, o: j(A + f'models/block/{n}.json', o); st = lambda n, o: j(A + f'blockstates/{n}.json', o); it = lambda n, o: j(A + f'models/item/{n}.json', o); T = lambda n: G + 'block/' + n
    for n in CUBES:
        b(n, {'parent': 'minecraft:block/leaves' if n == 'folhas_tinta' else 'minecraft:block/cube_all', **({'render_type': 'minecraft:cutout_mipped'} if n == 'folhas_tinta' else {}), 'textures': {'all': T(n)}}); st(n, {'variants': {'': {'model': T(n)}}}); it(n, {'parent': T(n)})
    for n in ('relva_rascunho', 'relva_tinta', 'po_apagado'):
        b(n, {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': T(n), 'side': T(n + '_lado'), 'bottom': T('folhelho')}}); st(n, {'variants': {'': [{'model': T(n), 'y': y} for y in (0, 90, 180, 270)]}}); it(n, {'parent': T(n)})
    b('tronco_tinta', {'parent': 'minecraft:block/cube_column', 'textures': {'side': T('tronco_tinta'), 'end': T('tronco_tinta_topo')}}); it('tronco_tinta', {'parent': T('tronco_tinta')})
    st('tronco_tinta', {'variants': {'axis=y': {'model': T('tronco_tinta')}, 'axis=x': {'model': T('tronco_tinta'), 'x': 90, 'y': 90}, 'axis=z': {'model': T('tronco_tinta'), 'x': 90}}})
    for n in ('capim_rabisco', 'flor_virgula', 'muda_tinta'):
        b(n, {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': T(n)}}); st(n, {'variants': {('stage=0' if n == 'muda_tinta' else ''): {'model': T(n)}, **({'stage=1': {'model': T(n)}} if n == 'muda_tinta' else {})}}); it(n, {'parent': 'minecraft:item/generated', 'textures': {'layer0': T(n)}})
    # escadas, lajes e muro
    for name, tex in (('folhelho_tijolos_escada', 'folhelho_tijolos'), ('tinta_seca_escada', 'tinta_seca_tijolos')):
        x = {'bottom': T(tex), 'top': T(tex), 'side': T(tex)}
        b(name, {'parent': 'minecraft:block/stairs', 'textures': x}); b(name + '_dentro', {'parent': 'minecraft:block/inner_stairs', 'textures': x}); b(name + '_fora', {'parent': 'minecraft:block/outer_stairs', 'textures': x}); it(name, {'parent': T(name)}); v = {}
        for f, fy in (('east', 0), ('south', 90), ('west', 180), ('north', 270)):
            for h in ('bottom', 'top'):
                for s in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                    y = fy + (0 if s == 'straight' else -90 if s.endswith('left') and h == 'bottom' else 90 if s.endswith('right') and h == 'top' else 0)
                    m = {'model': T(name + ('' if s == 'straight' else '_dentro' if 'inner' in s else '_fora'))}
                    if h == 'top': m['x'] = 180
                    if y % 360: m['y'] = y % 360
                    if len(m) > 1: m['uvlock'] = True
                    v[f'facing={f},half={h},shape={s}'] = m
        st(name, {'variants': v})
    for name, tex in (('folhelho_tijolos_laje', 'folhelho_tijolos'), ('tinta_seca_laje', 'tinta_seca_tijolos')):
        x = {'bottom': T(tex), 'top': T(tex), 'side': T(tex)}; b(name, {'parent': 'minecraft:block/slab', 'textures': x}); b(name + '_cima', {'parent': 'minecraft:block/slab_top', 'textures': x}); it(name, {'parent': T(name)})
        st(name, {'variants': {'type=bottom': {'model': T(name)}, 'type=top': {'model': T(name + '_cima')}, 'type=double': {'model': T(tex)}}})
    n, w = 'folhelho_tijolos_muro', {'wall': T('folhelho_tijolos')}
    b(n + '_poste', {'parent': 'minecraft:block/template_wall_post', 'textures': w}); b(n + '_lado', {'parent': 'minecraft:block/template_wall_side', 'textures': w}); b(n + '_alto', {'parent': 'minecraft:block/template_wall_side_tall', 'textures': w}); b(n + '_item', {'parent': 'minecraft:block/wall_inventory', 'textures': w}); it(n, {'parent': T(n + '_item')})
    st(n, {'multipart': [{'when': {'up': 'true'}, 'apply': {'model': T(n + '_poste')}}] + [{'when': {f: k}, 'apply': {'model': T(n + s), 'uvlock': True, **({'y': y} if y else {})}} for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)) for k, s in (('low', '_lado'), ('tall', '_alto'))]})
    allf = ('north', 'south', 'east', 'west', 'up', 'down')
    # mesa: pes, corpo, tampo e um cristal boiando
    top, side = '#t', '#s'
    box = lambda a, c, fs: {'from': a, 'to': c, 'faces': {f: {'texture': fs(f)} for f in allf}}
    b('mesa_gravacao', {'parent': 'block/block', 'textures': {'particle': T('tinta_seca'), 't': T('mesa_gravacao_topo'), 's': T('mesa_gravacao_lado'), 'g': T('runita_bloco'), 'b': T('tinta_seca')}, 'elements': [box([1, 0, 1], [15, 2, 15], lambda f: '#b'), box([3, 2, 3], [13, 9, 13], lambda f: side), box([0, 9, 0], [16, 12, 16], lambda f: top if f == 'up' else side),
        {**box([6.5, 13, 6.5], [9.5, 16, 9.5], lambda f: '#g'), 'rotation': {'origin': [8, 14.5, 8], 'axis': 'y', 'angle': 45}, 'shade': False}, box([12, 12, 2], [14, 15, 4], lambda f: '#b')]})
    st('mesa_gravacao', {'variants': {f'facing={f}': {'model': T('mesa_gravacao'), **({'y': y} if y else {})} for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}}); it('mesa_gravacao', {'parent': T('mesa_gravacao')})
    for i in range(3):
        b(f'brasa_viva_{i}', {'parent': 'block/block', 'textures': {'particle': T(f'brasa_{i}'), 'f': T(f'brasa_{i}'), 'b': T('tinta_seca_tijolos'), 'g': 'minecraft:block/gold_block'}, 'elements': [box([2, 0, 2], [14, 3, 14], lambda f: '#b'), box([1, 3, 1], [15, 5, 15], lambda f: '#g'),
            {**box([4, 5, 4], [12, 15, 12], lambda f: '#f'), 'shade': False}, *[box([x, 5, z], [x + 2, 13, z + 2], lambda f: '#b') for x in (2, 12) for z in (2, 12)], box([2, 13, 2], [14, 14, 14], lambda f: '#f')]})
    st('brasa_viva', {'variants': {f'estado={i}': {'model': T(f'brasa_viva_{i}')} for i in range(3)}}); it('brasa_viva', {'parent': T('brasa_viva_0')})
    for i, r in enumerate(RUNES):
        for on in (0, 1): b(f'pedestal_{r}_{on}', {'parent': 'block/block', 'textures': {'particle': T('folhelho'), 'r': T(f'pedestal_{r}_{on}'), 'b': T('folhelho_tijolos')}, 'elements': [box([2, 0, 2], [14, 3, 14], lambda f: '#b'), box([4, 3, 4], [12, 6, 12], lambda f: '#b'), {'from': [2, 6, 2], 'to': [14, 16, 14], 'faces': {f: {'uv': [0, 0, 16, 16], 'texture': '#r'} for f in allf}}]})
    st('pedestal', {'variants': {f'aceso={"true" if on else "false"},runa={i}': {'model': T(f'pedestal_{r}_{on}')} for i, r in enumerate(RUNES) for on in (0, 1)}}); it('pedestal', {'parent': T('pedestal_fogo_1')})
    for on in (0, 1): b(f'ancora_{on}', {'parent': 'minecraft:block/cube_all', 'textures': {'all': T(f'ancora_{on}')}})
    st('ancora', {'variants': {f'ativa={"true" if on else "false"}': {'model': T(f'ancora_{on}')} for on in (0, 1)}}); it('ancora', {'parent': T('ancora_0')})
    AL = ['fogo', 'gelo', 'raio', 'vento', 'terra', 'luz', 'sombra', 'arcano', 'nulo', 'metal', 'sangue', 'escriba', 'revisor']; mold = json.load(open(A + 'models/block/altar_fogo.json'))
    for n in AL[9:]: b(f'altar_{n}', {**mold, 'textures': {'particle': T(f'altar_{n}_lado'), 's': T(f'altar_{n}_lado'), 't': T(f'altar_{n}_topo')}})
    st('altar', {'variants': {f'runa={i}': {'model': T(f'altar_{n}')} for i, n in enumerate(AL)}})
    for n in FLAT + WEAR: it(n, {'parent': 'minecraft:item/generated', 'textures': {'layer0': G + 'item/' + n}})
    for n in HAND: it(n, {'parent': 'minecraft:item/handheld', 'textures': {'layer0': G + 'item/' + n}})
    for n in ('borrao', 'traca', 'copista', 'dobradura'): it('ovo_' + n, {'parent': 'minecraft:item/template_spawn_egg'})

# ---- nomes ----
def names():
    P = {'runita': 'de Runita', 'estelita': 'de Estelita', 'nulita': 'de Nulita'}; K = {'espada': 'Espada', 'picareta': 'Picareta', 'machado': 'Machado', 'pa': 'Pá', 'enxada': 'Enxada', 'capacete': 'Capacete', 'peitoral': 'Peitoral', 'calca': 'Calça', 'bota': 'Botas'}
    RN = ['do Fogo', 'do Gelo', 'do Raio', 'do Vento', 'da Terra', 'da Luz', 'da Sombra', 'Arcana', 'do Metal', 'do Sangue']
    I = {'runita': 'Runita', 'po_runita': 'Pó de Runita', 'estelita_bruta': 'Estelita Bruta', 'estelita_lingote': 'Lingote de Estelita', 'nulita_fragmento': 'Fragmento de Nulita', 'nulita_lingote': 'Lingote de Nulita', 'fragmento_instavel': 'Fragmento Instável', 'lacre': 'Lacre', 'frasco_tinta': 'Frasco de Tinta', 'pena_margem': 'Pena da Margem',
         'ovo_borrao': 'Ovo Gerador de Borrão', 'ovo_traca': 'Ovo Gerador de Traça', 'ovo_copista': 'Ovo Gerador de Copista', 'ovo_dobradura': 'Ovo Gerador de Dobradura', **{f'{g}_{t}': f'{K[t]} {P[g]}' for g in GEAR for t in TOOL}, **{'reliquia_' + r: 'Relíquia ' + RN[i] for i, r in enumerate(RUNES)}}
    B = {'mesa_gravacao': 'Mesa de Gravação', 'runita_minerio': 'Minério de Runita', 'runita_minerio_ardosia': 'Minério de Runita de Ardósia', 'estelita_minerio': 'Minério de Estelita', 'nulita_minerio': 'Minério de Nulita', 'runita_bloco': 'Bloco de Runita', 'estelita_bloco': 'Bloco de Estelita', 'nulita_bloco': 'Bloco de Nulita',
         'folhelho': 'Folhelho', 'folhelho_tijolos': 'Tijolos de Folhelho', 'folhelho_entalhado': 'Folhelho Entalhado', 'folhelho_tijolos_escada': 'Escada de Folhelho', 'folhelho_tijolos_laje': 'Laje de Folhelho', 'folhelho_tijolos_muro': 'Muro de Folhelho', 'tinta_seca': 'Tinta Seca', 'tinta_seca_tijolos': 'Tijolos de Tinta Seca', 'tinta_seca_escada': 'Escada de Tinta Seca', 'tinta_seca_laje': 'Laje de Tinta Seca',
         'relva_rascunho': 'Relva de Rascunho', 'relva_tinta': 'Relva de Tinta', 'po_apagado': 'Pó Apagado', 'tronco_tinta': 'Tronco de Tinteiro', 'tabuas_tinta': 'Tábuas de Tinteiro', 'folhas_tinta': 'Folhas de Tinteiro', 'muda_tinta': 'Muda de Tinteiro', 'capim_rabisco': 'Capim-Rabisco', 'flor_virgula': 'Flor-Vírgula', 'lampada_runica': 'Lâmpada Rúnica', 'brasa_viva': 'Brasa Viva', 'pedestal': 'Pedestal Rúnico', 'ancora': 'Âncora'}
    E = {'borrao': 'Borrão', 'traca': 'Traça', 'copista': 'Copista', 'dobradura': 'Dobradura'}
    BI = {'campos_rascunho': 'Campos de Rascunho', 'floresta_tinta': 'Floresta de Tinteiros', 'ermo_apagado': 'Ermo Apagado', 'mar_tinta': 'Baixios de Tinta'}
    for f in ('pt_br', 'pt_pt', 'en_us'):
        p = A + f'lang/{f}.json'; o = json.load(open(p))
        o.update({f'item.glyphmagic.{k}': v for k, v in I.items()}); o.update({f'block.glyphmagic.{k}': v for k, v in B.items()}); o.update({f'entity.glyphmagic.{k}': v for k, v in E.items()}); o.update({f'biome.glyphmagic.{k}': v for k, v in BI.items()}); j(p, o)
    return I, B

# ---- receitas, saques, etiquetas ----
def data():
    mc = lambda n: n if ':' in n else ('minecraft:' + n); me = lambda n: G + n; it = lambda n: {'item': mc(n)}
    def shaped(name, out, pat, key, n=1): j(D + f'recipes/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pat, 'key': {k: it(v) if isinstance(v, str) else v for k, v in key.items()}, 'result': {'item': mc(out), 'count': n}})
    def loose(name, out, ins, n=1): j(D + f'recipes/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [it(i) if isinstance(i, str) else i for i in ins], 'result': {'item': mc(out), 'count': n}})
    PAT = {'espada': ['M', 'M', 'S'], 'picareta': ['MMM', ' S ', ' S '], 'machado': ['MM', 'MS', ' S'], 'pa': ['M', 'S', 'S'], 'enxada': ['MM', ' S', ' S'], 'capacete': ['MMM', 'M M'], 'peitoral': ['M M', 'MMM', 'MMM'], 'calca': ['MMM', 'M M', 'M M'], 'bota': ['M M', 'M M']}
    for t, p in PAT.items():
        for g, m in (('runita', me('runita')), ('estelita', me('estelita_lingote'))): shaped(f'{g}_{t}', me(f'{g}_{t}'), p, {'M': m, **({'S': 'stick'} if any('S' in l for l in p) else {})})
        # nulita: melhora a peca de estelita e guarda a gravacao
        j(D + f'recipes/nulita_{t}.json', {'type': 'minecraft:smithing_transform', 'template': it(me('lacre')), 'base': it(me(f'estelita_{t}')), 'addition': it(me('nulita_lingote')), 'result': {'item': me(f'nulita_{t}')}})
    for a, b in (('runita', 'runita_bloco'), ('estelita_lingote', 'estelita_bloco'), ('nulita_lingote', 'nulita_bloco')): shaped(b, me(b), ['MMM'] * 3, {'M': me(a)}); loose(a + '_do_bloco', me(a), [me(b)], 9)
    loose('po_runita', me('po_runita'), [me('runita')], 3); loose('runita_do_po', me('runita'), [me('po_runita')] * 4)
    loose('nulita_lingote', me('nulita_lingote'), [me('nulita_fragmento')] * 4 + [me('estelita_lingote')] * 4)
    shaped('mesa_gravacao', me('mesa_gravacao'), ['RBR', 'OAO', 'OOO'], {'R': me('runita'), 'B': 'book', 'O': {'tag': 'forge:obsidian'}, 'A': 'amethyst_shard'})
    shaped('mesa_gravacao_simples', me('mesa_gravacao'), [' B ', 'RCR', 'SOS'], {'R': me('runita'), 'B': 'book', 'C': 'crafting_table', 'S': 'smooth_stone', 'O': {'tag': 'forge:obsidian'}})
    shaped('lacre', me('lacre'), [' H ', 'HRH', ' P '], {'H': 'honeycomb', 'R': me('runita'), 'P': 'paper'}); loose('lacre_barro', me('lacre'), [me('runita'), 'clay_ball', 'clay_ball', 'paper', 'red_dye'])
    loose('frasco_tinta', me('frasco_tinta'), ['glass_bottle', me('po_runita'), 'ink_sac']); loose('frasco_tinta_baga', me('frasco_tinta'), ['glass_bottle', me('po_runita'), 'glow_berries'])
    shaped('pena_margem', me('pena_margem'), [' AF', 'RPA', 'R  '], {'A': 'amethyst_shard', 'F': 'feather', 'R': me('runita'), 'P': 'ender_pearl'})
    loose('tabuas_tinta', me('tabuas_tinta'), [me('tronco_tinta')], 4)
    shaped('folhelho_tijolos', me('folhelho_tijolos'), ['MM', 'MM'], {'M': me('folhelho')}, 4); shaped('tinta_seca_tijolos', me('tinta_seca_tijolos'), ['MM', 'MM'], {'M': me('tinta_seca')}, 4); shaped('folhelho_entalhado', me('folhelho_entalhado'), ['M', 'M'], {'M': me('folhelho_tijolos_laje')})
    for s, m in (('folhelho_tijolos_escada', 'folhelho_tijolos'), ('tinta_seca_escada', 'tinta_seca_tijolos')): shaped(s, me(s), ['M  ', 'MM ', 'MMM'], {'M': me(m)}, 4)
    for s, m in (('folhelho_tijolos_laje', 'folhelho_tijolos'), ('tinta_seca_laje', 'tinta_seca_tijolos')): shaped(s, me(s), ['MMM'], {'M': me(m)}, 6)
    shaped('folhelho_tijolos_muro', me('folhelho_tijolos_muro'), ['MMM', 'MMM'], {'M': me('folhelho_tijolos')}, 6); shaped('lampada_runica', me('lampada_runica'), [' D ', 'DGD', ' D '], {'D': me('po_runita'), 'G': 'glowstone'}, 2)
    for k, t in (('smelting', 200), ('blasting', 100)):
        j(D + f'recipes/estelita_{k}.json', {'type': 'minecraft:' + k, 'category': 'misc', 'ingredient': it(me('estelita_bruta')), 'result': me('estelita_lingote'), 'experience': 1.0, 'cookingtime': t})
        j(D + f'recipes/runita_{k}.json', {'type': 'minecraft:' + k, 'category': 'misc', 'ingredient': [it(me('runita_minerio')), it(me('runita_minerio_ardosia'))], 'result': me('runita'), 'experience': .7, 'cookingtime': t})
    # saques
    L = lambda n, o: j(D + f'loot_tables/{n}.json', o); boom = {'condition': 'minecraft:survives_explosion'}
    selfd = lambda n: {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': me(n)}], 'conditions': [boom]}]}
    silk = {'condition': 'minecraft:match_tool', 'predicate': {'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}
    for n in ('runita_bloco', 'estelita_bloco', 'nulita_bloco', 'folhelho', 'folhelho_tijolos', 'folhelho_entalhado', 'folhelho_tijolos_escada', 'folhelho_tijolos_muro', 'tinta_seca', 'tinta_seca_tijolos', 'tinta_seca_escada', 'relva_rascunho', 'relva_tinta', 'po_apagado', 'tronco_tinta', 'tabuas_tinta', 'muda_tinta', 'flor_virgula', 'lampada_runica', 'mesa_gravacao'): L('blocks/' + n, selfd(n))
    for n in ('folhelho_tijolos_laje', 'tinta_seca_laje'): L('blocks/' + n, {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': me(n), 'functions': [{'function': 'minecraft:set_count', 'count': 2, 'add': False, 'conditions': [{'condition': 'minecraft:block_state_property', 'block': me(n), 'properties': {'type': 'double'}}]}, {'function': 'minecraft:explosion_decay'}]}]}]})
    for n, d, a, b in (('runita_minerio', 'runita', 2, 3), ('runita_minerio_ardosia', 'runita', 2, 3), ('estelita_minerio', 'estelita_bruta', 1, 2), ('nulita_minerio', 'nulita_fragmento', 1, 1)):
        L('blocks/' + n, {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'name': me(n), 'conditions': [silk]}, {'type': 'minecraft:item', 'name': me(d), 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}, {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}, {'function': 'minecraft:explosion_decay'}]}]}]}]})
    shear = {'condition': 'minecraft:any_of', 'terms': [{'condition': 'minecraft:match_tool', 'predicate': {'items': ['minecraft:shears']}}, silk]}
    L('blocks/folhas_tinta', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'name': me('folhas_tinta'), 'conditions': [shear]}, {'type': 'minecraft:item', 'name': me('muda_tinta'), 'conditions': [boom, {'condition': 'minecraft:random_chance', 'chance': .06}]}, {'type': 'minecraft:item', 'name': 'minecraft:ink_sac', 'conditions': [boom, {'condition': 'minecraft:random_chance', 'chance': .04}]}]}]}]})
    L('blocks/capim_rabisco', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'name': me('capim_rabisco'), 'conditions': [shear]}, {'type': 'minecraft:item', 'name': 'minecraft:paper', 'conditions': [{'condition': 'minecraft:random_chance', 'chance': .12}]}]}]}]})
    def drop(name, a, b, ch=None, loot=True): return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': mc(name), 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}] + ([{'function': 'minecraft:looting_enchant', 'count': {'min': 0, 'max': 1}}] if loot else [])}], 'conditions': ([{'condition': 'minecraft:random_chance_with_looting', 'chance': ch, 'looting_multiplier': .02}] if ch else [])}
    ent = lambda n, *p: L('entities/' + n, {'type': 'minecraft:entity', 'pools': list(p)})
    ent('borrao', drop('ink_sac', 0, 2), drop(me('po_runita'), 1, 2, .25)); ent('traca', drop('string', 0, 1), drop('paper', 0, 2), drop(me('po_runita'), 1, 1, .2)); ent('copista', drop('paper', 1, 3), drop('book', 1, 1, .4), drop(me('runita'), 1, 2, .6), drop(me('lacre'), 1, 1, .12), drop(me('estelita_bruta'), 1, 1, .25)); ent('dobradura', drop('paper', 1, 2)); ent('guardian')
    # baus
    orb = lambda i, w: {'type': 'minecraft:item', 'name': me('magic_orb'), 'weight': w, 'functions': [{'function': 'minecraft:set_nbt', 'tag': '{Magia:"%s"}' % i}]}
    I = lambda n, w, a, b: {'type': 'minecraft:item', 'name': mc(n), 'weight': w, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}]}
    def gear(n, w, m, a, b): return {'type': 'minecraft:item', 'name': mc(n), 'weight': w, 'functions': [{'function': 'minecraft:set_nbt', 'tag': '{Gravura:{Magia:"%s",Forca:%d}}' % (m, random.Random(n + m).randint(a, b))}, {'function': 'minecraft:set_damage', 'damage': {'type': 'minecraft:uniform', 'min': .4, 'max': .9}}]}
    U = lambda a, b: {'type': 'minecraft:uniform', 'min': a, 'max': b}
    chest = lambda n, *p: L('chests/' + n, {'type': 'minecraft:chest', 'pools': [{'rolls': r, 'entries': e} for r, e in p]})
    common = [I('bread', 8, 1, 4), I('book', 6, 1, 3), I('iron_ingot', 7, 1, 5), I('gold_ingot', 4, 1, 4), I('lapis_lazuli', 6, 2, 8), I('experience_bottle', 4, 1, 3), I('ink_sac', 5, 1, 4)]
    chest('aldeia', (U(4, 7), common + [I(me('po_runita'), 8, 2, 6), I(me('frasco_tinta'), 5, 1, 2)]), (1, [orb(m, 1) for m in ('M', 'H', 'FF', 'GG', 'RR', 'VM', 'TH')] + [I(me('runita'), 3, 1, 3)]))
    chest('ferraria', (U(3, 5), common), (1, [gear('iron_sword', 5, 'F', 6, 12), gear('iron_axe', 4, 'T', 6, 12), gear('diamond_sword', 2, 'R', 8, 14), gear('iron_chestplate', 4, 'M', 5, 10), gear('bow', 4, 'G', 6, 12), gear('golden_pickaxe', 2, 'FT', 8, 14), gear('diamond_chestplate', 1, 'RV', 8, 14)]), (U(1, 3), [I(me('runita'), 8, 2, 5), I(me('lacre'), 4, 1, 1), I(me('po_runita'), 6, 2, 8)]))
    chest('cripta', (U(3, 5), common + [I('ender_pearl', 6, 1, 3), I('amethyst_shard', 8, 2, 8)]), (2, [orb(m, 1) for m in ('SM', 'AM', 'GH', 'RH', 'LM', 'SA', 'GS', 'HHH', 'MMM')]), (1, [I(me('runita'), 6, 3, 7), I(me('lacre'), 5, 1, 2)]))
    chest('observatorio', (U(3, 6), common + [I('spyglass', 4, 1, 1), I('ender_pearl', 5, 1, 2), I('amethyst_shard', 8, 2, 8)]), (2, [orb(m, 1) for m in ('LA', 'FA', 'LM', 'FFF', 'RRR', 'LAM', 'VA')]), (1, [I(me('runita'), 5, 2, 5), I(me('pena_margem'), 1, 1, 1)]))
    inky = [I(me('estelita_bruta'), 8, 1, 4), I(me('runita'), 8, 2, 6), I(me('frasco_tinta'), 6, 1, 3), I('paper', 5, 2, 9), I('golden_carrot', 5, 2, 6), I('experience_bottle', 4, 2, 5), I(me('lacre'), 3, 1, 2)]
    chest('margem', (U(4, 6), inky), (1, [orb(m, 1) for m in ('FFH', 'MMH', 'GGM', 'RMH', 'LAM', 'SAH', 'TTM', 'VVM', 'AAA', 'LLL')]), (1, [gear(me('runita_espada'), 4, 'SH', 12, 18), gear(me('estelita_machado'), 2, 'TM', 12, 18), gear(me('runita_peitoral'), 4, 'MH', 10, 16), gear(me('estelita_capacete'), 2, 'GL', 10, 16), I(me('nulita_fragmento'), 5, 1, 2), I(me('estelita_lingote'), 6, 1, 3)]))
    chest('biblioteca', (U(5, 8), inky), (2, [orb(m, 1) for m in ('HHH', 'MMM', 'AAA', 'LLL', 'RRR', 'FFF', 'GGG', 'SSS', 'TTT', 'VVV')]), (1, [I(me('nulita_fragmento'), 5, 2, 4), I(me('nulita_lingote'), 2, 1, 1), I(me('lacre'), 4, 2, 3)]))
    # etiquetas
    tag = lambda base, p, v: j(base + f'tags/{p}.json', {'replace': False, 'values': v}); q = lambda *n: [me(x) for x in n]
    ROCK = ['folhelho', 'folhelho_tijolos', 'folhelho_entalhado', 'folhelho_tijolos_escada', 'folhelho_tijolos_laje', 'folhelho_tijolos_muro', 'tinta_seca', 'tinta_seca_tijolos', 'tinta_seca_escada', 'tinta_seca_laje']
    tag(M, 'blocks/mineable/pickaxe', q('runita_minerio', 'runita_minerio_ardosia', 'estelita_minerio', 'nulita_minerio', 'runita_bloco', 'estelita_bloco', 'nulita_bloco', 'mesa_gravacao', 'lampada_runica', *ROCK)); tag(M, 'blocks/mineable/axe', q('tronco_tinta', 'tabuas_tinta')); tag(M, 'blocks/mineable/shovel', q('relva_rascunho', 'relva_tinta', 'po_apagado')); tag(M, 'blocks/mineable/hoe', q('folhas_tinta'))
    tag(M, 'blocks/needs_iron_tool', q('runita_minerio', 'runita_minerio_ardosia', 'runita_bloco')); tag(M, 'blocks/needs_diamond_tool', q('estelita_minerio', 'nulita_minerio', 'estelita_bloco', 'nulita_bloco'))
    for k in ('blocks', 'items'):
        for t, v in (('logs', ['tronco_tinta']), ('logs_that_burn', ['tronco_tinta']), ('planks', ['tabuas_tinta']), ('leaves', ['folhas_tinta']), ('saplings', ['muda_tinta']), ('stairs', ['folhelho_tijolos_escada', 'tinta_seca_escada']), ('slabs', ['folhelho_tijolos_laje', 'tinta_seca_laje']), ('walls', ['folhelho_tijolos_muro'])): tag(M, f'{k}/{t}', q(*v))
        tag(F, f'{k}/ores', q('runita_minerio', 'runita_minerio_ardosia', 'estelita_minerio', 'nulita_minerio'))
    for t in ('swords', 'pickaxes', 'axes', 'shovels', 'hoes'): tag(M, 'items/' + t, q(*[f'{g}_{dict(swords="espada", pickaxes="picareta", axes="machado", shovels="pa", hoes="enxada")[t]}' for g in GEAR]))
    tag(M, 'items/beacon_payment_items', q('runita', 'estelita_lingote', 'nulita_lingote')); tag(M, 'items/trimmable_armor', q(*WEAR)); tag(M, 'blocks/beacon_base_blocks', q('runita_bloco', 'estelita_bloco', 'nulita_bloco'))
    tag(D, 'blocks/base_margem', q('folhelho', 'tinta_seca')); tag(M, 'blocks/dirt', q('relva_rascunho', 'relva_tinta')); tag(M, 'blocks/dragon_immune', q('altar', 'pedestal', 'ancora', 'brasa_viva')); tag(M, 'blocks/wither_immune', q('altar', 'pedestal', 'ancora', 'brasa_viva'))
    # conquistas novas
    adv = lambda n, icon, t, d, par, fr='task', nbt=None: j(D + f'advancements/{n}.json', {'display': {'icon': {'item': icon if ':' in icon else me(icon), **({'nbt': nbt} if nbt else {})}, 'title': t, 'description': d, 'frame': fr, 'announce_to_chat': True}, 'criteria': {'feito': {'trigger': 'minecraft:impossible'}}, 'parent': me(par)})
    adv('gravura', 'mesa_gravacao', 'Magia com cabo', 'Grave um feitiço num item', 'raiz'); adv('feroz', 'nulita_espada', 'Dedos de pianista', 'Grave com força 20 ou mais', 'gravura', 'challenge'); adv('quebrou', 'fragmento_instavel', 'Eu avisei', 'Quebre um item tentando gravar', 'gravura')
    adv('brasa', 'brasa_viva', 'Ninguém apaga', 'Defenda uma Brasa Viva', 'raiz'); adv('cripta', 'pedestal', 'Todos os pingos nos is', 'Acenda todos os pedestais', 'raiz'); adv('selos', 'reliquia_luz', 'Três selos', 'Junte três relíquias na história', 'guardiao'); adv('dez_reliquias', 'reliquia_arcano', 'Coleção completa', 'Ganhe as dez relíquias', 'guardiao', 'challenge')
    adv('margem', 'pena_margem', 'Fora do papel', 'Entre na Margem', 'raiz', 'goal'); adv('ancora', 'ancora', 'Soltou!', 'Quebre uma âncora', 'margem'); adv('soltar', 'minecraft:chain', 'Segunda chance', 'Solte Nulo', 'margem'); adv('tomar', 'minecraft:wither_rose', 'Primeira página', 'Tome a magia de Nulo', 'margem')
    adv('escriba', 'minecraft:writable_book', 'Fim do expediente', 'Vença o Escriba', 'margem', 'challenge'); adv('revisor', 'nulita_lingote', 'Pode ser torto', 'Vença o Revisor', 'escriba', 'challenge'); adv('fim', 'spell_tome', 'Página em branco', 'Termine a história', 'revisor', 'challenge'); adv('contratos', 'minecraft:paper', 'Profissional', 'Cumpra dez contratos do Velino', 'raiz', 'goal')
    p = D + 'advancements/todas.json'; o = json.load(open(p)); o['display']['description'] = 'Conjure as 285 magias'; j(p, o)

# ---- a Margem ----
def world():
    W = D + 'worldgen/'; b = lambda n, **p: {'Name': n if ':' in n else G + n, **({'Properties': p} if p else {})}
    j(D + 'dimension_type/margem.json', {'ultrawarm': False, 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True, 'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0, 'ambient_light': .22, 'fixed_time': 13200, 'logical_height': 256, 'infiniburn': '#minecraft:infiniburn_overworld', 'min_y': 0, 'height': 256, 'monster_spawn_light_level': 15, 'monster_spawn_block_light_limit': 7, 'effects': G + 'margem'})
    P = lambda t, h, c, e=0.: {'temperature': t, 'humidity': h, 'continentalness': c, 'erosion': 0., 'weirdness': 0., 'depth': 0., 'offset': e}
    j(D + 'dimension/margem.json', {'type': G + 'margem', 'generator': {'type': 'minecraft:noise', 'settings': G + 'margem', 'biome_source': {'type': 'minecraft:multi_noise', 'biomes': [{'biome': G + 'campos_rascunho', 'parameters': P(0., -.25, 0.)}, {'biome': G + 'floresta_tinta', 'parameters': P(.15, .4, 0.)}, {'biome': G + 'ermo_apagado', 'parameters': P(-.5, -.05, 0.)}, {'biome': G + 'mar_tinta', 'parameters': P(.55, -.35, 0.)}]}}})
    for n, o, a in (('ilhas', -7, [1., 1., .6, .3]), ('detalhe', -4, [1., .6]), ('clima', -8, [1., .7, .3]), ('umidade', -8, [1., .7, .3]), ('fundo', -5, [1., .5]), ('altura', -7, [1., .5])): j(W + f'noise/{n}.json', {'firstOctave': o, 'amplitudes': a})
    N = lambda n, xz, y: {'type': 'minecraft:noise', 'noise': G + n, 'xz_scale': xz, 'y_scale': y}; add = lambda a, c: {'type': 'minecraft:add', 'argument1': a, 'argument2': c}; mul = lambda a, c: {'type': 'minecraft:mul', 'argument1': a, 'argument2': c}; mx = lambda a, c: {'type': 'minecraft:max', 'argument1': a, 'argument2': c}
    grad = lambda y0, y1, v0, v1: {'type': 'minecraft:y_clamped_gradient', 'from_y': y0, 'to_y': y1, 'from_value': v0, 'to_value': v1}
    # ilha grande: topo quase plano (~y 92), barriga que afina para baixo
    main = add(add(mul(1.15, N('ilhas', 1., 0.)), .10), add(add(grad(52, 88, -1.35, 0.), grad(88, 108, 0., -2.2)), add(mul(.30, N('detalhe', 1., 1.)), mul(.22, N('altura', 1., 0.)))))
    # ilhotas mais altas, raras
    high = add(add(mul(1.2, N('ilhas', 2.3, 0.)), -.62), add(add(grad(124, 146, -1.2, 0.), grad(146, 158, 0., -2.)), mul(.28, N('detalhe', 1.4, 1.4))))
    floor = add(grad(8, 38, 1., -1.), mul(.35, N('fundo', 1., 1.)))
    dens = {'type': 'minecraft:squeeze', 'argument': {'type': 'minecraft:interpolated', 'argument': mx(mx(main, high), floor)}}
    flat = lambda d: {'type': 'minecraft:flat_cache', 'argument': d}
    cond = lambda i, t: {'type': 'minecraft:condition', 'if_true': i, 'then_run': t}; blk = lambda n, **p: {'type': 'minecraft:block', 'result_state': b(n, **p)}; seq = lambda *s: {'type': 'minecraft:sequence', 'sequence': list(s)}
    bio = lambda *n: {'type': 'minecraft:biome', 'biome_is': [G + x for x in n]}; deep = lambda o, add_=False: {'type': 'minecraft:stone_depth', 'offset': o, 'surface_type': 'floor', 'add_surface_depth': add_, 'secondary_depth_range': 0}
    above = lambda y: {'type': 'minecraft:y_above', 'anchor': {'absolute': y}, 'surface_depth_multiplier': 0, 'add_stone_depth': False}
    nz = lambda n, lo, hi: {'type': 'minecraft:noise_threshold', 'noise': G + n, 'min_threshold': lo, 'max_threshold': hi}
    dry = {'type': 'minecraft:water', 'offset': -1, 'surface_depth_multiplier': 0, 'add_stone_depth': False}
    rules = seq(cond({'type': 'minecraft:vertical_gradient', 'random_name': 'minecraft:bedrock_floor', 'true_at_and_below': {'above_bottom': 0}, 'false_at_and_above': {'above_bottom': 5}}, blk('minecraft:bedrock')),
        cond(above(44), seq(cond(deep(0), seq(cond(bio('floresta_tinta'), blk('relva_tinta')), cond(bio('ermo_apagado'), blk('po_apagado')), cond(bio('mar_tinta'), seq(cond(nz('fundo', .15, 9.), blk('tinta_seca')), blk('relva_tinta'))), blk('relva_rascunho'))),
            cond(deep(0, True), seq(cond(bio('ermo_apagado'), blk('po_apagado')), blk('folhelho'))))),
        cond({'type': 'minecraft:not', 'invert': above(44)}, blk('tinta_seca')), cond(nz('fundo', .42, 9.), blk('tinta_seca')))
    j(W + 'noise_settings/margem.json', {'sea_level': 40, 'disable_mob_generation': False, 'aquifers_enabled': False, 'ore_veins_enabled': False, 'legacy_random_source': False, 'default_block': b('folhelho'), 'default_fluid': b('minecraft:water', level='0'), 'noise': {'min_y': 0, 'height': 192, 'size_horizontal': 2, 'size_vertical': 1},
        'noise_router': {'barrier': 0., 'fluid_level_floodedness': 0., 'fluid_level_spread': 0., 'lava': 0., 'temperature': flat(N('clima', 1., 0.)), 'vegetation': flat(N('umidade', 1., 0.)), 'continents': 0., 'erosion': 0., 'depth': 0., 'ridges': 0., 'initial_density_without_jaggedness': add(mx(main, floor), -.7), 'final_density': dens, 'vein_toggle': 0., 'vein_ridged': 0., 'vein_gap': 0.},
        'spawn_target': [], 'surface_rule': rules})
    # enfeites
    cf = lambda n, t, c: j(W + f'configured_feature/{n}.json', {'type': 'minecraft:' + t, 'config': c}); pf = lambda n, f, *p: j(W + f'placed_feature/{n}.json', {'feature': f if ':' in f else G + f, 'placement': list(p)})
    cnt = lambda n: {'type': 'minecraft:count', 'count': n}; sq = {'type': 'minecraft:in_square'}; bm = {'type': 'minecraft:biome'}; hm = lambda h='MOTION_BLOCKING': {'type': 'minecraft:heightmap', 'heightmap': h}; rar = lambda n: {'type': 'minecraft:rarity_filter', 'chance': n}
    hr = lambda a, c, t='uniform': {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:' + t, 'min_inclusive': {'absolute': a}, 'max_inclusive': {'absolute': c}}}
    simple = lambda s: {'type': 'minecraft:simple_state_provider', 'state': s}
    def orecf(n, size, targets, dis=0.): cf(n, 'ore', {'size': size, 'discard_chance_on_air_exposure': dis, 'targets': [{'target': t, 'state': b(s)} for t, s in targets]})
    tm = lambda t: {'predicate_type': 'minecraft:tag_match', 'tag': t}
    orecf('runita', 6, [(tm('minecraft:stone_ore_replaceables'), 'runita_minerio'), (tm('minecraft:deepslate_ore_replaceables'), 'runita_minerio_ardosia')]); pf('runita', 'runita', cnt(9), sq, hr(-60, 62, 'trapezoid'), bm); pf('runita_funda', 'runita', cnt(4), sq, hr(-62, -10), bm)
    orecf('runita_margem', 6, [(tm(G + 'base_margem'), 'runita_minerio')]); pf('runita_margem', 'runita_margem', cnt(7), sq, hr(48, 150), bm)
    orecf('estelita', 6, [(tm(G + 'base_margem'), 'estelita_minerio')]); pf('estelita', 'estelita', cnt(13), sq, hr(46, 150), bm)
    orecf('nulita', 3, [(tm(G + 'base_margem'), 'nulita_minerio')], .5); pf('nulita', 'nulita', cnt(3), sq, hr(8, 90), bm); pf('nulita_ermo', 'nulita', cnt(6), sq, hr(50, 104), bm)
    orecf('veio_tinta', 32, [({'predicate_type': 'minecraft:block_match', 'block': G + 'folhelho'}, 'tinta_seca')]); pf('veio_tinta', 'veio_tinta', cnt(5), sq, hr(44, 130), bm)
    leaf = b('folhas_tinta', distance='7', persistent='false', waterlogged='false')
    cf('arvore_tinta', 'tree', {'ignore_vines': True, 'force_dirt': False, 'dirt_provider': simple(b('relva_tinta')), 'trunk_provider': simple(b('tronco_tinta', axis='y')), 'foliage_provider': simple(leaf), 'decorators': [], 'minimum_size': {'type': 'minecraft:two_layers_feature_size', 'limit': 1, 'lower_size': 0, 'upper_size': 2},
        'trunk_placer': {'type': 'minecraft:fancy_trunk_placer', 'base_height': 8, 'height_rand_a': 5, 'height_rand_b': 2}, 'foliage_placer': {'type': 'minecraft:fancy_foliage_placer', 'radius': 2, 'offset': 4, 'height': 4}})
    surv = {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:would_survive', 'state': b('muda_tinta', stage='0')}}
    pf('arvores_floresta', 'arvore_tinta', cnt(4), sq, {'type': 'minecraft:surface_water_depth_filter', 'max_water_depth': 0}, hm('OCEAN_FLOOR'), surv, bm); pf('arvores_campos', 'arvore_tinta', rar(4), sq, {'type': 'minecraft:surface_water_depth_filter', 'max_water_depth': 0}, hm('OCEAN_FLOOR'), surv, bm)
    def patch(n, s, tries): cf(n, 'random_patch', {'tries': tries, 'xz_spread': 7, 'y_spread': 3, 'feature': {'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': simple(b(s))}}, 'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [{'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}, {'type': 'minecraft:would_survive', 'state': b(s)}]}}]}})
    patch('capim', 'capim_rabisco', 40); patch('virgulas', 'flor_virgula', 14); pf('capim', 'capim', cnt(4), sq, hm(), bm); pf('virgulas', 'virgulas', rar(2), sq, hm(), bm)
    # pilhas de folhas e pingos: esculturas de pedra soltas
    cf('pilha', 'block_column', {'direction': 'up', 'allowed_placement': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}, 'prioritize_tip': False, 'layers': [{'height': {'type': 'minecraft:uniform', 'value': {'min_inclusive': 2, 'max_inclusive': 7}}, 'provider': simple(b('folhelho'))}, {'height': 1, 'provider': simple(b('folhelho_entalhado'))}]})
    pf('pilha', 'pilha', rar(5), sq, hm(), {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:solid', 'offset': [0, -1, 0]}}, bm); pf('pilhas', 'pilha', cnt(2), sq, hm(), {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:solid', 'offset': [0, -1, 0]}}, bm)
    cf('pedra_tinta', 'forest_rock', {'state': b('tinta_seca')}); pf('pedra_tinta', 'pedra_tinta', rar(3), sq, hm(), bm)
    mob = lambda t, w, a, c: {'type': t if ':' in t else G + t, 'weight': w, 'minCount': a, 'maxCount': c}
    def biome(n, sky, fog, grass, feats, mons, part=None, music=None):
        j(W + f'biome/{n}.json', {'has_precipitation': False, 'temperature': .7, 'downfall': .2, 'effects': {'sky_color': sky, 'fog_color': fog, 'water_color': 0x140C28, 'water_fog_color': 0x08040F, 'grass_color': grass, 'foliage_color': grass, 'mood_sound': {'sound': 'minecraft:ambient.soul_sand_valley.mood' if n == 'ermo_apagado' else 'minecraft:ambient.warped_forest.mood', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.}, **({'particle': part} if part else {})},
            'spawners': {'monster': mons, 'creature': [mob('dobradura', 10, 1, 3)], 'ambient': [], 'axolotls': [], 'underground_water_creature': [], 'water_creature': [mob('minecraft:glow_squid', 6, 1, 2)], 'water_ambient': [], 'misc': []}, 'spawn_costs': {}, 'creature_spawn_probability': .12, 'carvers': {},
            'features': [[], [], [G + x for x in feats if x.startswith('pedra')], [], [], [], [G + x for x in ('veio_tinta', 'runita_margem', 'estelita', 'nulita') + (('nulita_ermo',) if n == 'ermo_apagado' else ())], [], [], [G + x for x in feats if not x.startswith('pedra')], []]})
    dust = lambda c, p: {'options': {'type': 'minecraft:' + c}, 'probability': p}
    biome('campos_rascunho', 0x8E86C8, 0xC8BEE0, 0xD8D0A8, ['pilha', 'arvores_campos', 'capim', 'virgulas'], [mob('borrao', 60, 1, 3), mob('traca', 35, 1, 3), mob('copista', 8, 1, 1)], dust('white_ash', .004))
    biome('floresta_tinta', 0x5A3C9A, 0x7A5CB8, 0x7A52D8, ['arvores_floresta', 'capim', 'virgulas'], [mob('borrao', 40, 1, 2), mob('traca', 60, 2, 4), mob('copista', 12, 1, 1)], dust('witch', .0012))
    biome('ermo_apagado', 0xE8E4EE, 0xF0EEF4, 0xF4F2F8, ['pedra_tinta', 'pilhas'], [mob('borrao', 50, 2, 4), mob('copista', 26, 1, 2)], dust('white_ash', .03))
    biome('mar_tinta', 0x3A2C6A, 0x4A3A7A, 0x5434A8, ['pedra_tinta', 'pilha', 'capim'], [mob('borrao', 70, 2, 4), mob('traca', 20, 1, 2)], dust('squid_ink', .0006))
    j(D + 'forge/biome_modifier/runita.json', {'type': 'forge:add_features', 'biomes': '#minecraft:is_overworld', 'features': [G + 'runita', G + 'runita_funda'], 'step': 'underground_ores'})
    j(D + 'tags/worldgen/biome/margem.json', {'values': [G + x for x in ('campos_rascunho', 'floresta_tinta', 'ermo_apagado', 'mar_tinta')]})

if __name__ == '__main__': textures(); models(); names(); data(); world(); print('ok')
