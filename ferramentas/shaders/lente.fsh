#version 150

// O que dobra a imagem do mundo. FxMode escolhe o desenho; a saida e em alfa pre-multiplicado,
// entao cor com alfa zero e luz pura e cor com alfa um e materia solida.
#moj_import <glyphmagic:magia_comum.glsl>

uniform sampler2D Sampler0; // o mundo ja desenhado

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
    if (r > 7.2) { near = r; ro.z = -99.0; } // tao longe do centro a luz mal desvia: nem precisa seguir o raio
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
                // o disco gira mais rapido por dentro; duas fases se revezam para nunca enrolar demais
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

vec4 shock() { // anel que empurra a imagem
    float r = length(uv);
    float R = FxAge * 0.92, w = 0.10 * (1.0 - FxAge) + 0.03;
    float d = (r - R) / w;
    if (abs(d) > 2.6) discard; // longe do anel nao ha nada para desenhar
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
