#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
#ifndef DOL
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;
#endif

#ifndef DOL
in vec2 lok;
flat in float glebia;
flat in float jedn;
#endif

out vec4 fragColor;

#ifdef DOL
void main() {
    vec2 u = gl_FragCoord.xy / vec2(TextureMat[2].xy), p = 1.0 / vec2(textureSize(Sampler0, 0)); float s = 0.0;
#ifdef PIERWSZY
#define PR(d) step(0.97, texture(Sampler0, u + p * (d)).a)
    s = PR(vec2(-1.5, -1.5)) + PR(vec2(0.5, -1.5)) + PR(vec2(-1.5, 0.5)) + PR(vec2(0.5, 0.5)) + PR(vec2(1.5, 1.5)) + PR(vec2(-0.5, 1.5)) + PR(vec2(1.5, -0.5)) + PR(vec2(-0.5, -0.5)); s /= 8.0;
#else
    s = texture(Sampler0, u).r * 4.0 + texture(Sampler0, u + p * vec2(-1.4, 0.0)).r * 2.0 + texture(Sampler0, u + p * vec2(1.4, 0.0)).r * 2.0 + texture(Sampler0, u + p * vec2(0.0, -1.4)).r * 2.0 + texture(Sampler0, u + p * vec2(0.0, 1.4)).r * 2.0
      + texture(Sampler0, u + p * vec2(-1.4, -1.4)).r + texture(Sampler0, u + p * vec2(1.4, -1.4)).r + texture(Sampler0, u + p * vec2(-1.4, 1.4)).r + texture(Sampler0, u + p * vec2(1.4, 1.4)).r; s /= 16.0;
#endif
    fragColor = vec4(s, s, s, 1.0);
}
#else
// TextureMat[0]: kolor brzegu i jego sila, [1]: kolor poswiaty i jej sila, [2]: szerokosc brzegu w punktach, styl, sila materialu, czas
#define gr TextureMat[2].x
#define styl int(TextureMat[2].y + 0.5)
#define moc TextureMat[2].z
#define czas TextureMat[2].w
float los(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float szum(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(los(i), los(i + vec2(1, 0)), f.x), mix(los(i + vec2(0, 1)), los(i + vec2(1, 1)), f.x), f.y); }
float jest(vec2 u) { return smoothstep(0.93, 0.99, texture(Sampler0, u).a); }
float gladko(sampler2D s, vec2 u) { vec2 p = 0.75 / vec2(textureSize(s, 0)); return (texture(s, u + p).r + texture(s, u - p).r + texture(s, u + vec2(p.x, -p.y)).r + texture(s, u + vec2(-p.x, p.y)).r) * 0.25; }
void main() {
    vec2 roz = vec2(textureSize(Sampler0, 0)), u = gl_FragCoord.xy / roz, p = 1.0 / roz;
    vec4 s = texelFetch(Sampler0, ivec2(gl_FragCoord.xy), 0), o = vec4(0.0);
    if (s.a > 0.97) {
        o = vec4(s.rgb * moc, moc);
        // jasny brzeg wchodzi kawalek do srodka, wiec sylwetka nie wyglada jak naklejka
        if (TextureMat[0].w > 0.0) { float w = 0.0; for (int i = 0; i < 8; i++) { float k = float(i) * 0.7854; w += 1.0 - jest(u + p * gr * 0.8 * vec2(cos(k), sin(k))); } o.rgb += TextureMat[1].rgb * smoothstep(0.2, 5.0, w) * 0.50 * TextureMat[0].w; }
        fragColor = o * ColorModulator.a; return;
    }
    if (s.a < 0.004 && styl != 3 && texture(Sampler2, u).r + texture(Sampler1, u).r < 0.004) discard;
    if (s.a > 0.004) o = vec4(s.rgb, s.a * 0.9);
    // za sciana, ktora stoi przed postacia, nie ma brzegu
    float g = texelFetch(Sampler3, ivec2(gl_FragCoord.xy), 0).r, wolno = step(glebia, g);
    float e = 0.0;
    if (TextureMat[0].w > 0.0) {
        // linia jest jasna przy ciele i gasnie na zewnatrz, a swiatlo po niej plynie; rowna ramka wygladala jak zaznaczenie w edytorze
        for (int i = 0; i < 12; i++) { float k = float(i) * 0.5236; vec2 d = p * gr * vec2(cos(k), sin(k)); e = max(e, max(jest(u + d * 0.40), max(jest(u + d * 0.80) * 0.62, jest(u + d * 1.25) * 0.26))); }
        e *= 0.45 + 0.75 * smoothstep(0.25, 0.80, szum(vec2(lok.y * 2.1 - czas * 1.1, lok.x * 2.3 + 4.0)));
    }
    float b1 = gladko(Sampler1, u), b2 = gladko(Sampler2, u), po = b1 * 0.85 + b2 * 0.95; vec3 kb = TextureMat[0].rgb, kp = TextureMat[1].rgb;
    float sila = TextureMat[0].w;
    if (styl == 1) { sila *= 0.90 + 0.10 * sin(czas * 3.2); po *= 0.82 + 0.18 * sin(czas * 3.2); }
    else if (styl == 2) { float f = szum(vec2(lok.y * 2.2 - czas * 2.4, lok.x * 1.6)); sila *= 0.45 + 0.75 * smoothstep(0.30, 0.75, f); po *= 0.6 + 0.7 * f; }
    else if (styl == 3) { // plomienie ida od sylwetki w gore
        float h = 0.0, dr = los(gl_FragCoord.xy + fract(czas) * 61.0); vec2 z = lok * vec2(3.0, 1.7) - vec2(0.0, czas * 2.6), k = jedn * vec2(roz.y / roz.x, 1.0); float n = szum(z) * 0.6 + szum(z * 2.3 + 7.0) * 0.4;
        for (int i = 0; i < 9; i++) { float f = (float(i) + dr) / 9.0; vec2 q = u + vec2((n - 0.5) * 0.22 * f, -0.42 * f) * k; h += (f < 0.35 ? gladko(Sampler1, q) : gladko(Sampler2, q)) * (1.0 - f); }
        h = clamp(h / 4.2, 0.0, 1.0); h = smoothstep(n * 0.62, n * 0.62 + 0.42, h) * (0.35 + 0.65 * h);
        po = po * 0.35 + h * 1.35; kp = mix(kp, kb, smoothstep(0.35, 0.95, h)); kp = mix(kp, vec3(1.0), smoothstep(0.85, 1.35, h) * 0.6);
    } else if (styl == 4) { // prad skacze wokol postaci
        float tk = floor(czas * 14.0), n = szum(lok * 5.0 + tk * 3.7) + 0.5 * szum(lok * 11.0 + tk * 5.1), k = abs(b1 * 1.05 + (n - 0.75) * 0.42 - 0.34), z = smoothstep(0.045, 0.0, k) * step(0.02, b2) * step(0.42, szum(vec2(tk * 1.3, lok.y * 1.4))); po = po * 0.7 + z * 1.25; kp = mix(kp, vec3(1.0), z * 0.7);
    }
    e *= sila * wolno; po *= TextureMat[1].w * wolno;
    vec3 sw = kp * po; o.rgb = o.rgb * (1.0 - 0.35 * min(po, 1.0)) + sw; o.a = max(o.a, clamp(po, 0.0, 1.0) * 0.45);
    o = mix(o, vec4(kb, 1.0), clamp(e, 0.0, 1.0));
    o *= ColorModulator.a;
    if (o.a + o.r + o.g + o.b < 0.004) discard;
    fragColor = o;
}
#endif
