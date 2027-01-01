"""Blocos da 6.1: lampada com moldura e runa acesa, e os blocos de metal/gema com lapidacao."""
import os, numpy as np
from PIL import Image
T = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/glyphmagic/textures/block/')
def rgb(h): return np.array([h >> 16 & 255, h >> 8 & 255, h & 255], float)
def save(n, a): Image.fromarray(np.clip(np.dstack([a, np.full(a.shape[:2], 255.)]), 0, 255).astype('u1')).save(T + n + '.png')
y, x = np.mgrid[0:16, 0:16]; e = np.minimum.reduce([x, y, 15 - x, 15 - y]); rs = np.random.RandomState(7)
def ramp(r, t):
    r = np.array([rgb(h) for h in r]); i = np.clip(np.round(t), 0, len(r) - 1).astype(int); return r[i]
def lapidado(n, r): # moldura chanfrada, quatro facetas e um losango no meio; r: 6 tons do escuro ao claro
    t = np.full((16, 16), 2.); dx, dy = x - 7.5, y - 7.5
    t[(abs(dy) >= abs(dx)) & (dy < 0)] = 4; t[(abs(dy) >= abs(dx)) & (dy > 0)] = 1; t[(abs(dx) > abs(dy)) & (dx < 0)] = 3; t[(abs(dx) > abs(dy)) & (dx > 0)] = 2
    d = abs(dx) + abs(dy); t[d < 5] = 3; t[(d < 5) & (dx + dy < -1)] = 4; t[(d < 5) & (dx + dy > 2)] = 2; t[(d >= 5) & (d < 6)] = 1
    t[e == 2] = 1; t[e == 1] = 3; t[e == 0] = 0; up = (e == 1) & ((y == 1) | (x == 1)); t[up] = 4; t[(e == 1) & ~up] = 2
    for p in ((1, 1), (5, 6), (6, 5)): t[p] = 5
    t[(e > 1) & (d >= 6) & (rs.rand(16, 16) < .10)] += 1; save(n, ramp(r, t))
lapidado('estelita_bloco', (0x4A2A06, 0x8A5A12, 0xC88C22, 0xE8B844, 0xFFDE86, 0xFFFBE0)); lapidado('verdete_bloco', (0x04241A, 0x0A5236, 0x12844E, 0x22B66C, 0x6EEBA4, 0xE8FFF2))
lapidado('nulita_bloco', (0x0E0A1C, 0x241B3E, 0x3C2E62, 0x5A4690, 0x8E78CC, 0xFF6E92)); lapidado('runita_bloco', (0x0A1C52, 0x1C4298, 0x2F6CD0, 0x5096F0, 0x9CCBFF, 0xF4FBFF))
# lampada: caixa escura com cantoneiras de latao, vidro que clareia para o meio e a runa em branco
d = np.hypot(x - 7.5, y - 7.5); a = ramp((0xF4FFFF, 0xC4F4FF, 0x8CDCFF, 0x58B4F4, 0x3A86DC, 0x2C5EB8), d / 1.55)
a[e == 0] = rgb(0x120E22); a[e == 1] = rgb(0x2A2248); a[(e == 1) & ((x == 1) | (y == 1))] = rgb(0x40366A)
canto = (np.minimum(x, 15 - x) + np.minimum(y, 15 - y) < 6) & (e < 3); a[canto] = rgb(0xB07E30); a[canto & (e == 0)] = rgb(0x5A3A12); a[canto & (e == 1) & ((x == 1) | (y == 1))] = rgb(0xF2CE7C)
for px, py in ((7, 4), (8, 4), (6, 5), (9, 5), (5, 6), (10, 6), (7, 6), (8, 6), (7, 7), (8, 7), (7, 8), (8, 8), (6, 9), (9, 9), (7, 10), (8, 10), (7, 11), (8, 11), (5, 7), (10, 7)): a[py, px] = rgb(0x2A62C8) if (px, py) in ((5, 7), (10, 7)) else rgb(0x1F4FB4)
save('lampada_runica', a)
