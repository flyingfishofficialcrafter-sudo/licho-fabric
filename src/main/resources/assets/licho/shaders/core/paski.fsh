#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

const float PI = 3.14159265;

float los(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float szum(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(los(i), los(i + vec2(1, 0)), f.x), mix(los(i + vec2(0, 1)), los(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) { return szum(p) * 0.55 + szum(p * 2.03 + 7.1) * 0.29 + szum(p * 4.1 + 3.7) * 0.16; }
float brzeg(float d, float px) { return clamp(0.5 - d / px, 0.0, 1.0); }
float pudlo(vec2 p, vec2 b, float r) { vec2 q = abs(p) - b + r; return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r; }
// kladzie kolor z przezroczystoscia na to, co juz jest
vec4 na(vec4 dol, vec3 k, float a) { return vec4(dol.rgb * (1.0 - a) + k * a, dol.a * (1.0 - a) + a); }
vec4 plus(vec4 dol, vec3 k, float a) { return vec4(dol.rgb + k * a, clamp(dol.a + a * 0.25, 0.0, 1.0)); }

void main() {
    // w wierzcholkach: u = 4*(styl + 32*dlugosc) + 1 + x, v = 4*(slad + 256*wysokosc) + 1 + y
    float t = GameTime * 1200.0, ku = floor(texCoord0.x / 4.0), kv = floor(texCoord0.y / 4.0);
    float styl = mod(ku, 32.0), W = floor(ku / 32.0), slad = mod(kv, 256.0) / 255.0, H = floor(kv / 256.0);
    vec2 u = vec2(texCoord0.x - ku * 4.0 - 1.0, texCoord0.y - kv * 4.0 - 1.0);
    // punkty jak w interfejsie gry, z zapasem 6 na poswiate z kazdej strony
    vec2 p = u * vec2(W + 12.0, H + 12.0) - 6.0 - vec2(W, H) * 0.5;
    float px = max(fwidth(p.x), 1e-4), ile = vertexColor.a;
    vec3 k = vertexColor.rgb, jas = mix(k, vec3(1.0), 0.62), cie = k * k * 0.42;
    vec2 b = vec2(W, H) * 0.5;
    float x = (p.x + b.x) / W, koniec = p.x - (ile * W - b.x), kon2 = p.x - (slad * W - b.x);
    vec4 o = vec4(0.0);
    if (styl < 1.5) {
        // szklana rurka z plynem
        float d = pudlo(p, b, b.y), w = pudlo(p, b - 0.9, b.y - 0.9);
        o = na(o, vec3(0.03, 0.028, 0.022), brzeg(d - 0.35, px) * 0.94);
        o = na(o, vec3(0.13, 0.125, 0.11), brzeg(w, px) * 0.85);
        o = na(o, vec3(1.0, 0.93, 0.8), brzeg(w, px) * brzeg(kon2, px) * step(ile, slad) * 0.65);
        float fala = sin(p.y * 1.3 + t * 3.1) * 0.35 + sin(p.y * 0.7 - t * 2.0) * 0.45, pl = brzeg(w, px) * brzeg(koniec + fala, px) * step(0.004, ile);
        float yy = p.y / b.y, prad = fbm(vec2(p.x * 0.16 - t * 0.7, p.y * 0.34 + 3.0)) , smuga2 = fbm(vec2(p.x * 0.34 - t * 1.3, p.y * 0.7));
        vec3 c = mix(jas, cie, smoothstep(-1.0, 1.1, yy)) * 0.55 + mix(k, cie, smoothstep(-0.2, 1.0, yy)) * 0.6;
        c = mix(c, jas, smoothstep(0.5, 0.86, prad) * 0.55) * (0.86 + 0.3 * smuga2);
        c += jas * exp(-abs(koniec + fala) / 1.0) * 0.55;
        // babelki
        for (int i = 0; i < 6; i++) {
            float f = float(i), z = los(vec2(f, 3.0)), cz = t * (0.10 + 0.08 * z) + z * 9.0, fr = fract(cz), sx = los(vec2(floor(cz), f)) * max(ile * W - 3.0, 0.0) - b.x + 1.5;
            float dd = length(p - vec2(sx + sin(t * 3.0 + f) * 0.4, mix(b.y - 1.2, -b.y + 1.4, fr))) - (0.35 + 0.4 * z);
            c += vec3(1.0) * brzeg(abs(dd) - 0.12, px * 1.4) * 0.5;
        }
        o = na(o, c, pl);
        o = plus(o, vec3(1.0), brzeg(pudlo(p - vec2(0.0, -b.y * 0.46), vec2(b.x - 2.4, 0.55), 0.55), px * 1.6) * 0.34);
        o = plus(o, vec3(1.0, 0.95, 0.85), brzeg(abs(d + 0.45) - 0.28, px) * 0.22 * smoothstep(1.0, -1.0, yy));
        o = plus(o, k, exp(-max(d, 0.0) * 0.9) * brzeg(-d, px) * 0.30 * smoothstep(3.0, -3.0, koniec) * step(0.004, ile));
    } else if (styl < 2.5) {
        // neon: cienka swietlna kreska z iskra na koncu
        float g = 0.85, d0 = length(vec2(max(abs(p.x) - b.x, 0.0), p.y)), d1 = length(vec2(max(max(-p.x - b.x, koniec), 0.0), p.y)), d2 = length(vec2(max(max(-p.x - b.x, kon2), 0.0), p.y));
        o = na(o, vec3(0.03, 0.028, 0.022), brzeg(d0 - 1.55, px) * 0.80);
        o = na(o, k * 0.30, brzeg(d0 - 0.55, px));
        o = na(o, vec3(1.0, 0.9, 0.75), brzeg(d2 - 0.6, px) * step(ile, slad) * 0.75);
        float zy = step(0.004, ile), tet = 0.86 + 0.14 * sin(t * 2.4 - x * 9.0) , bieg = exp(-pow((fract(x * 0.5 - t * 0.28) - 0.5) * 9.0, 2.0));
        o = na(o, mix(k, vec3(1.0), 0.55 + 0.4 * bieg), brzeg(d1 - g, px) * zy);
        o = plus(o, k, (exp(-d1 * 0.62) * 0.85 + exp(-d1 * d1 * 0.30) * 0.35) * tet * zy);
        float g1 = length(vec2(koniec, p.y));
        o = plus(o, jas, (exp(-g1 * 1.1) + 0.45 * exp(-abs(p.y) * 2.6) * exp(-abs(koniec) * 0.42)) * zy * (0.8 + 0.2 * sin(t * 9.0)));
    } else if (styl < 3.5) {
        // dziesiec skosnych plytek
        float n = 10.0, sk = p.x + (p.y) * 0.42, s = (sk + b.x) / W * n, nr = clamp(floor(s), 0.0, n - 1.0), sz = W / n, cx = (nr + 0.5) * sz - b.x;
        vec2 q = vec2(sk - cx, p.y);
        float d = pudlo(q, vec2(sz * 0.5 - 0.75, b.y - 0.5), 0.7), pel = clamp(ile * n - nr, 0.0, 1.0), pel2 = clamp(slad * n - nr, 0.0, 1.0), yy = p.y / b.y;
        o = na(o, vec3(0.03, 0.028, 0.022), brzeg(d - 0.75, px) * 0.92);
        o = na(o, k * 0.17 + 0.02, brzeg(d, px));
        float lx = (q.x + sz * 0.5) / sz, zap = brzeg((lx - pel) * sz, px) * step(0.004, pel), zap2 = brzeg((lx - pel2) * sz, px) * step(0.004, pel2);
        o = na(o, vec3(1.0, 0.92, 0.8), brzeg(d, px) * zap2 * 0.8);
        float fal = exp(-pow(fract((nr + lx) / n * 0.6 - t * 0.35) * 5.0 - 2.5, 2.0));
        vec3 c = mix(jas, k * 0.72, smoothstep(-0.9, 0.5, yy)); c = mix(c, jas, step(yy, -0.12) * 0.25); c += fal * 0.35 * jas;
        o = na(o, c, brzeg(d, px) * zap);
        o = plus(o, k, exp(-max(d, 0.0) * 1.1) * brzeg(-d, px) * 0.42 * step(0.5, pel));
    } else if (styl < 4.5) {
        // energia: pradowe nitki w ciemnej oslonie
        float d = pudlo(p, b, 1.6), w = pudlo(p, b - 0.8, 1.1), zy = step(0.004, ile);
        o = na(o, vec3(0.02, 0.02, 0.03), brzeg(d - 0.3, px) * 0.95);
        o = na(o, k * 0.10, brzeg(w, px));
        o = na(o, vec3(1.0, 0.92, 0.8), brzeg(w, px) * brzeg(kon2, px) * step(ile, slad) * 0.6);
        float szr = 0.0, m = brzeg(w, px) * brzeg(koniec, px) * zy;
        for (int i = 0; i < 4; i++) {
            float f = float(i), kr = floor(t * (9.0 + f * 2.0)), y = (fbm(vec2(p.x * (0.20 + 0.07 * f) + kr * 3.7, f * 9.0 + kr)) - 0.5) * H * 1.5 * (0.55 + 0.45 * sin(t * 5.0 + f * 2.0));
            szr += exp(-abs(p.y - y) * (2.6 + f * 0.4)) * (0.5 + 0.5 * los(vec2(kr, f)));
        }
        float mg = fbm(vec2(p.x * 0.10 - t * 1.1, p.y * 0.25 + t * 0.4));
        vec3 c = cie * (0.6 + mg * 1.7) + k * mg * 0.55 + mix(k, vec3(1.0), clamp(szr * 0.75, 0.0, 1.0)) * szr * 0.95;
        o = na(o, c, m);
        o = plus(o, jas, exp(-abs(koniec) * 1.0) * brzeg(d, px) * zy * (0.7 + 0.3 * los(vec2(floor(t * 20.0), 1.0))));
        o = plus(o, k, exp(-max(d, 0.0) * 0.75) * brzeg(-d, px) * 0.42 * smoothstep(4.0, -4.0, koniec) * zy * (0.8 + 0.2 * sin(t * 11.0)));
        o = plus(o, vec3(1.0), brzeg(abs(d + 0.35) - 0.2, px) * 0.16);
    } else if (styl < 5.5) {
        // zar: plynaca lawa pod peknieta skorupa
        float nier = (fbm(vec2(p.x * 0.5, floor(p.y * 0.2) + 5.0)) - 0.5) * 1.1, d = pudlo(p, b, 1.2) + nier * 0.5, w = d + 0.9, zy = step(0.004, ile);
        o = na(o, vec3(0.05, 0.035, 0.03), brzeg(d, px) * 0.97);
        o = na(o, vec3(0.12, 0.09, 0.08) * (0.7 + 0.6 * szum(p * 0.8)), brzeg(w, px));
        o = na(o, vec3(1.0, 0.9, 0.75), brzeg(w, px) * brzeg(kon2 + nier, px) * step(ile, slad) * 0.6);
        vec2 q = vec2(p.x * 0.17 - t * 0.35, p.y * 0.26); q += (vec2(fbm(q * 1.7 + t * 0.12), fbm(q * 1.7 + 9.0 - t * 0.1)) - 0.5) * 1.4;
        float n = fbm(q * 1.6), zy2 = 1.0 - smoothstep(0.0, 0.10, abs(n - 0.5)), sk = smoothstep(0.50, 0.66, n);
        vec3 c = mix(k, cie * 0.8, sk); c = mix(c, jas, zy2 * 0.85); c *= 0.85 + 0.35 * sin(t * 1.7 + p.x * 0.12);
        o = na(o, c, brzeg(w, px) * brzeg(koniec + nier * 1.6, px) * zy);
        o = plus(o, jas, exp(-abs(koniec + nier * 1.6) * 1.2) * brzeg(w, px) * zy * 0.8);
        o = plus(o, k, exp(-max(d, 0.0) * 0.7) * brzeg(-d, px) * 0.45 * smoothstep(4.0, -4.0, koniec) * zy);
        for (int i = 0; i < 5; i++) {
            float f = float(i), cz = t * (0.45 + 0.2 * los(vec2(f, 8.0))) + f * 0.37, fr = fract(cz), sx = los(vec2(floor(cz), f + 2.0)) * ile * W - b.x;
            o = plus(o, jas, exp(-length(p - vec2(sx + sin(cz * 9.0) * 0.8, -b.y - fr * 5.0)) * 3.4) * (1.0 - fr) * zy);
        }
    } else {
        // kula z plynem; poziom idzie od dolu
        float R = b.y, r = length(p), d = r - R, w = r - R + 1.6, poz = R - 1.6 - ile * (R - 1.6) * 2.0, poz2 = R - 1.6 - slad * (R - 1.6) * 2.0;
        o = na(o, vec3(0.03, 0.028, 0.022), brzeg(d - 0.5, px) * 0.96);
        float kat = atan(p.y, p.x);
        o = na(o, mix(vec3(0.20, 0.17, 0.10), vec3(0.95, 0.80, 0.42), pow(0.5 + 0.5 * dot(normalize(p + 1e-4), normalize(vec2(-0.5, -0.8))), 2.0)) * (0.75 + 0.25 * sin(kat * 24.0)), brzeg(abs(r - R + 0.8) - 0.7, px));
        float z = sqrt(max(1.0 - (r * r) / ((R - 1.6) * (R - 1.6)), 0.0));
        o = na(o, vec3(0.05, 0.045, 0.04) + 0.05 * z, brzeg(w, px) * 0.94);
        float fala = sin(p.x * 0.28 + t * 2.2) * 0.8 + sin(p.x * 0.51 - t * 1.7) * 0.45, ln = p.y - poz - fala, m = brzeg(w, px) * step(0.004, ile);
        o = na(o, vec3(1.0, 0.9, 0.75), m * brzeg(-(p.y - poz2 - fala), px) * step(ile, slad) * 0.55);
        vec2 q = p / R * (1.5 - 0.5 * z) * 2.2; q += vec2(fbm(q * 1.3 + vec2(t * 0.35, 0.0)), fbm(q * 1.3 + vec2(4.0, -t * 0.3))) * 1.3 - 0.6;
        float wir = fbm(q * 1.4 + vec2(0.0, t * 0.25));
        vec3 c = mix(cie * 0.75, k, smoothstep(0.25, 0.62, wir)); c = mix(c, jas, smoothstep(0.60, 0.84, wir) * 0.8); c *= 0.42 + 0.78 * z;
        c += jas * exp(-abs(ln) * 0.9) * 0.55;
        o = na(o, c, m * brzeg(-ln, px));
        o = plus(o, vec3(1.0), exp(-pow(length((p - vec2(-R * 0.34, -R * 0.46)) * vec2(0.8, 1.35)) / (R * 0.24), 2.0)) * 0.55);
        o = plus(o, vec3(1.0), brzeg(abs(length(p - vec2(0.0, 1.0)) - R + 4.0) - 0.4, px * 2.0) * smoothstep(0.2, 0.95, dot(normalize(p + 1e-4), normalize(vec2(0.6, 0.8)))) * 0.28);
        o = plus(o, k, exp(-max(d, 0.0) * 0.6) * brzeg(-d, px) * 0.35 * smoothstep(0.0, 0.3, ile));
    }
    fragColor = o * ColorModulator;
}
