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
vec4 smoke() {
    vec2 cell = floor((uvIn + 2.0) / 4.0);
    vec2 q0 = mod(uvIn + 2.0, 4.0) - 2.0;
    float FxSeed = fract(cell.x * 0.137 + 0.07);
    float r = length(q0);
    if (r > 1.0) discard;
    float n = soft(vec3(q0 * 1.9 * rot(FxSeed * 6.0 + FxTime * 0.15), FxSeed * 9.0 + FxTime * 0.35));
    float d = smoothstep(0.25, 0.75, n + 0.42 * (1.0 - r)) * smoothstep(1.0, 0.35, r);
    if (d * tint.a < 0.004) discard;
    vec3 up = vec3((q0 + vec2(0.0, 0.18)) * 1.9 * rot(FxSeed * 6.0 + FxTime * 0.15), FxSeed * 9.0 + FxTime * 0.35);
    float lit = 0.5 * noise(up) + 0.25 * noise(up * 2.03 + 17.1) + 0.11;
    vec3 col = mix(FxC1, FxC2, clamp(0.45 + (n - lit) * 3.2 + q0.y * 0.35, 0.0, 1.0));
    float a = d * tint.a;
    return vec4(col * tint.rgb * a, a * FxP.x);
}
vec4 dot1() {
    float r = length(uv);
    if (r > 1.0) discard;
    float k = exp(-r * r * 5.0) * smoothstep(1.0, 0.6, r) + exp(-r * r * 40.0) * 0.8;
    return light(tint.rgb, k * tint.a) + light(vec3(1.0), exp(-r * r * 60.0) * tint.a * 0.6);
}
vec4 flake() {
    vec2 q = abs(uv);
    float d = q.x * 2.6 + q.y;
    float k = smoothstep(1.0, 0.75, d);
    float side = uv.x > 0.0 ? 1.0 : 0.62;
    return vec4(tint.rgb * k * side * tint.a, k * tint.a * 0.65);
}
vec4 layer() {
    return texture(Sampler0, gl_FragCoord.xy / FxScreen);
}
void main() {
    int m = int(FxMode + 0.5);
    vec4 c;
    if (m == 15) c = smoke(); else if (m == 19) c = dot1(); else if (m == 20) c = flake(); else c = layer();
    c *= FxFade;
    if (dot(c, vec4(1.0)) < 0.003) discard;
    fragColor = c;
}
