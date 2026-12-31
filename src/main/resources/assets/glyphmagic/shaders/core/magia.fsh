#version 150

// Todas as magias do mod saem daqui. FxMode escolhe o desenho; a saida e em alfa pre-multiplicado,
// entao cor com alfa zero e luz pura e cor com alfa um e materia solida.
uniform sampler2D Sampler0; // o mundo ja desenhado
uniform sampler2D Sampler1; // a vista do outro lado do portal
uniform float FxMode;
uniform float FxTime;
uniform float FxSeed;
uniform float FxAge;
uniform float FxFade;
uniform vec3 FxC1;
uniform vec3 FxC2;
uniform vec4 FxP;
uniform vec2 FxScreen;

in vec2 uvIn;
in vec4 tint;
out vec4 fragColor;

const float PI = 3.14159265;

#define uv uvIn
float hash(float n) { return fract(sin(n) * 43758.5453); }
float hash2(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
vec2 hash22(vec2 p) { return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453); }
float hash3(vec3 p) { return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453); }

float noise(vec3 x) {
    vec3 p = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash3(p), hash3(p + vec3(1, 0, 0)), f.x), mix(hash3(p + vec3(0, 1, 0)), hash3(p + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash3(p + vec3(0, 0, 1)), hash3(p + vec3(1, 0, 1)), f.x), mix(hash3(p + vec3(0, 1, 1)), hash3(p + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float fbm(vec3 p) {
    float a = 0.5, s = 0.0;
    for (int i = 0; i < 5; i++) { s += a * noise(p); p = p * 2.03 + 17.1; a *= 0.5; }
    return s;
}

float ridge(vec3 p) {
    float a = 0.55, s = 0.0;
    for (int i = 0; i < 4; i++) { s += a * (1.0 - abs(2.0 * noise(p) - 1.0)); p = p * 2.1 + 9.2; a *= 0.5; }
    return s;
}

mat2 rot(float a) { float c = cos(a), s = sin(a); return mat2(c, -s, s, c); }

vec3 ramp(float t) { // escuro -> cor 1 -> cor 2 -> branco
    t = clamp(t, 0.0, 1.0);
    vec3 a = mix(FxC1 * 0.12, FxC1, smoothstep(0.0, 0.45, t));
    a = mix(a, FxC2, smoothstep(0.4, 0.75, t));
    return mix(a, vec3(1.0), smoothstep(0.78, 1.0, t));
}

vec4 light(vec3 c, float k) { return vec4(c * k, 0.0); }

// ---- esferas (o quadrado vai de -1 a 1; a esfera ocupa metade, o resto e aura) ----

vec4 orbFire() {
    float r = length(uv) * 2.0;
    float t = FxTime;
    vec3 col = vec3(0.0); float a = 0.0;
    float z = sqrt(max(0.0, 1.0 - r * r));
    vec3 n = vec3(uv * 2.0, z);
    n.xz *= rot(t * 0.9);
    float f = fbm(n * 2.1 + vec3(0.0, -t * 1.6, FxSeed));
    f = fbm(n * 2.4 + f * 1.8 + vec3(0.0, -t * 1.1, FxSeed * 2.0));
    float body = 1.0 - smoothstep(0.86, 1.02, r);
    float heat = smoothstep(0.22, 0.72, f) * (0.55 + 0.6 * z);
    col = ramp(heat * 1.05) * body * 1.25; a = body * 0.95;
    // linguas de fogo ao redor
    float ang = atan(uv.y, uv.x);
    float fl = fbm(vec3(cos(ang) * 2.2, sin(ang) * 2.2 - t * 1.5, r * 1.6 - t * 2.4 + FxSeed));
    float lick = smoothstep(0.0, 1.0, 1.0 - (r - 0.86) / (0.25 + 0.85 * fl)) * step(0.8, r);
    lick *= smoothstep(0.28, 0.62, fl) * smoothstep(2.0, 1.2, r);
    col += ramp(0.35 + 0.5 * lick) * lick * 1.3;
    col += FxC1 * 0.55 * exp(-r * 1.9) * smoothstep(2.0, 0.9, r);
    return vec4(col, a * 0.9);
}

vec4 orbSun() {
    float r = length(uv) * 2.0;
    float t = FxTime * 0.5;
    float z = sqrt(max(0.0, 1.0 - r * r));
    vec3 n = vec3(uv * 2.0, z);
    n.xz *= rot(t * 0.35);
    float g = fbm(n * 4.5 + fbm(n * 2.0 + t * 0.6) * 1.6 + vec3(t * 0.5, FxSeed, 0.0));
    float cell = ridge(n * 3.0 + vec3(0.0, t * 0.4, FxSeed));
    float body = 1.0 - smoothstep(0.97, 1.03, r);
    float limb = 0.62 + 0.38 * z;
    vec3 col = ramp(0.12 + 0.66 * g * limb + 0.26 * cell * limb) * body * 1.15;
    float ang = atan(uv.y, uv.x);
    float ray = fbm(vec3(cos(ang) * 3.0, sin(ang) * 3.0, t * 0.8 + FxSeed)) * 0.75 + 0.35 * fbm(vec3(cos(ang) * 9.0, sin(ang) * 9.0, t * 1.4));
    float cor = exp(-max(r - 1.0, 0.0) * (4.6 - 3.2 * ray)) * smoothstep(0.96, 1.02, r) * smoothstep(2.0, 1.35, r);
    col += mix(FxC1, FxC2, 0.55) * cor * 1.25;
    float prom = smoothstep(0.5, 0.78, fbm(vec3(cos(ang) * 4.0, sin(ang) * 4.0, r * 3.5 - t * 1.6))) * smoothstep(1.45, 1.0, r) * step(0.98, r);
    col += FxC2 * prom * 0.9;
    return vec4(col, body);
}

vec4 orbIce() {
    float r = length(uv) * 2.0;
    float z = sqrt(max(0.0, 1.0 - r * r));
    vec3 n = vec3(uv * 2.0, z);
    n.xz *= rot(FxTime * 0.5); n.xy *= rot(0.5);
    // facetas: a direcao mais proxima entre varias normais fixas
    float b1 = -1.0, b2 = -1.0; float id = 0.0;
    for (int i = 0; i < 22; i++) {
        float fi = float(i) + FxSeed;
        float h = 1.0 - 2.0 * (float(i) + 0.5) / 22.0;
        float a = fi * 2.39996;
        vec3 d = vec3(sqrt(1.0 - h * h) * vec2(cos(a), sin(a)), h).xzy;
        float k = dot(n, d);
        if (k > b1) { b2 = b1; b1 = k; id = fi; } else if (k > b2) b2 = k;
    }
    float edge = smoothstep(0.045, 0.0, b1 - b2);
    float shade = 0.25 + 0.75 * hash(id * 7.3);
    float glint = pow(max(0.0, sin(hash(id) * 40.0 + FxTime * 2.0)), 18.0);
    float body = 1.0 - smoothstep(0.93, 1.0, r);
    float fres = pow(1.0 - z, 2.2);
    vec3 col = (mix(FxC1 * 0.35, FxC2, shade * 0.75) + edge * 0.7 + fres * FxC2 + glint) * body;
    float halo = exp(-r * 2.2) * smoothstep(2.0, 1.0, r);
    col += FxC1 * halo * 0.9;
    return vec4(col, body * 0.72);
}

vec4 orbBolt() {
    float r = length(uv) * 2.0;
    float t = FxTime;
    float z = sqrt(max(0.0, 1.0 - r * r));
    vec3 n = vec3(uv * 2.0, z);
    n.xz *= rot(t * 1.3); n.yz *= rot(t * 0.7);
    float arc = 0.0;
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float k = abs(noise(n * (2.0 + fi) + vec3(t * 2.6, fi * 7.0 + FxSeed, -t * 1.4)) - 0.5);
        arc += 0.016 / (k + 0.012);
    }
    float body = 1.0 - smoothstep(0.9, 1.0, r);
    float core = exp(-r * r * 16.0);
    vec3 col = (FxC1 * 0.22 + mix(FxC1, vec3(1.0), 0.45) * arc * 0.42 + vec3(1.0) * core * 1.4) * body;
    float ang = atan(uv.y, uv.x);
    float spike = abs(noise(vec3(cos(ang) * 4.0, sin(ang) * 4.0, floor(t * 14.0) * 1.7 + r * 2.5)) - 0.5);
    float out1 = 0.012 / (spike + 0.012) * smoothstep(1.9, 0.9, r) * step(0.85, r);
    col += mix(FxC1, FxC2, 0.5) * out1 * 0.8;
    col += FxC1 * exp(-r * 1.8) * 0.8 * smoothstep(2.0, 1.0, r);
    return vec4(col, body * 0.25);
}

vec4 orbShadow() {
    float r = length(uv) * 2.0;
    float t = FxTime;
    float ang = atan(uv.y, uv.x);
    float sw = fbm(vec3(uv * 2.6 * rot(t * 0.8 - r * 2.4), t * 0.5 + FxSeed));
    float edge = 0.82 + 0.55 * (sw - 0.45);
    float body = 1.0 - smoothstep(edge - 0.12, edge + 0.1, r);
    float wisp = smoothstep(0.42, 0.75, fbm(vec3(cos(ang) * 2.0, sin(ang) * 2.0, r * 2.2 - t * 1.3 + FxSeed))) * smoothstep(1.95, 0.7, r) * (1.0 - body);
    float rim = smoothstep(0.32, 0.0, abs(r - edge)) ;
    vec3 col = FxC1 * rim * 1.1 + FxC2 * pow(rim, 6.0) * 0.9 + FxC1 * wisp * 0.45;
    float eye = exp(-pow(length(uv * vec2(2.0, 5.0)) * 2.2, 2.0));
    col += FxC2 * eye * 0.55;
    return vec4(col, clamp(body * 0.97 + wisp * 0.55, 0.0, 1.0));
}

vec4 orbArcane() {
    float r = length(uv) * 2.0;
    float t = FxTime;
    float z = sqrt(max(0.0, 1.0 - r * r));
    vec3 n = vec3(uv * 2.0, z);
    float sw = fbm(n * 1.8 + fbm(n * 2.2 + t * 0.7) * 2.2 + FxSeed);
    float body = 1.0 - smoothstep(0.88, 1.0, r);
    vec3 col = mix(FxC1 * 0.35, FxC2, smoothstep(0.35, 0.75, sw)) * body * 0.95;
    col += vec3(1.0) * exp(-r * r * 9.0) * 0.9;
    col += FxC2 * pow(1.0 - z, 3.0) * body * 0.9;
    for (int i = 0; i < 3; i++) { // aneis girando
        float fi = float(i);
        vec2 q = uv * 2.0 * rot(fi * 1.05 + t * (0.5 + 0.2 * fi));
        q.y *= 2.6 + sin(t * 0.8 + fi * 2.0);
        float d = abs(length(q) - (1.18 + 0.16 * fi));
        float dash = 0.55 + 0.45 * smoothstep(-0.2, 0.2, sin(atan(q.y, q.x) * (6.0 + 3.0 * fi) + t * 3.0));
        col += mix(FxC1, FxC2, 0.6) * (0.014 / (d + 0.012)) * dash * smoothstep(2.0, 1.5, r) * 0.6;
    }
    col += FxC1 * exp(-r * 1.9) * 0.6 * smoothstep(2.0, 1.0, r);
    return vec4(col, body * 0.4);
}

vec4 orbLight() {
    float r = length(uv) * 2.0;
    float t = FxTime;
    float ang = atan(uv.y, uv.x);
    float rays = pow(abs(cos(ang * 2.0 + 0.12 * sin(t))), 26.0) + 0.55 * pow(abs(cos(ang * 2.0 + PI / 4.0 - t * 0.3)), 34.0) + 0.3 * pow(abs(cos(ang * 4.0 + t * 0.5)), 20.0);
    float k = exp(-r * r * 16.0) * 1.4 + rays * exp(-r * 1.9) * 0.9 + 0.28 * exp(-r * 2.2);
    k *= smoothstep(2.0, 1.1, r);
    float ring = 0.012 / (abs(r - 0.92 - 0.03 * sin(t * 3.0)) + 0.014) * 0.35;
    return light(mix(FxC1, vec3(1.0), clamp(k, 0.0, 1.0)), k) + light(FxC1, ring * smoothstep(1.9, 1.0, r));
}

vec4 orbMetal() { // mercurio polido: reflexo falso de um horizonte
    float r = length(uv) * 2.0;
    float t = FxTime;
    float z = sqrt(max(0.0, 1.0 - r * r));
    vec3 n = vec3(uv * 2.0, z);
    n += 0.22 * (vec3(noise(n * 3.0 + t), noise(n * 3.0 - t + 7.0), noise(n * 3.0 + 13.0)) - 0.5);
    vec3 q = reflect(vec3(0.0, 0.0, -1.0), normalize(n));
    float sky = smoothstep(-0.05, 0.10, q.y) * (0.55 + 0.45 * q.y) + 0.30 * smoothstep(0.02, -0.7, q.y);
    float line1 = exp(-abs(q.y - 0.02) * 22.0);
    float body = 1.0 - smoothstep(0.93, 1.0, r);
    float glint = pow(max(0.0, dot(normalize(n), normalize(vec3(-0.5, 0.7, 0.6)))), 40.0);
    vec3 col = (mix(FxC1 * 0.28, FxC2, sky) + FxC2 * line1 * 0.35 + vec3(1.2) * glint) * body;
    float ang = atan(uv.y, uv.x) + t * 1.4;
    float saw = 1.18 + 0.16 * abs(fract(ang * 8.0 / (2.0 * PI)) - 0.5) * 2.0;
    float ring = smoothstep(0.05, 0.015, abs(r - saw));
    col += mix(FxC1, FxC2, 0.7) * ring * 0.9 + FxC1 * exp(-r * 2.1) * 0.5 * smoothstep(2.0, 1.0, r);
    return vec4(col, max(body, ring * 0.5));
}

vec4 orbBlood() { // gota viva: a borda pulsa e escorre
    float t = FxTime;
    vec2 p = uv * 2.0;
    p.x *= 1.0 + 0.10 * sin(t * 6.0); p.y *= 1.0 - 0.10 * sin(t * 6.0);
    float ang = atan(p.y, p.x);
    float r = length(p) + 0.16 * (noise(vec3(cos(ang) * 2.0, sin(ang) * 2.0, t * 1.8 + FxSeed)) - 0.5);
    float z = sqrt(max(0.0, 1.0 - r * r));
    float body = 1.0 - smoothstep(0.90, 0.99, r);
    float vein = ridge(vec3(p * 1.8, z + t * 0.5) + FxSeed);
    vec3 n = normalize(vec3(p, z + 0.05));
    float glint = pow(max(0.0, dot(n, normalize(vec3(-0.45, 0.65, 0.62)))), 26.0);
    vec3 col = (mix(FxC1 * 0.16, FxC1 * 0.95, z * 0.8 + 0.2 * vein) + FxC2 * pow(vein, 5.0) * 0.55 + vec3(1.0, 0.85, 0.82) * glint) * body;
    float beat = pow(max(0.0, sin(t * 5.0)), 12.0);
    float drip = smoothstep(0.20, 0.0, abs(p.x - 0.35 * sin(floor(t * 1.3) * 5.0))) * smoothstep(-0.8, -1.0, p.y) * smoothstep(-1.9, -1.0 - 0.7 * fract(t * 1.3), p.y);
    col += FxC1 * drip * 0.8 + FxC1 * (0.55 + 0.6 * beat) * exp(-r * 1.8) * smoothstep(2.0, 0.95, r);
    return vec4(col, clamp(body * 0.96 + drip * 0.8, 0.0, 1.0));
}

// ---- buraco negro: a luz do mundo dobra em volta dele ----

vec4 hole() {
    const float FAR = 9.0;
    vec2 p = uv * FAR;
    float r = length(p);
    vec2 sc = gl_FragCoord.xy / FxScreen;
    float edge = smoothstep(FAR, FAR * 0.45, r);
    vec2 dir = r > 0.0 ? p / r : vec2(0.0);
    float bend = 2.6 / max(r, 1.6);
    vec2 off = -dir * bend * bend * FxP.w * edge;
    off = off * rot(bend * 0.5 * edge);
    off.x *= FxScreen.y / FxScreen.x;
    vec3 bg = texture(Sampler0, clamp(sc + off, 0.002, 0.998)).rgb;
    vec3 ro = vec3(p, 11.0), rd = vec3(0.0, 0.0, -1.0);
    vec3 nrm = normalize(FxP.xyz);
    vec3 glow = vec3(0.0); float dim = 1.0; bool fell = false; float near = 99.0;
    vec3 ux = normalize(cross(nrm, vec3(0.13, 0.97, 0.21))), uy = cross(nrm, ux);
    for (int i = 0; i < 110; i++) {
        float d = length(ro);
        near = min(near, d);
        if (d < 1.0) { fell = true; break; }
        if (d > 15.0) break;
        float st = clamp(d * 0.09, 0.035, 0.55);
        rd = normalize(rd - ro / (d * d * d) * 1.5 * st);
        vec3 nx = ro + rd * st;
        float h0 = dot(ro, nrm), h1 = dot(nx, nrm);
        if (h0 * h1 < 0.0) {
            vec3 q = mix(ro, nx, h0 / (h0 - h1));
            float qr = length(q);
            if (qr > 2.3 && qr < 7.0) {
                float a = atan(dot(q, uy), dot(q, ux));
                // o disco gira mais rapido por dentro; duas fases se revezam para nunca enrolar demais
                float k1 = mod(FxTime, 5.0), k2 = mod(FxTime + 2.5, 5.0), sp = 7.0 / pow(qr, 1.4);
                float b1 = fbm(vec3(cos(a + k1 * sp) * qr * 0.9, sin(a + k1 * sp) * qr * 0.9, qr * 1.9 + FxSeed));
                float b2 = fbm(vec3(cos(a + k2 * sp) * qr * 0.9, sin(a + k2 * sp) * qr * 0.9, qr * 1.9 + FxSeed + 5.0));
                float band = mix(b1, b2, abs(k1 / 2.5 - 1.0));
                float dens = smoothstep(2.3, 2.9, qr) * smoothstep(7.0, 3.4, qr) * smoothstep(0.2, 0.72, band);
                float dop = 1.0 + 0.7 * dot(normalize(cross(nrm, q)), vec3(1.0, 0.0, 0.0));
                float heat = clamp(1.15 - (qr - 2.3) / 4.0, 0.0, 1.0);
                vec3 c = mix(FxC1, FxC2, heat); c = mix(c, vec3(1.0), pow(heat, 5.0) * 0.7);
                glow += c * dens * dop * 1.25 * dim;
                dim *= 1.0 - 0.65 * dens;
            }
        }
        ro = nx;
    }
    vec3 col = fell ? vec3(0.0) : bg * dim * mix(1.0, 0.55, exp(-(near - 1.0) * 1.2));
    col += glow;
    if (!fell) col += mix(FxC2, vec3(1.0), 0.5) * exp(-(near - 1.0) * 7.0) * 0.8;
    col += FxC1 * exp(-r * 0.55) * 0.30 * edge * (fell ? 0.0 : 1.0);
    vec3 base = texture(Sampler0, sc).rgb;
    float a1 = smoothstep(FAR, FAR * 0.72, r);
    return vec4(mix(base, col, a1), 1.0) * step(r, FAR);
}

// ---- circulo magico ----

float line(float d, float w) { return smoothstep(w, w * 0.25, abs(d)) + 0.35 * exp(-abs(d) * 26.0); }

float poly(vec2 p, float n, float r) {
    float a = atan(p.y, p.x), k = 2.0 * PI / n;
    return cos(floor(0.5 + a / k) * k - a) * length(p) - r * cos(PI / n);
}

float seg(vec2 p, vec2 a, vec2 b) { vec2 q = p - a, d = b - a; return length(q - d * clamp(dot(q, d) / dot(d, d), 0.0, 1.0)); }

float glyphs(vec2 p, float r0, float n, float t) { // letras inventadas em volta do anel
    float a = atan(p.y, p.x) + t, k = 2.0 * PI / n;
    float id = floor(a / k); float la = (fract(a / k) - 0.5) * k * r0;
    vec2 q = vec2(la, length(p) - r0) / (k * r0 * 0.36);
    float h = hash(id + FxSeed * 3.0), g = hash(id * 1.7 + 4.0 + FxSeed), d = 9.0;
    vec2 A = vec2(-0.6, -0.8), B = vec2(0.6, 0.8);
    d = min(d, seg(q, vec2(mix(-0.6, 0.0, h), -0.9), vec2(mix(0.6, 0.0, g), 0.9)));
    if (h > 0.3) d = min(d, seg(q, vec2(-0.6, 0.9 * (g * 2.0 - 1.0)), vec2(0.6, 0.6 * (h - 0.5))));
    if (g > 0.45) d = min(d, seg(q, A, vec2(0.6, -0.8)));
    if (g < 0.5) d = min(d, seg(q, vec2(-0.6, 0.8), B));
    return smoothstep(0.26, 0.08, d);
}

vec4 circle() {
    vec2 p = uv; float r = length(p); float t = FxTime;
    float open = smoothstep(0.0, 0.22, FxAge); // desenha-se girando
    float ang = atan(p.y, p.x);
    float sweep = smoothstep(-0.1, 0.1, open * 1.15 - fract((ang + PI) / (2.0 * PI) + 0.25));
    float w = 0.009, k = 0.0;
    k += line(r - 0.96, w * 1.4) + line(r - 0.90, w * 0.6);
    k += line(r - 0.72, w);
    k += glyphs(p, 0.81, 26.0, t * 0.22) * 0.9;
    float n = max(3.0, FxP.x);
    k += line(poly(p * rot(t * 0.35), n, 0.71), w) * step(r, 0.73);
    k += line(poly(p * rot(-t * 0.35 + PI / n), n, 0.71), w) * step(r, 0.73);
    k += line(r - 0.36, w) + line(poly(p * rot(-t * 0.8), n, 0.35), w * 0.8) * step(r, 0.37);
    k += glyphs(p, 0.27, 9.0, -t * 0.7) * 0.8 * step(0.1, r);
    for (int i = 0; i < 8; i++) { // selos menores
        float a = float(i) * 2.0 * PI / n + t * 0.35;
        if (float(i) >= n) break;
        vec2 c = p - vec2(cos(-a), sin(-a)) * 0.71;
        float m = smoothstep(0.1, 0.095, length(c));
        k = mix(k, line(length(c) - 0.085, w * 0.8) + smoothstep(0.03, 0.0, length(c)) * 1.2, m);
    }
    if (FxP.y > 0.5) { // relogio
        vec2 h1 = p * rot(t * 0.5), h2 = p * rot(t * 6.0);
        k += smoothstep(0.022, 0.008, seg(h1, vec2(0.0), vec2(0.0, 0.40))) * 1.4 + smoothstep(0.016, 0.006, seg(h2, vec2(0.0), vec2(0.0, 0.64))) * 1.4;
    }
    float fill = (0.10 + 0.10 * fbm(vec3(p * 3.0, t * 0.5))) * smoothstep(0.97, 0.3, r);
    float pulse = 0.85 + 0.15 * sin(t * 4.0 - r * 9.0);
    vec3 col = mix(FxC1, FxC2, smoothstep(0.4, 1.3, k)) * k * 0.95 + vec3(1.0) * smoothstep(1.0, 2.2, k) * 0.4 + FxC1 * fill;
    return light(col, sweep * pulse * smoothstep(1.0, 0.985, r));
}

// ---- ondas e escudos ----

vec4 shock() { // anel que empurra a imagem
    float r = length(uv);
    float R = FxAge * 0.92, w = 0.10 * (1.0 - FxAge) + 0.03;
    float d = (r - R) / w;
    float k = exp(-d * d);
    vec2 sc = gl_FragCoord.xy / FxScreen;
    vec2 dir = r > 0.0 ? uv / r : vec2(0.0);
    vec3 bg = texture(Sampler0, clamp(sc - dir * d * k * 0.05 * (1.0 - FxAge), 0.002, 0.998)).rgb;
    float a = k * (1.0 - FxAge);
    float streak = 0.6 + 0.8 * fbm(vec3(uv / max(r, 0.01) * 5.0, FxSeed));
    vec3 col = bg * smoothstep(0.0, 0.2, a) + mix(FxC1, FxC2, k) * a * 0.75 * streak + vec3(1.0) * pow(k, 6.0) * a * 0.6;
    return vec4(col, smoothstep(0.0, 0.2, a));
}

vec4 dome() { // uv: longitude/latitude; tint.a: borda vista de lado
    vec2 p = uv; float t = FxTime;
    vec2 g = p * vec2(1.0, 1.7320508), s = vec2(1.0, 1.7320508);
    vec2 a = mod(p, s) - s * 0.5, b = mod(p - s * 0.5, s) - s * 0.5;
    vec2 h = dot(a, a) < dot(b, b) ? a : b;
    vec2 id = p - h;
    vec2 q = abs(h);
    float d = 0.5 - max(q.x, dot(q, vec2(0.5, 0.8660254)));
    float cell = hash2(id + FxSeed);
    float edge = smoothstep(0.05, 0.0, d) + 0.25 * exp(-d * 14.0);
    float flick = pow(max(0.0, sin(t * 1.4 + cell * 30.0)), 10.0);
    float wave = pow(max(0.0, sin(id.y * 0.55 - t * 2.2)), 8.0);
    float k = edge * (0.22 + 0.9 * tint.a + 0.6 * wave) + flick * 0.16 + tint.a * tint.a * 0.75 + wave * 0.10 + 0.025;
    vec3 col = mix(FxC1, FxC2, clamp(edge * 0.6 + tint.a, 0.0, 1.0));
    return light(col, k * FxFade);
}

// ---- fitas (uv.x ao longo, uv.y atravessado de -1 a 1) ----

vec4 beam() {
    float y = abs(uv.y), t = FxTime;
    float n = fbm(vec3(uv.x * 1.6 - t * 7.0, uv.y * 1.8, FxSeed + t));
    float n2 = fbm(vec3(uv.x * 0.7 - t * 11.0, uv.y * 3.0, FxSeed + 5.0));
    float core = exp(-pow(y * (8.5 - 3.0 * n), 2.0));
    float aura = exp(-y * (2.6 + 2.0 * n2)) * smoothstep(1.0, 0.55, y);
    vec3 col = vec3(1.0) * core * 1.3 + FxC2 * exp(-pow(y * 4.6, 2.0)) * 0.55 + FxC1 * aura * (0.35 + 0.8 * n2);
    float strand = 0.02 / (abs(uv.y - 0.42 * sin(uv.x * 2.2 - t * 9.0)) + 0.03) + 0.02 / (abs(uv.y + 0.42 * sin(uv.x * 2.2 - t * 9.0)) + 0.03);
    col += mix(FxC1, FxC2, 0.7) * strand * 0.3 * smoothstep(1.0, 0.6, y);
    return light(col, tint.a);
}

vec4 bolt() { // o zigue-zague vem da geometria; aqui so o brilho
    float y = abs(uv.y);
    float k = exp(-pow(y * 15.0, 2.0)) * 1.4;
    float g = exp(-y * 5.0) * smoothstep(1.0, 0.5, y);
    return light(vec3(1.0) * k + mix(FxC1, FxC2, 0.35) * g * 1.15, tint.a);
}

vec4 slash() { // crescente: uv de -1 a 1, fio na borda de fora
    float x = uv.x, taper = pow(max(0.0, 1.0 - x * x), 0.7);
    float y = uv.y; // 0 = fio, 1 = cauda
    float w = 0.05 + 0.95 * taper;
    float d = y / w;
    float edge = exp(-pow(d * 20.0, 2.0));
    float tail = smoothstep(1.0, 0.0, d) * step(0.0, y);
    float n = fbm(vec3(x * 5.0, y * 2.0 - FxTime * 3.0, FxSeed));
    float str = smoothstep(0.3, 0.8, fbm(vec3(x * 22.0, y * 1.2 - FxTime * 1.5, FxSeed)));
    vec3 col = vec3(1.0) * edge * 1.5 + FxC2 * pow(tail, 4.0) * (0.25 + 0.7 * str) + FxC1 * tail * tail * (0.15 + 0.6 * n);
    return vec4(col, tail * tail * FxP.x) * tint.a * smoothstep(0.0, 0.06, taper);
}

vec4 rope() { // laco: corda de luz trancada
    float y = uv.y, t = FxTime;
    float a = sin(uv.x * 9.0 - t * 6.0), b = sin(uv.x * 9.0 - t * 6.0 + PI);
    float s1 = exp(-pow((y - 0.32 * a) * 10.0, 2.0)) * (0.7 + 0.3 * cos(uv.x * 9.0 - t * 6.0));
    float s2 = exp(-pow((y - 0.32 * b) * 10.0, 2.0)) * (0.7 - 0.3 * cos(uv.x * 9.0 - t * 6.0));
    float glow = exp(-abs(y) * 3.0) * smoothstep(1.0, 0.5, abs(y));
    float pulse = pow(max(0.0, sin(uv.x * 1.3 - t * 5.0)), 12.0);
    vec3 col = mix(FxC2, vec3(1.0), 0.5) * (s1 + s2) * 1.1 + FxC1 * glow * (0.7 + 1.2 * pulse);
    return light(col, tint.a);
}

// ---- volumes ----

vec4 smoke() { // muitas baforadas de uma vez: a semente vem na casa inteira do uv
    vec2 cell = floor((uvIn + 2.0) / 4.0);
    vec2 q0 = mod(uvIn + 2.0, 4.0) - 2.0;
    float FxSeed = fract(cell.x * 0.137 + 0.07);
    float r = length(q0);
    float n = fbm(vec3(q0 * 1.9 * rot(FxSeed * 6.0 + FxTime * 0.15), FxSeed * 9.0 + FxTime * 0.35));
    float d = smoothstep(0.25, 0.75, n + 0.42 * (1.0 - r)) * smoothstep(1.0, 0.35, r);
    float lit = fbm(vec3((q0 + vec2(0.0, 0.18)) * 1.9 * rot(FxSeed * 6.0 + FxTime * 0.15), FxSeed * 9.0 + FxTime * 0.35));
    vec3 col = mix(FxC1, FxC2, clamp(0.45 + (n - lit) * 3.2 + q0.y * 0.35, 0.0, 1.0));
    float a = d * tint.a;
    return vec4(col * tint.rgb * a, a * FxP.x);
}

vec4 whirl() { // paredes de tornado: uv.x volta (-1..1), uv.y altura 0..1
    float t = FxTime, A = uv.x * PI;
    float a1 = A - t * 5.0 - uv.y * 4.0, a2 = A - t * 7.5 - uv.y * 7.0;
    float n = fbm(vec3(cos(a1) * 1.5, sin(a1) * 1.5, uv.y * 4.0 - t * 1.4 + FxSeed));
    float s = fbm(vec3(cos(a2) * 2.2, sin(a2) * 2.2, uv.y * 13.0 + FxSeed));
    float a = smoothstep(0.36, 0.68, n) * 0.85 + smoothstep(0.52, 0.72, s) * 0.55;
    a *= smoothstep(0.0, 0.08, uv.y) * smoothstep(1.0, 0.72, uv.y) * tint.a;
    vec3 col = mix(FxC1, FxC2, smoothstep(0.3, 0.8, s)) + FxC2 * smoothstep(0.62, 0.8, s) * 0.5;
    return vec4(col * a, a * FxP.x);
}

vec4 pillar() { // uv.x atravessado, uv.y altura 0..1
    float x = abs(uv.x), t = FxTime;
    float n = fbm(vec3(uv.x * 4.0, uv.y * 3.0 - t * 2.0, FxSeed));
    float s = fbm(vec3(uv.x * 14.0, uv.y * 0.8 - t * 1.2, FxSeed + 2.0));
    float k = exp(-pow(x * 6.0, 2.0)) * 0.8 + exp(-x * 3.4) * smoothstep(1.0, 0.4, x) * (0.12 + 0.95 * s) + 0.12 * n * smoothstep(1.0, 0.2, x);
    float fade = smoothstep(1.0, 0.55, uv.y);
    vec3 col = mix(FxC1, FxC2, clamp(k * 0.8, 0.0, 1.0)) + vec3(1.0) * exp(-pow(x * 13.0, 2.0)) * 0.6;
    return light(col, k * fade * tint.a);
}

// ---- portal ----

vec4 portal() {
    float r = length(uv), t = FxTime, ang = atan(uv.y, uv.x);
    float n = fbm(vec3(cos(ang) * 1.8, sin(ang) * 1.8, t * 0.7 + FxSeed));
    float n2 = fbm(vec3(cos(ang + r * 3.0 - t) * 3.0, sin(ang + r * 3.0 - t) * 3.0, r * 3.0 - t * 1.5));
    float open = FxAge;
    float R = (0.80 + 0.05 * n) * open;
    vec2 sc = gl_FragCoord.xy / FxScreen;
    float inside = smoothstep(R + 0.01, R - 0.015, r);
    vec2 dir = r > 0.0 ? uv / r : vec2(0.0);
    float lens = smoothstep(R - 0.35, R, r) * inside;
    vec3 swirl = mix(FxC1 * 0.18, FxC1, smoothstep(0.3, 0.8, n2)) + FxC2 * pow(n2, 5.0) * 1.5;
    vec3 view = mix(swirl, texture(Sampler1, clamp(sc - dir * lens * 0.03, 0.001, 0.999)).rgb, FxP.x);
    vec3 col = view * inside;
    float d = r - R;
    float rim = exp(-pow(d * 48.0, 2.0)) * 1.3 + exp(-abs(d) * 13.0) * (0.1 + 0.85 * n2);
    float flame = smoothstep(0.35, 0.75, fbm(vec3(cos(ang) * 3.0, sin(ang) * 3.0, d * 6.0 - t * 1.6 + FxSeed))) * exp(-max(d, 0.0) * 11.0) * step(-0.02, d);
    col += mix(FxC1, FxC2, clamp(rim, 0.0, 1.0)) * (rim + flame * 1.1) * smoothstep(1.0, 0.9, r) * step(0.02, open);
    return vec4(col, inside);
}

vec4 dot1() {
    float r = length(uv);
    float k = exp(-r * r * 5.0) * smoothstep(1.0, 0.6, r) + exp(-r * r * 40.0) * 0.8;
    return light(tint.rgb, k * tint.a) + light(vec3(1.0), exp(-r * r * 60.0) * tint.a * 0.6);
}

vec4 flake() { // estilhaco ou folha afiada
    vec2 q = abs(uv);
    float d = q.x * 2.6 + q.y;
    float k = smoothstep(1.0, 0.75, d);
    float side = uv.x > 0.0 ? 1.0 : 0.62;
    return vec4(tint.rgb * k * side * tint.a, k * tint.a * 0.65);
}

vec4 crystal() { // faces de cristal ou pedra: uv.x atravessa a face, uv.y sobe; tint.r = luz da face
    float e = smoothstep(0.80, 1.0, abs(uv.x));
    float n = noise(vec3(uv * vec2(2.0, 5.0), FxSeed));
    float streak = smoothstep(0.62, 0.70, fbm(vec3(uv.x * 2.0 + uv.y * 3.0, uv.y * 1.3, FxSeed)));
    vec3 col = mix(FxC1 * 0.42, FxC2, clamp(tint.r * 0.75 + uv.y * 0.22 + n * 0.12, 0.0, 1.0));
    col += (e * 0.35 + streak * 0.22) * FxC2 + pow(max(0.0, sin(uv.y * 5.0 - FxTime * 1.6 + FxSeed)), 24.0) * 0.35;
    float a = FxP.x * tint.a;
    return vec4(col * (0.35 + 0.65 * a) * tint.a, a);
}

vec4 tendril() { // carne de sombra com fio brilhante
    float y = abs(uv.y);
    float n = fbm(vec3(uv.x * 3.0 - FxTime * 1.5, uv.y * 1.5, FxSeed));
    float body = smoothstep(0.78, 0.55, y + (n - 0.5) * 0.35);
    float rim = smoothstep(0.38, 0.0, abs(y - 0.62 + (n - 0.5) * 0.3)) * smoothstep(1.0, 0.75, y);
    vec3 col = FxC1 * 0.10 * body + mix(FxC1, FxC2, n) * rim * 0.95 + FxC2 * smoothstep(0.66, 0.8, n) * body * 0.5;
    return vec4(col, body * 0.93) * tint.a;
}

vec4 ghost() { // silhueta de gente feita de fumaca
    vec2 p = uv; p.x += (fbm(vec3(p * 2.0, FxTime * 0.8)) - 0.5) * 0.10 * (1.2 - p.y);
    float d = length((p - vec2(0.0, 0.70)) * vec2(1.0, 0.95)) - 0.20;
    d = min(d, max(abs(p.x) - 0.30 + 0.06 * p.y, abs(p.y - 0.08) - 0.40));
    d = min(d, max(abs(abs(p.x) - 0.14) - 0.115, abs(p.y + 0.62) - 0.36));
    float n = fbm(vec3(p * 3.0 + vec2(0.0, -FxTime * 0.7), FxSeed));
    float body = smoothstep(0.03, -0.05, d + (n - 0.5) * 0.10);
    float rim = exp(-abs(d) * 15.0);
    vec3 col = FxC1 * 0.14 * body + mix(FxC1, FxC2, n) * rim * 0.95;
    col += FxC2 * smoothstep(0.045, 0.02, length((vec2(abs(p.x), p.y) - vec2(0.085, 0.72)) * vec2(1.0, 1.6))) * 1.6;
    return vec4(col, body * 0.8);
}

vec4 feather() { // pena de luz: uv.y da raiz (0) a ponta (1)
    float y = clamp(uv.y, 0.0, 1.0);
    float w = pow(y, 0.35) * pow(1.0 - y, 0.42) * 1.25;
    float x = uv.x / max(w, 0.02);
    float body = smoothstep(1.0, 0.72, abs(x));
    float barb = 0.6 + 0.4 * sin((y * 46.0 - abs(uv.x) * 16.0));
    float edge = smoothstep(0.55, 0.95, abs(x)) * body;
    float shaft = exp(-pow(uv.x * 13.0, 2.0)) * (1.0 - y);
    float shine = pow(max(0.0, sin(y * 3.0 - FxTime * 1.8 + FxSeed)), 10.0);
    vec3 col = mix(FxC2, FxC1, y * 0.85) * (0.34 + 0.22 * barb + 0.35 * shine) * body + mix(FxC1, vec3(1.0), 0.45) * (edge * 0.55 + shaft * 0.8);
    return vec4(col, body * 0.42);
}

void main() {
    int m = int(FxMode + 0.5);
    vec4 c;
    if (m == 0) c = orbFire(); else if (m == 1) c = orbIce(); else if (m == 2) c = orbBolt(); else if (m == 3) c = orbShadow();
    else if (m == 4) c = orbArcane(); else if (m == 5) c = orbLight(); else if (m == 6) c = orbSun(); else if (m == 7) c = hole();
    else if (m == 8) c = circle(); else if (m == 9) c = shock(); else if (m == 10) c = dome(); else if (m == 11) c = beam();
    else if (m == 12) c = bolt(); else if (m == 13) c = slash(); else if (m == 14) c = rope(); else if (m == 15) c = smoke();
    else if (m == 16) c = whirl(); else if (m == 17) c = pillar(); else if (m == 18) c = portal(); else if (m == 19) c = dot1();
    else if (m == 20) c = flake(); else if (m == 21) c = crystal(); else if (m == 22) c = tendril(); else if (m == 23) c = ghost(); else if (m == 24) c = feather(); else if (m == 25) c = orbMetal(); else c = orbBlood();
    if (m != 7 && m != 10 && m != 18) c *= FxFade;
    if (m == 7) c *= smoothstep(0.0, 0.15, FxFade);
    if (dot(c, vec4(1.0)) < 0.003) discard;
    fragColor = c;
}
