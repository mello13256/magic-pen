"""Os modelos da 6.0. Rode para gravar os JSON e as texturas; com 'previa' desenha tambem em /tmp/previa."""
import sys, math, os
from molde import *
JADE = 0x3BFF7E
FERRO = ramp(0x0B0E10, 0x1B2124, 0x303A3D, 0x4C5A5B, 0x748685, 0xB9CBC4); PATINA = ramp(0x0C2A22, 0x17503F, 0x2C8064, 0x63B892)
BRONZE = ramp(0x140B06, 0x452A10, 0x86581E, 0xC2903A, 0xEEC874, 0xFFF6D8); ESMERALDA = ramp(0x01160B, 0x04502A, 0x0C9A50, 0x34E48A, 0xA8FFD0, 0xFFFFFF); NEGRO = ramp(0x040506, 0x0A0C0E, 0x14181A, 0x20272A, 0x323D40)
PAGINA = ramp(0x6E6248, 0xA8987A, 0xD2C5A4, 0xEEE4C8, 0xFFFBEA)
ferro = lambda luz=None, **k: Mat(FERRO, JADE, None if luz == 'linha' else luz, stain=PATINA, metal=.45, rough=.10, **({'gravado': BRONZE} if luz == 'linha' else {}), **k); bronze = lambda luz=None, **k: Mat(BRONZE, JADE, luz, spec=.30, metal=.85, rough=.05, bevel=.18, **k); malha = Mat(NEGRO, stripe=2, rough=.10, bevel=.08, spec=.05); luz = Mat(NEGRO, JADE, 'cheio'); gema = Mat(ESMERALDA, JADE, 'gema')

# A armadura do Soberano: placas finas quase pretas, filete de ouro claro, mascara lisa, coroa de laminas, gola alta, capa e um aro de raios flutuando atras da cabeca.
OBS = ramp(0x030306, 0x0A0B12, 0x151722, 0x252938, 0x474E66, 0x98A3C2); OURO = ramp(0x2E1D0A, 0x77551F, 0xBC9142, 0xE6C67C, 0xFBE9B8, 0xFFFFF2); PANO = ramp(0x050408, 0x0C0A12, 0x15121E, 0x211C2E)
aco = lambda luz=None, **k: Mat(OBS, JADE, None if luz == 'linha' else luz, metal=.62, rough=.06, spec=.34, bevel=.20, **({'gravado': OURO} if luz == 'linha' else {}), **k); ouro = lambda luz=None, **k: Mat(OURO, JADE, luz, spec=.30, metal=.7, rough=.05, bevel=.16, **k); trama = Mat(ramp(0x06060A, 0x0D0E15, 0x171923, 0x232735), stripe=1, rough=.08, bevel=.05, spec=.08); pano = Mat(PANO, rough=.34, bevel=.03, spec=.05)
def armadura():
    m = Molde('armadura', 256, 5, 8); P, B = m.part, m.box; LR = (('D', -1), ('E', 1))
    def meia(n, k, a, y, z, w, h, d, mat): B(n, a if k > 0 else -a - w, y, z, w, h, d, mat) # peca espelhada que comeca a 'a' do meio
    # ---- elmo ----
    P('cabeca'); P('elmo', 'cabeca'); B('elmo', -4.3, -8.45, -4.1, 8.6, 8.3, 8.4, aco()); B('elmo', -4.45, -2.6, -2.6, 8.9, 2.9, 7.0, aco()); B('elmo', -.35, -8.8, -3.4, .7, .9, 7.6, ouro())
    for w, k in LR: # a mascara: duas faces lisas que se encontram num vinco
        P('face' + w, 'elmo', (0, -7.7, -5.35), (3, k * -19, 0)); meia('face' + w, k, 0, 0, -.1, 4.55, 5.3, 1.0, aco()); P('queixo' + w, 'face' + w, (0, 5.2, 0), (-5, 0, k * 9)); meia('queixo' + w, k, 0, 0, -.1, 3.3, 2.3, .95, aco())
        P('olho' + w, 'face' + w, (k * 2.35, 3.25, -.16), (0, 0, k * -15)); B('olho' + w, -1.55, -.36, -.14, 3.1, .72, .5, luz); P('sobra' + w, 'face' + w, (k * .2, 2.1, -.25), (0, 0, k * -17)); meia('sobra' + w, k, 0, -.2, -.25, 4.5, .62, .7, ouro())
        P('risco' + w, 'face' + w, (k * 2.5, 4.3, -.2), (0, 0, k * 6)); B('risco' + w, -.16, 0, -.05, .32, 2.6, .3, luz)
        P('tempora' + w, 'elmo', (k * 4.35, -5.0, -1.2), (-28, 0, k * 5)); B('tempora' + w, -.3, -1.2, -1.0, .6, 5.6, 2.0, aco('linha')); P('asa' + w, 'tempora' + w, (0, -1.0, .6), (-22, 0, k * 8)); B('asa' + w, -.22, -5.2, -.7, .44, 5.4, 1.5, ouro()); P('asa' + w + 'b', 'asa' + w, (0, -5.0, .2), (-10, 0, 0)); B('asa' + w + 'b', -.16, -2.8, -.4, .32, 3.0, .8, ouro())
    P('vinco', 'elmo', (0, -7.6, -5.45), (3, 0, 0)); B('vinco', -.22, 1.8, -.2, .44, 5.6, .5, ouro()); P('diadema', 'elmo', (0, -7.5, 0)); B('diadema', -4.55, -.45, -4.7, 9.1, .75, 9.2, ouro())
    for i, (x, L) in enumerate(((0, 7.2), (-1.9, 5.4), (1.9, 5.4), (-3.6, 4.0), (3.6, 4.0))): # coroa de laminas
        n = f'pena{i}'; P(n, 'elmo', (x, -7.8, -4.6 + abs(x) * .22), (-13 - abs(x) * 1.4, 0, x * 3.4)); B(n, -.62, -L * .62, -.24, 1.24, L * .66, .48, aco() if i else ouro()); P(n + 'b', n, (0, -L * .58, 0)); B(n + 'b', -.34, -L * .44, -.17, .68, L * .46, .34, ouro()); i or B(n, -.3, -2.6, -.42, .6, 2.0, .3, luz)
    # o aro: dezesseis raios soltos no ar, atras da cabeca; gira devagar
    P('halo', 'elmo', (0, -6.2, 7.4), (-7, 0, 0)); P('haloa', 'halo')
    for i in range(16):
        L = 3.4 if i % 4 == 0 else 2.1 if i % 2 == 0 else 1.2; a = f'haloa{i}'; P(a, 'haloa', (0, 0, 0), (0, 0, i * 22.5)); B(a, -1.58, -8.35, -.18, 3.16, .5, .36, ouro()); B(a, -.3, -8.9 - L, -.15, .6, L, .3, ouro() if i % 4 else aco('cheio')); i % 2 or B(a, -.62, -7.6, -.1, 1.24, .28, .2, luz)
    # ---- corpo ----
    P('corpo'); P('peito', 'corpo'); B('peito', -4.15, -.15, -2.2, 8.3, 6.0, 4.4, aco()); B('peito', -3.75, 5.7, -2.05, 7.5, 5.6, 4.1, trama)
    for w, k in LR:
        P('placa' + w, 'peito', (k * .25, .35, -3.0), (4, k * -15, k * 3)); meia('placa' + w, k, 0, 0, -.15, 4.1, 5.0, .85, aco('linha')); P('gume' + w, 'placa' + w, (k * .1, 4.9, -.2), (0, 0, k * -21)); meia('gume' + w, k, 0, -.25, -.1, 4.2, .6, .7, ouro())
        for i in range(3): P(f'costela{w}{i}', 'peito', (0, 7.5 + i * 1.35, -2.35), (0, k * -12, k * -24)); meia(f'costela{w}{i}', k, 0, -.3, -.25, 3.9 - i * .35, .8, .55, aco() if i % 2 else ouro())
        P('gola' + w, 'corpo', (k * 3.7, .4, 2.3), (-16, k * 48, k * 15)); B('gola' + w, -2.6, -6.6, -.25, 5.2, 7.2, .5, {'*': ouro(), 'frente': pano, 'tras': aco('linha')}) # gola alta aberta
        P('golaf' + w, 'corpo', (k * 3.0, -.3, -.6), (0, 0, k * -20)); B('golaf' + w, -1.4, -.7, -2.0, 2.8, .8, 4.2, ouro())
    P('golac', 'corpo', (0, .4, 3.5), (-20, 0, 0)); B('golac', -3.5, -7.4, -.25, 7.0, 8.0, .5, {'*': ouro(), 'frente': pano, 'tras': aco('runas')})
    P('engaste', 'peito', (0, 2.6, -3.2)); [(P(f'garra{a}', 'engaste', (0, 0, 0), (0, 0, a * 45)), B(f'garra{a}', -.42, -2.25, -.35, .84, .62, .6, ouro())) for a in range(8)]; B('engaste', -1.4, -1.4, .1, 2.8, 2.8, .4, aco())
    P('cinto', 'corpo'); B('cinto', -4.1, 10.3, -2.4, 8.2, .95, 4.8, ouro()); P('fivela', 'cinto', (0, 10.8, -2.6), (0, 0, 45)); B('fivela', -1.0, -1.0, -.3, 2.0, 2.0, .6, aco()); B('fivela', -.55, -.55, -.5, 1.1, 1.1, .5, luz)
    for i, (x, z, ry, W, L) in enumerate(((-2.6, -2.35, 12, 2.9, 8.6), (2.6, -2.35, -12, 2.9, 8.6), (-4.2, .1, 90, 3.4, 9.6), (4.2, .1, -90, 3.4, 9.6), (-2.2, 2.4, 180, 3.8, 10.4), (2.2, 2.4, 180, 3.8, 10.4))): # saia longa, aberta na frente
        n = f'folha{i}'; P(n, 'cinto', (x, 11.1, z), (0, ry, 0)); P(n + 'x', n, (0, 0, 0), (-7, 0, 0)); B(n + 'x', -W / 2, 0, -.22, W, L * .36, .44, aco('linha')); B(n + 'x', -W / 2 + .1, L * .34, -.12, W - .2, L * .66, .24, pano); B(n + 'x', -W / 2 + .05, L * .97, -.2, W - .1, .4, .4, ouro())
    for i, (x, L) in enumerate(((-3.55, 20.4), (0, 21.6), (3.55, 20.4))): # capa em tres panos, com barra de ouro
        W = 3.9; P(f'tira{i}', 'corpo', (x, .5, 2.75), (5, 0, (i - 1) * -3.5)); B(f'tira{i}', -W / 2, 0, 0, W, L * .5, .22, pano if i != 1 else Mat(PANO, JADE, 'runas', rough=.34, bevel=.03, spec=.05, forca=.75)); P(f'tira{i}b', f'tira{i}', (0, L * .5, 0), (4, 0, 0)); B(f'tira{i}b', -W / 2 - .1, 0, 0, W + .2, L * .5, .22, pano); B(f'tira{i}b', -W / 2 - .12, L * .5 - .9, -.06, W + .24, .5, .34, ouro()); B(f'tira{i}b', -.5, L * .5 - 2.3, -.05, 1.0, 1.0, .32, ouro())
    # ---- bracos ----
    for w, k in LR:
        b = 'braco' + w; c = k * 1.0; P(b, None, (k * 5, 2, 0)); P('ombro' + w, b); B('ombro' + w, c - 2.15, -2.15, -2.15, 4.3, 7.2, 4.3, trama)
        for i, (y, r, W, D) in enumerate(((-2.5, -9, 5.5, 5.4), (-1.3, 13, 5.0, 5.0), (.3, 32, 4.4, 4.6))): # ombreira em tres laminas finas
            n = f'ombreira{w}{i}'; P(n, 'ombro' + w, (c - k * 1.9 + k * i * .5, y, 0), (0, 0, k * r)); meia(n, k, 0, -.3, -D / 2, W, .6, D, aco('linha') if i != 1 else aco()); meia(n, k, W - .35, -.45, -D / 2 - .1, .55, .85, D + .2, ouro())
        P('ponta' + w, f'ombreira{w}0', (k * 5.2, -.1, 0), (0, 0, k * -24)); meia('ponta' + w, k, 0, -.25, -1.5, 2.9, .5, 3.0, aco('linha')); P('ponta' + w + 'b', 'ponta' + w, (k * 2.7, 0, 0), (0, 0, k * -14)); meia('ponta' + w + 'b', k, 0, -.18, -.7, 2.4, .36, 1.4, ouro())
        P('manopla' + w, b); B('manopla' + w, c - 2.3, 4.1, -2.3, 4.6, 4.7, 4.6, {'*': aco('linha'), 'frente': aco('runas'), 'tras': aco()}); B('manopla' + w, c - 2.42, 3.75, -2.42, 4.84, .55, 4.84, ouro()); B('manopla' + w, c - 2.38, 8.55, -2.38, 4.76, .4, 4.76, ouro()); B('manopla' + w, c - 2.18, 8.9, -2.18, 4.36, 1.5, 4.36, aco())
        for i in range(4): B('manopla' + w, c - 2.0 + i * 1.04, 9.0, -2.4, .86, 1.0, .4, aco()); B('manopla' + w, c - 1.75 + i * 1.04, 9.9, -2.34, .36, .7, .34, ouro())
        P('lamina' + w, 'manopla' + w, (c + k * 2.3, 8.0, 0), (0, 0, k * 10)); B('lamina' + w, -.2, -6.2, -1.0, .4, 6.0, 2.0, aco()); P('lamina' + w + 'b', 'lamina' + w, (0, -6.0, 0), (0, 0, k * 6)); B('lamina' + w + 'b', -.15, -2.4, -.55, .3, 2.5, 1.1, ouro()); B('lamina' + w, -.3, -5.4, -.2, .6, 4.4, .4, luz)
    # ---- pernas ----
    for w, k in LR:
        b = 'perna' + w; P(b, None, (k * 1.9, 12, 0)); P('coxa' + w, b); B('coxa' + w, -2.12, .2, -2.12, 4.24, 5.6, 4.24, trama); P('coxote' + w, 'coxa' + w, (0, 1.0, -2.2), (-3, 0, 0)); B('coxote' + w, -1.9, 0, -.25, 3.8, 3.8, .6, aco('linha'))
        P('joelho' + w, b, (0, 5.5, -2.35), (-6, 0, 0)); P('joelho' + w + 'p', 'joelho' + w, (0, 0, 0), (0, 0, 45)); B('joelho' + w + 'p', -1.15, -1.15, -.4, 2.3, 2.3, .8, ouro()); B('joelho' + w + 'p', -.5, -.5, -.55, 1.0, 1.0, .4, luz)
        P('greva' + w, b); B('greva' + w, -2.24, 6.1, -2.24, 4.48, 4.9, 4.48, aco('linha')); P('quilha' + w, 'greva' + w, (0, 6.2, -2.3), (3, 0, 0)); B('quilha' + w, -.28, 0, -.55, .56, 4.8, .7, ouro())
        P('bota' + w, b); B('bota' + w, -2.3, 10.5, -2.5, 4.6, 1.6, 4.9, aco()); B('bota' + w, -2.36, 10.3, -2.4, 4.72, .4, 4.78, ouro()); P('biqueira' + w, 'bota' + w, (0, 11.5, -2.4), (0, 0, 0)); B('biqueira' + w, -1.6, -.6, -1.2, 3.2, 1.15, 1.3, aco()); B('biqueira' + w, -.75, -.4, -2.2, 1.5, .95, 1.2, ouro())
    return m

def boneco(): # so para a previa
    m = Molde('boneco', 128, 2); s = Mat(ramp(0x3A2A20, 0x8A6248, 0xC89878)); c = Mat(ramp(0x101828, 0x24385A, 0x3C5C90))
    for n, at, b, t in (('cabeca', (0, 0, 0), (-4, -8, -4, 8, 8, 8), s), ('corpo', (0, 0, 0), (-4, 0, -2, 8, 12, 4), c), ('bracoD', (-5, 2, 0), (-3, -2, -2, 4, 12, 4), s), ('bracoE', (5, 2, 0), (-1, -2, -2, 4, 12, 4), s), ('pernaD', (-1.9, 12, 0), (-2, 0, -2, 4, 12, 4), c), ('pernaE', (1.9, 12, 0), (-2, 0, -2, 4, 12, 4), c)): m.part(n, None, at); m.box(n, *b, t)
    return m

# ---- chefes ----
BRASA = 0xFF7A1E; ESC = ramp(0x120B0A, 0x2A1A17, 0x47302A, 0x6B4A3E, 0x977060, 0xD0AE98); LATAO = ramp(0x2A1608, 0x6A3C14, 0xA86A24, 0xDCA044, 0xFFD88A, 0xFFF4CC); CINZA = ramp(0x1C1614, 0x3A302C, 0x5C4E46, 0x807064)
esc = lambda luz=None, **k: Mat(ESC, BRASA, luz, **{'stain': CINZA, 'rough': .24, **k}); lat = lambda luz=None, **k: Mat(LATAO, BRASA, luz, spec=.4, metal=.7, rough=.08, **{'stain': ramp(0x3A2010, 0x5C3418), **k})
def morvane():
    m = Molde('morvane', 256, 7, 4); P, B = m.part, m.box
    P('raiz', None, (0, 24, 0)); P('quadril', 'raiz', (0, -19, 0)); B('quadril', -9, -4, -7, 18, 8, 14, esc(rivet=True)); B('quadril', -10, -5, -8, 20, 3, 16, lat(rivet=True))
    for w, k in (('D', -1), ('E', 1)):
        P('perna' + w, 'quadril', (k * 8, 1, 0)); B('perna' + w, -5, -2, -5.5, 10, 10, 11, esc('veias')); P('canela' + w, 'perna' + w, (0, 8, 0)); B('canela' + w, -4, 0, -4.5, 8, 7, 9, lat()); B('canela' + w, -6, 6, -8, 12, 4, 15, esc(rivet=True)); [B('canela' + w, -5 + i * 3.8, 7, -10, 2.6, 3, 3, lat()) for i in range(3)]
    P('tronco', 'quadril', (0, -4, 0)); B('tronco', -14, -24, -11, 28, 24, 22, {'*': esc(rivet=True), 'frente': esc()}); B('tronco', -15, -26, -12, 30, 4, 24, lat(rivet=True)); B('tronco', -15, -4, -12, 30, 4, 24, lat(rivet=True)); B('tronco', -11, -29, -9, 22, 3, 18, esc())
    P('boca', 'tronco', (0, -13, -11)); B('boca', -9, -7, -1.2, 18, 14, 1.4, esc('cheio')); [B('boca', -9.4 + i * 4.2, -8, -3, 2.0, 16, 2.4, lat()) for i in range(5)]; B('boca', -11, -9.5, -3.4, 22, 2.6, 3.4, lat(rivet=True)); B('boca', -11, 7, -3.4, 22, 2.6, 3.4, lat(rivet=True))
    P('queixo', 'boca', (0, 9, -2)); [(P(f'dente{i}', 'queixo', (-8 + i * 4, 0, -1.6), (-16, 0, 0)), B(f'dente{i}', -1.2, -4.2, -.8, 2.4, 4.4, 1.6, lat())) for i in range(5)]
    for x, z, h in ((-8, 7, 14), (8, 7, 18), (0, 9, 10)): n = f'chamine{x}'; P(n, 'tronco', (x, -28, z), (14, 0, x * .8)); B(n, -3.2, -h, -3.2, 6.4, h, 6.4, esc('veias')); B(n, -4, -h - 2, -4, 8, 3, 8, {'*': lat(), 'cima': esc('cheio')})
    P('cabeca', 'tronco', (0, -27, -10)); B('cabeca', -5.5, -7, -7, 11, 9, 10, esc(rivet=True)); B('cabeca', -8, -9, -8.5, 16, 3, 12, lat()); B('cabeca', -4.6, -4.6, -7.6, 3.4, 2.0, 1, esc('cheio')); B('cabeca', 1.2, -4.6, -7.6, 3.4, 2.0, 1, esc('cheio')); B('cabeca', -4, -1, -9, 8, 4, 3, lat())
    for w, k in (('D', -1), ('E', 1)): P('chifre' + w, 'cabeca', (k * 7, -8, -2), (0, 0, k * 38)); B('chifre' + w, -1.8, -8, -1.8, 3.6, 8, 3.6, lat()); P('chifre' + w + 'b', 'chifre' + w, (0, -7.5, 0), (0, 0, k * -48)); B('chifre' + w + 'b', -1.2, -7, -1.2, 2.4, 7.4, 2.4, esc('cheio'))
    for w, k in (('D', -1), ('E', 1)):
        P('braco' + w, 'tronco', (k * 18, -20, 0)); B('braco' + w, -7, -8, -8, 14, 12, 16, lat(rivet=True)); B('braco' + w, -4.5, 3, -4.5, 9, 11, 9, esc()); [B('braco' + w, -5.4, -11 + i * .1, -5 + i * 4, 10.8, 3.4, 2, esc('cheio')) for i in range(3)]
        P('mao' + w, 'braco' + w, (0, 14, 0)); B('mao' + w, -5.5, -1, -5.5, 11, 13, 11, esc('veias')); B('mao' + w, -6.2, 1, -6.2, 12.4, 3, 12.4, lat())
    P('marreta', 'maoD', (0, 12, 0)); B('marreta', -7, -1, -13, 14, 13, 26, esc(rivet=True)); B('marreta', -8, 0, -15, 16, 11, 4, lat(rivet=True)); B('marreta', -8, 0, 11, 16, 11, 4, lat(rivet=True)); B('marreta', -7.4, 4, -8, 14.8, 4, 16, esc('grade'))
    for i, (x, r) in enumerate(((-4, 16), (4, -16), (0, 0))): z = -4 if i < 2 else 5; P(f'garra{i}', 'maoE', (x, 11, z), (18 if i < 2 else -22, 0, r)); B(f'garra{i}', -1.8, 0, -2, 3.6, 8, 4, lat()); P(f'garra{i}b', f'garra{i}', (0, 7.5, 0), (-34 if i < 2 else 40, 0, -r)); B(f'garra{i}b', -1.4, 0, -1.6, 2.8, 7, 3.2, esc('cheio'))
    return m
MARE = 0x4FE6F0; NAC = ramp(0x081018, 0x12283A, 0x234A5E, 0x4A7C8A, 0x9AC4C4, 0xEAF6EE); PEROLA = ramp(0x4A4466, 0x8078A4, 0xB4ACC8, 0xE2DCE8, 0xFFFFFF)
nac = lambda luz=None, **k: Mat(NAC, MARE, luz, **{'stain': ramp(0x2A1E4A, 0x56408A, 0x8E78C0), 'rough': .22, 'spec': .35, **k}); per = lambda luz=None, **k: Mat(PEROLA, MARE, luz, spec=.4, **{'stain': ramp(0x2A5A66, 0x5EA0A8), **k})
def nacar():
    m = Molde('nacar', 256, 11, 4); P, B = m.part, m.box
    P('cabeca'); B('cabeca', -8, -8, -14, 16, 10, 22, nac()); B('cabeca', -6.5, -6, -26, 13, 7, 13, nac('veias')); B('cabeca', -7, -9.5, -12, 14, 2, 18, per()); B('cabeca', -5, -7.4, -25, 10, 1.6, 12, per())
    for w, k in (('D', -1), ('E', 1)):
        B('cabeca', k * 7.4 - 1.2, -5.6, -9, 2.4, 3.4, 4.4, nac('cheio')); B('cabeca', k * 7.0 - 1, -5, -15, 2, 1.8, 2.4, nac('cheio')); [(P(f'presa{w}{i}', 'cabeca', (k * 5.8, .6, -25 + i * 4), (-10, 0, k * 6)), B(f'presa{w}{i}', -.7, 0, -.7, 1.4, 5 - i * .8, 1.4, per())) for i in range(4)]
        P('crista' + w, 'cabeca', (k * 7, -6, 2), (0, k * 34, k * -20)); [(P(f'raio{w}{i}', 'crista' + w, (0, i * 3 - 3, 0), (i * 14 - 20, 0, 0)), B(f'raio{w}{i}', -.4, -1.4, 0, .8, 2.8, 17 - i * 2.5, {'*': nac(), 'dir': nac('meio' if i % 2 else 'veias'), 'esq': nac('veias')})) for i in range(4)]
    P('queixo', 'cabeca', (0, 2, -4)); B('queixo', -7, 0, -9, 14, 4, 14, nac()); B('queixo', -5.6, .4, -21, 11.2, 3, 13, nac()); B('queixo', -4.6, .2, -19, 9.2, .8, 16, Mat(ramp(0x2A0A2A, 0x5A1E50, 0x8A3A70), MARE, 'veias'))
    for w, k in (('D', -1), ('E', 1)): [(P(f'inf{w}{i}', 'queixo', (k * 4.8, .6, -20 + i * 4), (10, 0, k * -6)), B(f'inf{w}{i}', -.6, -4.2 + i * .6, -.6, 1.2, 4.4 - i * .6, 1.2, per())) for i in range(4)]
    P('isca', 'cabeca', (0, -9, -8), (-38, 0, 0)); B('isca', -.7, -12, -.7, 1.4, 12, 1.4, nac()); P('iscab', 'isca', (0, -12, 0), (70, 0, 0)); B('iscab', -.5, -9, -.5, 1, 9, 1, nac()); B('iscab', -2.2, -13, -2.2, 4.4, 4.4, 4.4, nac('cheio'))
    P('gomo', None, (0, 0, 0)); B('gomo', -7, -7, -8, 14, 14, 16, {'*': nac(), 'dir': nac('ponto'), 'esq': nac('ponto'), 'baixo': per()}); B('gomo', -7.8, -7.8, -7, 15.6, 15.6, 4, per()); P('dorso', 'gomo', (0, -7, 0), (-28, 0, 0)); B('dorso', -.6, -9, -3, 1.2, 9.5, 8, {'*': nac(), 'dir': nac('veias'), 'esq': nac('veias')})
    for w, k in (('D', -1), ('E', 1)): P('nadadeira' + w, 'gomo', (k * 7, 2, 0), (0, k * 25, k * 28)); B('nadadeira' + w, -11 if k < 0 else 0, -.5, -3, 11, 1, 8, nac('veias'))
    P('cauda', None, (0, 0, 0)); B('cauda', -4, -4, -8, 8, 8, 14, nac()); P('leque', 'cauda', (0, 0, 5)); [(P(f'leque{i}', 'leque', (0, 0, 0), (-52 + i * 26, 0, 0)), B(f'leque{i}', -.6, -2.6, 0, 1.2, 5.2, 22 - abs(i - 2) * 3, {'*': nac(), 'dir': nac('veias'), 'esq': nac('veias')})) for i in range(5)]
    return m
CHUMBO = ramp(0x101014, 0x24242C, 0x3E3E4A, 0x666676, 0xA0A0B4); OURO = ramp(0x4A3008, 0x9A6A18, 0xE0AC3C, 0xFFE08C, 0xFFFBE0); ALVO = ramp(0x8A8698, 0xBAB6C8, 0xE0DCE8, 0xF8F6FC, 0xFFFFFF)
VID = (0xFFC23C, 0xFF6E8E, 0x5AB4FF, 0xF6F0FF, 0xB07CFF, 0x5FE8C8); vit = lambda *c, **k: Mat(CHUMBO, c or VID, 'vitral', **k); ou = lambda luz=None, **k: Mat(OURO, 0xFFE9A0, luz, spec=.40, metal=.7, rough=.06, **k); alvo = lambda luz=None, **k: Mat(ALVO, 0xFFE9A0, luz, rough=.10, **k)
def serafel():
    m = Molde('serafel', 256, 13, 5); P, B = m.part, m.box
    P('tronco', None, (0, 0, 0)); B('tronco', -4.5, -13, -2.6, 9, 9, 5.2, vit()); B('tronco', -3.4, -4, -2.2, 6.8, 5, 4.4, ou()); B('tronco', -5.4, -14, -3.2, 10.8, 2, 6.4, ou()); B('tronco', -1.3, -12, -3.4, 2.6, 7, 1, ou('cheio'))
    P('saia', 'tronco', (0, 1, 0)); [(P(f'pano{i}', 'saia', (math.sin(a) * 3, 0, -math.cos(a) * 3), (0, -math.degrees(a), 0)), P(f'pano{i}x', f'pano{i}', (0, 0, 0), (-13, 0, 0)), B(f'pano{i}x', -2.4, 0, -.4, 4.8, 13, .8, vit(0xF6F0FF, 0x5AB4FF, 0xB07CFF)), P(f'pano{i}y', f'pano{i}x', (0, 13, 0), (9, 0, 0)), B(f'pano{i}y', -1.8, 0, -.3, 3.6, 9, .6, vit(0xFFC23C, 0xFF6E8E))) for i in range(8) for a in [i * math.pi / 4]]
    P('cabeca', 'tronco', (0, -14, 0)); B('cabeca', -1.4, -2, -1.4, 2.8, 2.4, 2.8, ou()); B('cabeca', -3.4, -9.4, -3.4, 6.8, 7.8, 6.8, {'*': ou(), 'frente': alvo()}); B('cabeca', -.5, -9.6, -4.1, 1, 8, .9, ou()); P('olhos', 'cabeca', (0, -5.6, -3.6)); B('olhos', -2.6, -.4, -.2, 1.8, .8, .4, ou('cheio')); B('olhos', .8, -.4, -.2, 1.8, .8, .4, ou('cheio'))
    for i in range(7): a = (i - 3) * 22; P(f'raio{i}', 'cabeca', (0, -7.5, .5), (0, 0, a)); B(f'raio{i}', -.6, -9 + abs(i - 3) * .9, -.4, 1.2, 7 - abs(i - 3) * .9, .8, vit(0xFFC23C, 0xFFF0B0) if i % 2 else ou())
    P('halo', 'cabeca', (0, -7, 5)); [(P(f'halo{i}', 'halo', (0, 0, 0), (0, 0, i * 30)), B(f'halo{i}', -2.2, -11.4, -.4, 4.4, 1.3, .8, ou('cheio' if i % 3 == 0 else None)), B(f'halo{i}', -.6, -14 - (i % 2) * 2, -.3, 1.2, 3 + (i % 2) * 2, .6, ou())) for i in range(12)]
    for w, k in (('D', -1), ('E', 1)):
        P('braco' + w, 'tronco', (k * 5.6, -12, 0), (0, 0, k * -10)); B('braco' + w, -1.5, -1, -1.5, 3, 9, 3, alvo()); B('braco' + w, -2.2, -2, -2.2, 4.4, 3.4, 4.4, ou()); P('mao' + w, 'braco' + w, (0, 8, 0)); B('mao' + w, -1.3, 0, -1.3, 2.6, 8, 2.6, vit(0x5AB4FF, 0xF6F0FF)); B('mao' + w, -1.8, 1, -1.8, 3.6, 1.4, 3.6, ou())
        for j, (y, z, L, sz) in enumerate(((-12, 38, 1.0, 1.), (-9, 4, 1.15, 1.1), (-5, -32, .85, .9))):
            n = f'asa{w}{j}'; P(n, 'tronco', (k * 1.6, y, 3), (0, k * 22, k * -z)); B(n, 0 if k > 0 else -13 * L, -.9, -.6, 13 * L, 1.8, 1.4, ou()); P(n + 'b', n, (k * 13 * L, 0, 0), (0, k * 10, k * 26)); B(n + 'b', 0 if k > 0 else -11 * L, -.7, -.5, 11 * L, 1.4, 1.1, ou())
            [(P(f'{n}p{q}', n, (k * (3 + q * 3.2) * L, .4, 0), (0, 0, k * (-6 - q * 4))), B(f'{n}p{q}', -1.6, 0, -.3, 3.2, (11 + q * 2.4) * sz, .6, vit(*(VID[(j + q) % 6], VID[(j + q + 2) % 6], 0xF6F0FF)))) for q in range(4)]
            [(P(f'{n}r{q}', n + 'b', (k * (1.4 + q * 3.2) * L, .4, 0), (0, 0, k * (-14 - q * 9))), B(f'{n}r{q}', -1.5, 0, -.3, 3.0, (20 - q * 1.6) * sz, .6, vit(*(VID[(j + q + 1) % 6], VID[(j + q + 3) % 6])))) for q in range(4)]
    return m
def humano(P, k=1.): # esqueleto com cintura, cotovelo e joelho: raiz no quadril, tudo de cima preso ao tronco
    P('raiz', None, (0, 12, 0)); P('tronco', 'raiz'); P('corpo', 'tronco', (0, -12, 0)); P('cabeca', 'tronco', (0, -12, 0))
def rei(): # o corpo que ninguem ve dentro da armadura, a espada e o manto
    m = Molde('rei', 128, 17, 6); P, B = m.part, m.box; v = Mat(NEGRO, JADE, 'veias', rough=.12, bevel=.02, spec=0); humano(P)
    B('cabeca', -3.8, -7.8, -3.8, 7.6, 7.6, 7.6, v); B('corpo', -3.8, .2, -1.8, 7.6, 11.6, 3.6, v)
    for w, k in (('D', -1), ('E', 1)):
        P('braco' + w, 'tronco', (k * 5, -10, 0)); B('braco' + w, k - 1.8, -1.8, -1.8, 3.6, 6.4, 3.6, v); P('anteb' + w, 'braco' + w, (k, 3.6, 0)); B('anteb' + w, -1.75, -1.2, -1.75, 3.5, 7.4, 3.5, v)
        P('perna' + w, 'raiz', (k * 1.9, 0, 0)); B('perna' + w, -1.8, 0, -1.8, 3.6, 6.4, 3.6, v); P('canela' + w, 'perna' + w, (0, 5.8, 0)); B('canela' + w, -1.75, -.6, -1.75, 3.5, 6.6, 3.5, v)
    pano = Mat(PANO, JADE, 'veias', rough=.3, bevel=.05, spec=.05, forca=.55); P('manto', 'corpo', (0, .2, 3.2), (8, 0, 0)); B('manto', -6, 0, 0, 12, 11, .5, pano); P('mantob', 'manto', (0, 11, 0), (8, 0, 0)); B('mantob', -7, 0, 0, 14, 12, .5, pano)
    # a lamina sai da mao para a FRENTE (-90) e o fio fica em pe, como numa espada segurada de verdade
    P('espada', 'antebD', (0, 5.6, -.4), (-90, 0, 0)); P('lamina', 'espada', (0, 0, 0), (0, 90, 0)); B('lamina', -.8, -5, -.8, 1.6, 9, 1.6, ouro()); B('lamina', -4.5, 3.6, -1.1, 9, 1.8, 2.2, ouro('ponto')); B('lamina', -2.0, 5, -.5, 4, 24, 1.0, {'*': aco(), 'frente': aco('runas'), 'tras': aco('runas')}); P('espadap', 'lamina', (0, 29, 0), (0, 0, 45)); B('espadap', -1.45, -1.45, -.45, 2.9, 2.9, .9, aco('cheio')); B('lamina', -1.1, -7, -1.1, 2.2, 2.2, 2.2, ouro('cheio'))
    return m
def armadura_rei(): # a mesma armadura, montada no esqueleto do rei (cotovelo, joelho e cintura)
    m = armadura(); m.name = 'armadura_rei'; old = m.parts; m.parts = {}; humano(m.part)
    for w, k in (('D', -1), ('E', 1)): m.part('braco' + w, 'tronco', (k * 5, -10, 0)); m.part('anteb' + w, 'braco' + w, (k, 3.6, 0)); m.part('perna' + w, 'raiz', (k * 1.9, 0, 0)); m.part('canela' + w, 'perna' + w, (0, 5.8, 0))
    for n, q in old.items():
        if n in m.parts: m.parts[n]['c'] = q['c']; continue
        if n[:-1] == 'manopla': q['pai'] = 'anteb' + n[-1]; q['at'] = [-v for v in m.parts[q['pai']]['at']]
        if n[:-1] in ('greva', 'bota'): q['pai'] = 'canela' + n[-1]; q['at'] = [-v for v in m.parts[q['pai']]['at']]
        m.parts[n] = q
    return m
# ---- criaturas ----
def sentinela():
    m = Molde('sentinela', 128, 19, 5); P, B = m.part, m.box
    humano(P); B('cabeca', -4, -8, -4, 8, 8, 8, {'*': ferro(), 'frente': ferro()}); B('cabeca', -4.6, -8.8, -4.6, 9.2, 3, 9.2, bronze()); B('cabeca', -.7, -12, -4.9, 1.4, 5, 9.8, bronze()); B('cabeca', -3.4, -4.6, -4.5, 6.8, 1.2, .8, luz); B('cabeca', -.7, -5.6, -5.1, 1.4, 6, 1.2, bronze())
    B('corpo', -4.6, 0, -2.6, 9.2, 8, 5.2, ferro('linha')); B('corpo', -4, 8, -2.2, 8, 4, 4.4, malha); B('corpo', -4.6, 9.6, -2.7, 9.2, 1.6, 5.4, bronze('ponto')); [(P(f'aba{i}', 'corpo', (x, 11, z), (0, ry, 0)), P(f'aba{i}x', f'aba{i}', (0, 0, 0), (-10, 0, 0)), B(f'aba{i}x', -2.1, 0, -.4, 4.2, 5.5, .8, ferro('linha'))) for i, (x, z, ry) in enumerate(((-2.4, -2.7, 0), (2.4, -2.7, 0), (-2.4, 2.7, 180), (2.4, 2.7, 180)))]
    for w, k in (('D', -1), ('E', 1)):
        P('braco' + w, 'tronco', (k * 5.6, -10, 0)); c = k * .8; B('braco' + w, c - 1.8, -1, -1.8, 3.6, 6, 3.6, malha); B('braco' + w, c - 2.8, -2.8, -2.8, 5.6, 3.6, 5.6, bronze(rivet=True)); P('anteb' + w, 'braco' + w, (c, 3.9, 0)); B('anteb' + w, -1.7, -1, -1.7, 3.4, 7.1, 3.4, malha); B('anteb' + w, -2.2, .5, -2.2, 4.4, 4.4, 4.4, ferro('linha'))
        P('perna' + w, 'raiz', (k * 2.1, 0, 0)); B('perna' + w, -1.9, 0, -1.9, 3.8, 6, 3.8, malha); P('canela' + w, 'perna' + w, (0, 5.4, 0)); B('canela' + w, -2.3, -.4, -2.3, 4.6, 5.4, 4.6, ferro('linha')); B('canela' + w, -2.4, 4.6, -3.2, 4.8, 2, 5.6, bronze())
    # a ponta da alabarda vai para a FRENTE da mao (-90) e o machado olha para baixo
    P('alabarda', 'antebD', (0, 5.0, -.4), (-90, 0, 0)); P('haste', 'alabarda', (0, 0, 0), (0, 180, 0)); B('haste', -.6, -14, -.6, 1.2, 34, 1.2, Mat(ramp(0x1C120A, 0x3C2814, 0x5C4022))); B('haste', -.5, 16, -6, 1.0, 7, 6, {'*': ferro(), 'dir': ferro('ponto'), 'esq': ferro('ponto')}); B('haste', -.5, 17.5, .5, 1.0, 3, 4, ferro()); B('haste', -.7, 20, -.7, 1.4, 7, 1.4, luz)
    return m
def fagulha():
    m = Molde('fagulha', 128, 23, 5); P, B = m.part, m.box
    P('corpo', None, (0, 17, 0)); B('corpo', -4.5, -4, -5, 9, 5.5, 10, esc('veias')); P('casca', 'corpo', (0, -3.6, -3)); [(P('casca' + w, 'casca', (0, 0, 0), (0, 0, k * 6)), B('casca' + w, -5 if k < 0 else 0, -1.8, -1, 5, 3, 10, lat(rivet=True))) for w, k in (('D', -1), ('E', 1))]; B('corpo', -2.6, -5.6, 5, 5.2, 5, 1.4, esc('cheio'))
    P('cabeca', 'corpo', (0, -1.6, -5)); B('cabeca', -3, -2.4, -4, 6, 4.4, 4.4, esc()); B('cabeca', -2.7, -1.5, -4.4, 1.8, 1.4, .8, esc('cheio')); B('cabeca', .9, -1.5, -4.4, 1.8, 1.4, .8, esc('cheio')); [(P('tenaz' + w, 'cabeca', (k * 2.2, 1, -4), (0, k * 20, 0)), B('tenaz' + w, -.6, -.6, -4.6, 1.2, 1.2, 4.8, lat())) for w, k in (('D', -1), ('E', 1))]
    for w, k in (('D', -1), ('E', 1)): [(P(f'pata{w}{i}', 'corpo', (k * 4, .5, -3 + i * 3), (0, k * (i - 1) * -26, k * -34)), B(f'pata{w}{i}', 0 if k > 0 else -5, -.6, -.6, 5, 1.2, 1.2, lat()), P(f'pata{w}{i}b', f'pata{w}{i}', (k * 5, 0, 0), (0, 0, k * 76)), B(f'pata{w}{i}b', 0 if k > 0 else -7, -.5, -.5, 7, 1, 1, esc())) for i in range(3)]
    return m
def lanterna():
    m = Molde('lanterna', 128, 29, 5); P, B = m.part, m.box; sino = Mat(NAC, MARE, 'veias', stain=ramp(0x3A2A6A, 0x7A64B0), rough=.2, spec=.5)
    P('sino', None, (0, 12, 0)); B('sino', -5, -7, -5, 10, 6, 10, sino); B('sino', -6, -2, -6, 12, 2.4, 12, per()); B('sino', -3.4, -9, -3.4, 6.8, 2.4, 6.8, nac('ponto')); B('sino', -2.4, -.6, -2.4, 4.8, 4, 4.8, nac('cheio')); [B('sino', x - .7, -4.6, -5.5, 1.4, 1.4, .8, nac('cheio')) for x in (-2.2, 2.2)]
    for i in range(8): a = i * math.pi / 4; L = 9 if i % 2 else 13; P(f'fio{i}', 'sino', (math.sin(a) * 4.6, .4, -math.cos(a) * 4.6), (0, -math.degrees(a), 0)); B(f'fio{i}', -.7, 0, -.4, 1.4, L * .5, .8, nac()); P(f'fio{i}b', f'fio{i}', (0, L * .5, 0)); B(f'fio{i}b', -.5, 0, -.3, 1, L * .5, .6, nac('cheio' if i % 2 else 'meio'))
    return m
def estilhaco():
    m = Molde('estilhaco', 128, 31, 5); P, B = m.part, m.box
    P('corpo', None, (0, 15, 0)); P('nucleo', 'corpo', (0, 0, 0), (45, 0, 45)); B('nucleo', -2, -2, -2, 4, 4, 4, ou('cheio')); B('corpo', -.6, -7, -.6, 1.2, 14, 1.2, ou()); P('bico', 'corpo', (0, -1, -3), (20, 0, 0)); B('bico', -.8, -.8, -5, 1.6, 1.6, 6, vit(0xFFC23C, 0xFF6E8E))
    for w, k in (('D', -1), ('E', 1)): [(P(f'asa{w}{i}', 'corpo', (k * 1.4, -3 + i * 3.4, .6), (0, k * 16, k * (-28 + i * 30))), B(f'asa{w}{i}', 0 if k > 0 else -12 + i * 2, -1.8, -.3, 12 - i * 2, 3.6 - i * .5, .6, vit(*(VID[i], VID[i + 2], VID[i + 3])))) for i in range(3)]
    P('cauda', 'corpo', (0, 5, 1), (-20, 0, 0)); [(P(f'cauda{i}', 'cauda', (0, 0, 0), (0, 0, (i - 1) * 22)), B(f'cauda{i}', -1.2, 0, -.25, 2.4, 10 - abs(i - 1) * 2, .5, vit(VID[(i * 2) % 6], VID[(i * 2 + 1) % 6]))) for i in range(3)]
    return m
# ---- miticos (em pe, cabo no meio) ----
COURO = Mat(ramp(0x140C08, 0x2E1C12, 0x4C3020, 0x6E4A32), stripe=2, rough=.2)
def malho():
    m = Molde('malho', 128, 37, 6); P, B = m.part, m.box; P('tudo'); B('tudo', -.9, -10, -.9, 1.8, 25, 1.8, COURO); B('tudo', -1.4, 13.6, -1.4, 2.8, 2.6, 2.8, lat('ponto')); B('tudo', -1.3, 2, -1.3, 2.6, 1.2, 2.6, lat())
    P('cabeca', 'tudo', (0, -11, 0)); B('cabeca', -3.4, -4, -6, 6.8, 8, 12, esc(rivet=True)); B('cabeca', -4, -4.6, -8, 8, 9.2, 3, lat(rivet=True)); B('cabeca', -4, -4.6, 5, 8, 9.2, 3, lat(rivet=True)); B('cabeca', -3.7, -1.4, -4.4, 7.4, 2.8, 8.8, esc('grade')); B('cabeca', -1.6, -7, -1.6, 3.2, 3.4, 3.2, lat()); P('chama', 'cabeca', (0, -8, 0), (0, 45, 0)); B('chama', -1.1, -2, -1.1, 2.2, 3.4, 2.2, esc('cheio')); return m
def fisga():
    m = Molde('fisga', 128, 41, 6); P, B = m.part, m.box; P('tudo'); B('tudo', -.7, -12, -.7, 1.4, 28, 1.4, nac('veias')); B('tudo', -1.1, -1, -1.1, 2.2, 6, 2.2, COURO); B('tudo', -1.2, 15, -1.2, 2.4, 2.4, 2.4, per('ponto')); B('tudo', -1.6, -13, -1.6, 3.2, 3, 3.2, per())
    P('ponta', 'tudo', (0, -13, 0)); B('ponta', -.9, -9, -.5, 1.8, 9.4, 1, nac('meio')); P('pontab', 'ponta', (0, -9, 0), (0, 0, 45)); B('pontab', -.9, -.9, -.45, 1.8, 1.8, .9, nac('cheio'))
    for w, k in (('D', -1), ('E', 1)): P('gancho' + w, 'ponta', (0, 0, 0), (0, 0, k * 46)); B('gancho' + w, -.7, -6, -.45, 1.4, 6.4, .9, nac()); P('gancho' + w + 'b', 'gancho' + w, (0, -5.6, 0), (0, 0, k * -56)); B('gancho' + w + 'b', -.55, -5.6, -.4, 1.1, 5.8, .8, per()); P('farpa' + w, 'gancho' + w + 'b', (0, -4.6, 0), (0, 0, k * -140)); B('farpa' + w, -.35, -2.6, -.3, .7, 2.8, .6, nac('cheio'))
    return m
def arco(): # dois ramos em curva que afinam ate a ponta, penas de vidro de uma cor so e um fio de luz
    m = Molde('arco', 128, 43, 8); P, B = m.part, m.box; P('tudo'); B('tudo', -.95, -2.9, -1.0, 1.9, 5.8, 2.0, COURO); B('tudo', -1.2, -3.5, -1.3, 2.4, .9, 2.6, ou()); B('tudo', -1.2, 2.6, -1.3, 2.4, .9, 2.6, ou()); P('olho', 'tudo', (0, 0, -1.3), (0, 0, 45)); B('olho', -.8, -.8, -.5, 1.6, 1.6, .8, ou('cheio'))
    vidro = lambda c: Mat(np.array([rgb(c) * .18, rgb(c) * .5, rgb(c) * .9, rgb(c) * .6 + 102]), c, 'cheio', rough=.10, spec=.5, forca=.62); G = (26, 9, 7, 5, -58); Ls = (3.8, 3.8, 3.6, 3.2, 2.2)
    for w, k in (('C', -1), ('B', 1)):
        pai, y, z, ang = 'tudo', 0., 0., 0.
        for i, (g, L) in enumerate(zip(G, Ls)):
            n = 'g' + w + ('' if i == 0 else str(i)); P(n, pai, (0, k * (3.0 if i == 0 else Ls[i - 1] - .15), 0), (k * g, 0, 0)); W = 1.5 - i * .19; D = 1.8 - i * .22; B(n, -W / 2, 0 if k > 0 else -L, -D / 2, W, L, D, ou() if i < 4 else ou('meio')); B(n, -W / 2 - .12, (L - .55) * k - (.5 if k < 0 else 0), -D / 2 - .12, W + .24, .5, D + .24, per())
            if i in (1, 2, 3):
                for q in (0, 1): a = f'v{w}{i}{q}'; E = 5.6 - i * .8 - q * .5; P(a, n, (0, k * (.3 + q * 1.7), -D / 2 + .3), (k * -(58 - i * 5), 0, 0)); B(a, -.22, 0 if k > 0 else -E, -.75, .44, E, 1.5, vidro(VID[(i * 2 + q) % 6]))
            y0 = (3.0 if i == 0 else Ls[i - 1] - .15); a = math.radians(ang); y += y0 * math.cos(a); z += y0 * math.sin(a); ang += g; pai = n
        a = math.radians(ang); y += (Ls[4] - .3) * math.cos(a); z += (Ls[4] - .3) * math.sin(a); H = math.hypot(y, 0); P('fio' + w, pai, (0, k * (Ls[4] - .3), 0), (k * -ang, 0, 0)); B('fio' + w, -.11, -H if k > 0 else 0, -.11, .22, H, .22, Mat(ramp(0xFFE9A0, 0xFFFFFF), 0xFFF2C0, 'cheio'))
    return m
def ampulheta():
    m = Molde('ampulheta', 128, 47, 6); P, B = m.part, m.box; areia = Mat(ramp(0x0C2A1A, 0x1E7A48, 0x54D88A, 0xCCFFE0), JADE, 'cheio'); vidro = Mat(ramp(0x24443C, 0x4A7A6C, 0x9CD0BE, 0xEFFFF8), JADE, None, spec=.6, rough=.08)
    P('tudo'); B('tudo', -4.4, -8, -4.4, 8.8, 1.6, 8.8, ferro('linha')); B('tudo', -4.4, 6.4, -4.4, 8.8, 1.6, 8.8, ferro('linha')); B('tudo', -3.6, -9, -3.6, 7.2, 1, 7.2, bronze('ponto')); B('tudo', -3.6, 8, -3.6, 7.2, 1, 7.2, bronze('ponto'))
    for i, h in enumerate((2.6, 2.0, 1.2)): r = (3.0, 2.2, 1.2)[i]; y = (-6.4, -3.8, -1.8)[i]; B('tudo', -r, y, -r, 2 * r, h, 2 * r, areia if i == 1 else vidro); B('tudo', -r, -y - h, -r, 2 * r, h, 2 * r, areia if i != 1 else vidro)
    B('tudo', -.6, -.8, -.6, 1.2, 1.6, 1.2, bronze()); [B('tudo', x - .55, -6.4, z - .55, 1.1, 12.8, 1.1, bronze()) for x in (-3.7, 3.7) for z in (-3.7, 3.7)]; return m
def selo(): # medalhao: dois aros fixos, o anel de runas que corre entre eles, e uma esmeralda lapidada no meio
    m = Molde('selo', 256, 53, 8); P, B = m.part, m.box
    def anel(n, r, w, q, mats, z=-.45, d=.9, off=0.): [(P(f'{n}{i}', n.rstrip('xyz'), (0, 0, 0), (0, 0, (i + off) * 360 / q)), B(f'{n}{i}', -(r + w / 2) * math.tan(math.pi / q), -r - w / 2, z - (i % 2) * .012, 2 * (r + w / 2) * math.tan(math.pi / q), w, d, mats[i % len(mats)])) for i in range(q)]
    P('anelA'); P('fundo', 'anelA'); P('fundob', 'anelA', (0, 0, 0), (0, 0, 45)); B('fundo', -4.1, -4.1, .1, 8.2, 8.2, .62, {'*': malha, 'tras': aco('linha')}); B('fundob', -4.1, -4.1, .12, 8.2, 8.2, .46, malha)
    anel('anelAx', 5.65, 1.1, 16, (ouro(),), -.75, 1.5); anel('anelAy', 3.2, .55, 12, (ouro(),), -.85, 1.1)
    P('anelB'); anel('anelB', 4.25, 1.5, 12, (aco('runas'), aco()), -.4, .7)
    for i in range(4): # a pena de cada canto: a de baixo e a maior, como um pingente
        L = (1.7, 1.3, 2.6, 1.3)[i]; n = f'bico{i}'; P(n, 'anelA', (0, 0, 0), (0, 0, i * 90)); B(n, -1.25, -6.1 - .9, -.85, 2.5, 1.7, 1.7, ouro()); B(n, -.85, -7.0 - L * .55, -.6, 1.7, L * .6, 1.2, aco('meio') if i == 2 else aco()); B(n, -.42, -7.0 - L, -.42, .84, L * .5, .84, ouro())
        n = f'cravo{i}'; P(n, 'anelA', (0, 0, 0), (0, 0, i * 90 + 45)); P(n + 'b', n, (0, -5.7, -.75), (0, 0, 45)); B(n + 'b', -.62, -.62, -.3, 1.24, 1.24, .6, gema)
    P('anelC'); anel('anelC', 7.55, .34, 24, (ouro(),), -.17, .34)
    P('cristal'); B('cristal', -1.75, -2.35, -1.2, 3.5, 4.7, 1.4, gema); B('cristal', -1.3, -1.85, -1.75, 2.6, 3.7, .6, gema)
    [B('cristal', x - .38, y - .38, -1.55, .76, .76, 1.6, ouro()) for x in (-1.7, 1.7) for y in (-2.3, 2.3)]; return m

ALL = [armadura, armadura_rei, morvane, nacar, serafel, rei, sentinela, fagulha, lanterna, estilhaco, malho, fisga, arco, ampulheta, selo]
if __name__ == '__main__':
    want = [a for a in sys.argv[1:] if a != 'previa']; os.makedirs('/tmp/previa', exist_ok=True)
    for f in ALL:
        if want and f.__name__ not in want: continue
        m = f(); m.save('armadura' if f is armadura_rei else None)
        if 'previa' in sys.argv:
            ms = [(m, {}, (0, 0, 0))]
            if f is armadura: b = boneco(); b.paint(); ms = [(b, {}, (0, 0, 0))] + ms
            if f is rei: a = armadura_rei(); a.paint(); ms = [(a, {}, (0, 0, 0))] + ms
            previa(ms, f'/tmp/previa/{m.name}.jpg', angles=(28, 150), S=520)
