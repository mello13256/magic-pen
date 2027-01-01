"""Trilha e efeitos do trailer, tudo sintetizado aqui (numpy)."""
import numpy as np
from scipy.signal import butter, sosfilt, fftconvolve
GAIN = .30; PRE = []; SR = 44100; BEAT = .6; BAR = 2.4; rng = np.random.default_rng(6)
def n2f(n): return 440. * 2 ** ((n - 69) / 12)
def t_(d): return np.arange(int(d * SR)) / SR
def lp(x, f, o=2): return sosfilt(butter(o, min(f, SR * .45), 'low', fs=SR, output='sos'), x)
def hp(x, f, o=2): return sosfilt(butter(o, f, 'high', fs=SR, output='sos'), x)
def bp(x, a, b, o=2): return sosfilt(butter(o, (a, b), 'band', fs=SR, output='sos'), x)
def env(n, a, d, s=1., r=.05, tot=None):
    e = np.ones(n) * s; A = max(1, int(a * SR)); D = max(1, int(d * SR)); R = max(1, int(r * SR))
    k = min(A, n); e[:k] = np.linspace(0, 1, A)[:k]
    if n > A: q = min(D, n - A); e[A:A + q] = 1 + (s - 1) * np.linspace(0, 1, D)[:q]
    R = min(R, n); e[-R:] *= np.linspace(1, 0, R); return e
def saw(f, t, ph=0.): # serra com poucos harmonicos, sem serrilhado
    k = int(min(40, 9000 // f)); x = np.zeros_like(t); w = 2 * np.pi * f * t + ph
    for i in range(1, k + 1): x += np.sin(i * w) / i
    return x * .6
class Mix:
    def __init__(s, dur): s.n = int(dur * SR); s.b = {}
    def bus(s, k): return s.b.setdefault(k, np.zeros((s.n, 2), np.float32))
    def add(s, k, at, x, g=1., pan=0.):
        i = int(round(at * SR)); x = np.asarray(x)
        if x.ndim == 1: a = (pan + 1) * np.pi / 4; x = np.stack([x * np.cos(a), x * np.sin(a)], 1) * 1.2
        if i < 0: x = x[-i:]; i = 0
        m = min(len(x), s.n - i)
        if m > 0: s.bus(k)[i:i + m] += (x[:m] * g).astype(np.float32)
_c = {}
def memo(f):
    def g(*a):
        k = (f.__name__,) + a
        if k not in _c: _c[k] = f(*a)
        return _c[k]
    return g
# ---- instrumentos ----
@memo
def strings(n, d, bright=1800, att=.5):
    t = t_(d + .9); out = []
    for ch in (0, 1):
        x = sum(saw(n2f(n) * (1 + c * .0016) * (1 + .0018 * 0), t + .0007 * np.sin(2 * np.pi * (4.6 + .3 * i) * t + i + ch) , rng.random() * 6) for i, c in enumerate((-4, -1.5, 1.2, 3.8)))
        out.append(lp(x, bright) * env(len(t), att, .2, .9, .9))
    return np.stack(out, 1) * .10
@memo
def stac(n, d=.16, bright=3200):
    t = t_(d + .10); x = sum(saw(n2f(n) * (1 + c), t, rng.random() * 6) for c in (-.003, 0, .0035)); x = lp(x, bright) + bp(rng.normal(size=len(t)), 1500, 5000) * .25 * np.exp(-t * 60)
    return x * np.exp(-t * 11) * env(len(t), .006, .05, 1, .06) * .30
@memo
def piano(n, d=3., v=1.):
    t = t_(d); f = n2f(n); x = np.zeros_like(t)
    for i in range(1, 11):
        fi = f * i * np.sqrt(1 + .0004 * i * i)
        if fi < 12000: x += np.sin(2 * np.pi * fi * t + i) * (.9 ** i / i ** (1.25 - .35 * v)) * np.exp(-t * (1.1 + .55 * i) * (f / 260) ** .4)
    x += bp(rng.normal(size=len(t)), 300, 2500) * .05 * np.exp(-t * 90)
    return x * env(len(t), .003, .1, 1, .3) * .42
@memo
def choir(n, d, vow='a', att=.7):
    t = t_(d + 1.2); out = []; F = {'a': ((700, 130, 1.), (1150, 160, .6), (2700, 260, .22)), 'o': ((430, 90, 1.), (820, 120, .45), (2600, 260, .10))}[vow]
    for ch in (0, 1):
        x = sum(saw(n2f(n) * (1 + c), t + .0009 * np.sin(2 * np.pi * (5 + i * .23) * t + i * 2 + ch), rng.random() * 6) for i, c in enumerate((-.006, -.002, .0025, .007)))
        x += rng.normal(size=len(t)) * .10; out.append(sum(bp(x, f - w, f + w) * g for f, w, g in F) * env(len(t), att, .2, 1, 1.2))
    return np.stack(out, 1) * .22
@memo
def braam(n, d=2.6, dirt=1.):
    t = t_(d); out = []
    for ch in (0, 1):
        x = sum(saw(n2f(n + o) * (1 + c + .004 * np.exp(-0.0)), t, rng.random() * 6) * g for o, g in ((0, 1), (12, .7), (7, .35), (-12, .8)) for c in (-.005, .0045))
        f = 180 + 2300 * np.exp(-t * 1.7) * np.minimum(1, t / .05); y = np.zeros_like(x); B = 2048
        lo = lp(x, 260); mid = lp(x, 900); hi = lp(x, 2600); k = np.clip((f - 180) / 2300, 0, 1); y = lo * (1 - k) + mid * np.sqrt(k) * .8 + hi * k * .7
        out.append(np.tanh(y * 1.3 * dirt) * env(len(t), .03, .6, .75, d * .5))
    return np.stack(out, 1) * .42
@memo
def bass(n, d):
    t = t_(d + .05); f = n2f(n); x = np.sin(2 * np.pi * f * t) + .35 * lp(saw(f, t), 420); return np.tanh(x * 1.2) * env(len(t), .008, .15, .8, .06) * .34
@memo
def taiko(size=1., v=1.):
    t = t_(1.5 * size + .4); f = 52 / size ** .5; p = 2 * np.pi * (f * t + f * 1.9 * (1 - np.exp(-t * 26)) / 26)
    x = np.sin(p) * np.exp(-t * 4.2 / size) + .5 * np.sin(p * 1.62) * np.exp(-t * 9) + lp(rng.normal(size=len(t)), 1700) * .8 * np.exp(-t * 34); return np.tanh(x * 1.5) * .62 * v
@memo
def tom(n=50):
    t = t_(.6); f = n2f(n); x = np.sin(2 * np.pi * (f * t + f * .5 * (1 - np.exp(-t * 30)) / 30)) * np.exp(-t * 9) + lp(rng.normal(size=len(t)), 2600) * .35 * np.exp(-t * 60); return np.tanh(x * 1.3) * .42
@memo
def kick():
    t = t_(.5); return np.tanh((np.sin(2 * np.pi * (46 * t + 5.2 * (1 - np.exp(-t * 34)))) * np.exp(-t * 8) + rng.normal(size=len(t)) * .16 * np.exp(-t * 200)) * 1.7) * .60
@memo
def snare():
    t = t_(.55); x = bp(rng.normal(size=len(t)), 700, 7500) * np.exp(-t * 13) * .9 + np.sin(2 * np.pi * 186 * t) * np.exp(-t * 24) * .6; return np.tanh(x * 1.4) * .42
@memo
def hat(o=0):
    t = t_(.25 if o else .06); return hp(rng.normal(size=len(t)), 7500) * np.exp(-t * (18 if o else 75)) * .16
@memo
def metal(n=62):
    t = t_(2.2); f = n2f(n); x = sum(np.sin(2 * np.pi * f * r * t + r) * np.exp(-t * (1.6 + r * .9)) / (1 + r * .25) for r in (1, 2.76, 5.4, 8.93, 11.3, 1.51)); return x * env(len(t), .001, .1, 1, .3) * .22
@memo
def bell(n, d=3.):
    t = t_(d); f = n2f(n); return (np.sin(2 * np.pi * f * t + 2.2 * np.exp(-t * 3) * np.sin(2 * np.pi * f * 3.5 * t)) * np.exp(-t * 2.0) + .3 * np.sin(2 * np.pi * 2 * f * t) * np.exp(-t * 3.4)) * .24
# ---- efeitos ----
@memo
def boom(d=3.2):
    t = t_(d); x = np.sin(2 * np.pi * (27 * t + 10 * (1 - np.exp(-t * 6)))) * np.exp(-t * 1.5) + lp(rng.normal(size=len(t)), 420) * 1.6 * np.exp(-t * 3.2) + bp(rng.normal(size=len(t)), 900, 5200) * .35 * np.exp(-t * 11); return np.tanh(x * 1.5) * .80
@memo
def whoosh(d=.8, peak=.6, lo=300, hi=4200):
    t = t_(d); q = t / d; e = np.where(q < peak, (q / peak) ** 2.4, np.exp(-(q - peak) / (1 - peak) * 4.2)); x = rng.normal(size=len(t)); a = bp(x, lo, lo * 3); b = bp(x, hi * .4, hi); y = (a * (1 - e * .6) + b * e) * e
    p = np.linspace(-.8, .8, len(t)); return np.stack([y * np.sqrt((1 - p) / 2), y * np.sqrt((1 + p) / 2)], 1) * .62
@memo
def riser(d=2.4, n=50):
    t = t_(d); q = t / d; x = rng.normal(size=len(t)); y = bp(x, 400, 1600) * (1 - q) + bp(x, 1800, 9000) * q; f = n2f(n) * 2 ** (q * 1.0); s = np.sin(2 * np.pi * np.cumsum(f) / SR) + .5 * np.sin(2 * np.pi * np.cumsum(f * 1.5) / SR); return (y * .5 + s * .22) * q ** 2.2 * env(len(t), .01, .1, 1, .012) * .62
@memo
def rev(d=1.6, n=62): x = metal(n)[:int(d * SR)][::-1] + bp(rng.normal(size=int(d * SR)), 1500, 7000)[:int(d * SR)] * np.linspace(0, 1, int(d * SR)) ** 4 * .25; return x * np.linspace(0, 1, len(x)) ** 1.5 * 1.1
@memo
def zap(d=.55, f0=2600):
    t = t_(d); x = np.sin(2 * np.pi * np.cumsum(180 + f0 * np.exp(-t * 13)) / SR) * np.exp(-t * 7) + bp(rng.normal(size=len(t)), 2000, 9000) * np.exp(-t * 12) * .8; return np.tanh(x * 1.6) * .34
@memo
def crack(d=.9):
    t = t_(d); x = rng.normal(size=len(t)); g = (rng.random(len(t)) < .012 * np.exp(-t * 5)) * rng.normal(size=len(t)) * 5; return np.tanh((hp(x, 1400) * np.exp(-t * 16) + lp(g, 6000) * 1.2 + lp(x, 300) * 2 * np.exp(-t * 6)) * 1.2) * .5
@memo
def fire(d=1.4):
    t = t_(d); x = lp(rng.normal(size=len(t)), 900) * (1 + .5 * np.sin(2 * np.pi * 17 * t + 3 * np.sin(2 * np.pi * 5 * t))) + bp(rng.normal(size=len(t)), 1200, 4200) * .35; return np.tanh(x * 2.4) * env(len(t), .05, .3, .7, d * .7) * .42
@memo
def ice(d=1.8):
    y = np.zeros(int((d + 1.2) * SR))
    for i in range(26): a = int((rng.random() ** 1.8) * d * SR); b = bell(int(92 + rng.integers(0, 24)), 1.0) * (.25 + .6 * rng.random()); y[a:a + len(b)] += b[:len(y) - a]
    return y * .5 + np.concatenate([crack(.9), np.zeros(len(y) - len(crack(.9)))]) * .35
@memo
def clank(n=70, d=.5):
    t = t_(d); return (metal(n)[:len(t)] * 1.3 + bp(rng.normal(size=len(t)), 1500, 6500) * .5 * np.exp(-t * 60)) * np.exp(-t * 6)
@memo
def roar(d=2.2, f=62):
    t = t_(d); w = f * (1 + .25 * np.sin(np.pi * t / d)) * (1 + .05 * np.sin(2 * np.pi * 27 * t)); x = saw_f(w) + rng.normal(size=len(t)) * .8; y = bp(x, 180, 620) + bp(x, 800, 1500) * .5; return np.tanh(y * 3.2) * env(len(t), .10, .3, .85, d * .5) * .52
def saw_f(w):
    p = np.cumsum(w) / SR; return 2 * (p % 1) - 1
@memo
def scribble(d=.7):
    t = t_(d); return hp(rng.normal(size=len(t)), 2600) * (.4 + .6 * np.abs(np.sin(2 * np.pi * 9 * t + 2 * np.sin(2 * np.pi * 3 * t)))) * env(len(t), .03, .1, .8, .12) * .20 + np.sin(2 * np.pi * np.cumsum(700 + 500 * t / d) / SR) * env(len(t), .05, .1, .8, .2) * .035
@memo
def wind(d=8., f=420):
    t = t_(d); x = rng.normal(size=len(t)); return (bp(x, f * .6, f * 1.5) * (.6 + .4 * np.sin(2 * np.pi * .23 * t + 1)) + bp(x, f * 2, f * 4) * .25 * (.5 + .5 * np.sin(2 * np.pi * .37 * t))) * env(len(t), 1.2, .1, 1, 1.5) * .28
def ir(d=3.2, damp=5200, pre=.018, seed=1):
    r = np.random.default_rng(seed); n = int(d * SR); t = np.arange(n) / SR; out = []
    for ch in (0, 1): x = r.normal(size=n); y = lp(x, damp) * np.exp(-t * 6.9 / d) * .6 + lp(x, damp * .35) * np.exp(-t * 4.6 / d) * .6; out.append(hp(np.concatenate([np.zeros(int(pre * SR)), y]), 130))
    y = np.stack(out, 1); return y / np.sqrt((y ** 2).sum(0)).mean()
def reverb(x, i): return np.stack([fftconvolve(x[:, c], i[:, c])[:len(x)] for c in (0, 1)], 1)
def master(m, sends, gains, out, tail=None):
    import wave
    big, room = ir(3.6, 5200), ir(1.2, 6500, .008, 2); dry = np.zeros((m.n, 2)); a = np.zeros((m.n, 2)); b = np.zeros((m.n, 2))
    for k, x in m.b.items(): g = gains.get(k, 1.); dry += x * g; sa, sb = sends.get(k, (.15, 0.)); a += x * g * sa; b += x * g * sb
    y = dry + reverb(a, big) + reverb(b, room); y = np.stack([hp(y[:, c], 24) for c in (0, 1)], 1)
    y = y + .32 * np.stack([hp(y[:, c], 3200, 1) for c in (0, 1)], 1) # um pouco de brilho
    # compressor leve e limitador com antecedencia
    from scipy.ndimage import maximum_filter1d, uniform_filter1d
    global PRE
    y *= GAIN; n = int(BAR * SR); PRE = [20 * np.log10(np.sqrt((y[i * n:(i + 1) * n] ** 2).mean()) + 1e-9) for i in range(len(y) // n)]
    e = np.sqrt(uniform_filter1d((y ** 2).mean(1), int(.18 * SR)) + 1e-9); th = .17; g = np.where(e > th, (th / e) ** .45, 1.); y *= uniform_filter1d(g, int(.10 * SR))[:, None]
    y *= 1.5; pk = maximum_filter1d(np.abs(y).max(1), int(.010 * SR)); g = np.minimum(1, .90 / np.maximum(pk, 1e-6)); y *= uniform_filter1d(g, int(.006 * SR))[:, None]; y = np.clip(y, -.95, .95)
    w = wave.open(out, 'wb'); w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes((np.clip(y, -1, 1) * 32767).astype('<i2').tobytes()); w.close(); return y
