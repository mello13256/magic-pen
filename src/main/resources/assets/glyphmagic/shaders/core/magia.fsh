#version 150
uniform sampler2D Sampler3;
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
#ifdef VULKAN
#define SOBE -1.0
#else
#define SOBE 1.0
#endif
float hash(float n) { return fract(sin(n) * 43758.5453); }
float hash2(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
vec2 hash22(vec2 p) { return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453); }
float hash3(vec3 p) { return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453); }
float noise(vec3 x) {
    vec3 p = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    vec2 g = textureLod(Sampler3, (p.xy + 37.0 * vec2(1.0, 3.0) * p.z + f.xy + 0.5) / 256.0, 0.0).rg;
    return mix(g.x, g.y, f.z);
}
float fbm(vec3 p) {
    float a = 0.5, s = 0.016;
    for (int i = 0; i < 4; i++) { s += a * noise(p); p = p * 2.03 + 17.1; a *= 0.5; }
    return s;
}
float soft(vec3 p) {
    return 0.5 * noise(p) + 0.25 * noise(p * 2.03 + 17.1) + 0.14 * noise(p * 4.12 + 51.8) + 0.04;
}
float ridge(vec3 p) {
    float a = 0.55, s = 0.0;
    for (int i = 0; i < 4; i++) { s += a * (1.0 - abs(2.0 * noise(p) - 1.0)); p = p * 2.1 + 9.2; a *= 0.5; }
    return s;
}
mat2 rot(float a) { float c = cos(a), s = sin(a); return mat2(c, -s, s, c); }
vec3 ramp(float t) {
    t = clamp(t, 0.0, 1.0);
    vec3 a = mix(FxC1 * 0.12, FxC1, smoothstep(0.0, 0.45, t));
    a = mix(a, FxC2, smoothstep(0.4, 0.75, t));
    return mix(a, vec3(1.0), smoothstep(0.78, 1.0, t));
}
vec4 light(vec3 c, float k) { return vec4(c * k, 0.0); }
uniform sampler2D Sampler1;
float line(float d, float w) { return smoothstep(w, w * 0.25, abs(d)) + 0.35 * exp(-abs(d) * 26.0); }
float seg(vec2 p, vec2 a, vec2 b) { vec2 q = p - a, d = b - a; return length(q - d * clamp(dot(q, d) / dot(d, d), 0.0, 1.0)); }
float glyph(float a, float r, float r0, float n) {
    float k = 2.0 * PI / n, id = floor(a / k);
    vec2 q = vec2((fract(a / k) - 0.5) * k * r0, r - r0) / (k * r0 * 0.36);
    float h = hash(id + FxSeed * 3.0), g = hash(id * 1.7 + 4.0 + FxSeed);
    float d = seg(q, vec2(mix(-0.6, 0.0, h), -0.9), vec2(mix(0.6, 0.0, g), 0.9));
    if (h > 0.3) d = min(d, seg(q, vec2(-0.6, 0.9 * (g * 2.0 - 1.0)), vec2(0.6, 0.6 * (h - 0.5))));
    d = min(d, g > 0.45 ? seg(q, vec2(-0.6, -0.8), vec2(0.6, -0.8)) : seg(q, vec2(-0.6, 0.8), vec2(0.6, 0.8)));
    return smoothstep(0.26, 0.08, d);
}
float poly(float a, float r, float k, float R) {
    return cos(a - floor(a / k + 0.5) * k) * r - R;
}
vec4 circle() {
    vec2 p = uv; float r = length(p); float t = FxTime;
    if (r > 1.0) discard;
    float open = smoothstep(0.0, 0.22, FxAge);
    float ang = atan(p.y, p.x);
    float sweep = smoothstep(-0.1, 0.1, open * 1.15 - fract((ang + PI) / (2.0 * PI) + 0.25));
    float w = 0.009, n = max(3.0, FxP.x), s = 2.0 * PI / n, in1 = cos(PI / n);
    float k = line(r - 0.72, w);
    if (r > 0.72) {
        k += line(r - 0.96, w * 1.4) + line(r - 0.90, w * 0.6);
        if (r < 0.90) k += glyph(ang + t * 0.22, r, 0.81, 26.0) * 0.9;
    } else k += line(r - 0.36, w);
    if (r > 0.3 && r < 0.73) k += line(poly(ang + t * 0.35, r, s, 0.71 * in1), w) + line(poly(ang - t * 0.35 + PI / n, r, s, 0.71 * in1), w);
    if (r < 0.37) {
        k += line(poly(ang - t * 0.8, r, s, 0.35 * in1), w * 0.8);
        if (r > 0.1) k += glyph(ang - t * 0.7, r, 0.27, 9.0) * 0.8;
    }
    if (r > 0.6 && r < 0.82) {
        float a = ang + t * 0.35; a -= floor(a / s + 0.5) * s;
        float d = sqrt(max(0.0, r * r + 0.5041 - 1.42 * r * cos(a)));
        k = mix(k, line(d - 0.085, w * 0.8) + smoothstep(0.03, 0.0, d) * 1.2, smoothstep(0.1, 0.095, d));
    }
    if (FxP.y > 0.5) {
        vec2 h1 = p * rot(t * 0.5), h2 = p * rot(t * 6.0);
        k += smoothstep(0.022, 0.008, seg(h1, vec2(0.0), vec2(0.0, 0.40))) * 1.4 + smoothstep(0.016, 0.006, seg(h2, vec2(0.0), vec2(0.0, 0.64))) * 1.4;
    }
    float fill = (0.11 + 0.09 * noise(vec3(p * 5.0, t * 0.5))) * smoothstep(0.97, 0.3, r);
    float pulse = 0.85 + 0.15 * sin(t * 4.0 - r * 9.0);
    vec3 col = mix(FxC1, FxC2, smoothstep(0.4, 1.3, k)) * k * 0.95 + vec3(1.0) * smoothstep(1.0, 2.2, k) * 0.4 + FxC1 * fill;
    return light(col, sweep * pulse * smoothstep(1.0, 0.985, r));
}
vec4 dome() {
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
vec4 beam() {
    float y = abs(uv.y), t = FxTime;
    float n = soft(vec3(uv.x * 1.6 - t * 7.0, uv.y * 1.8, FxSeed + t));
    float n2 = soft(vec3(uv.x * 0.7 - t * 11.0, uv.y * 3.0, FxSeed + 5.0));
    float core = exp(-pow(y * (8.5 - 3.0 * n), 2.0));
    float aura = exp(-y * (2.6 + 2.0 * n2)) * smoothstep(1.0, 0.55, y);
    vec3 col = vec3(1.0) * core * 1.3 + FxC2 * exp(-pow(y * 4.6, 2.0)) * 0.55 + FxC1 * aura * (0.35 + 0.8 * n2);
    float strand = 0.02 / (abs(uv.y - 0.42 * sin(uv.x * 2.2 - t * 9.0)) + 0.03) + 0.02 / (abs(uv.y + 0.42 * sin(uv.x * 2.2 - t * 9.0)) + 0.03);
    col += mix(FxC1, FxC2, 0.7) * strand * 0.3 * smoothstep(1.0, 0.6, y);
    return light(col, tint.a);
}
vec4 bolt() {
    float y = abs(uv.y);
    float k = exp(-pow(y * 15.0, 2.0)) * 1.4;
    float g = exp(-y * 5.0) * smoothstep(1.0, 0.5, y);
    return light(vec3(1.0) * k + mix(FxC1, FxC2, 0.35) * g * 1.15, tint.a);
}
vec4 slash() {
    float x = uv.x, taper = pow(max(0.0, 1.0 - x * x), 0.7);
    float y = uv.y;
    float w = 0.05 + 0.95 * taper;
    float d = y / w;
    if (d > 1.0) discard;
    float edge = exp(-pow(d * 20.0, 2.0));
    float tail = smoothstep(1.0, 0.0, d) * step(0.0, y);
    float n = soft(vec3(x * 5.0, y * 2.0 - FxTime * 3.0, FxSeed));
    float str = smoothstep(0.3, 0.8, soft(vec3(x * 22.0, y * 1.2 - FxTime * 1.5, FxSeed)));
    vec3 col = vec3(1.0) * edge * 1.5 + FxC2 * pow(tail, 4.0) * (0.25 + 0.7 * str) + FxC1 * tail * tail * (0.15 + 0.6 * n);
    return vec4(col, tail * tail * FxP.x) * tint.a * smoothstep(0.0, 0.06, taper);
}
vec4 rope() {
    float y = uv.y, t = FxTime;
    float a = sin(uv.x * 9.0 - t * 6.0), b = sin(uv.x * 9.0 - t * 6.0 + PI);
    float s1 = exp(-pow((y - 0.32 * a) * 10.0, 2.0)) * (0.7 + 0.3 * cos(uv.x * 9.0 - t * 6.0));
    float s2 = exp(-pow((y - 0.32 * b) * 10.0, 2.0)) * (0.7 - 0.3 * cos(uv.x * 9.0 - t * 6.0));
    float glow = exp(-abs(y) * 3.0) * smoothstep(1.0, 0.5, abs(y));
    float pulse = pow(max(0.0, sin(uv.x * 1.3 - t * 5.0)), 12.0);
    vec3 col = mix(FxC2, vec3(1.0), 0.5) * (s1 + s2) * 1.1 + FxC1 * glow * (0.7 + 1.2 * pulse);
    return light(col, tint.a);
}
vec4 whirl() {
    float t = FxTime, A = uv.x * PI;
    float a1 = A - t * 5.0 - uv.y * 4.0, a2 = A - t * 7.5 - uv.y * 7.0;
    float n = soft(vec3(cos(a1) * 1.5, sin(a1) * 1.5, uv.y * 4.0 - t * 1.4 + FxSeed));
    float s = soft(vec3(cos(a2) * 2.2, sin(a2) * 2.2, uv.y * 13.0 + FxSeed));
    float a = smoothstep(0.36, 0.68, n) * 0.85 + smoothstep(0.52, 0.72, s) * 0.55;
    a *= smoothstep(0.0, 0.08, uv.y) * smoothstep(1.0, 0.72, uv.y) * tint.a;
    vec3 col = mix(FxC1, FxC2, smoothstep(0.3, 0.8, s)) + FxC2 * smoothstep(0.62, 0.8, s) * 0.5;
    return vec4(col * a, a * FxP.x);
}
vec4 pillar() {
    float x = abs(uv.x), t = FxTime;
    float n = soft(vec3(uv.x * 4.0, uv.y * 3.0 - t * 2.0, FxSeed));
    float s = soft(vec3(uv.x * 14.0, uv.y * 0.8 - t * 1.2, FxSeed + 2.0));
    float k = exp(-pow(x * 6.0, 2.0)) * 0.8 + exp(-x * 3.4) * smoothstep(1.0, 0.4, x) * (0.12 + 0.95 * s) + 0.12 * n * smoothstep(1.0, 0.2, x);
    float fade = smoothstep(1.0, 0.55, uv.y);
    vec3 col = mix(FxC1, FxC2, clamp(k * 0.8, 0.0, 1.0)) + vec3(1.0) * exp(-pow(x * 13.0, 2.0)) * 0.6;
    return light(col, k * fade * tint.a);
}
vec4 portal() {
    float r = length(uv), t = FxTime, ang = atan(uv.y, uv.x);
    if (r > 1.0) discard;
    float n = fbm(vec3(cos(ang) * 1.8, sin(ang) * 1.8, t * 0.7 + FxSeed));
    float n2 = fbm(vec3(cos(ang + r * 3.0 - t) * 3.0, sin(ang + r * 3.0 - t) * 3.0, r * 3.0 - t * 1.5));
    float open = FxAge;
    float R = (0.80 + 0.05 * n) * open;
    vec2 sc = gl_FragCoord.xy / FxScreen;
    sc.y = 0.5 + (sc.y - 0.5) * SOBE;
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
vec4 crystal() {
    float e = smoothstep(0.80, 1.0, abs(uv.x));
    float n = noise(vec3(uv * vec2(2.0, 5.0), FxSeed));
    float streak = smoothstep(0.62, 0.70, soft(vec3(uv.x * 2.0 + uv.y * 3.0, uv.y * 1.3, FxSeed)));
    vec3 col = mix(FxC1 * 0.42, FxC2, clamp(tint.r * 0.75 + uv.y * 0.22 + n * 0.12, 0.0, 1.0));
    col += (e * 0.35 + streak * 0.22) * FxC2 + pow(max(0.0, sin(uv.y * 5.0 - FxTime * 1.6 + FxSeed)), 24.0) * 0.35;
    float a = FxP.x * tint.a;
    return vec4(col * (0.35 + 0.65 * a) * tint.a, a);
}
vec4 tendril() {
    float y = abs(uv.y);
    float n = soft(vec3(uv.x * 3.0 - FxTime * 1.5, uv.y * 1.5, FxSeed));
    float body = smoothstep(0.78, 0.55, y + (n - 0.5) * 0.35);
    float rim = smoothstep(0.38, 0.0, abs(y - 0.62 + (n - 0.5) * 0.3)) * smoothstep(1.0, 0.75, y);
    vec3 col = FxC1 * 0.10 * body + mix(FxC1, FxC2, n) * rim * 0.95 + FxC2 * smoothstep(0.66, 0.8, n) * body * 0.5;
    return vec4(col, body * 0.93) * tint.a;
}
vec4 ghost() {
    vec2 p = uv; p.x += (soft(vec3(p * 2.0, FxTime * 0.8)) - 0.5) * 0.10 * (1.2 - p.y);
    float d = length((p - vec2(0.0, 0.70)) * vec2(1.0, 0.95)) - 0.20;
    d = min(d, max(abs(p.x) - 0.30 + 0.06 * p.y, abs(p.y - 0.08) - 0.40));
    d = min(d, max(abs(abs(p.x) - 0.14) - 0.115, abs(p.y + 0.62) - 0.36));
    float n = soft(vec3(p * 3.0 + vec2(0.0, -FxTime * 0.7), FxSeed));
    float body = smoothstep(0.03, -0.05, d + (n - 0.5) * 0.10);
    float rim = exp(-abs(d) * 15.0);
    vec3 col = FxC1 * 0.14 * body + mix(FxC1, FxC2, n) * rim * 0.95;
    col += FxC2 * smoothstep(0.045, 0.02, length((vec2(abs(p.x), p.y) - vec2(0.085, 0.72)) * vec2(1.0, 1.6))) * 1.6;
    return vec4(col, body * 0.8);
}
vec4 feather() {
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
vec4 mark(vec2 p, float r, float t) {
    float ang = atan(p.y, p.x), k = line(r - 0.95, 0.012) + line(r - 0.80, 0.006);
    if (r > 0.80 && r < 0.95) k += glyph(ang + t * 0.25, r, 0.875, 18.0) * 0.9;
    if (FxP.y > 0.5) {
        float v = fract(p.y * 1.5 - abs(p.x) * 1.1 - t * 1.5);
        if (r < 0.72) k += smoothstep(0.16, 0.02, abs(v - 0.5)) * smoothstep(0.62, 0.40, abs(p.x)) * 1.1;
    } else {
        vec2 q = p * (1.0 + 0.05 * sin(t * 3.0));
        float d = min(seg(q, vec2(0.0, 0.55), vec2(0.0, -0.5)), min(seg(q, vec2(0.0, -0.5), vec2(-0.32, -0.12)), seg(q, vec2(0.0, -0.5), vec2(0.32, -0.12))));
        k += smoothstep(0.045, 0.015, d) * 1.5 + smoothstep(0.22, 0.0, d) * 0.25;
    }
    float fill = 0.16 * smoothstep(0.95, 0.2, r);
    vec3 col = mix(FxC1, FxC2, smoothstep(0.5, 1.5, k)) * k + FxC1 * fill;
    return light(col, smoothstep(1.0, 0.97, r) * smoothstep(0.0, 0.1, FxAge));
}
vec4 field() {
    vec2 p = uv; float r = length(p), t = FxTime, s = FxP.x;
    if (r > 1.0) discard;
    if (s > 19.5) return mark(p, r, t);
    float ang = atan(p.y, p.x), n = noise(vec3(p * 2.6, FxSeed + t * 0.15));
    float e = smoothstep(0.98, 0.55, r + (n - 0.5) * 0.55) * smoothstep(0.0, 0.12, FxAge);
    float k = 0.0, dark = 0.0;
    if (s < 0.5) { k = pow(fbm(vec3(p * 3.6, t * 0.9 + FxSeed)) * 1.55, 2.2); dark = 0.35; }
    else if (s < 1.5) { k = pow(ridge(vec3(p * 2.2, FxSeed)), 7.0) * 1.6 + 0.34 + 0.2 * n; dark = 0.42; }
    else if (s < 2.5) { k = pow(ridge(vec3(p * 2.6, FxSeed + floor(t * 9.0) * 3.7)), 11.0) * 2.4 + 0.07; }
    else if (s < 3.5) { k = pow(ridge(vec3(p * 2.0, t * 0.35 + FxSeed)), 5.0) * 0.8; dark = 0.86; }
    else if (s < 4.5) { k = pow(0.5 + 0.5 * sin(ang * 3.0 + log(r + 0.08) * 6.0 + t * 3.5), 4.0) * 0.9 + 0.1; }
    else if (s < 5.5) { k = pow(0.5 + 0.5 * sin(ang * 9.0 + n * 5.0 + t * 0.6), 2.0) * (1.0 - r) * 1.1 + 0.16; }
    else if (s < 6.5) { k = 0.30 * n + pow(ridge(vec3(p * 2.8, FxSeed)), 8.0) * 0.7; dark = 0.72; }
    else if (s < 7.5) { k = pow(0.5 + 0.5 * sin(ang * 4.0 + r * 9.0 - t * 7.0 + n * 3.0), 5.0) * 0.8 * smoothstep(0.1, 0.5, r); }
    else if (s < 10.5) { k = pow(noise(vec3(p * 13.0, FxSeed + t * 0.5)), 7.0) * 5.0 + 0.1; dark = 0.45; }
    else { k = pow(noise(vec3(p * 3.0 + vec2(t * 0.1), FxSeed)), 3.0) * 1.1 + 0.16; dark = 0.78; }
    vec3 c = mix(FxC1 * 0.25, FxC1, smoothstep(0.0, 0.5, k)) * k * 1.3 + FxC2 * smoothstep(0.65, 1.3, k);
    float rim = smoothstep(0.16, 0.0, abs(e - 0.5) ) * 0.35;
    return vec4((c + FxC1 * rim) * e, dark * e * 0.85);
}
vec4 eye() {
    vec2 p = uv * vec2(1.0, 1.25); float t = FxTime, open = smoothstep(0.02, 0.3, FxAge) * (1.0 - 0.9 * smoothstep(0.97, 1.0, sin(t * 0.9 + FxSeed)));
    float lid = (1.0 - p.x * p.x) * 0.66 * open, d = lid - abs(p.y);
    float glow = exp(-max(0.0, -d) * 7.0) * step(abs(p.x), 1.0) * smoothstep(1.0, 0.7, abs(p.x));
    if (d < 0.0) return light(mix(FxC1, FxC2, 0.2), glow * 0.75);
    vec2 q = p - FxP.xy * vec2(0.34, 0.20); float r = length(q), a = atan(q.y, q.x);
    float fib = ridge(vec3(cos(a) * 3.0, sin(a) * 3.0, r * 2.5 - t * 0.12 + FxSeed)), iris = smoothstep(0.47, 0.44, r);
    float slit = smoothstep(0.02, 0.055, abs(q.x) + max(0.0, abs(q.y) - 0.33) * 0.6 + 0.02 * sin(t * 2.0) - 0.028);
    vec3 white = vec3(0.10, 0.02, 0.04) + FxC1 * 0.35 * pow(ridge(vec3(p * 2.4, FxSeed)), 9.0);
    vec3 ir = mix(FxC1 * 0.35, mix(FxC1, FxC2, 0.45), pow(fib, 3.0) * 1.3) * (0.7 + 0.9 * smoothstep(0.45, 0.12, r)) + FxC2 * smoothstep(0.05, 0.0, abs(r - 0.43)) * 0.6;
    vec3 c = mix(white, ir, iris) * mix(1.0, slit, iris) + FxC2 * smoothstep(0.05, 0.0, d) * 0.7;
    c += vec3(0.9) * smoothstep(0.06, 0.02, length(q - vec2(-0.13, 0.16)));
    c *= 0.35 + 0.65 * smoothstep(0.0, 0.16, d);
    return vec4(c, 1.0);
}
vec4 aurora() {
    float x = uv.x, y = uv.y, t = FxTime;
    float n = noise(vec3(x * 7.0, t * 0.18, FxSeed)), m = noise(vec3(x * 26.0 + n * 3.0, t * 0.5, FxSeed + 4.0));
    float rays = 0.35 + 0.95 * pow(m, 2.0) + 0.5 * pow(0.5 + 0.5 * sin(x * 90.0 + n * 14.0 + t * 0.7), 4.0);
    float foot = smoothstep(0.0, 0.07 + 0.05 * m, y), k = foot * exp(-y * (2.0 + 2.2 * (1.0 - m))) * rays * (0.35 + 1.1 * n);
    k *= smoothstep(0.0, 0.14, x) * smoothstep(1.0, 0.86, x) * smoothstep(1.0, 0.7, y);
    vec3 c = mix(FxC1, FxC2, smoothstep(0.08, 0.65, y + 0.2 * (n - 0.5)));
    c = mix(c, vec3(1.0), 0.35 * exp(-y * 16.0) * foot);
    return light(c, k * 1.25);
}
void main() {
    int m = int(FxMode + 0.5);
    vec4 c;
    if (m == 8) c = circle(); else if (m == 28) c = field(); else if (m == 29) c = eye(); else if (m == 30) c = aurora(); else if (m == 10) c = dome(); else if (m == 11) c = beam(); else if (m == 12) c = bolt(); else if (m == 13) c = slash(); else if (m == 14) c = rope(); else if (m == 16) c = whirl(); else if (m == 17) c = pillar(); else if (m == 18) c = portal(); else if (m == 21) c = crystal(); else if (m == 22) c = tendril(); else if (m == 23) c = ghost(); else c = feather();
    if (m != 10 && m != 18) c *= FxFade;
    if (dot(c, vec4(1.0)) < 0.003) discard;
    fragColor = c;
}
