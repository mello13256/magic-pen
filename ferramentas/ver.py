"""Mostra uma estrutura sem abrir o jogo: cubos coloridos de dois angulos, cortes, e um teste de caminhada."""
import math, collections, numpy as np, moderngl, sys, re
from PIL import Image
COR = [('lava', 0xFF8A20), ('magma', 0xD8601C), ('escoria_ti', 0x2C221E), ('escoria', 0x352A24), ('verdete', 0x2FA074), ('oxidized', 0x4FA08A), ('weathered', 0x6A9A72), ('nacar', 0x1E5A5E), ('alabastro', 0xEAE2D8), ('vitral', 0xC87AB0), ('porta_selo', 0x40FF90), ('altar', 0xFFFF40), ('deepslate', 0x4A4A50), ('blackstone', 0x302C34), ('basalt', 0x4C4A50), ('dark_oak', 0x3E2A14), ('spruce', 0x6E5030), ('oak', 0xA88652), ('birch', 0xC8B47A), ('crimson', 0x6A3048), ('mangrove', 0x7A3630), ('white_wool', 0xF0F0F0), ('green_wool', 0x4A6A22), ('lime', 0x78BC20), ('gray_wool', 0x484C50), ('black', 0x18181C), ('red', 0xA02A24), ('gold', 0xF4D040), ('quartz', 0xECE6DE), ('calcite', 0xDEE0DC), ('stained_glass', 0xD89050), ('glass', 0xC8E0E8), ('stone', 0x808080), ('andesite', 0x888888), ('grass', 0x6AA040), ('moss', 0x5A7A2E), ('dirt', 0x7A5A3C), ('gravel', 0x847E7C), ('sand', 0xDCD0A0), ('lantern', 0xFFE080), ('spawner', 0xFF20FF), ('chest', 0xFF3030), ('copper', 0xC06A4A), ('brick', 0x96604E), ('book', 0x8A6A3A), ('iron', 0xD0D0D0), ('leaves', 0x4A8030), ('prismarine', 0x60A090), ('sea_lantern', 0xD0F0E8), ('glow', 0xF0D080), ('shroom', 0xF0B070), ('purple', 0x7A3AA0), ('water', 0x3050C0), ('ice', 0x90B0F0), ('barrel', 0x8A6236), ('bone', 0xE0DCC8), ('chain', 0x3A4048), ('wool', 0xD0D0D0), ('terracotta', 0x9A5A40)]
def cor(n):
    if n.endswith('stairs'): n = n[:-7]
    for k, c in COR:
        if k in n: return c
    return 0xA0A0A0
_c = None
def ver(s, path, angs=((35, 28), (215, 20)), cut=None, S=900):
    global _c
    b = {k: v[0] for k, v in s.b.items() if v[0] != 'minecraft:air' and (cut is None or cut(*k))}; V = []
    DIR = [((1, 0, 0), .80, [(1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)]), ((-1, 0, 0), .62, [(0, 0, 0), (0, 1, 0), (0, 1, 1), (0, 0, 1)]), ((0, 1, 0), 1., [(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)]), ((0, -1, 0), .42, [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)]), ((0, 0, 1), .72, [(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)]), ((0, 0, -1), .70, [(0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)])]
    for (x, y, z), n in b.items():
        c = cor(n); j = .92 + ((x * 7 + y * 13 + z * 5) % 9) * .02; rgb = [(c >> q & 255) / 255 * j for q in (16, 8, 0)]
        for d, l, q in DIR:
            if (x + d[0], y + d[1], z + d[2]) not in b:
                for i in (0, 1, 2, 0, 2, 3): V += [x + q[i][0], y + q[i][1], z + q[i][2], rgb[0] * l, rgb[1] * l, rgb[2] * l]
    c = _c = _c or moderngl.create_context(standalone=True, backend='egl'); a = np.array(V, 'f4'); p = a.reshape(-1, 6)[:, :3]; lo, hi = p.min(0), p.max(0); mid = (lo + hi) / 2; size = np.linalg.norm(hi - lo) * .50
    pr = c.program(vertex_shader='#version 330\nin vec3 p;in vec3 c;uniform mat4 M;out vec3 C;void main(){gl_Position=M*vec4(p,1);C=c;}', fragment_shader='#version 330\nin vec3 C;out vec4 o;void main(){o=vec4(C,1);}')
    fb = c.framebuffer([c.texture((S * 2, S * 2), 4)], c.depth_renderbuffer((S * 2, S * 2))); W = Image.new('RGB', (S * len(angs), S)); vb = c.vertex_array(pr, [(c.buffer(a.tobytes()), '3f 3f', 'p', 'c')])
    for k, (an, el) in enumerate(angs):
        A, el = math.radians(an), math.radians(el); f = np.array([math.sin(A) * math.cos(el), -math.sin(el), math.cos(A) * math.cos(el)]); r = np.cross(f, [0, 1, 0]); r /= np.linalg.norm(r); u = np.cross(r, f); m = np.eye(4); m[0, :3] = r / size; m[1, :3] = u / size; m[2, :3] = f / (size * 4); m[:3, 3] = -m[:3, :3] @ mid
        fb.use(); fb.clear(.45, .58, .74, 1, depth=1.); c.enable(moderngl.DEPTH_TEST); pr['M'].write(m.T.astype('f4').tobytes()); vb.render(moderngl.TRIANGLES); W.paste(Image.frombytes('RGB', (S * 2, S * 2), fb.read()).transpose(Image.FLIP_TOP_BOTTOM).resize((S, S), Image.LANCZOS), (k * S, 0))
    W.save(path, quality=88)
MOLE = ('air', 'ladder', 'carpet', 'lantern', 'chain', 'porta_selo_x', 'torch', 'flower', 'coral_lume', 'grass', 'fern', 'daisy', 'tulip', 'cobweb', 'candle', 'rail', 'lightning_rod', 'button', 'banner', 'moss_carpet', 'vine')
def andar(s, start, goals, fall=5):
    """Anda pulando um bloco. Devolve para cada alvo se da para chegar perto."""
    B = {k: v[0].split(':')[1] for k, v in s.b.items()}; soft = lambda n: n is None or n in ('air',) or any(n == q or n.endswith('_' + q) or n.startswith(q) for q in MOLE) and n not in ('grass_block',)
    full = lambda q: not soft(B.get(q)); free = lambda x, y, z: not full((x, y, z)) and not full((x, y + 1, z)); lad = lambda x, y, z: B.get((x, y, z)) == 'ladder'
    ok = lambda x, y, z: free(x, y, z) and (full((x, y - 1, z)) or lad(x, y, z) or lad(x, y - 1, z)); half = lambda q: (B.get(q) or '').endswith('slab') and dict(s.b[q][1]).get('type') == 'bottom'
    st = start; seen = {st}; Q = collections.deque([st])
    while Q:
        x, y, z = Q.popleft(); N = []
        if lad(x, y, z) or lad(x, y - 1, z): N += [(x, y + 1, z), (x, y - 1, z)]
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            X, Z = x + dx, z + dz
            for Y in [y + 1] * (not full((x, y + 2, z))) + [y - k for k in range(0, fall)]:
                if ok(X, Y, Z) and (Y >= y or all(free(X, q, Z) for q in range(Y, y + 1))): N.append((X, Y, Z)); break
                if Y <= y and full((X, Y, Z)): break
            if not full((x, y + 2, z)): # pulo de um vao
                X, Z = x + 2 * dx, z + 2 * dz
                if ok(X, y, Z) and free(x + dx, y, z + dz) and not full((x + dx, y + 2, z + dz)): N.append((X, y, Z))
        for q in N:
            if q not in seen and (ok(*q) or lad(*q)): seen.add(q); Q.append(q)
    return {n: min((math.dist(q, g) for q in seen), default=99) < 3.2 for n, g in goals.items()}, seen
