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
vec4 orbFire() {
    float r = length(uv) * 2.0;
    float t = FxTime;
    vec3 col = vec3(0.0); float a = 0.0;
    float z = sqrt(max(0.0, 1.0 - r * r));
    vec3 n = vec3(uv * 2.0, z);
    n.xz *= rot(t * 0.9);
    if (r < 1.02) {
        float f = fbm(n * 2.1 + vec3(0.0, -t * 1.6, FxSeed));
        f = fbm(n * 2.4 + f * 1.8 + vec3(0.0, -t * 1.1, FxSeed * 2.0));
        float body = 1.0 - smoothstep(0.86, 1.02, r);
        float heat = smoothstep(0.22, 0.72, f) * (0.55 + 0.6 * z);
        col = ramp(heat * 1.05) * body * 1.25; a = body * 0.95;
    }
    if (r > 0.8) {
        vec2 d = uv * 2.0 / r;
        float fl = fbm(vec3(d.x * 2.2, d.y * 2.2 - t * 1.5, r * 1.6 - t * 2.4 + FxSeed));
        float lick = smoothstep(0.0, 1.0, 1.0 - (r - 0.86) / (0.25 + 0.85 * fl));
        lick *= smoothstep(0.28, 0.62, fl) * smoothstep(2.0, 1.2, r);
        col += ramp(0.35 + 0.5 * lick) * lick * 1.3;
    }
    col += FxC1 * 0.55 * exp(-r * 1.9) * smoothstep(2.0, 0.9, r);
    return vec4(col, a * 0.9);
}
vec4 orbSun() {
    float r = length(uv) * 2.0;
    float t = FxTime * 0.5;
    float body = 1.0 - smoothstep(0.97, 1.03, r);
    vec3 col = vec3(0.0);
    if (r < 1.03) {
        float z = sqrt(max(0.0, 1.0 - r * r));
        vec3 n = vec3(uv * 2.0, z);
        n.xz *= rot(t * 0.35);
        float g = fbm(n * 4.5 + soft(n * 2.0 + t * 0.6) * 1.6 + vec3(t * 0.5, FxSeed, 0.0));
        float cell = ridge(n * 3.0 + vec3(0.0, t * 0.4, FxSeed));
        float limb = 0.62 + 0.38 * z;
        col = ramp(0.12 + 0.66 * g * limb + 0.26 * cell * limb) * body * 1.15;
    }
    if (r > 0.96) {
        vec2 d = uv * 2.0 / r;
        float ray = soft(vec3(d * 3.0, t * 0.8 + FxSeed)) * 0.75 + 0.35 * soft(vec3(d * 9.0, t * 1.4));
        float cor = exp(-max(r - 1.0, 0.0) * (4.6 - 3.2 * ray)) * smoothstep(0.96, 1.02, r) * smoothstep(2.0, 1.35, r);
        col += mix(FxC1, FxC2, 0.55) * cor * 1.25;
        if (r < 1.45) {
            float prom = smoothstep(0.5, 0.78, fbm(vec3(d * 4.0, r * 3.5 - t * 1.6))) * smoothstep(1.45, 1.0, r) * step(0.98, r);
            col += FxC2 * prom * 0.9;
        }
    }
    return vec4(col, body);
}
vec4 orbIce() {
    float r = length(uv) * 2.0;
    float z = sqrt(max(0.0, 1.0 - r * r));
    vec3 n = vec3(uv * 2.0, z);
    n.xz *= rot(FxTime * 0.5); n.xy *= rot(0.5);
    float b1 = -1.0, b2 = -1.0; float id = 0.0;
    if (r < 1.0) for (int i = 0; i < 22; i++) {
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
    if (r < 1.0) for (int i = 0; i < 3; i++) {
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
    float sw = soft(vec3(uv * 2.6 * rot(t * 0.8 - r * 2.4), t * 0.5 + FxSeed));
    float edge = 0.82 + 0.55 * (sw - 0.45);
    float body = 1.0 - smoothstep(edge - 0.12, edge + 0.1, r);
    float wisp = smoothstep(0.42, 0.75, soft(vec3(cos(ang) * 2.0, sin(ang) * 2.0, r * 2.2 - t * 1.3 + FxSeed))) * smoothstep(1.95, 0.7, r) * (1.0 - body);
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
    float sw = r < 1.0 ? fbm(n * 1.8 + soft(n * 2.2 + t * 0.7) * 2.2 + FxSeed) : 0.0;
    float body = 1.0 - smoothstep(0.88, 1.0, r);
    vec3 col = mix(FxC1 * 0.35, FxC2, smoothstep(0.35, 0.75, sw)) * body * 0.95;
    col += vec3(1.0) * exp(-r * r * 9.0) * 0.9;
    col += FxC2 * pow(1.0 - z, 3.0) * body * 0.9;
    for (int i = 0; i < 3; i++) {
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
vec4 orbMetal() {
    float r = length(uv) * 2.0;
    float t = FxTime;
    float z = sqrt(max(0.0, 1.0 - r * r));
    vec3 n = vec3(uv * 2.0, z);
    if (r < 1.0) n += 0.22 * (vec3(noise(n * 3.0 + t), noise(n * 3.0 - t + 7.0), noise(n * 3.0 + 13.0)) - 0.5);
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
vec4 orbBlood() {
    float t = FxTime;
    vec2 p = uv * 2.0;
    p.x *= 1.0 + 0.10 * sin(t * 6.0); p.y *= 1.0 - 0.10 * sin(t * 6.0);
    float ang = atan(p.y, p.x);
    float r = length(p) + 0.16 * (noise(vec3(cos(ang) * 2.0, sin(ang) * 2.0, t * 1.8 + FxSeed)) - 0.5);
    float z = sqrt(max(0.0, 1.0 - r * r));
    float body = 1.0 - smoothstep(0.90, 0.99, r);
    float vein = r < 1.0 ? ridge(vec3(p * 1.8, z + t * 0.5) + FxSeed) : 0.0;
    vec3 n = normalize(vec3(p, z + 0.05));
    float glint = pow(max(0.0, dot(n, normalize(vec3(-0.45, 0.65, 0.62)))), 26.0);
    vec3 col = (mix(FxC1 * 0.16, FxC1 * 0.95, z * 0.8 + 0.2 * vein) + FxC2 * pow(vein, 5.0) * 0.55 + vec3(1.0, 0.85, 0.82) * glint) * body;
    float beat = pow(max(0.0, sin(t * 5.0)), 12.0);
    float drip = smoothstep(0.20, 0.0, abs(p.x - 0.35 * sin(floor(t * 1.3) * 5.0))) * smoothstep(-0.8, -1.0, p.y) * smoothstep(-1.9, -1.0 - 0.7 * fract(t * 1.3), p.y);
    col += FxC1 * drip * 0.8 + FxC1 * (0.55 + 0.6 * beat) * exp(-r * 1.8) * smoothstep(2.0, 0.95, r);
    return vec4(col, clamp(body * 0.96 + drip * 0.8, 0.0, 1.0));
}
void main() {
    if (dot(uv, uv) > 1.0) discard;
    int m = int(FxMode + 0.5);
    vec4 c;
    if (m == 0) c = orbFire(); else if (m == 1) c = orbIce(); else if (m == 2) c = orbBolt(); else if (m == 3) c = orbShadow(); else if (m == 4) c = orbArcane(); else if (m == 5) c = orbLight(); else if (m == 6) c = orbSun(); else if (m == 25) c = orbMetal(); else c = orbBlood();
    c *= FxFade;
    if (dot(c, vec4(1.0)) < 0.003) discard;
    fragColor = c;
}
