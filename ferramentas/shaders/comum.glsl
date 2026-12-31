// Todas as magias do mod saem daqui. FxMode escolhe o desenho; a saida e em alfa pre-multiplicado,
// entao cor com alfa zero e luz pura e cor com alfa um e materia solida.
uniform sampler2D Sampler3; // tabela de ruido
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

// Ruido lido de uma tabela pronta (Sampler3): uma consulta no lugar de oito senos por oitava.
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

float soft(vec3 p) { // fbm curto, para o que e macio e cobre muita tela
    return 0.5 * noise(p) + 0.25 * noise(p * 2.03 + 17.1) + 0.14 * noise(p * 4.12 + 51.8) + 0.04;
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
