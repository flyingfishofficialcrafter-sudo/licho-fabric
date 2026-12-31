#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler2;

in vec2 uv;
in vec4 barwa;
in vec3 norm;
in vec3 rel;
in vec3 poz;
in vec2 plask;
in vec4 flake;

out vec4 fragColor;

#define tryb int(TextureMat[0].w + 0.5)
#define czas TextureMat[1].x
#define postep TextureMat[1].y
#define mat TextureMat[1].z
#define skala TextureMat[1].w
#define kol ColorModulator.rgb
#define kol2 TextureMat[2].rgb
#define ile TextureMat[2].w
#define EX TextureMat[3]

const vec3 BIEL = vec3(1.0);

float los(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float los3(vec3 p) { p = fract(p * 0.1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }
float szum(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(los(i), los(i + vec2(1, 0)), f.x), mix(los(i + vec2(0, 1)), los(i + vec2(1, 1)), f.x), f.y); }
float szum3(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(los3(i), los3(i + vec3(1, 0, 0)), f.x), mix(los3(i + vec3(0, 1, 0)), los3(i + vec3(1, 1, 0)), f.x), f.y), mix(mix(los3(i + vec3(0, 0, 1)), los3(i + vec3(1, 0, 1)), f.x), mix(los3(i + vec3(0, 1, 1)), los3(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}
float fbm(vec2 p) { return szum(p) * 0.52 + szum(p * 2.03 + 7.1) * 0.28 + szum(p * 4.1 + 3.7) * 0.20; }
vec3 komorki(vec2 x) { // x: odleglosc od pekniecia, y: numer komorki, z: odleglosc od srodka
    vec2 n = floor(x), f = fract(x), mg = vec2(0.0), mr = vec2(0.0); float md = 8.0;
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) { vec2 g = vec2(i, j), r = g + vec2(los(n + g), los(n + g + 57.0)) - f; float d = dot(r, r); if (d < md) { md = d; mr = r; mg = g; } }
    float s = sqrt(md); md = 8.0;
    for (int j = -2; j <= 2; j++) for (int i = -2; i <= 2; i++) { vec2 g = mg + vec2(i, j), r = g + vec2(los(n + g), los(n + g + 57.0)) - f; if (dot(mr - r, mr - r) > 0.00001) md = min(md, dot(0.5 * (mr + r), normalize(r - mr))); }
    return vec3(md, los(n + mg + 3.0), s);
}
float woda(vec2 p, float t) { // siatka swiatla pod woda
    p = mod(p * 6.28318, 6.28318) - 250.0; vec2 i = p; float c = 1.0;
    for (int n = 0; n < 4; n++) { float a = t * (1.0 - 3.5 / float(n + 1)); i = p + vec2(cos(a - i.x) + sin(a + i.y), sin(a - i.y) + cos(a + i.x)); c += 1.0 / length(vec2(p.x * 0.005 / sin(i.x + a), p.y * 0.005 / cos(i.y + a))); }
    return clamp(pow(abs(1.17 - pow(c / 4.0, 1.4)), 8.0), 0.0, 1.6);
}

vec3 smola(vec2 q, float t) {
    float f = fbm(q * 2.2 + vec2(0.0, t * 0.35) + fbm(q * 1.4 - t * 0.12)), gr = abs(fract(f * 5.0) - 0.5) * 2.0;
    vec3 c = vec3(0.034, 0.028, 0.020) + kol * 0.55 * pow(1.0 - gr, 14.0) + kol2 * 0.10 * f;
    // oczy Licha otwieraja sie w smole, patrza i gasna
    vec2 z = q * 2.35 + vec2(0.35, 0.1), n = floor(z), g = fract(z) - 0.5; float l = los(n + 4.0);
    if (l > 0.42) {
        float fa = t * (0.35 + 0.3 * los(n + 9.0)) + l * 40.0, ot = smoothstep(0.10, 0.30, sin(fa)) * (1.0 - smoothstep(0.93, 1.0, sin(fa * 5.3)));
        g = (g - (vec2(los(n + 1.0), los(n + 2.0)) - 0.5) * 0.22) * mix(1.15, 1.75, los(n + 6.0)); float k = (los(n + 7.0) - 0.5) * 0.7; g = mat2(cos(k), -sin(k), sin(k), cos(k)) * g;
        float po = 0.235 * ot * (1.0 - g.x * g.x / 0.20), d = po - abs(g.y), w = step(abs(g.x), 0.447) * smoothstep(0.0, 0.014, d);
        vec2 r = g - vec2(0.09 * sin(t * 0.7 + l * 20.0), 0.0); float zr = length(r * vec2(3.6, 1.0)) , te = 1.0 - smoothstep(0.02, 0.23, length(r));
        vec3 o = mix(kol * 0.62 + kol2 * 0.1, mix(kol, BIEL, 0.45), te); o = mix(vec3(0.02), o, smoothstep(0.10, 0.125, zr));
        c = mix(c, o, w); c += kol * 0.55 * exp(-max(-d, 0.0) * 13.0) * (1.0 - w) * ot * step(abs(g.x), 0.52);
    }
    return c;
}
vec3 material(int m, vec2 q, float h, float cien, float t) {
    if (m == 0) { // kaustyka
        float a = woda(q * 0.52, t * 0.85), b = woda(q * 0.31 + 0.37, -t * 0.6 + 40.0), g = fbm(q * 1.3 + vec2(t * 0.15, -t * 0.1));
        vec3 c = mix(kol * 0.16, kol * 0.72, g * 0.9 + 0.12 * h); c += mix(kol, kol2, 0.55) * a * 1.05 + kol * b * 0.45; return mix(c, kol2, smoothstep(0.75, 1.5, a + b * 0.5) * 0.75);
    }
    if (m == 1) { // zorza
        float x = q.x * 1.5 + 0.55 * sin(q.y * 1.7 + t * 0.7) + 0.35 * fbm(q * 1.4 + t * 0.2); vec3 c = mix(vec3(0.01, 0.03, 0.05), kol2 * 0.22, h);
        for (int i = 0; i < 3; i++) { float f = float(i), k = szum(vec2(x * (2.2 + f * 1.6) + f * 9.0 + t * (0.22 - 0.16 * f), f * 3.0 + t * 0.25)), s = pow(smoothstep(0.30, 0.95, k), 1.6), nit = 0.72 + 0.28 * szum(vec2(x * 26.0 + f * 40.0, q.y * 0.8 + t)); c += mix(kol, kol2, clamp(h * 1.1 - 0.05 + 0.3 * sin(t * 0.4 + f), 0.0, 1.0)) * s * nit * (1.0 - 0.18 * f); }
        return c;
    }
    if (m == 2) { // lawa
        vec2 z = q * 2.6 + 0.30 * vec2(fbm(q * 3.0 + t * 0.12), fbm(q * 3.0 + 9.0 - t * 0.10)) + vec2(0.0, t * 0.16); vec3 v = komorki(z); float zyje = 0.65 + 0.35 * sin(t * 1.4 + v.y * 6.3), g = exp(-v.x * v.x * 190.0), p = exp(-v.x * 7.0);
        vec3 sk = vec3(0.055, 0.036, 0.032) * (0.55 + 0.9 * szum(q * 14.0)) + kol * 0.16 * p; return sk + kol * p * 0.55 * zyje + mix(kol, kol2, 0.75) * g * (0.75 + 0.6 * zyje) + kol * smoothstep(0.62, 0.95, fbm(z * 0.8 - t * 0.2)) * 0.5;
    }
    if (m == 3) { // galaktyka
        vec2 z = q * 1.15 + vec2(t * 0.04, -t * 0.03); float n = fbm(z + fbm(z * 1.7 + t * 0.05) * 1.3), k = fbm(z * 1.9 - 4.0 - t * 0.04); vec3 c = mix(vec3(0.010, 0.008, 0.030), kol2 * 0.55, smoothstep(0.35, 0.78, n)); c = mix(c, kol * 1.05, smoothstep(0.50, 0.82, k) * smoothstep(0.38, 0.62, n)); float g = 0.0;
        for (int i = 0; i < 3; i++) { vec2 kr = q * (i == 0 ? 3.4 : i == 1 ? 7.0 : 13.0) + vec2(0.0, t * 0.05 * float(i + 1)), j = floor(kr), f = fract(kr) - 0.5; float l = los(j + float(i) * 31.0); vec2 a = abs(f - (vec2(los(j + 3.0), los(j + 8.0)) - 0.5) * 0.5); g += step(i == 0 ? 0.55 : 0.62, l) * (0.55 + 0.45 * sin(t * (1.5 + l * 4.0) + l * 50.0)) * (exp(-dot(a, a) * 150.0) + (i == 0 ? 0.8 * exp(-a.x * 40.0 - a.y * 8.0) + 0.8 * exp(-a.y * 40.0 - a.x * 8.0) : 0.0)); }
        return c + g;
    }
    if (m == 4) { // lod
        vec3 v = komorki(q * 2.1 + vec2(0.2, 0.0)), w = komorki(q * 4.7 + 5.0); float f = 0.35 + 0.65 * v.y, b = exp(-v.x * v.x * 420.0), po = smoothstep(0.93, 1.0, sin(q.x * 2.0 + q.y * 3.0 - t * 1.6 + v.y * 4.0));
        vec3 c = mix(kol * 0.30, mix(kol, kol2, 0.45), f * 0.75 + 0.25 * h); c += kol2 * 0.18 * exp(-w.x * 9.0) + kol2 * b * 0.95; return c + kol2 * po * (0.25 + 0.6 * v.y);
    }
    if (m == 5) { // plynny metal
        vec2 z = q * 1.25 + vec2(0.0, t * 0.22); float f = fbm(z + 1.5 * fbm(z * 1.2 + t * 0.10)), s = 0.5 + 0.5 * sin(f * 21.0 + q.y * 1.6 - t * 0.7); vec3 c = mix(kol2 * 0.22, kol * 0.80, smoothstep(0.05, 0.60, s)); c = mix(c, mix(kol, BIEL, 0.78), smoothstep(0.80, 0.98, s)); return c * (0.80 + 0.35 * f);
    }
    if (m == 6) { // duch
        float d = fbm(vec2(q.x * 2.2, q.y * 1.1 - t * 0.55) + 0.6 * fbm(q * 2.0 + t * 0.2)), s = smoothstep(0.40, 0.75, d), n = pow(1.0 - abs(2.0 * fbm(vec2(q.x * 3.0, q.y * 1.4 - t * 0.8)) - 1.0), 8.0); return mix(kol2 * 0.30, kol * 0.92, s * 0.75 + 0.15) + mix(kol, BIEL, 0.6) * n * 0.55 + kol * 0.15 * h;
    }
    if (m == 7) { // hologram
        float gl = step(0.93, los(vec2(floor(t * 9.0), floor(q.y * 7.0)))); q.x += gl * 0.12 * (los(vec2(floor(t * 23.0), 3.0)) - 0.5); float l = 0.5 + 0.5 * sin(q.y * 62.0 - t * 7.0), p = smoothstep(0.92, 1.0, fract(q.y * 0.42 - t * 0.42)); vec2 s = abs(fract(q * 5.0) - 0.5);
        return kol * (0.16 + 0.34 * l) + kol * smoothstep(0.455, 0.49, max(s.x, s.y)) * 0.55 + mix(kol, BIEL, 0.6) * p * 0.9 + kol2 * gl * 0.55;
    }
    if (m == 8) return smola(q, t);
    if (m == 9) { // burza
        float n = fbm(q * 1.5 + vec2(t * 0.22, t * 0.05) + 0.7 * fbm(q * 2.4 - t * 0.1)); vec3 c = mix(vec3(0.020, 0.024, 0.034), kol2 * 0.42, smoothstep(0.30, 0.85, n)); float s = 0.0, bl = 0.0;
        for (int i = 0; i < 2; i++) { float f = float(i), tk = floor(t * (1.7 + f * 0.6) + f * 0.5), u = fract(t * (1.7 + f * 0.6) + f * 0.5), l = los(vec2(tk, f + 2.0)), y = q.y * 1.7 + tk * 3.7, x = (l - 0.5) * 0.9 + (szum(vec2(y, tk)) - 0.5) * 0.75 + (szum(vec2(y * 3.3, tk + 9.0)) - 0.5) * 0.30, d = abs(q.x - x), z = step(0.35, los(vec2(tk, f + 8.0))) * exp(-u * 4.5) * (0.7 + 0.3 * sin(u * 60.0)); s += (exp(-d * d * 1500.0) + 0.35 * exp(-d * 13.0)) * z; bl += z; }
        return c * (1.0 + bl * 1.3) + mix(kol, BIEL, 0.55) * s * 1.5 + kol * s * 0.4;
    }
    if (m == 10) { // ogien
        float n = fbm(vec2(q.x * 2.6, q.y * 1.7 - t * 1.5)) * 0.62 + fbm(vec2(q.x * 5.5, q.y * 3.1 - t * 2.6)) * 0.38, k = n * 1.75 - 0.22 - 0.42 * h; vec3 c = mix(vec3(0.05, 0.015, 0.01), kol2 * 0.9, smoothstep(0.05, 0.42, k)); c = mix(c, kol * 1.1, smoothstep(0.32, 0.70, k)); return mix(c, vec3(1.0, 0.98, 0.88), smoothstep(0.78, 1.10, k));
    }
    // cien
    float n = fbm(q * 1.6 + vec2(0.0, -t * 0.4) + fbm(q * 2.0 + t * 0.1)); return vec3(0.018, 0.015, 0.012) + kol * 0.16 * pow(smoothstep(0.45, 0.85, n), 2.0) + kol2 * 0.04 * h;
}

// zywa pustka: kosmos widziany przez postac. Glebie daje to, ze kazda warstwa mgly lezy dalej za powierzchnia
vec3 gwiazdy(vec2 k, float t, float gest) {
    vec2 i = floor(k), f = fract(k) - 0.5; float l = los(i + 17.0); if (l < gest) return vec3(0.0);
    f -= (vec2(los(i + 3.0), los(i + 8.0)) - 0.5) * 0.6; float m = 0.55 + 0.45 * sin(t * (1.0 + 3.0 * los(i + 5.0)) + l * 60.0), d = dot(f, f);
    return mix(vec3(1.0), vec3(1.0, 0.86, 0.62), step(0.6, los(i + 11.0))) * (exp(-d * 260.0) * 1.3 + exp(-d * 34.0) * 0.20) * m;
}
vec3 pustka(vec3 r, vec3 n, vec3 V, float h, float t, float sw) {
    vec3 ja = dot(kol, vec3(1.0)) > dot(kol2, vec3(1.0)) ? kol : kol2, c = vec3(0.010, 0.008, 0.018) + ja * 0.035; float mg = 0.0, f = 0.0, zy = 0.0;
    for (int i = 0; i < 3; i++) {
        float g = float(i); vec3 p = (r + V * (0.10 + 0.34 * g)) * (1.7 + 0.6 * g) + vec3(t * 0.05, -t * (0.16 - 0.04 * g), g * 7.0);
        f = szum3(p) * 0.62 + szum3(p * 2.3 + 5.0) * 0.38; mg += smoothstep(0.42, 0.78, f) * (1.0 - 0.27 * g); zy += pow(1.0 - abs(2.0 * f - 1.0), 16.0) * (1.0 - 0.3 * g);
    }
    c += ja * ja * 0.26 * mg + ja * 0.11 * mg * mg;
    vec2 s = vec2(atan(V.x, V.z) * max(0.2, length(V.xz)), V.y); c += gwiazdy(s * 52.0, t, 0.80) + gwiazdy(s * 110.0 + 9.0, t, 0.86) * 0.6;
    // zyly swiatla pelzna w gore i raz na jakis czas przechodzi przez nie fala
    float fala = pow(0.5 + 0.5 * sin(r.y * 3.4 - t * 2.1), 10.0); c += mix(ja, BIEL, 0.35 * fala) * zy * (0.20 + 0.75 * fala);
    // wlasna skorka i zbroja sa wyryte w srodku cienka linia, wiec widac twarz, rece i pas
    vec2 q = 1.0 / vec2(textureSize(Sampler0, 0)); vec3 w = vec3(0.35, 0.5, 0.15); float l = dot(texture(Sampler0, uv).rgb, w), e = abs(l - dot(texture(Sampler0, uv + vec2(q.x, 0.0)).rgb, w)) + abs(l - dot(texture(Sampler0, uv + vec2(0.0, q.y)).rgb, w));
    c += ja * (l * 0.05 + smoothstep(0.05, 0.40, e) * (0.15 + 0.28 * fala)); return c * mix(1.0, 0.45 + 0.85 * sw, 0.7);
}

float swiatlo(vec3 n) { return min(1.0, 0.42 + 0.6 * (max(0.0, dot(normalize(vec3(0.2, 1.0, -0.7)), n)) + max(0.0, dot(normalize(vec3(-0.2, 1.0, 0.7)), n)))); }

void main() {
    vec3 n = normalize(norm); int t = tryb;
    if (t < 2) {
        if (texture(Sampler0, uv).a < 0.1) discard;
        float h = clamp(rel.y / 1.9, 0.0, 1.0), cien = mix(1.0, swiatlo(n), ile);
        int mt = int(mat + 0.5); vec3 V = normalize(poz), ja = dot(kol, vec3(1.0)) > dot(kol2, vec3(1.0)) ? kol : kol2; float bok = 1.0 - abs(dot(n, V));
        vec3 c = mt == 11 ? pustka(rel * skala, n, V, h, czas, swiatlo(n)) : material(mt, plask * skala, h, cien, czas) * cien;
        // sciany ustawione bokiem lapia swiatlo, wiec cialo ma bryle; slabo na czubku glowy i pelerynie, bo to jedna plaska sciana
        if (mt != 7) c += ja * ((mt == 11 ? 0.34 : 0.12) * pow(bok, 3.0) * (1.0 - 0.75 * abs(n.y)) + 0.09 * pow(max(0.0, dot(reflect(V, n), normalize(vec3(-0.45, 0.8, 0.35)))), 14.0));
        float a = 1.0;
        if (t == 1) { // powidok: gasnie, a jego brzeg sie zarzy; EX.x to sposob
            float w = postep; if (EX.x > 1.5) { vec3 z = floor(rel * 8.0); float l = los3(z + 3.0) * 0.55 + h * 0.45; if (l < w * 1.15 - 0.10) discard; c += kol * smoothstep(0.14, 0.0, l - w * 1.15 + 0.10); } else if (EX.x < 0.5) { if (h * 0.85 + 0.15 * szum(plask * 9.0) < w * 1.2 - 0.2) discard; }
            a = 0.66 * clamp(1.0 - w, 0.02, 1.0) * ColorModulator.a; c = clamp(c, 0.0, 1.0) * a;
        }
        fragColor = vec4(clamp(c, 0.0, 1.0), a); return;
    }
    if (t == 20) { // bryla: kolor i zar z CPU, ziarno jak na klocku 16 na 16
        vec2 px = floor(uv * 16.0); float z = los(px + floor(barwa.rg * 40.0)), sw = barwa.a;
        vec3 c = barwa.rgb * (0.84 + 0.30 * z);
        vec3 lm = texture(Sampler2, (vec2(mod(mat, 16.0), floor(mat / 16.0)) + 0.5) / 16.0).rgb;
        c = mix(c * swiatlo(n) * lm, barwa.rgb * (0.93 + 0.14 * z), smoothstep(0.5, 1.0, sw));
        if (poz.y < EX.y) discard; // to, co pod ziemia, nie wystaje przez polbloki
        if (postep > 0.0) { float l = los3(floor(vec3(px, z * 7.0))) ; if (l < postep) discard; c = mix(c, kol, smoothstep(0.16, 0.0, l - postep) * step(0.01, postep)); }
        fragColor = vec4(c, 1.0); return;
    }
    // ------------------------------------------------------------------ kopie cial
    vec4 s = texture(Sampler0, uv); if (s.a < 0.1) discard;
    vec3 lm = texture(Sampler2, (vec2(mod(mat, 16.0), floor(mat / 16.0)) + 0.5) / 16.0).rgb, c = s.rgb * swiatlo(n) * lm; float h = clamp(rel.y / 1.9, 0.0, 1.0);
    if (t == 10) { // rozciety na pol; EX to plaszczyzna, w srodku swieci
        float d = dot(rel, EX.xyz) - EX.w; if (d < 0.0) discard;
        float f = fbm(rel.xy * 5.0 + rel.z * 3.0 + czas), w = smoothstep(0.0, 1.0, postep) * 1.25 - 0.12, l = 0.55 * szum3(rel * 7.0) + 0.45 * clamp(d / 1.1, 0.0, 1.0);
        if (!gl_FrontFacing) c = mix(kol, BIEL, 0.55 * f + 0.15);
        c += mix(kol, BIEL, 0.5) * exp(-d * 26.0) * (1.0 - postep);
        if (l < w) discard; c = mix(c, mix(kol, BIEL, 0.6), smoothstep(0.10, 0.0, l - w) * step(0.0, w));
    } else if (t == 11) { // wciagany w cien
        if (poz.y - EX.y < 0.0) discard; float g = poz.y - EX.y, f = fbm(vec2(plask.x * 4.0, g * 5.0 - czas * 2.0)); c *= mix(1.0, 0.10, clamp(postep * 1.4 - 0.1 + 0.8 * exp(-g * 3.0), 0.0, 1.0));
        c = mix(c, vec3(0.02, 0.016, 0.01), smoothstep(0.42 + g * 0.6, 0.30 + g * 0.6, 1.0 - f) * step(0.02, postep)); c += kol * exp(-g * 14.0) * 0.9 * step(0.01, postep);
    } else if (t == 12) { float q = length(rel - EX.xyz); c = mix(c, kol2, smoothstep(0.15, 0.6, postep) * 0.55); c += kol * smoothstep(0.55, 0.0, q) * smoothstep(0.1, 0.4, postep); c *= 1.0 - 0.6 * smoothstep(0.55, 1.0, postep);
    } else if (t == 21 || t == 22) {
        bool arc=t==21;
        float age=flake.w;
        float noise=szum3(rel*9.5);
        float fine=szum3(rel*28.+barwa.rgb*3.);
        float height=clamp(rel.y/max(skala,.3),0.,1.);
        float edge=length(flake.xyz)*7.6+.64*(fine-.5)+.28*(noise-.5);
        float width=mix(3.2,1.04,smoothstep(.0,.106,age))-.54*age;
        if (edge>width || age>=1.) discard;
        float rim=1.-smoothstep(.0,.21,width-edge);
        float angle=1.-clamp(abs(dot(n,normalize(poz))),0.,1.);
        if(arc){
            float heat=smoothstep(.0,.029,postep)*(1.-smoothstep(.031,.135,postep));
            float charged=smoothstep(.0,.094,postep);
            vec3 plasma=mix(kol2,kol,.2+.65*noise);
            vec3 shard=plasma*(.14+.52*fine+.29*angle)+c*.27;
            shard+=mix(plasma,BIEL,.62)*(rim*.94+angle*angle*.41+smoothstep(.68,.94,fine)*.64);
            c=mix(c,shard,charged)+heat*mix(plasma,BIEL,.61)*(.73+.4*noise);
        }else{
            float front=postep-height*.52+.16*(noise-.5)+.07*(fine-.5);
            float charred=smoothstep(-.018,.06,front);
            float seam=exp(-abs(front-.035)*21.)*smoothstep(0.,.07,postep);
            vec3 coal=vec3(.043,.024,.021)*(.4+fine)+vec3(.72,.074,.006)*smoothstep(.34,.86,noise);
            vec3 spark=mix(vec3(1.,.135,.015),vec3(1.,.88,.27),fine*fine);
            c=mix(c,coal,charred)+spark*(1.44*seam+rim+.68*smoothstep(.12,.42,age));
        }
    } else if (t == 18 || t == 19) {
        float age = flake.w;
        float grain = szum3(rel*24.+barwa.rgb*13.);
        float radius = length(flake.xyz);
        float opening = smoothstep(0., .14, age);
        float ragged = radius*(7.4+3.1*barwa.b) + .64*(grain-.5);
        if(t == 19){
            // Fine frost appears before the impact. Let the facets catch grazing light.
            vec3 cell = komorki(plask*4.+rel.z*2.);
            float crack = exp(-cell.x*cell.x*560.);
            float bevel = abs(dot(flake.xyz, normalize(barwa.rgb-.501)));
            float cut = mix(3.,1.,opening) - radius*6.8 - 13.*bevel - .26*grain;
            if(cut < 0.)discard;
            float shine = pow(1.-clamp(abs(dot(n,normalize(poz))),0.,1.),3.);
            vec3 ice = mix(kol*.26,kol2,.27+.31*cell.y+.14*grain+.23*shine);
            ice += BIEL*(.44*crack+.48*opening*(1.-smoothstep(0.,.20,cut))+.28*shine);
            c = mix(c,ice*(.5+.34*s.r+.16*swiatlo(n)),smoothstep(.55*h,.55*h+.30,skala));
        }else{
            float crust = mix(2.7,.90,opening)-ragged-.31*age;
            if(crust < 0.)discard;
            float rim = 1.-smoothstep(0.,.28,crust);
            float heat = .19+.45*grain+.39*barwa.r;
            vec3 ember = mix(kol*.16,kol2,heat*heat)*(.63+.45*swiatlo(n));
            c = mix(c,ember+kol*(rim*.81+.18*grain),smoothstep(.0,.09,age));
        }
    } else if (t == 16 && skala > 1.5) {
        float drift = szum3(rel*4.8-vec3(.18,postep*2.,.0));
        float mist = .62*h+.38*drift - (1.21*postep-.11);
        if(mist<0.)discard;
        float rim = 1.-abs(dot(n,normalize(poz)));
        vec3 soul = mix(kol*.26,kol2,.23+.43*drift+.25*rim);
        c = mix(c,soul*(.42+.45*s.r+.24*rim)+kol*(1.-smoothstep(0.,.125,mist)),smoothstep(0.,.23,postep));
    } else if (t == 13) { // zamrozony
        vec3 v = komorki(plask * 3.0); float l = dot(s.rgb, vec3(0.3, 0.59, 0.11)); vec3 z = mix(kol * 0.45, mix(kol, BIEL, 0.55), l * 0.7 + 0.3 * v.y) * mix(0.75, 1.0, swiatlo(n)) + kol2 * exp(-v.x * v.x * 500.0) * 0.45; c = mix(c, z, smoothstep(ile * 0.0 + h * 0.6, h * 0.6 + 0.25, EX.x * 1.0 + skala)); 
    } else if (t == 14) { float w = smoothstep(0.0, 0.35, postep - rel.y * 0.10); c = mix(c, mix(kol, BIEL, 0.35 + 0.4 * barwa.b), w * 0.85);
    } else if (t == 15) { // wypala sie od nog do glowy
        float l = h * 0.72 + 0.28 * szum3(rel * 6.0), w = postep * 1.15 - 0.08; if (l < w) discard; float b = l - w; c = mix(c, vec3(0.03, 0.02, 0.015), smoothstep(0.24, 0.10, b) * step(0.001, postep)); c = mix(c, mix(kol2, kol, 0.5), smoothstep(0.12, 0.05, b)); c = mix(c, mix(kol, BIEL, 0.8), smoothstep(0.05, 0.0, b));
    } else if (t == 16) { // dusza: jasna, plynaca, przy koncu rozwiewa sie ku gorze
        c = material(6, plask * 1.1, h, 1.0, czas) * 1.08 * mix(0.82, 1.0, swiatlo(n)); float l = (1.0 - h) * 0.55 + 0.45 * szum3(rel * 5.0 - vec3(0.0, czas * 1.5, 0.0)); if (l < postep * 1.15 - 0.10) discard; c += kol * smoothstep(0.12, 0.0, l - postep * 1.15 + 0.10) * step(0.001, postep);
    } else { // blysk pioruna: najpierw sam blask, potem wegiel z zarem
        vec3 v = komorki(plask * 5.0 + rel.z * 2.0); vec3 w = vec3(0.028, 0.024, 0.022) * (0.7 + 0.6 * s.r) + mix(kol2, kol, 0.6) * exp(-v.x * v.x * 260.0) * (1.0 - smoothstep(0.25, 0.8, postep)) * 1.2; c = mix(mix(kol, BIEL, 0.88), w, smoothstep(0.06, 0.22, postep));
        float l = 0.5 * (1.0 - h) + 0.5 * szum3(rel * 9.0), q = smoothstep(0.38, 1.0, postep) * 1.2 - 0.08; if (l < q) discard; c = mix(c, kol, smoothstep(0.05, 0.0, l - q) * step(0.0, q));
    }
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
