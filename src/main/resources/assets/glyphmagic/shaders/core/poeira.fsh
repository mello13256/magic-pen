#version 150

// O que aparece aos milhares: fumaca, faisca e caco. Curto de proposito. FxMode escolhe o desenho; a saida e em alfa pre-multiplicado,
// entao cor com alfa zero e luz pura e cor com alfa um e materia solida.
#moj_import <glyphmagic:magia_comum.glsl>

uniform sampler2D Sampler0; // a camada de fumaca

vec4 smoke() { // muitas baforadas de uma vez: a semente vem na casa inteira do uv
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

vec4 flake() { // estilhaco ou folha afiada
    vec2 q = abs(uv);
    float d = q.x * 2.6 + q.y;
    float k = smoothstep(1.0, 0.75, d);
    float side = uv.x > 0.0 ? 1.0 : 0.62;
    return vec4(tint.rgb * k * side * tint.a, k * tint.a * 0.65);
}

vec4 layer() { // a fumaca foi desenhada pequena, num canto; aqui ela volta para a tela, macia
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
