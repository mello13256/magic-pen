"""O que a 6.0 acrescenta: texturas, modelos, nomes, receitas, saques, conquistas e os tres mundos dos selos. Rode depois de recursos.py."""
import re, math, random, json
from PIL import Image, ImageDraw, ImageFilter
from recursos import *
import recursos as R0
src = open(R0.__file__).read()
def old(name): return re.search(r"    %s = '''(.*?)'''" % name, src, re.S).group(1)
SLAG = ramp(0x0C0908, 0x1C1512, 0x2C221E, 0x42342E, 0x5E4C44); HOT = ramp(0x3A0E04, 0x9A3008, 0xFF7A1E, 0xFFC04A, 0xFFF0B0, 0xFFFFFF)
NAC = ramp(0x0A1E26, 0x123A40, 0x1E5A5E, 0x3A8A88, 0x7AC8BE); SEA = ramp(0x04282E, 0x0C5A60, 0x2EC4C8, 0x9CFFF0, 0xE8FFFA, 0xFFFFFF)
ALA = ramp(0xA89C94, 0xC8BEB4, 0xE0D8CE, 0xF0EAE2, 0xFFFCF6); GOLD = ramp(0x5A3A08, 0xA87414, 0xE8B83A, 0xFFE28A, 0xFFF8D8, 0xFFFFFF)
VER = ramp(0x03170F, 0x0B4A34, 0x178A5E, 0x3AD096, 0xA8FFDC, 0xE8FFF6); BRZ = ramp(0x140E08, 0x3A2A16, 0x6A4E28, 0x9A783E, 0xD0AC64, 0xFFE8B0)
LODO = ramp(0x2E3A3A, 0x40504E, 0x546662, 0x6C7E78, 0x889890)
def anim(name, n, f, t=3, size=16): # quadros empilhados
    im = Image.new('RGBA', (size, size * n))
    for k in range(n): im.paste(f(k / n), (0, k * size))
    save(im, name); j(A + f'textures/{name}.png.mcmeta', {'animation': {'frametime': t, 'interpolate': True}})
def veined(base, glow, seed, wide=.10): # rachaduras acesas
    n = noise(seed, 8); m = noise(seed + 4, 4)
    def f(x, y):
        v = abs(n(x, y) * .65 + m(x, y) * .35 - .5); 
        if v < wide * .45: return shade(glow[:5], .78)
        if v < wide: return shade(glow[:5], .42)
        return base(x, y)
    return f
def key(pal, gem):
    return grid('''
................
................
...oooo.........
..obccbo........
.obo..obo.......
.oc.gg.co.......
.oc.gg.cooooooo.
.obo..obbccccdo.
..obccboooobobo.
...oooo...obobo.
..........oo.oo.
................
................
................
................
................''', {'o': pal[0], 'b': pal[2], 'c': pal[3], 'd': pal[4], 'g': gem})
def piece(k, c): # um terco do selo: arco de anel com cristal
    q = 128; im = Image.new('RGBA', (q, q)); d = ImageDraw.Draw(im); a0 = -90 + k * 120 - 52
    for w, r, col in ((30, 50, (20, 14, 8, 255)), (22, 46, (106, 78, 40, 255)), (6, 42, (208, 172, 100, 255)), (3, 40, rgb(0x1FD487) + (255,))): d.arc((64 - r, 64 - r, 64 + r, 64 + r), a0, a0 + 104, fill=col, width=w if w > 4 else 4)
    a = math.radians(a0 + 52); x, y = 64 + 18 * math.cos(a), 64 + 18 * math.sin(a); d.polygon([(x, y - 20), (x + 13, y), (x, y + 20), (x - 13, y)], fill=rgb(c) + (255,), outline=(12, 12, 14, 255)); d.polygon([(x, y - 14), (x + 5, y - 2), (x - 3, y)], fill=(255, 255, 255, 220))
    return im.resize((32, 32), Image.LANCZOS)
BOTTLE = '''
................
.......kk.......
......kKKk......
......okko......
......oggo......
......ogwo......
.....oogwoo.....
....ogpPPpgo....
...ogpPPhPPgo...
...opPPhhPPpo...
...opPPPhPPpo...
...opPPPPPPpo...
...oppPPPPppo...
....oppppppo....
.....oooooo.....
................'''
def textures6():
    save(sprite(old('RAW'), SLAG[:1] + HOT[1:4] + [HOT[4]] + [HOT[5]], []), 'item/escoria_viva'); save(sprite(old('SHARD'), NAC[:1] + SEA[1:4] + [SEA[4], SEA[5]], []), 'item/nacar_negro'); save(sprite(old('GEM'), ramp(0x6A3A6E, 0xC87AD0, 0xF2B8FF, 0xFFE9A0, 0xFFF8E8, 0xFFFFFF), []), 'item/vidro_zenite'); save(sprite(old('INGOT'), VER, []), 'item/verdete_lingote')
    for n, p, g in (('caldeira', (0x14100E, 0, 0x5E4C44, 0x8E7468, 0xC8A890), 0xFF9A2E), ('fundo', (0x0A1E26, 0, 0x1E5A5E, 0x4AA8A0, 0xC8FFF4), 0x2EC4C8), ('zenite', (0x5A3A08, 0, 0xC08A20, 0xF2CC5A, 0xFFF4C0), 0xF2A8FF)): save(key(p, g), 'item/chave_' + n)
    for i, (n, c) in enumerate((('caldeira', 0xFF8A2E), ('fundo', 0x3AD8D8), ('zenite', 0xF2B8FF))): save(piece(i, c), 'item/fragmento_' + n)
    for n, a, b, h in (('mana', 0x4A2AA8, 0x8A5CFF, 0xE8D8FF), ('pedra', 0x6A4420, 0xC08A4E, 0xFFE0B0), ('eco', 0xA87414, 0xFFCB4F, 0xFFF8D8), ('passo', 0x1E7A5A, 0x5FE0B4, 0xE0FFF4)): save(grid(BOTTLE, dict(o=0x24343C, g=0xA8C8D0, w=0xFFFFFF, k=0x4A2E18, K=0x8A6238, p=a, P=b, h=h)), 'item/tonico_' + n)
    save(grid('''
................
..oooooooooooo..
.opPPPPPPPPPPpo.
.opPbbPPPgPPPpo.
.opbbbbPgggPPpo.
.opPbbPPPgPPPpo.
.opPPPrPPPPPPpo.
.opPPPPrPPPrPpo.
.opbbPPPrPrPPpo.
.opbbbPPPxPPPpo.
.opPbPPPrPrPbpo.
.opPPPPPPPPbbpo.
.oppppppppppppo.
..oooooooooooo..
................
................''', dict(o=0x4A3418, p=0xC8AC74, P=0xEEDDB0, b=0x178A5E, g=0x7A9A54, r=0xB84A3A, x=0xE01A34)), 'item/carta')
    save(grid('''
................
.......oo.......
......oddo......
.......oo.......
.....oocboo.....
....odccbbao....
....odcbbbao....
....odcbbbao....
....ogGgGgGo....
...odccbbbbao...
...odcbbbbbao...
..odccbbbbbbao..
..oooooooooooo..
......oabo......
.......oo.......
................''', dict(o=0x3A2A16, a=0x6A4E28, b=0x9A783E, c=0xD0AC64, d=0xFFE8B0, g=0x178A5E, G=0x3AD096)), 'item/sino_retorno')
    # blocos
    t = lambda n, f: save(tile(f), 'block/' + n)
    t('escoria', rocky(SLAG, 31)); t('escoria_tijolos', bricks(SLAG, 32)); anim('block/escoria_veio', 6, lambda q: tile(veined(rocky(SLAG, 33), HOT, 33, .13 + .035 * math.sin(q * 2 * math.pi))), 5)
    t('lodo_seco', lambda x, y, n=noise(41), c=noise(42, 8): shade(LODO, .06) if abs(c(x, y) - .5) < .035 else shade(LODO, .30 + .55 * n(x, y))); t('nacar', veined(rocky(NAC, 43), SEA[:3] + SEA[2:3] * 3, 43, .05)); t('nacar_tijolos', bricks(NAC, 44))
    save(ore(rocky(NAC, 45), SEA[:5], 5, [(4, 4), (11, 3), (8, 9), (3, 12), (13, 13)]), 'block/nacar_veio')
    save(grid('''
................
.....l......l...
....lLl....lLl..
.....s..l...s...
..l..s.lLl..s...
.lLl.ss.s..ss...
..s...s.s..s....
..ss..s.s.ss....
...s..sss.s.....
...ss.ss.ss.....
....s.ss.s......
....ssssss......
.....ssss.......
.....sSSs.......
......SS........
......SS........''', dict(l=0x9CFFF0, L=0xFFFFFF, s=0x2E8E90, S=0x1A5A60)), 'block/coral_lume')
    t('alabastro', lambda x, y, n=noise(51), v=noise(52, 8): shade(ALA, .16) if abs(v(x, y) - .5) < .02 else shade(ALA, .45 + .5 * n(x, y))); t('alabastro_tijolos', bricks(ALA, 53)); save(ore(rocky(ALA, 54), ramp(0x8A4A9A, 0xC87AD0, 0xF2B8FF, 0xFFE9A0, 0xFFFFFF), 7, [(4, 4), (11, 5), (7, 11), (13, 12)]), 'block/alabastro_veio')
    # vitral: cacos coloridos em chumbo, 32x32
    r = random.Random(9); pts = [(r.random() * 32, r.random() * 32, c) for c in (0xFF6E8E, 0x5AB4FF, 0xFFD34F, 0x7AE0A0, 0xB07CFF, 0xFFB05A, 0xF6F0FF, 0x5AB4FF, 0xFF6E8E, 0xFFD34F, 0xB07CFF)]
    im = Image.new('RGBA', (32, 32))
    for x in range(32):
        for y in range(32):
            d = sorted((math.hypot(min(abs(x - a), 32 - abs(x - a)), min(abs(y - b), 32 - abs(y - b))), c) for a, b, c in pts); im.putpixel((x, y), (30, 26, 34, 255) if d[1][0] - d[0][0] < 1.1 else rgb(d[0][1]) + (150,))
    save(im, 'block/vitral')
    t('verdete_bloco', metal(VER, 61)); t('verdete_tijolos', bricks(VER[:5], 62))
    # porta: um redemoinho de letras; fechada, com correntes
    for i, (c, w) in enumerate(((0xFF7A1E, 0xFFE28A), (0x2EC4C8, 0xD8FFF6), (0xF2B8FF, 0xFFF3C4))):
        def swirl(q, c=c, w=w, i=i):
            im = Image.new('RGBA', (16, 16)); n1, n2 = noise(70 + i), noise(80 + i, 8)
            for x in range(16):
                for y in range(16): v = .5 + .5 * math.sin(2 * math.pi * (n2((x + 0) % 16, (y + int(q * 16)) % 16) * 1.4 + n1(x, y) * .5 + q)); im.putpixel((x, y), mix(mix((8, 20, 14), rgb(c), min(1, v * 1.2)), rgb(w), max(0, v - .72) * 3) + (150 + int(80 * v),))
            return im
        anim(f'block/porta_selo_{i}_aberta', 8, swirl, 4)
        base = swirl(0); 
        for x in range(16):
            for y in range(16):
                p = base.getpixel((x, y)); q = mix(p[:3], (14, 16, 18), .45)
                if (x + y) % 8 in (0, 1) or (x - y) % 8 in (0, 1): q = shade(BRZ[:5], .55 + .3 * ((x + y) % 8 == 0))
                base.putpixel((x, y), q + (255,))
        save(base, f'block/porta_selo_{i}')
    # altar do selo: tres aneis e a cor de cada um
    for i, c in enumerate((0xFF7A1E, 0x2EC4C8, 0xF2B8FF, 0x1FD487)):
        for face in ('lado', 'topo'):
            im = tile(metal(BRZ[:5] + [BRZ[5]], 90 + i)).resize((32, 32), Image.NEAREST).convert('RGB'); im = Image.blend(im, Image.new('RGB', im.size, (10, 20, 16)), .5); L = Image.new('RGB', (128, 128)); d = ImageDraw.Draw(L)
            for rr, ww in ((52, 6), (36, 5), (20, 4)): d.arc((64 - rr, 64 - rr, 64 + rr, 64 + rr), rr * 7, rr * 7 + 300, fill=rgb(c), width=ww)
            d.polygon([(64, 50), (74, 64), (64, 78), (54, 64)], fill=(255, 255, 255)); g = L.filter(ImageFilter.GaussianBlur(8)).resize((32, 32), Image.LANCZOS); L = L.resize((32, 32), Image.LANCZOS)
            for x in range(32):
                for y in range(32): im.putpixel((x, y), tuple(min(255, int(im.getpixel((x, y))[k] * .9 + L.getpixel((x, y))[k] + g.getpixel((x, y))[k] * .8)) for k in range(3)))
            save(im, f'block/altar_selo_{i}_{face}')
CUBE6 = ['escoria', 'escoria_tijolos', 'escoria_veio', 'lodo_seco', 'nacar', 'nacar_tijolos', 'nacar_veio', 'alabastro', 'alabastro_tijolos', 'alabastro_veio', 'verdete_bloco', 'verdete_tijolos']
FLAT6 = ['escoria_viva', 'nacar_negro', 'vidro_zenite', 'verdete_lingote', 'carta', 'sino_retorno'] + [a + b for a in ('chave_', 'fragmento_') for b in ('caldeira', 'fundo', 'zenite')] + ['tonico_' + x for x in ('mana', 'pedra', 'eco', 'passo')]
TRIO = [('escoria', 'escoria_tijolos'), ('nacar', 'nacar_tijolos'), ('alabastro', 'alabastro_tijolos')]
def models6():
    b = lambda n, o: j(A + f'models/block/{n}.json', o); st = lambda n, o: j(A + f'blockstates/{n}.json', o); it = lambda n, o: j(A + f'models/item/{n}.json', o); T = lambda n: G + 'block/' + n
    for n in CUBE6: b(n, {'parent': 'minecraft:block/cube_all', 'textures': {'all': T(n)}}); st(n, {'variants': {'': {'model': T(n)}}}); it(n, {'parent': T(n)})
    b('vitral', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:translucent', 'textures': {'all': T('vitral')}}); st('vitral', {'variants': {'': {'model': T('vitral')}}}); it('vitral', {'parent': T('vitral')})
    b('coral_lume', {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': T('coral_lume')}}); st('coral_lume', {'variants': {'': {'model': T('coral_lume')}}}); it('coral_lume', {'parent': 'minecraft:item/generated', 'textures': {'layer0': T('coral_lume')}})
    for g, tex in TRIO:
        name = g + '_escada'; x = {'bottom': T(tex), 'top': T(tex), 'side': T(tex)}
        b(name, {'parent': 'minecraft:block/stairs', 'textures': x}); b(name + '_dentro', {'parent': 'minecraft:block/inner_stairs', 'textures': x}); b(name + '_fora', {'parent': 'minecraft:block/outer_stairs', 'textures': x}); it(name, {'parent': T(name)})
        o = json.load(open(A + 'blockstates/tinta_seca_escada.json')); st(name, json.loads(json.dumps(o).replace('tinta_seca_escada', name)))
        name = g + '_laje'; b(name, {'parent': 'minecraft:block/slab', 'textures': x}); b(name + '_cima', {'parent': 'minecraft:block/slab_top', 'textures': x}); it(name, {'parent': T(name)}); st(name, {'variants': {'type=bottom': {'model': T(name)}, 'type=top': {'model': T(name + '_cima')}, 'type=double': {'model': T(tex)}}})
    for i in range(3):
        b(f'porta_selo_{i}', {'parent': 'minecraft:block/cube_all', 'textures': {'all': T(f'porta_selo_{i}')}}); b(f'porta_selo_{i}_aberta', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:translucent', 'textures': {'all': T(f'porta_selo_{i}_aberta')}})
    st('porta_selo', {'variants': {f'aberta={"true" if a else "false"},selo={i}': {'model': T(f'porta_selo_{i}' + ('_aberta' if a else ''))} for i in range(3) for a in (0, 1)}})
    mold = json.load(open(A + 'models/block/altar_fogo.json'))
    for i in range(4): b(f'altar_selo_{i}', {**mold, 'textures': {'particle': T(f'altar_selo_{i}_lado'), 's': T(f'altar_selo_{i}_lado'), 't': T(f'altar_selo_{i}_topo')}})
    st('altar_selo', {'variants': {f'chefe={i}': {'model': T(f'altar_selo_{i}')} for i in range(4)}})
    ov = lambda key, n, base: {'parent': T(base + '_0')}
    it('porta_selo', ov('selo', 3, 'porta_selo')); it('altar_selo', {'parent': T('altar_selo_3')})
    for n in FLAT6: it(n, {'parent': 'minecraft:item/generated', 'textures': {'layer0': G + 'item/' + n}})
    for n in ('sentinela', 'fagulha', 'lanterna', 'estilhaco'): it('ovo_' + n, {'parent': 'minecraft:item/template_spawn_egg'})
    # miticos: a pose de cada mao
    def pose(n, tp, fp, gui, ground=.5, fixed=1.):
        d = lambda rot, tr, sc: {'rotation': rot, 'translation': tr, 'scale': [sc] * 3}
        it(n, {'parent': 'builtin/entity', 'gui_light': 'front', 'display': {'thirdperson_righthand': d(*tp), 'thirdperson_lefthand': d(*tp), 'firstperson_righthand': d(*fp), 'firstperson_lefthand': d([fp[0][0], -fp[0][1], -fp[0][2]], fp[1], fp[2]), 'gui': d(*gui), 'ground': d([0, 0, 0], [0, 3, 0], ground), 'fixed': d([0, 180, 0], [0, 0, 0], fixed)}})
    pose('malho', ([0, 90, 10], [0, 12, 1], .85), ([-6, 78, 14], [-1.5, 6.2, -3], .46), ([25, 40, -42], [-1.2, -1.2, 0], .44), .5, .5)
    pose('fisga', ([0, 0, 10], [0, 9, 1], .95), ([-6, 10, 12], [0, 5.0, -2], .58), ([0, 0, -45], [-1.2, -1.2, 0], .46), .55, .5)
    pose('arco', ([0, 0, 0], [0, 2.5, 1.5], .75), ([0, 0, 8], [1.2, 3.4, 0], .52), ([15, 118, 32], [1, 0, 0], .46), .55, .5)
    pose('ampulheta', ([0, 0, 0], [0, 3, 1.5], .42), ([8, 20, 0], [0, 4.4, 0], .42), ([0, 0, 0], [0, 0, 0], .74), .5, .7)
    pose('selo', ([0, 0, 0], [0, 3, 1], .5), ([0, 0, 0], [0, 4.2, 0], .5), ([0, 0, 0], [0, 0, 0], .98), .6, .9)
def names6():
    I = {'spell_tome': 'Grimório Velino', 'escoria_viva': 'Escória Viva', 'nacar_negro': 'Nácar Negro', 'vidro_zenite': 'Vidro do Zênite', 'verdete_lingote': 'Lingote de Verdete', 'chave_caldeira': 'Chave da Caldeira', 'chave_fundo': 'Chave do Fundo', 'chave_zenite': 'Chave do Zênite', 'fragmento_caldeira': 'Fragmento do Selo: Caldeira', 'fragmento_fundo': 'Fragmento do Selo: Fundo', 'fragmento_zenite': 'Fragmento do Selo: Zênite',
         'tonico_mana': 'Tônico de Mana', 'tonico_pedra': 'Tônico de Pedra', 'tonico_eco': 'Tônico do Eco', 'tonico_passo': 'Tônico do Passo Leve', 'carta': 'Carta das Masmorras', 'sino_retorno': 'Sino do Retorno', 'selo': 'Selo de Verdete', 'malho': 'Malho do Primeiro Ferreiro', 'fisga': 'Fisga do Mar que Falta', 'arco': 'Arco de Serafel', 'ampulheta': 'Ampulheta da Última Hora',
         'ovo_sentinela': 'Ovo Gerador de Sentinela', 'ovo_fagulha': 'Ovo Gerador de Fagulha', 'ovo_lanterna': 'Ovo Gerador de Lanterna', 'ovo_estilhaco': 'Ovo Gerador de Estilhaço'}
    B = {'porta_selo': 'Porta de Selo', 'altar_selo': 'Altar do Selo', 'escoria': 'Escória', 'escoria_tijolos': 'Tijolos de Escória', 'escoria_escada': 'Escada de Escória', 'escoria_laje': 'Laje de Escória', 'escoria_veio': 'Veio de Escória Viva', 'lodo_seco': 'Lodo Seco', 'nacar': 'Pedra-Nácar', 'nacar_tijolos': 'Tijolos de Nácar', 'nacar_escada': 'Escada de Nácar', 'nacar_laje': 'Laje de Nácar', 'nacar_veio': 'Veio de Nácar Negro', 'coral_lume': 'Coral-Lume',
         'alabastro': 'Alabastro', 'alabastro_tijolos': 'Tijolos de Alabastro', 'alabastro_escada': 'Escada de Alabastro', 'alabastro_laje': 'Laje de Alabastro', 'alabastro_veio': 'Veio de Vidro do Zênite', 'vitral': 'Vitral do Zênite', 'verdete_bloco': 'Bloco de Verdete', 'verdete_tijolos': 'Tijolos de Verdete'}
    E = {'morvane': 'Morvane, a Fornalha que Anda', 'nacar': 'Nácar, a Maré sem Mar', 'serafel': 'Serafel, o Vitral Partido', 'rei': 'Rei Azinhavre', 'sentinela': 'Sentinela', 'fagulha': 'Fagulha', 'lanterna': 'Lanterna', 'estilhaco': 'Estilhaço'}
    for f in ('pt_br', 'pt_pt', 'en_us'):
        p = A + f'lang/{f}.json'; o = json.load(open(p)); o.update({f'item.glyphmagic.{k}': v for k, v in I.items()}); o.update({f'block.glyphmagic.{k}': v for k, v in B.items()}); o.update({f'entity.glyphmagic.{k}': v for k, v in E.items()}); o.update({f'biome.glyphmagic.{k}': v for k, v in (('caldeira', 'A Caldeira'), ('fundo', 'O Fundo'), ('zenite', 'O Zênite'))}); j(p, o)
def data6():
    mc = lambda n: n if ':' in n else 'minecraft:' + n; me = lambda n: G + n; it = lambda n: {'item': mc(n)}
    def shaped(name, out, pat, key, n=1): j(D + f'recipes/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pat, 'key': {k: it(v) for k, v in key.items()}, 'result': {'item': mc(out), 'count': n}})
    def loose(name, out, ins, n=1): j(D + f'recipes/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [it(i) for i in ins], 'result': {'item': mc(out), 'count': n}})
    loose('verdete_lingote', me('verdete_lingote'), [me('escoria_viva'), me('nacar_negro'), me('vidro_zenite'), me('nulita_lingote'), 'copper_ingot', 'copper_ingot'], 2)
    shaped('verdete_bloco', me('verdete_bloco'), ['MMM'] * 3, {'M': me('verdete_lingote')}); loose('verdete_lingote_do_bloco', me('verdete_lingote'), [me('verdete_bloco')], 9); shaped('verdete_tijolos', me('verdete_tijolos'), ['BCB', 'CBC', 'BCB'], {'B': 'stone_bricks', 'C': 'oxidized_copper'}, 8)
    shaped('carta', me('carta'), ['PRP', 'PCP', 'PIP'], {'P': 'paper', 'R': me('runita'), 'C': 'compass', 'I': 'ink_sac'}); shaped('sino_retorno', me('sino_retorno'), [' G ', 'GEG', 'GRG'], {'G': 'gold_ingot', 'E': 'ender_pearl', 'R': me('runita_bloco')})
    F = me('frasco_tinta'); loose('tonico_mana', me('tonico_mana'), [F, F, me('nacar_negro'), 'ghast_tear'], 2); loose('tonico_pedra', me('tonico_pedra'), [F, me('escoria_viva'), 'iron_block'], 2); loose('tonico_eco', me('tonico_eco'), [F, me('vidro_zenite'), 'amethyst_shard', 'amethyst_shard'], 2); loose('tonico_passo', me('tonico_passo'), [F, 'phantom_membrane', 'sugar', 'rabbit_foot'], 2)
    for g, tex in TRIO: shaped(tex, me(tex), ['MM', 'MM'], {'M': me(g)}, 4); shaped(g + '_escada', me(g + '_escada'), ['M  ', 'MM ', 'MMM'], {'M': me(tex)}, 4); shaped(g + '_laje', me(g + '_laje'), ['MMM'], {'M': me(tex)}, 6)
    shaped('vitral', me('vitral'), ['GVG', 'VGV', 'GVG'], {'G': 'glass', 'V': me('vidro_zenite')}, 8)
    L = lambda n, o: j(D + f'loot_tables/{n}.json', o); boom = {'condition': 'minecraft:survives_explosion'}; silk = {'condition': 'minecraft:match_tool', 'predicate': {'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}
    for n in [x for x in CUBE6 if not x.endswith('veio')] + [g + '_escada' for g, _ in TRIO] + ['coral_lume', 'vitral']: L('blocks/' + n, {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': me(n)}], 'conditions': [boom]}]})
    for g, _ in TRIO: n = g + '_laje'; L('blocks/' + n, {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': me(n), 'functions': [{'function': 'minecraft:set_count', 'count': 2, 'add': False, 'conditions': [{'condition': 'minecraft:block_state_property', 'block': me(n), 'properties': {'type': 'double'}}]}, {'function': 'minecraft:explosion_decay'}]}]}]})
    U = lambda a, b: {'type': 'minecraft:uniform', 'min': a, 'max': b}
    for n, d in (('escoria_veio', 'escoria_viva'), ('nacar_veio', 'nacar_negro'), ('alabastro_veio', 'vidro_zenite')): L('blocks/' + n, {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'name': me(n), 'conditions': [silk]}, {'type': 'minecraft:item', 'name': me(d), 'functions': [{'function': 'minecraft:set_count', 'count': U(1, 2)}, {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}, {'function': 'minecraft:explosion_decay'}]}]}]}]})
    def drop(name, a, b, ch=None): return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': mc(name), 'functions': [{'function': 'minecraft:set_count', 'count': U(a, b)}, {'function': 'minecraft:looting_enchant', 'count': {'min': 0, 'max': 1}}]}], 'conditions': ([{'condition': 'minecraft:random_chance_with_looting', 'chance': ch, 'looting_multiplier': .02}] if ch else [])}
    ent = lambda n, *p: L('entities/' + n, {'type': 'minecraft:entity', 'pools': list(p)})
    ent('sentinela', drop('copper_ingot', 1, 3), drop('iron_ingot', 0, 2), drop(me('runita'), 1, 2, .3), drop(me('lacre'), 1, 1, .06)); ent('fagulha', drop('blaze_powder', 0, 1), drop(me('escoria_viva'), 1, 1, .3)); ent('lanterna', drop('glow_ink_sac', 0, 2), drop(me('nacar_negro'), 1, 1, .35)); ent('estilhaco', drop('glowstone_dust', 0, 2), drop(me('vidro_zenite'), 1, 1, .35))
    for n in ('morvane', 'nacar', 'serafel', 'rei'): ent(n)
    # baus das masmorras
    orb = lambda i, w: {'type': 'minecraft:item', 'name': me('magic_orb'), 'weight': w, 'functions': [{'function': 'minecraft:set_nbt', 'tag': '{Magia:"%s"}' % i}]}; I = lambda n, w, a, b: {'type': 'minecraft:item', 'name': mc(n), 'weight': w, 'functions': [{'function': 'minecraft:set_count', 'count': U(a, b)}]}
    def gear(n, w, m, a): return {'type': 'minecraft:item', 'name': mc(n), 'weight': w, 'functions': [{'function': 'minecraft:set_nbt', 'tag': '{Gravura:{Magia:"%s",Forca:%d}}' % (m, a)}, {'function': 'minecraft:set_damage', 'damage': U(.5, 1.)}]}
    ench = lambda n, w, a, b: {'type': 'minecraft:item', 'name': mc(n), 'weight': w, 'functions': [{'function': 'minecraft:enchant_with_levels', 'levels': U(a, b), 'treasure': True}]}
    chest = lambda n, *p: L('chests/' + n, {'type': 'minecraft:chest', 'pools': [{'rolls': r, 'entries': e} for r, e in p]})
    base = [I('bread', 6, 2, 6), I('iron_ingot', 8, 2, 7), I('gold_ingot', 6, 2, 6), I('experience_bottle', 5, 2, 6), I(me('po_runita'), 6, 2, 8), I(me('frasco_tinta'), 6, 1, 3), I('arrow', 4, 6, 20), I('copper_ingot', 5, 3, 12)]
    chest('masmorra', (U(4, 7), base), (1, [I(me('runita'), 6, 2, 5), I(me('lacre'), 3, 1, 1), I('diamond', 2, 1, 2), I(me('tonico_passo'), 2, 1, 1), I(me('tonico_mana'), 2, 1, 1), I(me('tonico_pedra'), 2, 1, 1)] + [orb(m, 1) for m in ('FF', 'GG', 'RR', 'VM', 'TH', 'LA')]))
    chest('galeao', (U(4, 7), base + [I('cooked_cod', 6, 2, 6), I('prismarine_crystals', 5, 2, 8), I('nautilus_shell', 2, 1, 2), I('emerald', 5, 1, 5)]), (1, [I(me('runita'), 6, 2, 5), I('heart_of_the_sea', 1, 1, 1), I(me('tonico_mana'), 3, 1, 1)] + [orb(m, 1) for m in ('GG', 'RR', 'GH', 'RV', 'GV')]))
    chest('despensa', (U(3, 6), [I('bread', 8, 2, 6), I('baked_potato', 6, 2, 6), I('cooked_beef', 4, 1, 4), I('apple', 6, 1, 5), I('coal', 6, 2, 9), I('string', 4, 1, 5), I('candle', 4, 1, 4), I(me('po_runita'), 4, 1, 4)]))
    rich = [I('diamond', 6, 2, 5), I('gold_block', 4, 1, 2), I('emerald', 6, 3, 9), I(me('runita'), 8, 4, 9), I('golden_apple', 5, 1, 3), I('enchanted_golden_apple', 1, 1, 1), I(me('lacre'), 6, 1, 3), I(me('estelita_lingote'), 4, 1, 4), I('netherite_scrap', 2, 1, 2)]
    prize = lambda *extra: (1, [gear(me('runita_espada'), 4, 'FF', 20), gear(me('estelita_espada'), 2, 'RR', 22), gear(me('runita_machado'), 4, 'TT', 20), gear(me('estelita_peitoral'), 2, 'GL', 18), ench('diamond_sword', 3, 25, 39), ench('diamond_chestplate', 3, 25, 39), ench('bow', 3, 25, 39), *extra])
    for n, o in (('caldeira', ('FFF', 'MMM', 'FFH')), ('fundo', ('GGG', 'RRR', 'HHH')), ('zenite', ('LLL', 'VVV', 'LAM'))):
        chest('chave_' + n, (1, [{'type': 'minecraft:item', 'name': me('chave_' + n)}]), (U(4, 6), rich), (2, [orb(m, 1) for m in o]), prize(), (1, [I(me('tonico_eco'), 1, 1, 2), I(me('tonico_pedra'), 1, 1, 2)]))
    chest('catedral', (1, [{'type': 'minecraft:item', 'name': me('ampulheta')}]), (U(5, 7), rich), (3, [orb(m, 1) for m in ('AAA', 'LLL', 'SSS', 'LAM', 'SAH')]), prize())
    chest('castelo', (U(5, 8), rich), (2, [orb(m, 1) for m in ('AAA', 'SSS', 'HHH', 'MMM', 'TTT', 'TTM')]), prize(I(me('nulita_lingote'), 4, 1, 2)), (1, [I(me('tonico_eco'), 1, 1, 2), I(me('tonico_pedra'), 1, 1, 2), I(me('tonico_mana'), 1, 1, 3)]))
    # etiquetas: soma ao que ja existe
    def tag(b, p, v):
        f = b + f'tags/{p}.json'
        try: o = json.load(open(f))
        except FileNotFoundError: o = {'replace': False, 'values': []}
        o['values'] += [me(x) for x in v if me(x) not in o['values']]; j(f, o)
    rock = [x for x in CUBE6 if x != 'lodo_seco'] + [g + s for g, _ in TRIO for s in ('_escada', '_laje')]
    tag(M, 'blocks/mineable/pickaxe', rock); tag(M, 'blocks/mineable/shovel', ['lodo_seco']); tag(M, 'blocks/needs_iron_tool', [x for x in rock if x.endswith('veio')] + ['verdete_bloco'])
    for k in ('blocks', 'items'): tag(M, f'{k}/stairs', [g + '_escada' for g, _ in TRIO]); tag(M, f'{k}/slabs', [g + '_laje' for g, _ in TRIO]); tag(F, f'{k}/ores', ['escoria_veio', 'nacar_veio', 'alabastro_veio'])
    tag(M, 'blocks/dragon_immune', ['porta_selo', 'altar_selo']); tag(M, 'blocks/wither_immune', ['porta_selo', 'altar_selo']); tag(M, 'blocks/beacon_base_blocks', ['verdete_bloco']); tag(D, 'blocks/base_selos', ['escoria', 'lodo_seco', 'nacar', 'alabastro'])
    j(D + 'tags/items/curios_nada.json', {'replace': False, 'values': []}) if False else None
    adv = lambda n, icon, t, d, par, fr='task': j(D + f'advancements/{n}.json', {'display': {'icon': {'item': icon if ':' in icon else me(icon)}, 'title': t, 'description': d, 'frame': fr, 'announce_to_chat': True}, 'criteria': {'feito': {'trigger': 'minecraft:impossible'}}, 'parent': me(par)})
    adv('morvane', 'escoria_viva', 'Bom dia, Morvane', 'Vença Morvane na Caldeira', 'raiz', 'challenge'); adv('nacar', 'nacar_negro', 'O mar já foi', 'Vença Nácar no Fundo', 'morvane', 'challenge'); adv('serafel', 'vidro_zenite', 'Sempre sobra peça', 'Vença Serafel no Zênite', 'nacar', 'challenge'); adv('rei', 'verdete_bloco', 'Só mais uma correção', 'Vença o Rei Azinhavre', 'serafel', 'challenge')
    adv('selo', 'verdete_lingote', 'Seja como eu digo', 'Vista o Selo de Verdete', 'rei', 'challenge'); adv('frase', 'minecraft:writable_book', 'Frase inteira', 'Junte as quatro palavras no mesmo inimigo', 'raiz', 'challenge')
    # o "fim" agora e o fim do primeiro ato
    p = D + 'advancements/fim.json'; o = json.load(open(p)); o['display']['description'] = 'Termine a história do Revisor'; j(p, o)
def world6():
    W = D + 'worldgen/'; b = lambda n, **p: {'Name': n if ':' in n else G + n, **({'Properties': p} if p else {})}
    N = lambda n, xz, y: {'type': 'minecraft:noise', 'noise': G + n, 'xz_scale': xz, 'y_scale': y}; add = lambda a, c: {'type': 'minecraft:add', 'argument1': a, 'argument2': c}; mul = lambda a, c: {'type': 'minecraft:mul', 'argument1': a, 'argument2': c}; mx = lambda a, c: {'type': 'minecraft:max', 'argument1': a, 'argument2': c}
    grad = lambda y0, y1, v0, v1: {'type': 'minecraft:y_clamped_gradient', 'from_y': y0, 'to_y': y1, 'from_value': v0, 'to_value': v1}; interp = lambda d: {'type': 'minecraft:squeeze', 'argument': {'type': 'minecraft:interpolated', 'argument': d}}
    cond = lambda i, t: {'type': 'minecraft:condition', 'if_true': i, 'then_run': t}; blk = lambda n, **p: {'type': 'minecraft:block', 'result_state': b(n, **p)}; seq = lambda *s: {'type': 'minecraft:sequence', 'sequence': list(s)}
    deep = lambda o: {'type': 'minecraft:stone_depth', 'offset': o, 'surface_type': 'floor', 'add_surface_depth': False, 'secondary_depth_range': 0}; nz = lambda n, lo, hi: {'type': 'minecraft:noise_threshold', 'noise': G + n, 'min_threshold': lo, 'max_threshold': hi}
    bed = cond({'type': 'minecraft:vertical_gradient', 'random_name': 'minecraft:bedrock_floor', 'true_at_and_below': {'above_bottom': 0}, 'false_at_and_above': {'above_bottom': 5}}, blk('minecraft:bedrock'))
    def dim(n, block, fluid, sea, dens, rules, light, time, spawns, feats, sky, fog, part, sky_light=True):
        j(D + f'dimension_type/{n}.json', {'ultrawarm': n == 'caldeira', 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True, 'has_raids': False, 'has_skylight': sky_light, 'has_ceiling': False, 'coordinate_scale': 1., 'ambient_light': light, 'fixed_time': time, 'logical_height': 256, 'infiniburn': '#minecraft:infiniburn_overworld', 'min_y': 0, 'height': 256, 'monster_spawn_light_level': 15, 'monster_spawn_block_light_limit': 15, 'effects': G + n})
        j(D + f'dimension/{n}.json', {'type': G + n, 'generator': {'type': 'minecraft:noise', 'settings': G + n, 'biome_source': {'type': 'minecraft:fixed', 'biome': G + n}}})
        j(W + f'noise_settings/{n}.json', {'sea_level': sea, 'disable_mob_generation': False, 'aquifers_enabled': False, 'ore_veins_enabled': False, 'legacy_random_source': False, 'default_block': b(block), 'default_fluid': fluid, 'noise': {'min_y': 0, 'height': 192, 'size_horizontal': 1, 'size_vertical': 2},
            'noise_router': {**{k: 0. for k in ('barrier', 'fluid_level_floodedness', 'fluid_level_spread', 'lava', 'temperature', 'vegetation', 'continents', 'erosion', 'depth', 'ridges', 'vein_toggle', 'vein_ridged', 'vein_gap')}, 'initial_density_without_jaggedness': add(dens, -.6), 'final_density': interp(dens)}, 'spawn_target': [], 'surface_rule': rules})
        j(W + f'biome/{n}.json', {'has_precipitation': False, 'temperature': .8, 'downfall': 0., 'effects': {'sky_color': sky, 'fog_color': fog, 'water_color': 0x2A8A90, 'water_fog_color': 0x0A2A30, 'mood_sound': {'sound': 'minecraft:ambient.' + {'caldeira': 'nether_wastes', 'fundo': 'warped_forest', 'zenite': 'cave'}[n] + ('.mood' if n != 'zenite' else ''), 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.}, **({'particle': {'options': {'type': 'minecraft:' + part[0]}, 'probability': part[1]}} if part else {})},
            'spawners': {'monster': [{'type': G + t, 'weight': w, 'minCount': a, 'maxCount': c} for t, w, a, c in spawns], **{k: [] for k in ('creature', 'ambient', 'axolotls', 'underground_water_creature', 'water_creature', 'water_ambient', 'misc')}}, 'spawn_costs': {}, 'carvers': {}, 'features': [[], [], [], [], [], [], [G + x for x in feats if x.startswith('veio')], [], [], [G + x for x in feats if not x.startswith('veio')], []]})
    air = b('minecraft:air')
    # Caldeira: colinas de escoria, agulhas e um mar de lava
    cal = mx(add(grad(34, 92, 1.0, -1.0), add(mul(.75, N('ilhas', 2.2, 0.)), mul(.24, N('detalhe', 1., 1.)))), add(add(mul(2.6, N('altura', 4.2, .15)), -1.75), add(grad(60, 140, .55, -.9), mul(.2, N('detalhe', 1.3, 1.)))))
    dim('caldeira', 'escoria', b('minecraft:lava', level='0'), 52, cal, seq(bed, cond(deep(0), seq(cond(nz('detalhe', .32, 9.), blk('minecraft:magma_block')), cond(nz('clima', .1, 9.), blk('minecraft:blackstone'))))), .16, 18000, [('fagulha', 70, 2, 4), ('sentinela', 12, 1, 1)], ['veio_escoria', 'agulha_escoria'], 0x3A120A, 0x5A2210, ('ash', .02), False)
    # Fundo: leito seco ondulado com torres de nacar
    fun = mx(add(grad(36, 86, 1.0, -1.0), add(mul(.55, N('ilhas', 1.6, 0.)), mul(.16, N('detalhe', 1., 1.)))), add(add(mul(2.8, N('fundo', 1.1, .25)), -2.1), add(grad(56, 118, .8, -.8), 0.)))
    dim('fundo', 'nacar', air, -64, fun, seq(bed, cond(deep(0), seq(cond(nz('clima', .34, 9.), blk('minecraft:sand')), blk('lodo_seco'))), cond(deep(3), blk('lodo_seco'))), .10, 18000, [('lanterna', 70, 1, 3), ('sentinela', 10, 1, 1)], ['veio_nacar', 'corais', 'costela'], 0x06262E, 0x0A3A42, ('warped_spore', .006), False)
    # Zenite: ilhas claras acima das nuvens
    zen = mx(add(add(mul(1.3, N('ilhas', 2.0, 0.)), -.28), add(add(grad(84, 116, -1.3, 0.), grad(116, 134, 0., -2.0)), mul(.26, N('detalhe', 1.2, 1.2)))), add(add(mul(1.3, N('ilhas', 4.1, 0.)), -.72), add(add(grad(136, 156, -1.2, 0.), grad(156, 166, 0., -2.)), mul(.24, N('detalhe', 1.6, 1.6)))))
    dim('zenite', 'alabastro', air, -64, zen, cond(deep(0), seq(cond(nz('detalhe', .36, 9.), blk('minecraft:smooth_quartz')), cond(nz('clima', .2, 9.), blk('minecraft:moss_block')))), .35, 5200, [('estilhaco', 70, 1, 3), ('sentinela', 12, 1, 2)], ['veio_alabastro', 'vitrais', 'flores_zenite'], 0x9CC8FF, 0xE8DCF4, ('end_rod', .0012))
    cf = lambda n, t, c: j(W + f'configured_feature/{n}.json', {'type': 'minecraft:' + t, 'config': c}); pf = lambda n, f, *p: j(W + f'placed_feature/{n}.json', {'feature': G + f, 'placement': list(p)})
    cnt = lambda n: {'type': 'minecraft:count', 'count': n}; sq = {'type': 'minecraft:in_square'}; bm = {'type': 'minecraft:biome'}; hm = {'type': 'minecraft:heightmap', 'heightmap': 'MOTION_BLOCKING'}; rar = lambda n: {'type': 'minecraft:rarity_filter', 'chance': n}; hr = lambda a, c: {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': a}, 'max_inclusive': {'absolute': c}}}
    simple = lambda s: {'type': 'minecraft:simple_state_provider', 'state': s}; solid = {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:solid', 'offset': [0, -1, 0]}}
    for n, blk_, lo, hi, c in (('escoria', 'escoria', 20, 110, 16), ('nacar', 'nacar', 16, 100, 14), ('alabastro', 'alabastro', 84, 164, 16)): cf('veio_' + n, 'ore', {'size': 6, 'discard_chance_on_air_exposure': 0., 'targets': [{'target': {'predicate_type': 'minecraft:block_match', 'block': G + blk_}, 'state': b(n + '_veio')}]}); pf('veio_' + n, 'veio_' + n, cnt(c), sq, hr(lo, hi), bm)
    def column(n, lo, hi, body, tip): cf(n, 'block_column', {'direction': 'up', 'allowed_placement': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}, 'prioritize_tip': False, 'layers': [{'height': {'type': 'minecraft:uniform', 'value': {'min_inclusive': lo, 'max_inclusive': hi}}, 'provider': simple(b(body, **({'axis': 'y'} if body.endswith('pillar') or body.endswith('basalt') or body.endswith('bone_block') else {})))}, {'height': 1, 'provider': simple(b(tip))}]})
    column('agulha_escoria', 3, 9, 'minecraft:basalt', 'escoria_veio'); pf('agulha_escoria', 'agulha_escoria', cnt(3), sq, hm, solid, bm); column('costela', 2, 7, 'minecraft:bone_block', 'nacar'); pf('costela', 'costela', rar(2), sq, hm, solid, bm); column('vitrais', 1, 5, 'minecraft:quartz_pillar', 'vitral'); pf('vitrais', 'vitrais', rar(2), sq, hm, solid, bm)
    def patch(n, s, tries): cf(n, 'random_patch', {'tries': tries, 'xz_spread': 7, 'y_spread': 3, 'feature': {'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': simple(b(s))}}, 'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [{'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}, {'type': 'minecraft:would_survive', 'state': b(s)}]}}]}})
    patch('corais', 'coral_lume', 30); pf('corais', 'corais', cnt(3), sq, hm, bm); patch('flores_zenite', 'minecraft:oxeye_daisy', 26); pf('flores_zenite', 'flores_zenite', cnt(2), sq, hm, bm)
if __name__ == '__main__': textures6(); models6(); names6(); data6(); world6(); print('ok 6')
