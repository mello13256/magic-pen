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
uniform sampler2D Sampler0;
vec4 hole() {
    const float FAR = 9.0;
    vec2 p = uv * FAR;
    float r = length(p);
    if (r > FAR) discard;
    vec2 sc = gl_FragCoord.xy / FxScreen;
    float edge = smoothstep(FAR, FAR * 0.45, r);
    vec2 dir = r > 0.0 ? p / r : vec2(0.0);
    float bend = 2.6 / max(r, 1.6);
    vec2 off = -dir * bend * bend * FxP.w * edge;
    off = off * rot(bend * 0.5 * edge);
    off.x *= FxScreen.y / FxScreen.x;
    off.y *= SOBE;
    vec3 bg = texture(Sampler0, clamp(sc + off, 0.002, 0.998)).rgb;
    vec3 ro = vec3(p, 11.0), rd = vec3(0.0, 0.0, -1.0);
    vec3 nrm = normalize(FxP.xyz);
    vec3 glow = vec3(0.0); float dim = 1.0; bool fell = false; float near = 99.0;
    vec3 ux = normalize(cross(nrm, vec3(0.13, 0.97, 0.21))), uy = cross(nrm, ux);
    if (r > 7.2) { near = r; ro.z = -99.0; }
    else ro.z = min(11.0, sqrt(76.0 - r * r));
    for (int i = 0; i < 56 && ro.z > -7.0; i++) {
        float d = length(ro);
        near = min(near, d);
        if (d < 1.0) { fell = true; break; }
        if (d > 15.0) break;
        float st = clamp(d * 0.16, 0.07, 1.5);
        rd = normalize(rd - ro / (d * d * d) * 1.5 * st);
        vec3 nx = ro + rd * st;
        float h0 = dot(ro, nrm), h1 = dot(nx, nrm);
        if (h0 * h1 < 0.0) {
            vec3 q = mix(ro, nx, h0 / (h0 - h1));
            float qr = length(q);
            if (qr > 2.3 && qr < 7.0) {
                float a = atan(dot(q, uy), dot(q, ux));
                float k1 = mod(FxTime, 5.0), k2 = mod(FxTime + 2.5, 5.0), sp = 7.0 / pow(qr, 1.4);
                float b1 = soft(vec3(cos(a + k1 * sp) * qr * 0.9, sin(a + k1 * sp) * qr * 0.9, qr * 1.9 + FxSeed));
                float b2 = soft(vec3(cos(a + k2 * sp) * qr * 0.9, sin(a + k2 * sp) * qr * 0.9, qr * 1.9 + FxSeed + 5.0));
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
vec4 shock() {
    float r = length(uv);
    float R = FxAge * 0.92, w = 0.10 * (1.0 - FxAge) + 0.03;
    float d = (r - R) / w;
    if (abs(d) > 2.6) discard;
    float k = exp(-d * d);
    vec2 sc = gl_FragCoord.xy / FxScreen;
    vec2 dir = r > 0.0 ? uv / r : vec2(0.0);
    vec3 bg = texture(Sampler0, clamp(sc - dir * vec2(1.0, SOBE) * d * k * 0.05 * (1.0 - FxAge), 0.002, 0.998)).rgb;
    float a = k * (1.0 - FxAge);
    float streak = 0.6 + 0.8 * soft(vec3(uv / max(r, 0.01) * 5.0, FxSeed));
    vec3 col = bg * smoothstep(0.0, 0.2, a) + mix(FxC1, FxC2, k) * a * 0.75 * streak + vec3(1.0) * pow(k, 6.0) * a * 0.6;
    return vec4(col, smoothstep(0.0, 0.2, a));
}
void main() {
    int m = int(FxMode + 0.5);
    vec4 c;
    if (m == 7) c = hole(); else c = shock();
    c *= m == 7 ? smoothstep(0.0, 0.15, FxFade) : FxFade;
    if (dot(c, vec4(1.0)) < 0.003) discard;
    fragColor = c;
}
