#version 330

#moj_import <minecraft:dynamictransforms.glsl>

in vec2 uv;
in vec4 kol;
in float wiek;
in float par;
flat in vec3 kol2;
flat in int rodz;
flat in float ziarno;
#ifdef DEKAL
flat in mat4 odwrotna;
flat in vec3 srodek;
flat in vec2 roz;
#endif
uniform sampler2D Sampler0;

out vec4 fragColor;

const float PI = 3.14159265;
#define czas ModelOffset.x

float los(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float szum(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(los(i), los(i + vec2(1, 0)), f.x), mix(los(i + vec2(0, 1)), los(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) { return szum(p) * 0.55 + szum(p * 2.03 + 7.1) * 0.29 + szum(p * 4.1 + 3.7) * 0.16; }
// ostra kreska z miekka poswiata
float kreska(float d, float g) { d = abs(d); return exp(-d * d / (g * g)) + 0.30 * exp(-d / (g * 3.2)); }
// zarzenie: im mocniej, tym bardziej bialy srodek
vec3 zar(float x) { return mix(mix(kol2, kol.rgb, clamp(x * 1.7, 0.0, 1.0)), mix(kol.rgb, vec3(1.0), 0.86), smoothstep(0.62, 1.25, x)); }
// swiatlo dodane do obrazu; kryje mowi, jak bardzo zaslania to, co za nim
vec4 swiec(vec3 c, float a, float kryje) { a = max(a, 0.0); return vec4(c * min(a, 1.35), clamp(a, 0.0, 1.0) * kryje); }

// ------------------------------------------------------------------ znaki energii: odleglosc od brzegu, w srodku ujemna
float pazury(vec2 p, float od) { // trzy ciecia; od mowi, jak daleko pazur juz przeszedl
    float c = cos(0.30), s = sin(0.30), d = 9.0; p = mat2(c, -s, s, c) * p;
    for (int i = 0; i < 3; i++) {
        float f = float(i) - 1.0, L = 0.90 - 0.20 * abs(f), y0 = -0.08 * f, t = (p.y - y0) / L, x = p.x - f * 0.44 + 0.13 * t * t - 0.05;
        float g = 0.128 * pow(max(0.0, 1.0 - t * t), 0.62) * (0.78 - 0.30 * t) * (0.80 + 0.42 * szum(vec2(p.y * 6.0 + f * 9.0, ziarno)));
        g += 0.030 * (szum(vec2(p.y * 23.0, f * 5.0 + ziarno + step(0.0, x) * 3.0)) - 0.5) * step(0.02, g);
        float e = max(abs(x) - g, max(abs(t) - 1.0, (1.0 - 2.15 * od) - t) * L); d = min(d, e);
    }
    return d;
}
float byk(vec2 p) { // leb byka od przodu
    p = p * 1.10 - vec2(0.0, -0.06); vec2 a = vec2(abs(p.x), p.y);
    float rogi = max(length(p - vec2(0.0, 0.46)) - 0.80, 0.70 - length(p - vec2(0.0, 0.70))) + 0.6 * max(p.y - 0.74, 0.0);
    float sz = mix(0.17, 0.33, smoothstep(-0.72, 0.02, p.y)) + 0.055 * exp(-pow((p.y + 0.70) / 0.13, 2.0)), glowa = max(a.x - sz, max(p.y - 0.05, -p.y - 0.84 + 0.35 * a.x));
    vec2 u = a - vec2(0.43, -0.16); u = vec2(u.x * 0.90 - u.y * 0.43, u.x * 0.43 + u.y * 0.90); float uszy = (length(u / vec2(0.17, 0.075)) - 1.0) * 0.075;
    float d = min(min(rogi, glowa), uszy);
    vec2 o = a - vec2(0.185, -0.25); o = vec2(o.x * 0.88 + o.y * 0.47, -o.x * 0.47 + o.y * 0.88); float oczy = (length(o / vec2(0.105, 0.040)) - 1.0) * 0.040, noz = (length((a - vec2(0.085, -0.70)) / vec2(0.045, 0.030)) - 1.0) * 0.030;
    d = max(d, -min(oczy, noz));
    return min(d, abs(length(p - vec2(0.0, -0.87)) - 0.085) - 0.020);
}
float licho(vec2 p) { // rogata glowa z jednym okiem
    vec2 a = vec2(abs(p.x), p.y);
    float gl = (length((p - vec2(0.0, -0.30)) / vec2(0.76, 0.56)) - 1.0) * 0.56, rog = max(max(length(a - vec2(0.10, 0.34)) - 0.74, 0.70 - length(a - vec2(-0.12, 0.58))), -a.y - 0.05) + 0.6 * max(p.y - 0.78, 0.0), d = min(gl, rog);
    float oko = max(length(p - vec2(0.0, -0.70)) - 0.64, length(p - vec2(0.0, 0.14)) - 0.64), zr = (length((p - vec2(0.0, -0.28)) / vec2(0.075, 0.185)) - 1.0) * 0.075;
    return min(max(d, -oko), zr);
}
float znakEnergii(int nr, vec2 p, float od) { return nr == 0 ? pazury(p, od) : nr == 1 ? byk(p) : licho(p); }

#ifndef DEKAL
// ------------------------------------------------------------------ tasmy; u w kratkach swiata, v od -1 do 1, wiek 0 przy postaci
vec4 ciecie(float u, float v, float w) {
    float zyje = pow(1.0 - w, 1.25), z = 1.0 - 0.45 * w;
    float pas = szum(vec2(u * 0.85 + ziarno, v * 8.0)) * 0.6 + szum(vec2(u * 2.1 - ziarno, v * 21.0)) * 0.4;
    float cialo = smoothstep(w * 1.05 + 0.10, w * 1.05 + 0.52, pas + 0.22 * (1.0 - v * v)) * (1.0 - v * v);
    float g = mix(0.050, 0.012, w), o = 0.030 * sin(u * 1.7 + ziarno);
    float s = kreska(v - o, g * 1.25) + 0.62 * kreska(v - 0.58 * z - o, g * 0.75) + 0.62 * kreska(v + 0.58 * z - o, g * 0.75);
    s *= 0.72 + 0.28 * szum(vec2(u * 3.0, floor(v * 2.0 + 9.0)));
    float a = (cialo * 0.50 + s) * zyje;
    return swiec(zar(cialo * 0.45 * zyje + s * (0.35 + zyje)), a * 0.92, 0.62);
}
vec4 tusz(float u, float v, float w) {
    // pociagniecie pedzlem: czarny tusz z suchym wlosiem i zarem na krawedzi
    float ciek = 0.80 + 0.16 * szum(vec2(u * 1.3, ziarno)), brzeg = ciek - 0.10 * szum(vec2(u * 5.0, v * 2.0 + ziarno)), d = abs(v);
    float wlos = szum(vec2(u * 0.7 + ziarno, v * 17.0)) * 0.6 + szum(vec2(u * 1.9, v * 41.0)) * 0.4;
    float suchy = smoothstep(w * 1.15 - 0.18, w * 1.15 + 0.10, wlos * 0.86 + 0.12 * (1.0 - d));
    float jest = smoothstep(brzeg, brzeg - 0.05, d) * suchy;
    float rabek = exp(-pow((d - brzeg + 0.03) / 0.045, 2.0)) * suchy + 0.5 * exp(-abs(d - brzeg) / 0.13) * step(brzeg - 0.02, d);
    float zyla = kreska(v - 0.28 * sin(u * 1.1 + ziarno), 0.02) * (1.0 - smoothstep(0.0, 0.45, w));
    float zg = pow(1.0 - w, 0.8), a = jest * (1.0 - smoothstep(0.72, 1.0, w)) * 0.93, s = (rabek + zyla) * zg;
    return vec4(vec3(0.050, 0.043, 0.032) * a + zar(s) * min(s, 1.2), clamp(a + s * 0.4, 0.0, 1.0));
}
vec4 jedwab(float u, float v, float w) {
    float f = 0.5 + 0.5 * sin(u * 2.7 + v * 1.3 + ziarno + 0.8 * sin(u * 0.9 - czas * 1.4)), nitki = 0.94 + 0.06 * sin(v * 90.0);
    float polysk = pow(f, 7.0) * 0.75, rab = smoothstep(0.80, 0.92, abs(v)) * (1.0 - smoothstep(0.985, 1.0, abs(v)));
    vec3 c = mix(kol2 * 0.8, kol.rgb, f) * nitki + polysk + rab * 0.35 * mix(kol.rgb, vec3(1.0), 0.6);
    float a = (1.0 - smoothstep(0.35, 1.0, w)) * (1.0 - smoothstep(0.985, 1.0, abs(v))) * 0.90;
    return vec4(c * a, a * 0.93);
}
vec4 helisa(float u, float v, float w) {
    float s = 0.0, zyje = pow(1.0 - w, 1.1), am = 0.66 * (0.55 + 0.45 * smoothstep(0.0, 0.25, w));
    vec3 c = vec3(0.0);
    for (int i = 0; i < 3; i++) {
        float f = u * 2.6 + float(i) * 2.0944 - czas * 2.2 + ziarno, z = 0.5 + 0.5 * cos(f);
        float k = kreska((v - am * sin(f)) / sqrt(1.0 + 3.0 * cos(f) * cos(f)), mix(0.022, 0.045, z)) * (0.45 + 0.75 * z);
        s += k; c += (i == 1 ? zar(k * 1.1).bgr * 0.0 + mix(kol2, vec3(1.0), smoothstep(0.7, 1.3, k) * 0.8) * 1.15 : zar(k * 1.1)) * k;
    }
    float kul = smoothstep(0.80, 0.99, szum(vec2(u * 6.0, floor((v + 1.0) * 6.0) * 7.0 + ziarno))) * (1.0 - v * v) * 0.35;
    s = (s + kul) * zyje; c = (c + zar(0.8) * kul) * zyje;
    return vec4(min(c, vec3(1.35)), clamp(s, 0.0, 1.0) * 0.55);
}
float zyg(float u, float nr) {
    float a = 0.0, o = 1.0, f = 1.15;
    for (int i = 0; i < 4; i++) { float n = floor(u * f), t = fract(u * f); a += o * (mix(los(vec2(n, nr + float(i) * 17.0)), los(vec2(n + 1.0, nr + float(i) * 17.0)), t) - 0.5); o *= 0.52; f *= 2.17; }
    return a;
}
vec4 piorun(float u, float v, float w) {
    float k = floor(czas * 17.0), zyje = pow(1.0 - w, 0.9), s = 0.0;
    float g = zyg(u, ziarno + mod(k, 61.0) * 3.0);
    s += kreska(v - g * 0.95, 0.032) * 1.15;
    float b = zyg(u * 1.4, ziarno + 40.0 + mod(floor(czas * 11.0), 53.0) * 5.0);
    s += kreska(v - b * 1.35, 0.016) * smoothstep(0.38, 0.62, szum(vec2(u * 1.2 - czas * 3.0, 3.0))) * 0.8;
    float c = zyg(u * 0.9, ziarno + 90.0 + mod(floor(czas * 9.0), 47.0) * 7.0);
    s += kreska(v - c * 1.5, 0.012) * smoothstep(0.50, 0.70, szum(vec2(u * 0.9 + czas * 2.0, 9.0))) * 0.7;
    s += 0.16 * exp(-v * v * 5.0);
    s *= zyje * (0.78 + 0.22 * los(vec2(k, 5.0))) * (1.0 - smoothstep(0.85, 1.0, abs(v)));
    return swiec(zar(s * 1.05), s, 0.5);
}
vec4 kometa(float u, float v, float w) {
    float zyje = pow(1.0 - w, 1.5), sz = mix(0.80, 0.16, sqrt(w)), d = v / sz;
    float n = fbm(vec2(u * 1.6 + czas * 1.2, v * 3.0 + ziarno));
    float s = exp(-d * d * 2.6) * (0.42 + 0.55 * n) + exp(-d * d * 26.0) * 0.85;
    vec2 kr = vec2(u * 7.0, (v + 1.0) * 5.0), i = floor(kr), f = fract(kr) - 0.5;
    float l = los(i + ziarno), g = step(0.80, l) * (0.4 + 0.6 * sin(czas * 9.0 + l * 90.0)), q = max(0.0, 1.0 - 2.6 * (abs(f.x) + abs(f.y) - 0.5 * abs(abs(f.x) - abs(f.y))));
    s = s * zyje + q * q * g * 1.5 * (1.0 - w) * (1.0 - v * v);
    return swiec(zar(s * 1.1), s, 0.55);
}
vec4 ogien(float u, float v, float w) {
    // v w dol to nogi, w gore jezyki ognia
    float h = v * 0.5 + 0.5, n = fbm(vec2(u * 2.2 + ziarno, h * 2.4 - czas * 2.3)) * 0.65 + fbm(vec2(u * 5.5, h * 5.0 - czas * 4.1)) * 0.35;
    float ks = (1.0 - w) * 1.12 - h * 0.95 + (n - 0.45) * 1.5;
    float s = smoothstep(0.05, 0.75, ks) * smoothstep(0.0, 0.10, h);
    float isk = step(0.986, los(floor(vec2(u * 14.0, h * 14.0 - czas * 7.0)))) * (1.0 - w) * (1.0 - h);
    vec3 c = mix(kol2 * vec3(0.75, 0.35, 0.3), kol2, smoothstep(0.05, 0.35, s));
    c = mix(c, kol.rgb, smoothstep(0.30, 0.70, s)); c = mix(c, vec3(1.0, 0.98, 0.88), smoothstep(0.78, 1.0, s));
    return swiec(c + isk, s * 0.95 + isk, 0.72);
}
vec4 gwiezdny(float u, float v, float w) {
    float br = 0.72 + 0.25 * fbm(vec2(u * 1.5, ziarno + czas * 0.2)), d = abs(v), m = smoothstep(br, br - 0.28, d) * (1.0 - smoothstep(0.45, 1.0, w));
    float n = fbm(vec2(u * 1.1 + ziarno, v * 1.7 + czas * 0.12)), q = fbm(vec2(u * 2.0 - 4.0, v * 2.4 - czas * 0.16));
    vec3 c = mix(vec3(0.020, 0.014, 0.050), kol2 * 0.55, smoothstep(0.35, 0.80, n)); c = mix(c, kol.rgb * 0.9, smoothstep(0.52, 0.86, q) * 0.75);
    float g = 0.0;
    for (int k = 0; k < 2; k++) {
        vec2 kr = vec2(u, v + 1.0) * (k == 0 ? 6.0 : 13.0), i = floor(kr), f = fract(kr) - 0.5;
        float l = los(i + float(k) * 31.0 + ziarno); vec2 a = abs(f - (vec2(los(i + 3.0), los(i + 8.0)) - 0.5) * 0.6);
        g += step(k == 0 ? 0.62 : 0.72, l) * (0.55 + 0.45 * sin(czas * (2.0 + l * 5.0) + l * 50.0)) * (exp(-dot(a, a) * 160.0) + (k == 0 ? 0.6 * exp(-a.x * 34.0 - a.y * 9.0) + 0.6 * exp(-a.y * 34.0 - a.x * 9.0) : 0.0));
    }
    float rab = exp(-pow((d - br + 0.10) / 0.09, 2.0)) * (1.0 - w) * 0.55;
    return vec4((c + g) * m + zar(0.7) * rab, clamp(m * 0.90 + rab * 0.4, 0.0, 1.0));
}

// zygzak: ciag ciec. uv.x to polozenie na ostrzu 0..1, par to jak daleko ostrze juz dobieglo
vec4 energia(float u, float v, float w) { // slad pazurow, miedzy nimi skacze prad
    float s = 0.0, z = pow(1.0 - w, 1.1);
    for (int i = 0; i < 3; i++) { float f = float(i) - 1.0, o = f * 0.56 * (1.0 - 0.25 * w) + 0.045 * sin(u * 1.9 + f * 2.0 + ziarno), n = szum(vec2(u * 1.4 + f * 7.0, ziarno)), g = mix(0.115, 0.012, w) * (0.35 + 1.0 * n) * (1.0 - 0.25 * abs(f)), d = abs(v - o) - g + 0.03 * szum(vec2(u * 11.0, f * 3.0 + v * 6.0)); s += (smoothstep(0.02, -0.02, d) * 0.95 + 0.42 * exp(-max(d, 0.0) / 0.055)) * smoothstep(w * 0.75, w * 0.75 + 0.18, n * 0.8 + 0.32); }
    for (int i = 0; i < 2; i++) { float f = float(i), tk = floor(czas * 13.0 + f * 0.5), y = (szum(vec2(u * 2.6 + tk * 3.7, f * 5.0)) - 0.5) * 1.5 + (szum(vec2(u * 9.0 + tk * 5.1, f * 9.0)) - 0.5) * 0.45; s += kreska(v - y, 0.020) * step(0.42, los(vec2(floor(u * 0.8) + f * 3.0, tk))) * 0.95 * (1.0 - w); }
    s *= z * (1.0 - smoothstep(0.82, 1.0, abs(v))); return swiec(zar(s * 1.15), s, 0.6);
}
vec4 ostrze(float u, float v, float w) {
    float pr = pow(max(0.0, 4.0 * u * (1.0 - u)), 0.55), zy = pow(1.0 - w, 1.5), g = 0.62 * pr * (0.10 + 0.90 * zy) + 0.010, czolo = smoothstep(par + 0.004, par - 0.02, u);
    float x = (v + 0.42 * pr) / g, wl = szum(vec2(u * 3.0 + ziarno, v * 13.0 + ziarno)) * 0.55 + szum(vec2(u * 7.0, v * 31.0)) * 0.45, kra = smoothstep(-0.10, 0.03, x);
    float s = kra * (1.35 * exp(-x * x * 26.0) + 0.95 * exp(-x * 3.4) * (0.55 + 0.7 * wl) + 0.55 * smoothstep(0.50 + 0.35 * x, 0.78 + 0.35 * x, wl) * (1.0 - smoothstep(0.3, 1.5, x)));
    s += 0.30 * exp(-abs(x) * 1.6) * zy + 1.2 * exp(-pow((u - par) * 22.0, 2.0)) * exp(-x * x * 5.0) * step(par, 0.999);
    s *= czolo * (0.25 + 0.75 * zy) * (1.0 - smoothstep(0.80, 1.0, w)) * smoothstep(0.0, 0.03, pr) * (1.0 - smoothstep(0.80, 1.0, abs(v)));
    return swiec(zar(s * 1.02), s * 0.95, 0.45);
}
// blednik: dusza z ognia. wiek 0 to czolo, 1 koniec ogona; ogon rwie sie na jezyki
vec4 ognik(float u, float v, float w) {
    // kula swiatla na czole, a za nia plynace nitki i mgielka, ktore plota sie i rozchodza
    float od = w, roz = smoothstep(0.0, 0.55, od), zyje = pow(1.0 - w, 1.25), s = 0.0; vec3 c = vec3(0.0);
    for (int i = 0; i < 6; i++) {
        float fi = float(i), l = los(vec2(fi, ziarno)), am = (0.10 + 0.52 * roz * (0.35 + 0.75 * l)), f = w * (7.0 + 5.0 * l) - czas * (2.2 + 1.6 * l) + fi * 2.1 + ziarno, y = am * sin(f) + 0.12 * roz * (szum(vec2(w * 9.0 - czas * 1.7, fi * 5.0 + ziarno)) - 0.5);
        float z = 0.5 + 0.5 * cos(f), gr = mix(0.055, 0.016, sqrt(w)) * (0.6 + 0.7 * z), k = kreska(v - y, gr) * (0.40 + 0.75 * z) * smoothstep(0.0, 0.03, w) * (1.0 - smoothstep(0.45 + 0.5 * l, 0.62 + 0.5 * l, w)); s += k; c += mix(zar(k * 1.15), mix(kol2, kol.rgb, 0.35), l * 0.45) * k;
    }
    float mg = fbm(vec2(w * 4.0 - czas * 1.1 + ziarno, v * 2.2)) * fbm(vec2(w * 9.0 - czas * 1.9, v * 4.5 + ziarno)) * 2.4 * exp(-v * v * mix(9.0, 2.6, roz)) * smoothstep(0.05, 0.25, w) * zyje;
    s = s * zyje * 1.15 + mg * 0.55; c = c * zyje * 1.15 + mix(kol2, kol.rgb, 0.45) * mg * 0.55;
    float br = 1.0 - smoothstep(0.80, 1.0, abs(v)); return vec4(c * br, clamp(s * 0.50, 0.0, 0.92) * br);
}
vec4 zywe(vec2 k, vec2 f) { // kratka atlasu 4 na 4, f od 0 do 1; cztery probki, zeby z daleka nie migotalo
    vec2 dx = dFdx(f), dy = dFdy(f); vec4 o = vec4(0.0);
    for (int i = 0; i < 4; i++) { vec2 q = clamp(f + dx * (i == 0 ? 0.125 : i == 1 ? 0.375 : i == 2 ? -0.125 : -0.375) + dy * (i == 0 ? 0.375 : i == 1 ? -0.125 : i == 2 ? -0.375 : 0.125), 0.004, 0.996); o += textureLod(Sampler0, (k + q) / 4.0, 0.0); }
    return o * 0.25;
}
vec4 barwij(vec4 t, float ile) { float j = dot(t.rgb, vec3(0.32, 0.52, 0.16)) / max(t.a, 0.01); vec3 c = mix(kol2 * j * 1.6, kol.rgb * (0.35 + 0.85 * j), smoothstep(0.12, 0.55, j)); c = mix(c, vec3(1.0), smoothstep(0.80, 1.0, j) * 0.7); return vec4(mix(t.rgb, c * t.a, ile), t.a); }


// ------------------------------------------------------------------ skrzydla ze swiatla
vec4 promien(float u, float v, float w) { // u wzdluz piora od 0 do 1; par: 0 cale, 1 polamane
    float g = mix(0.30, 0.13, u) , s = exp(-v * v / (g * g)) * 1.15 + 0.34 * exp(-abs(v) * 3.4), kon = smoothstep(1.0, 0.72, u) * smoothstep(0.0, 0.05, u) * mix(0.16, 1.0, smoothstep(0.02, 0.46, u)); // przy grzbiecie promienie sie zbiegaja, wiec tam sa slabsze
    s *= kon * (0.74 + 0.34 * pow(0.5 + 0.5 * sin(u * 7.0 - czas * 2.6 + ziarno * 0.7), 3.0)) * (1.0 - 0.30 * u);
    if (par > 0.5) { float k = u * 1.7 - czas * 1.25 + ziarno * 0.37, f = fract(k), l = los(vec2(mod(floor(k), 64.0), ziarno)); s *= 0.20 + 1.75 * pow(f, 3.2) * smoothstep(1.0, 0.94, f) * (0.35 + 0.65 * l); } // swiatlo wylatuje z plecow i ciagnie za soba smuge
    return swiec(zar(s * mix(1.25, 0.72, u)), s * (1.0 - smoothstep(0.82, 1.0, abs(v))), 0.42);
}
vec4 blona(float u, float v, float w) { // blona nietoperza miedzy palcami; v od 0 do 1 w poprzek
    float z = fbm(vec2(u * 5.0 + ziarno, v * 3.0 - czas * 0.25)), zy = pow(1.0 - abs(2.0 * szum(vec2(u * 6.0 + ziarno, v * 5.0)) - 1.0), 9.0), dol = smoothstep(1.0, 0.94, u + 0.16 * sin(v * PI));
    float s = (0.20 + 0.34 * z * (1.0 - u * 0.4) + 0.30 * zy) * dol, br = exp(-pow((u + 0.16 * sin(v * PI) - 0.93) / 0.035, 2.0)) * 0.9; return vec4(mix(kol2 * 0.55, kol.rgb, z * 0.8 + 0.5 * zy) * s * 1.1 + zar(0.95) * br, clamp(s * 1.6 + br, 0.0, 0.86) * dol);
}

// ------------------------------------------------------------------ karty do gry, narysowane na siatce jak rzeczy w grze
float serce(vec2 p) { p.x = abs(p.x); p.y += 0.12; float d = p.y + p.x > 1.0 ? length(p - vec2(0.25, 0.75)) - 0.354 : min(length(p - vec2(0.0, 1.0)), length(p - 0.5 * max(p.x + p.y, 0.0))) * sign(p.x - p.y); return d; }
float kolorKarty(vec2 p, int n) { // 0 pik, 1 kier, 2 trefl, 3 karo
    if (n == 1) return serce(p * 0.62 + vec2(0.0, 0.42));
    if (n == 3) return abs(p.x) * 1.35 + abs(p.y) - 0.82;
    float nozka = max(abs(p.x) - 0.10 - 0.16 * max(0.0, -p.y - 0.45), abs(p.y + 0.55) - 0.33);
    if (n == 0) return min(serce(vec2(p.x, -p.y) * 0.66 + vec2(0.0, 0.52)), nozka);
    vec2 a = vec2(abs(p.x), p.y); return min(min(length(p - vec2(0.0, 0.42)) - 0.34, length(a - vec2(0.38, -0.12)) - 0.34), nozka);
}
vec4 karta(vec2 p, int nr, bool tyl) {
    vec2 g = vec2(22.0, 32.0), q = (floor((p * 0.5 + 0.5) * g) + 0.5) / g * 2.0 - 1.0, b = abs(q) * g * 0.5; vec2 kr = g * 0.5 - b; // ile kratek do brzegu
    if (kr.x + kr.y < 2.2) return vec4(0.0);
    float ramka = step(min(kr.x, kr.y), 1.0); vec3 pap = mix(vec3(1.0), kol2, 0.55), c;
    if (tyl) {
        vec2 i = floor((q * 0.5 + 0.5) * g); float w = mod(i.x + i.y, 4.0) < 1.0 || mod(i.x - i.y + 64.0, 4.0) < 1.0 ? 1.0 : 0.0; c = kol.rgb * mix(0.62, 1.0, w);
        vec2 o = q * vec2(1.0, 1.45); float po = 0.42 * (1.0 - o.x * o.x / 0.52) - abs(o.y); if (po > -0.10) c = kol.rgb * 0.38; if (po > 0.0) { c = pap; if (abs(o.x) < 0.24) c = vec3(0.95, 0.72, 0.13); if (abs(o.x) < 0.09) c = vec3(0.06, 0.05, 0.03); }
        c = mix(c, pap, step(min(kr.x, kr.y), 2.0));
    } else {
        int zn = nr & 3; vec3 m = (zn & 1) == 1 ? vec3(0.76, 0.07, 0.13) : vec3(0.09, 0.08, 0.10); c = pap * (0.94 + 0.06 * los(floor(q * 40.0)));
        float d = kolorKarty(vec2(q.x, q.y * 1.45) / 0.52, zn); vec2 r = q.y > 0.0 ? q : -q; float dr = kolorKarty((vec2(r.x + 0.62, (r.y - 0.70) * 1.45)) / 0.21, zn);
        if (d < 0.0 || dr < 0.0) c = m; c = mix(c, kol.rgb * 0.9, ramka);
    }
    return vec4(c, 1.0);
}
vec4 joker(vec2 p, int pol, float ot) { // wielka karta z Lichem; pol: 0 cala, 1 gorna czesc, 2 dolna; ot: jak daleko doszlo ciecie
    vec2 g = vec2(44.0, 64.0), q = (floor((p * 0.5 + 0.5) * g) + 0.5) / g * 2.0 - 1.0, kr = g * 0.5 - abs(q) * g * 0.5; if (kr.x + kr.y < 3.2) return vec4(0.0);
    float li = q.y - q.x * 0.55; if (pol == 1 && li < 0.0 || pol == 2 && li >= 0.0) return vec4(0.0);
    vec3 pap = mix(vec3(1.0), kol2, 0.55), c = pap * (0.95 + 0.05 * los(floor(q * 60.0))), cz = vec3(0.07, 0.055, 0.045); float br = min(kr.x, kr.y);
    if (br < 1.0) c = cz; else if (br > 2.0 && br < 3.0) c = kol.rgb;
    vec2 z = q * vec2(1.0, 1.45) / 0.80 + vec2(0.0, 0.10); float d = licho(z);
    if (br > 4.0 && length(q * vec2(1.0, 1.45)) < 0.86) c = mix(c, kol.rgb * 0.92, 0.30 + 0.70 * step(0.5, fract(atan(q.y, q.x) * 12.0 / 6.28318 + czas * 0.05)));
    if (d < 0.045) c = cz; if (length((z - vec2(0.0, -0.28)) / vec2(0.50, 0.40)) < 1.0 && d > 0.0) c = vec3(0.97, 0.79, 0.16); if (d < 0.0) c = cz;
    vec2 r = q.y > 0.0 ? q : -q; if (kolorKarty((vec2(r.x + 0.72, (r.y - 0.80) * 1.45)) / 0.13, 1) < 0.0) c = kol.rgb;
    if (ot > 0.0) { float k = exp(-abs(li) * (pol == 0 ? 60.0 : 22.0)) * step(p.x * 0.5 + 0.5, ot); c = mix(c, vec3(1.0, 0.93, 0.62), clamp(k * 1.5, 0.0, 1.0)); }
    return vec4(c, 1.0);
}
float luk(float a, float s) { return abs(mod(a + PI, 2.0 * PI) - PI) - s; }
vec4 aureola(vec2 p, int st) {
    float r = length(p), k = atan(p.y, p.x), f = k + par * 2.0 * PI, s = 0.0, cz = 0.0; vec3 dod = vec3(0.0);
    if (st == 0) { s = kreska(r - 0.76, 0.030) * 1.2 + 0.45 * kreska(r - 0.64, 0.010) + 0.22 * exp(-abs(r - 0.76) * 6.0); s *= 0.88 + 0.16 * pow(0.5 + 0.5 * sin(f * 2.0), 4.0); }
    else if (st == 1) { // korona cierni
        float a = 0.052 * sin(f * 8.0), b = kreska(r - 0.66 - a, 0.026) + kreska(r - 0.66 + a, 0.026), n = f * 14.0 / (2.0 * PI), i = floor(n), x = fract(n) - 0.5, dl = 0.12 + 0.15 * los(vec2(mod(i, 14.0), 3.0)), o = (r - 0.68) / dl; o = mod(i, 2.0) < 1.0 ? o : (0.64 - r) / (dl * 0.6);
        s = b + step(0.0, o) * smoothstep(0.02, 0.0, abs(x + 0.18 * o) * r * 0.449 - 0.034 * (1.0 - o)) * step(o, 1.0) * 1.1 + 0.16 * exp(-abs(r - 0.68) * 7.0);
    } else if (st == 2) { // szesc znakow
        s = kreska(r - 0.93, 0.012) + 0.8 * kreska(r - 0.50, 0.010); float n = f * 6.0 / (2.0 * PI), i = floor(n), a = (fract(n) - 0.5) * 2.0 * PI / 6.0; vec2 z = vec2(sin(a) * r, cos(a) * r - 0.715) / 0.175; int w = int(mod(i, 3.0)); float d = w == 0 ? licho(z) : w == 1 ? pazury(z, 1.0) : max(abs(length(z * vec2(0.85, 1.6)) - 0.78) - 0.12, -9.0);
        if (w == 2) d = min(d, (length(z * vec2(2.6, 1.0)) - 0.42)); s += smoothstep(0.05, -0.05, d) * 1.15 + 0.25 * exp(-max(d, 0.0) * 4.0) * step(abs(r - 0.715), 0.24);
    } else if (st == 3) { // polamana
        for (int i = 0; i < 5; i++) { float fi = float(i), l = los(vec2(fi, 4.0)), a = fi * 1.2566 + 0.3 * l + par * 2.0 * PI, o = 0.05 * sin(czas * (0.9 + l) + fi * 2.0) + 0.05 * (l - 0.5), d = max(luk(k + a, 0.42 + 0.12 * l) * r, abs(r - 0.74 - o) - 0.034); s += smoothstep(0.012, -0.012, d) * 1.05 + 0.30 * exp(-max(d, 0.0) * 13.0); }
    } else if (st == 4) { // zacmienie
        // plazma krazy wokol dziury, blizej szybciej; jedna strona leci na nas i jest jasniejsza. wiek mowi, czy srodek ma byc czarny
        float R0 = 0.50, a1 = k - czas * 1.5, a2 = k - czas * 0.85, a3 = k + czas * 0.35, z = (r - R0) / (1.0 - R0);
        float n = szum(vec2(cos(a1), sin(a1)) * 1.9 + r * 15.0) * 0.55 + szum(vec2(cos(a2), sin(a2)) * 4.2 - r * 27.0) * 0.45, m = szum(vec2(cos(a3), sin(a3)) * 2.6 + 3.0), str = 0.5 + 0.5 * cos(k - par * 2.0 * PI);
        float dy = smoothstep(0.0, 0.10, z) * pow(max(0.0, 1.0 - z), 0.95 + 1.3 * m) * (0.30 + 2.1 * smoothstep(0.32, 0.78, n)); s = dy * (0.38 + 0.95 * str * str) + (0.75 + 0.55 * str) * exp(-pow((r - R0) / 0.017, 2.0)) + 0.26 * exp(-abs(r - R0) * 13.0);
        s += 0.9 * str * exp(-pow((r - R0 - 0.045) / 0.012, 2.0)) * smoothstep(0.45, 0.75, n); cz = smoothstep(R0, R0 - 0.03, r) * wiek; s *= 1.0 - cz;
    } else { // promienie
        float n = f * 24.0 / (2.0 * PI), i = floor(n), x = abs(fract(n) - 0.5) * 2.0, dl = mod(i, 2.0) < 1.0 ? 0.92 : mod(i, 4.0) < 2.0 ? 0.74 : 0.66, o = clamp((r - 0.44) / (dl - 0.44), 0.0, 1.0); s = step(0.44, r) * smoothstep(0.0, 0.25, (1.0 - o) * 0.62 - x) * (1.0 - 0.6 * o) * 1.1 + kreska(r - 0.42, 0.022) * 1.1;
    }
    s *= 1.0 - smoothstep(0.93, 1.0, r); vec4 o = swiec(zar(s * 1.1), s, 0.55); o = vec4(o.rgb * (1.0 - cz) + vec3(0.02, 0.016, 0.01) * cz, max(o.a, cz)); return o * kol.a;
}
vec4 zleOko(vec2 p, vec2 zr, float ot) { // wielkie oko Licha; zr dokad patrzy, ot jak szeroko
    float po = 0.50 * ot * pow(max(0.0, 1.0 - p.x * p.x / 0.81), 0.85), d = po - abs(p.y), w = step(abs(p.x), 0.90) * smoothstep(0.0, 0.012, d); vec2 z = p - zr; float r = length(z), fi = atan(z.y, z.x);
    float wl = 0.55 * szum(vec2(fi * 7.0, r * 3.0 - czas * 0.2)) + 0.45 * szum(vec2(fi * 17.0, r * 7.0)), te = 1.0 - smoothstep(0.42, 0.45, r), zrz = 1.0 - smoothstep(0.88, 1.0, length(z * vec2(9.0 - 2.5 * sin(czas * 1.3), 2.45)));
    vec3 bi = mix(vec3(0.10, 0.075, 0.03), kol2 * 0.35, smoothstep(0.9, 0.3, abs(p.x))), c = mix(bi, mix(kol2 * 0.75, mix(kol.rgb, vec3(1.0), 0.30 * wl), smoothstep(0.44, 0.10, r) * 0.65 + 0.45 * wl), te); c *= 1.0 - 0.55 * exp(-pow((r - 0.43) / 0.03, 2.0)); c = mix(c, vec3(0.02, 0.015, 0.01), zrz); c += vec3(1.0, 0.98, 0.9) * exp(-dot(z - vec2(-0.12, 0.14), z - vec2(-0.12, 0.14)) * 260.0);
    c *= 0.62 + 0.38 * smoothstep(0.0, 0.16, d); float li = exp(-abs(d) / 0.016) * step(abs(p.x), 0.93) + 0.0, po2 = 0.42 * exp(-max(-d, 0.0) * 7.0) * (1.0 - w) * smoothstep(1.0, 0.70, length(p * vec2(1.0, 1.25))) * smoothstep(0.0, 0.25, ot);
    float cie = smoothstep(0.17, 0.0, -d) * step(abs(p.x), 0.98) * (1.0 - w) * smoothstep(0.0, 0.2, ot) * 0.75 * smoothstep(1.0, 0.85, abs(p.x)); vec3 o = c * w + vec3(0.03, 0.022, 0.012) * cie + zar(1.0) * li * 0.9 + kol.rgb * po2; return vec4(o, clamp(w + cie + li, 0.0, 1.0)) * kol.a;
}
vec4 dziura(vec2 p) { // czarna dziura: par to sila
    float c = cos(0.32), s0 = sin(0.32); p = mat2(c, -s0, s0, c) * p; float r = length(p), R = 0.34 * par + 0.001; vec2 e = vec2(p.x, p.y * 4.2); float re = length(e), fi = atan(e.y, e.x), n = 0.55 * szum(vec2(fi * 2.0 + czas * 5.0 - re * 7.0, re * 9.0)) + 0.45 * szum(vec2(fi * 5.0 + czas * 8.0 - re * 9.0, re * 22.0));
    float pas = smoothstep(R * 1.25, R * 1.55, re) * smoothstep(R * 2.85, R * 1.7, re), dysk = pas * (0.35 + 1.0 * n) * (1.0 + 0.55 * p.x / max(R * 2.8, 0.01)), prz = step(p.y, 0.0), czar = smoothstep(R * 1.04, R * 0.99, r);
    float pier = exp(-pow((r - R * 1.10) / (0.05 * R + 0.004), 2.0)) * 1.3, luk2 = exp(-pow((r - R * 1.42) / (0.24 * R + 0.004), 2.0)) * (0.30 + 0.8 * n) * smoothstep(-0.2, 0.6, p.y / max(R, 0.01)); float sw = (pier + luk2) * (1.0 - czar) + dysk * mix(1.0 - czar, 1.0, prz); czar *= 1.0 - clamp(dysk * prz * 1.4, 0.0, 1.0);
    float mg = 0.30 * par * pow(max(0.0, 1.0 - r), 2.2); vec4 o = swiec(zar(sw * 1.05), sw, 0.7); return vec4(o.rgb + kol2 * mg * (1.0 - czar), clamp(max(o.a, czar) + mg * 0.6, 0.0, 1.0)) * kol.a;
}

// ------------------------------------------------------------------ obrazki; p od -1 do 1
vec4 obrazek(vec2 p) {
    float r = length(p), a = 0.0;
    if (rodz == 24) { vec4 c = joker(p, int(ziarno) & 3, par); return vec4(c.rgb * c.a * wiek, c.a) * kol.a; }
    if (rodz == 25) { // slup swiatla: y w gore
        float y = p.y * 0.5 + 0.5, n = 0.6 * szum(vec2(p.x * 7.0 + ziarno, y * 5.0 - czas * 5.0)) + 0.4 * szum(vec2(p.x * 19.0, y * 9.0 - czas * 8.0)), g = mix(0.42, 0.30, y); a = (exp(-p.x * p.x / (g * g * 0.35)) * 0.55 + 0.75 * exp(-p.x * p.x / 0.012)) * (0.55 + 0.7 * n) * pow(1.0 - y, 1.3) * smoothstep(0.0, 0.03, y) * (1.0 - smoothstep(0.75, 1.0, abs(p.x))) * (1.0 - smoothstep(0.35, 1.0, wiek)); return swiec(zar(a * 1.15), a, 0.35) * kol.a;
    }
    if (rodz == 57) { // odlamek: duza swiecaca plytka
        float zn = 1.0 - smoothstep(0.55, 1.0, wiek), d = max(abs(p.x), abs(p.y)) / (0.45 + 0.55 * zn); a = smoothstep(0.64, 0.60, d); float b = smoothstep(0.46, 0.60, d) * a, po = 0.30 * exp(-max(d - 0.60, 0.0) * 9.0) * (1.0 - a) * smoothstep(1.0, 0.8, d); vec3 c = mix(kol.rgb * 0.85, mix(kol.rgb, vec3(1.0), 0.75), b); return vec4(c * a + kol.rgb * po, a * 0.92 + po * 0.3) * kol.a * smoothstep(0.0, 0.25, zn) * smoothstep(0.0, 0.06, wiek);
    }
    if (rodz == 58) { // ostrze: podluzny krysztal
        float y = p.y, g = 0.20 * (y > 0.35 ? (1.0 - y) / 0.65 : smoothstep(-1.0, 0.35, y) * 0.65 + 0.35 * (y + 1.0) / 1.35) , d = abs(p.x) - g; a = smoothstep(0.012, -0.012, d) * step(abs(y), 0.985); float l = p.x < 0.0 ? 1.0 : 0.52, bl = pow(0.5 + 0.5 * sin(y * 4.0 - czas * 2.2 + ziarno), 8.0);
        vec3 c = mix(kol2, kol.rgb, l * 0.75 + 0.25 * (y * 0.5 + 0.5)) * (0.55 + 0.5 * l) + vec3(1.0) * bl * 0.35 * l + zar(1.1) * exp(-abs(d) / 0.018) * 0.65; float po = 0.34 * exp(-max(d, 0.0) * 13.0) * (1.0 - a) * smoothstep(1.0, 0.8, abs(y)) * smoothstep(1.0, 0.7, abs(p.x)); return vec4(c * a + kol.rgb * po, a * 0.95 + po * 0.25) * kol.a;
    }
    if (rodz == 59) { vec4 c = karta(p, int(ziarno) & 63, (int(ziarno) & 64) != 0); return vec4(mix(c.rgb * wiek, kol.rgb + 0.35, par) * c.a, c.a) * kol.a; }
    if (rodz == 60) return aureola(p, int(ziarno) & 7);
    if (rodz == 63) { // cos patrzy z ciemnosci: rogaty leb z dymu i jedno oko; wiek to obecnosc, par to powieka
        vec2 q = p * 1.12 + 0.10 * (vec2(szum(p * 2.6 + vec2(ziarno, -czas * 0.50)), szum(p * 2.6 + vec2(9.0 + ziarno, -czas * 0.42))) - 0.5), b = vec2(abs(q.x), q.y);
        float gl = (length((q - vec2(0.0, -0.26)) / vec2(0.60, 0.56)) - 1.0) * 0.56, rog = max(max(length(b - vec2(0.06, 0.34)) - 0.66, 0.60 - length(b - vec2(-0.12, 0.56))), -b.y - 0.05), d = min(gl, rog), f = fbm(q * 2.8 + vec2(ziarno, -czas * 0.55));
        float dym = smoothstep(0.17, -0.16, d + 0.42 * (f - 0.46)) * smoothstep(-1.0, -0.35, p.y) * (1.0 - smoothstep(0.80, 1.0, r)) * 0.90 * wiek; vec2 oc = (p - vec2(0.0, -0.17)) / 0.56; vec4 o = abs(oc.x) < 1.0 && abs(oc.y) < 1.0 ? zleOko(oc, vec2(0.10 * sin(czas * 0.6 + ziarno), 0.04 * sin(czas * 0.9 + ziarno)), par) * wiek : vec4(0.0);
        vec3 c = (vec3(0.012, 0.010, 0.008) + kol2 * 0.05 * f + mix(kol2, kol.rgb, 0.5) * 0.34 * par * exp(-abs(d + 0.42 * (f - 0.46) - 0.03) / 0.045) * smoothstep(1.15, 0.15, length(p - vec2(0.0, -0.10)))) * dym + kol.rgb * wiek * par * 0.20 * exp(-dot(oc, oc) * 1.6) * (1.0 - smoothstep(0.80, 1.0, r)); return vec4(o.rgb + c * (1.0 - o.a), o.a + dym * (1.0 - o.a));
    }
    if (rodz == 61) return zleOko(p, (vec2(wiek, ziarno / 1023.0) - 0.5) * vec2(0.62, 0.30), par);
    if (rodz == 62) return dziura(p);
    if (rodz == 40) { a = exp(-r * r * 26.0) + 0.42 * pow(max(0.0, 1.0 - r), 2.4); return swiec(zar(a * 1.1), a * kol.a, 0.35); }
    if (rodz == 53) { // serce ognika: gladka kula z mgielka, ktora oddycha
        float od = 0.90 + 0.10 * sin(czas * 4.0 + ziarno), m = fbm(vec2(atan(p.y, p.x) * 1.4 + ziarno, r * 3.0 - czas * 0.8)); a = 1.35 * exp(-r * r * 95.0) + 0.55 * exp(-r * r * 20.0) * od + 0.34 * pow(max(0.0, 1.0 - r), 2.2) * (0.55 + 0.75 * m) * od; return swiec(zar(a * 1.05), a * kol.a, 0.42);
    }
    if (rodz == 41) { vec2 q = abs(p); a = pow(max(0.0, 1.0 - q.x), 2.5) * exp(-q.y * 24.0) + pow(max(0.0, 1.0 - q.y), 2.5) * exp(-q.x * 24.0) + exp(-r * r * 40.0); return swiec(zar(a * 1.1), a * kol.a, 0.4); }
    if (rodz == 42) { // platek
        float y = p.y * 0.5 + 0.5, sz = 0.62 * pow(sin(PI * clamp(y * 0.93 + 0.03, 0.0, 1.0)), 0.75) - 0.30 * smoothstep(0.80, 1.0, y) * (1.0 - smoothstep(0.0, 0.32, abs(p.x)));
        a = smoothstep(0.0, 0.06, sz - abs(p.x)); vec3 c = mix(kol.rgb * 0.72 + kol2 * 0.18, mix(kol.rgb, vec3(1.0), 0.45), y) * (0.90 + 0.10 * cos(p.x * 9.0)); a *= kol.a; return vec4(c * a, a);
    }
    if (rodz == 43) { // lisc
        float y = p.y * 0.5 + 0.5, sz = 0.50 * sin(PI * pow(clamp(y, 0.0, 1.0), 0.8)) * (0.90 + 0.10 * abs(sin(y * 26.0)));
        a = max(smoothstep(0.0, 0.05, sz - abs(p.x)), step(abs(p.x), 0.04) * step(y, 0.2)); float zy = (1.0 - smoothstep(0.02, 0.05, abs(p.x))) + 0.6 * (1.0 - smoothstep(0.03, 0.10, abs(fract(y * 5.0 - abs(p.x) * 2.0) - 0.5) * 0.5));
        vec3 c = mix(kol2, kol.rgb, 0.35 + 0.65 * y) * (1.0 - 0.30 * zy); a *= kol.a; return vec4(c * a, a);
    }
    if (rodz == 44) { // skrzydlo motyla: ziarno to gatunek (+16 = przebarwione), wiek to swiatlo na skrzydle, par to poswiata
        int n = int(ziarno) & 15; bool wl = int(ziarno) > 15; vec4 t = zywe(vec2(n & 3, n >> 2), p * vec2(0.5, -0.5) + 0.5); if (wl) t = barwij(t, 1.0);
        t.rgb *= mix(wiek * 1.25, 1.0, par * 0.85); return t * kol.a;
    }
    if (rodz == 51) { // tulow motyla z czulkami
        float y = p.y, g = y > 0.10 && y < 0.42 ? 0.15 * sqrt(max(0.0, 1.0 - pow((y - 0.26) / 0.20, 2.0))) + 0.03 : y <= 0.10 ? 0.095 * sqrt(max(0.0, 1.0 - pow((y + 0.38) / 0.52, 2.0))) : 0.0; float gw = 0.105 * sqrt(max(0.0, 1.0 - pow((y - 0.47) / 0.10, 2.0)));
        a = (1.0 - smoothstep(0.0, 0.02, abs(p.x) - max(g, gw))) * step(0.004, max(g, gw)); float cz = abs(abs(p.x) - 0.04 - 0.85 * pow(max(0.0, y - 0.52), 1.4)); a = max(a, (1.0 - smoothstep(0.008, 0.028, cz)) * step(0.52, y) * step(y, 0.97)); a = max(a, (1.0 - smoothstep(0.03, 0.055, length(vec2(abs(p.x) - 0.33, y - 0.95)))));
        vec3 c = mix(vec3(0.07, 0.055, 0.045), vec3(0.30, 0.24, 0.18), 0.5 + 0.5 * cos(p.x * 14.0)) * (0.8 + 0.2 * sin(y * 40.0)); a *= kol.a; return vec4(c * a * wiek * 1.2, a);
    }
    if (rodz == 52) { // lampion: cieplo bije od plomyka na dole
        vec4 t = zywe(vec2(0.0, 3.0), p * vec2(0.5, -0.5) / 0.62 + 0.5) * step(max(abs(p.x), abs(p.y)), 0.62); float mig = 0.86 + 0.14 * sin(czas * 7.0 + ziarno) * sin(czas * 11.3 + ziarno * 2.0), po = 0.42 * pow(max(0.0, 1.0 - length(p - vec2(0.0, -0.12))), 2.4) * mig;
        return vec4(t.rgb * mig * 1.12 + mix(kol2, kol.rgb, 0.6) * po, t.a) * kol.a;
    }
    if (rodz == 45) { // ptak: par to machniecie
        float x = abs(p.x), sk = par * 2.0 - 1.0, l = sk * 0.62 * sin(x * 2.0) - 0.22 * x * x, g = 0.13 * (1.0 - x) * (1.0 - x * 0.4) + 0.012; a = (1.0 - smoothstep(0.0, 0.02, abs(p.y - l) - g)) * step(x, 0.97); a = max(a, (1.0 - smoothstep(0.0, 0.03, length(p * vec2(1.6, 0.8)) - 0.16))) * kol.a; return vec4(kol.rgb * a, a);
    }
    if (rodz == 46) { // sniezynka
        float k = atan(p.y, p.x) + ziarno; k = abs(mod(k, PI / 3.0) - PI / 6.0); vec2 q = r * vec2(cos(k), sin(k)); a = (1.0 - smoothstep(0.03, 0.075, abs(q.y))) * step(q.x, 0.9); float g = abs(q.y - (q.x - 0.42) * 0.9); a = max(a, (1.0 - smoothstep(0.03, 0.075, g)) * step(0.42, q.x) * step(q.x, 0.72)); a = max(a, (1.0 - smoothstep(0.03, 0.075, abs(q.y - (q.x - 0.18) * 0.9))) * step(0.18, q.x) * step(q.x, 0.40)); a = (a + 0.20 * pow(max(0.0, 1.0 - r), 2.0)) * kol.a; return vec4(kol.rgb * a, a * 0.9);
    }
    if (rodz == 47) { // duszek z jednym okiem; par to mrugniecie
        vec2 q = p * vec2(1.0, 1.0) - vec2(0.0, -0.10); float gora = q.y > 0.0 ? 0.62 * sqrt(max(0.0, 1.0 - q.y * q.y / 0.72)) : 0.62 + 0.05 * sin(q.x * 14.0 + czas * 6.0) * -q.y, d = abs(q.x) - gora, cz = 0.075 * sin(q.x * 11.0 + czas * 5.0 + ziarno) - 0.62;
        a = smoothstep(0.03, -0.03, d) * smoothstep(-0.03, 0.03, q.y - cz) * (1.0 - smoothstep(0.82, 0.90, q.y)); float ob = smoothstep(-0.16, 0.0, d);
        vec2 o = (q - vec2(0.0, 0.18)) / vec2(0.36, 0.25 * max(par, 0.06)); float oko = (1.0 - smoothstep(0.92, 1.05, dot(o, o))), zr = (1.0 - smoothstep(0.7, 1.0, length(o * vec2(2.9, 1.15)))) * step(0.3, par);
        vec3 c = mix(mix(kol.rgb, vec3(1.0), 0.35), kol.rgb, ob); c = mix(c, vec3(0.06, 0.05, 0.03), oko); c = mix(c, vec3(1.0, 0.95, 0.75), zr); float po = 0.40 * pow(max(0.0, 1.0 - r), 1.8) * kol.a; a *= kol.a * 0.86; return vec4(c * a + kol.rgb * po, a);
    }
    if (rodz == 48) { // banka
        float b = exp(-pow((r - 0.82) / 0.07, 2.0)), l = exp(-dot(p - vec2(-0.34, 0.40), p - vec2(-0.34, 0.40)) * 40.0); vec3 t = 0.5 + 0.5 * cos(vec3(0.0, 2.1, 4.2) + atan(p.y, p.x) * 2.0 + czas * 1.5 + ziarno); a = (b * 0.75 + l + 0.08 * step(r, 0.82)) * kol.a; return vec4(mix(t, kol.rgb, 0.35) * a + l * 0.5 * kol.a, a * 0.35);
    }
    if (rodz == 49) { // ciecie w miejscu trafienia: ostra soczewka, ktora przebiega i chudnie
        // zakrzywione ostrze swiatla: na zewnatrz ostre jak brzytwa, od srodka poszarpane i zarzace sie, potem wypala sie od ogona
        float przod = (1.0 - pow(1.0 - clamp(wiek * 4.2, 0.0, 1.0), 3.0)) * 2.4 - 1.15, x = p.x, y = p.y - 0.30 * (1.0 - x * x) + 0.14, sz = 0.235 * pow(max(0.0, 1.0 - x * x), 0.95) * mix(1.0, 0.45, smoothstep(0.10, 0.9, wiek)) + 0.002;
        float n = szum(vec2(x * 3.5 - czas * 5.0, y * 24.0 + ziarno)) * 0.6 + szum(vec2(x * 9.0 - czas * 9.0, y * 55.0 + ziarno)) * 0.4, g = y > 0.0 ? sz * 0.16 : sz * (0.45 + 1.15 * n), c = exp(-pow(abs(y) / g, 1.5)), rd = exp(-y * y / (sz * sz * 0.022 + 0.00003)), po = 0.26 * exp(-abs(y) / (sz * 0.9 + 0.015));
        float wyp = smoothstep(wiek * 1.5 - 0.55, wiek * 1.5 - 0.20, 0.55 * n + 0.45 * (x * 0.5 + 0.5)); a = (c * 0.80 * (0.55 + 0.65 * n) + rd * 0.95 + po) * smoothstep(przod + 0.02, przod - 0.10, x) * wyp * (1.0 - smoothstep(0.62, 1.0, wiek)) * (1.0 - smoothstep(0.86, 1.0, abs(x)));
        return swiec(zar(a * 1.15), a * kol.a * 1.25, 0.75);
    }
    if (rodz >= 54 && rodz <= 56) { // znak energii: wbija sie, zarzy i rozpada
        int nr = rodz - 54; float ot = 1.0 - pow(1.0 - clamp(wiek / 0.20, 0.0, 1.0), 3.0); vec2 q = p * 1.18 * (nr == 0 ? 1.0 : mix(0.62, 1.0, ot)) + 0.012 * (vec2(szum(p * 9.0 + czas * 9.0), szum(p * 9.0 - czas * 8.0)) - 0.5) * 2.0;
        float d = znakEnergii(nr, q, nr == 0 ? ot : 1.0), wyp = szum(q * 5.0 + ziarno) * 0.6 + szum(q * 13.0 + ziarno) * 0.4 + 0.22 * q.y, th = mix(-0.35, 1.25, smoothstep(0.38, 1.0, wiek)), zyje = smoothstep(th - 0.02, th + 0.05, wyp), zar1 = exp(-abs(wyp - th) * 16.0) * step(0.001, wiek - 0.40);
        float w1 = smoothstep(0.012, -0.012, d) * zyje, br = (exp(-abs(d) / 0.020) + 0.34 * exp(-max(d, 0.0) / 0.085)) * mix(1.0, zyje, 0.85), bl = 1.0 - smoothstep(0.0, 0.26, wiek);
        vec3 c = mix(mix(kol.rgb, kol2, 0.55 * smoothstep(0.35, -0.9, q.y) + 0.25 * szum(q * 7.0 + czas * 2.0)), vec3(1.0), max(bl, 0.75 * exp(-abs(d) / 0.016)));
        float cien = 0.55 * smoothstep(0.17, 0.0, d) * zyje; a = max(w1, clamp(br, 0.0, 1.0) * 0.9) * (1.0 - smoothstep(0.90, 1.0, r * 0.72));
        vec3 sw = c * w1 * 1.05 + zar(br * 1.1) * br * 0.75 * (1.0 - w1 * 0.6) + zar(1.0) * zar1 * smoothstep(0.02, -0.02, d); a *= kol.a; return vec4(sw * kol.a * (1.0 - smoothstep(0.90, 1.0, r * 0.72)), clamp(max(a * 0.92, cien * kol.a), 0.0, 1.0));
    }
    if (rodz == 50) { // rozblysk trafienia
        float k = atan(p.y, p.x), pr = pow(0.5 + 0.5 * cos(k * 7.0 + ziarno), 12.0) * (0.5 + 0.5 * los(vec2(floor((k + PI) * 7.0 / 6.2832 + 0.5), ziarno))), d = mix(0.35, 1.0, sqrt(wiek)), z = 1.0 - smoothstep(0.25, 1.0, wiek); a = pr * smoothstep(d, d * 0.2, r) * smoothstep(wiek * 0.9, wiek * 0.9 + 0.12, r) + exp(-pow((r - d * 0.86) / 0.045, 2.0)) * 0.55 + exp(-r * r * 30.0) * (1.0 - smoothstep(0.0, 0.35, wiek)); a *= z * (1.0 - smoothstep(0.92, 1.0, r)); return swiec(zar(a * 1.15), a * kol.a, 0.55);
    }
    return vec4(0.0);
}

void main() {
    float v = uv.y;
    vec4 o;
    // rodz 22: dolne 4 bity to material, gorne 6 to miejsce, w ktorym obrazek dotyka ziemi
    int mat = int(ziarno) & 15; float dol = float(int(ziarno) >> 4) / 63.0;
    if (rodz == 20 && ziarno == 2.) { // strumien energii: biale jadro, plynaca plazma, poszarpana oslona
        float x=uv.x,d=abs(v);
        float flow=fbm(vec2(x*8.-czas*9.,v*1.9+par*9.)),fine=szum(vec2(x*31.-czas*23.,v*5.+par*5.));
        float edge=.50+.24*(flow-.5)+.12*(fine-.5);
        float body=smoothstep(edge+.10,edge-.20,d),core=exp(-d*d*(24.+10.*fine)),skin=exp(-abs(d-edge)*17.);
        float mist=exp(-d*3.4)*(1.-d),ends=smoothstep(0.,.035,x)*(1.-smoothstep(.93,1.,x));
        vec3 c=mix(kol.rgb*.75,kol2,smoothstep(.35,.85,flow))*body*(.55+.75*flow)+vec3(1.05*core)+mix(kol.rgb,kol2,.5)*skin*.55+kol.rgb*mist*.34;
        o=vec4(c,clamp(.80*body+.2*skin+.06*mist,0.,1.))*ends*kol.a;
    } else if (rodz == 20 && ziarno == 3.) { // czarne ostrze: na zewnatrz brzytwa, od srodka plomien
        float x=uv.x,taper=pow(max(0.,sin(x*PI)),.55);
        float n=fbm(vec2(x*9.+par*7.,v*1.6+czas*5.)),m=szum(vec2(x*27.,v*3.+czas*9.+par*4.));
        float brzeg=.78*taper,tyl=mix(.60,-.95,taper*(.30+.80*n));
        float w1=smoothstep(brzeg+.025,brzeg-.025,v)*smoothstep(tyl-.10,tyl+.30,v);
        float rim=exp(-abs(v-brzeg)*30.)*taper,plom=w1*(1.-smoothstep(tyl+.05,tyl+.62,v))*(.35+1.0*m);
        float cien=w1*smoothstep(tyl+.10,tyl+.55,v);
        vec3 c=mix(kol.rgb*vec3(.62,.25,.30),kol.rgb,plom)*plom*1.25+mix(kol.rgb,vec3(1.),.62*rim)*rim*1.35+kol.rgb*exp(-max(v-brzeg,0.)*9.)*taper*.30+kol.rgb*.05*cien;
        o=vec4(c,clamp(.97*cien+.42*plom+.5*rim,0.,1.))*kol.a;
    } else if (rodz == 20 && ziarno == 4.) { // szczelina w ziemi: ciemny brzeg, zar w srodku
        float d=abs(v),n=szum(vec2(uv.x*17.,par*9.)),hot=exp(-d*d*(30.+30.*n)),zew=smoothstep(1.,.35,d);
        vec3 c=mix(kol.rgb,kol2,hot*hot*.65)*hot*(.75+.45*n);
        o=vec4(c,clamp(.62*zew,0.,1.))*kol.a;
    } else if (rodz == 20 && ziarno == 1.) {
        float s=uv.x;
        float l=szum(vec2(s*6.,par*14.));
        float band=abs(v+.29*sin(s*7.+par*22.));
        float strength=sin(s*PI)*(.51+.49*l)*(1.-v*v);
        float core=exp(-band*(4.5+3.*l));
        o=vec4(mix(kol.rgb,kol2,s)*core*strength,.24*core*strength)*kol.a;
    } else if (rodz == 20) {
        float d=abs(v);
        float hot=exp(-d*d*108.),light=exp(-d*4.8)*(1.-d);
        hot*=.68+.46*szum(vec2(uv.x*29.,par));
        vec3 hue=mix(kol.rgb,kol2,uv.x);
        o=vec4(hue*(.86*light+.44*hot)+vec3(.75*hot),.21*light+.62*hot)*kol.a;
    } else if (rodz == 21) {
        float d=dot(uv,uv),radius=max(0.,1.-d);
        float energy=radius*radius/(1.+8.*d);
        o=vec4(kol.rgb*energy+kol2*energy*energy*.17,.09*energy)*kol.a;
    } else if (rodz == 22 && mat == 5) {
        // Continuous, folded sheet. Fine rays share coordinates across every segment.
        float x=uv.x, h=.5+.5*uv.y;
        float drift=1.6*wiek+.28*sin(7.*x+5.*wiek);
        float ray=szum(vec2(84.*x+drift,par+2.*wiek));
        float folds=szum(vec2(13.*x+drift,5.*par));
        float edge=.13+.33*folds+.04*ray;
        float veil=exp(-abs(h-edge)*(h<edge?46.:5.6));
        float light=veil*(.45+.7*ray)*smoothstep(.0,.13,x)*(1.-smoothstep(.87,1.,x))*(1.-smoothstep(.75,1.,h));
        vec3 hue=mix(kol.rgb,kol2,smoothstep(.03,.46,h-edge+folds*.13));
        o=vec4((hue+.32*veil*veil)*light,.35*light)*kol.a;
    } else if (rodz == 22 && (mat == 3 || mat == 4)) {
        // Bent quill or cupped petal, lit along the fold.
        bool plume = mat==3;
        float t=uv.y*.5+.5;
        float bend=(par-.5)*.81+.11*sin(wiek*8.+6.*par);
        float x=uv.x-bend*(1.-uv.y*uv.y);
        float thread=t*29.-abs(x)*3.3+par*12.;
        float fibers=szum(vec2(thread,par*8.));
        float profile=sin(PI*clamp(t,0.,1.));
        float width=plume ? (.52+.24*x)*pow(max(0.,profile),.68)*(.67+.47*fibers)
                          : (.51+.39*t)*sqrt(max(0.,profile))-.12*smoothstep(.68,.96,t)*exp(-17.*x*x);
        float lip=width-abs(x), aa=clamp(fwidth(lip),.024,.28);
        float shape=smoothstep(-aa,aa,lip)*smoothstep(.0,.1,t)*(1.-smoothstep(.95,1.,t));
        float mid=exp(-abs(x)*21.);
        float rim=1.-smoothstep(.0,.19,lip);
        float light=plume ? .16+.44*t+.24*fibers+.23*mid : .09+.64*t+.15*x+.11*cos(x*8.+par*5.);
        vec3 c=mix(kol.rgb,kol2,clamp(light,0.,1.))*(.84+.16*fibers)+kol2*(.26*rim+.17*mid);
        o=vec4(c*shape,shape*(plume?.84:.96))*kol.a;
    } else if (rodz == 22 && mat == 6) { // kula energii; par 0 jasna, 1 ciemna w srodku
        float r=length(uv),R=.60,halo=exp(-max(r-R,0.)*8.)*(1.-smoothstep(.72,1.,r));
        vec3 c=mix(kol.rgb,kol2,.25)*halo*.62; float a=.10*halo;
        if(r<R){
            float z=sqrt(max(0.,1.-r*r/(R*R))),t=czas*2.6; vec3 n=vec3(uv/R,z);
            n.xz=mat2(cos(t),-sin(t),sin(t),cos(t))*n.xz; n.xy=mat2(cos(t*.7),-sin(t*.7),sin(t*.7),cos(t*.7))*n.xy;
            vec2 g=vec2(szum(n.xy*2.3+t),szum(n.zx*2.3-t))-.5;
            float q=.5*(fbm(n.xy*2.1+g*1.9)+fbm(n.yz*2.1-g*1.7+5.)),zyla=pow(max(0.,1.-abs(2.*q-1.)*2.4),2.2);
            float rim=pow(1.-z,2.4),jadro=pow(z,3.2);
            vec3 jasna=mix(kol.rgb*.62,kol2,zyla)*(.62+.85*zyla)+vec3(1.)*jadro*(.80+.35*q)+kol2*rim*1.15;
            vec3 ciemna=kol.rgb*(.07+.10*q)+mix(kol.rgb,kol2,zyla*.6)*zyla*1.25+mix(kol.rgb,kol2,.55)*rim*1.9;
            float w1=smoothstep(R,R-.035,r); c=mix(c,mix(jasna,ciemna,par),w1); a=mix(a,mix(.90,.97,par),w1);
        }
        o=vec4(c,a)*kol.a;
    } else if (rodz == 22 && mat == 7) { // kulista fala uderzeniowa: cienki, nierowny brzeg i mgla w srodku
        float r=length(uv),n=fbm(uv*2.7+par*9.),R=.84+.07*(n-.5),brak=smoothstep(.34,.62,fbm(uv*3.9+par*23.+wiek)),rim=(exp(-abs(r-R)*(r>R?44.:17.)))*(.18+1.15*brak);
        float w1=smoothstep(.20,R,r)*step(r,R)*.26*(.35+n),g=1.-smoothstep(.93,1.,r);
        o=vec4((mix(kol.rgb,kol2,rim)*(rim+w1)+vec3(.26*rim*rim*brak)),.26*rim+.10*w1)*g*smoothstep(dol-.02,dol+.20,uv.y*.5+.5)*kol.a;
    } else if (rodz == 22 && mat == 8) { // pierscien podmuchu lezacy na ziemi albo w powietrzu
        float r=length(uv); vec2 q=uv/max(r,.001); float n=.6*szum(q*4.3+par*19.)+.4*szum(q*13.+par*7.),R=.80+.07*(n-.5);
        float f=exp(-max(r-R,0.)*48.)*exp(-max(R-r,0.)*(6.5+9.*n)),l=f*(.25+1.05*n)*(1.-smoothstep(.95,1.,r));
        o=vec4(mix(kol.rgb,kol2,f*f)*l*1.25,.34*l)*kol.a;
    } else if (rodz == 22 && mat == 9) { // odlamek skaly: kanciasta bryla, swiatlo z gory, zar od srodka wybuchu
        float id=float(int(ziarno)>>4),d=-9.,d2=-9.,L=0.;
        for(int i=0;i<6;i++){
            float k=(float(i)+.66*los(vec2(float(i),id)))*1.0472; vec2 m=vec2(cos(k),sin(k));
            float h=dot(uv,m)-(.44+.34*los(vec2(float(i)+7.,id)));
            if(h>d){d2=d;d=h;L=.5+.5*dot(m,normalize(vec2(-.45,.9)));} else d2=max(d2,h);
        }
        float aa=clamp(fwidth(d),.02,.25),w1=smoothstep(aa,-aa,d),plaski=smoothstep(-.20,-.26,d);
        float s1=mix(.22+.78*L,.70,plaski)*(.82+.36*szum(uv*9.+id)),kant=exp(-abs(d-d2)*40.)*(1.-plaski)*.18;
        vec3 c=kol.rgb*(s1+kant)+kol2*(1.-smoothstep(.1,.7,wiek))*(.20+.55*exp(d*9.))*(1.-L*.6);
        o=vec4(c*w1,w1)*kol.a;
    } else if (rodz == 22 && mat == 10) { // wir: gladkie ramiona spirali
        float r=length(uv),k=atan(uv.y,uv.x),arms=pow(.5+.5*cos(3.*k+8.*log(r+.06)+czas*17.),3.2);
        float n=szum(vec2(cos(k),sin(k))*3.1+vec2(r*6.-czas*5.,par*9.)),fall=smoothstep(.12,.34,r)*pow(max(0.,1.-r),1.15),l=arms*fall*(.55+.85*n);
        o=vec4(mix(kol.rgb,kol2,arms*.8)*l*1.75,.42*l)*kol.a;
    } else if (rodz == 22) {
        float przyZiemi=smoothstep(dol,dol+(mat==1?.16:.34),uv.y*.5+.5);
        vec2 parcel=uv;
        float envelope=max(0.,1.-uv.y*uv.y);
        float shear=sin(uv.y*4.+par*13.-wiek*10.)+.5*sin(7.*uv.y+par*24.-wiek*14.);
        parcel.x+=envelope*shear*(mat==1?.205:.086);
        float r2=dot(parcel,parcel)+uv.x*uv.x*.12;
        if(r2>=1.)discard;
        float age=wiek, id=par*37.;
        vec2 st=uv*1.72+vec2(id,-age*3.5-id);
        float n=szum(st);
        vec2 curl=vec2(n,szum(st.yx*1.8+vec2(11.9,age*3.0)))-.5;
        float billow=fbm(st*1.76+curl*1.47+vec2(0.,age*1.53));
        float turbulence=.53*n+.47*billow;
        float mass=(1.-r2)*(1.-smoothstep(.77,1.,abs(uv.x)));
        if(mat==0){
            // Backlit smoke. The core is dense, the outer wisps catch the flash.
            float f=smoothstep(.03,.71,mass+.84*(turbulence-.55))*smoothstep(0.,.26,mass);
            float light=smoothstep(.31,.93,billow*.85+.18*uv.y+.21*mass);
            // The flash tints the cloud only at the start. Later it is ordinary, self-shadowed smoke.
            float blysk=1.-smoothstep(.16,.62,wiek), szary=dot(kol2,vec3(.3,.59,.11));
            vec3 rim=mix(mix(vec3(szary),kol2,.38)*.62,kol2,blysk);
            float spod=.58+.42*smoothstep(-.75,.55,uv.y+.5*(billow-.5));
            vec3 c=mix(kol.rgb,rim,light*light*(.42+.58*blysk))*spod;
            f*=przyZiemi;
            o=vec4(c*f,f)*kol.a;
        }else if(mat==1){
            // Fire tongues advect upwards. The two noise scales shear in opposite directions.
            float tip=.5+.5*uv.y;
            float split=szum(vec2(parcel.x*5.+id,uv.y*2.-age*6.));
            float fuel=mass-.27*tip+1.46*(turbulence-.53)-abs(parcel.x)*tip*.69+.36*(split-.52);
            float shell=smoothstep(.05,.35,fuel)*smoothstep(0.,.26,mass);
            float heat=smoothstep(.30,.96,fuel+.14*billow);
            vec3 c=mix(kol.rgb*.73,kol2,heat);
            c+=vec3(.36,.29,.12)*heat*heat*heat;
            o=vec4(c*shell+.074*kol.rgb*mass*mass,.8*shell)*przyZiemi*kol.a;
        }else{
            float haze=smoothstep(.09,.8,mass+.64*(billow-.52))*mass;
            o=vec4(mix(kol.rgb,kol2,n)*haze,.25*haze)*przyZiemi*kol.a;
        }
    } else if (rodz == 23) {
        float len=max(0.,1.-abs(uv.y)),d=abs(uv.x);
        float core=(1.-smoothstep(.0,.32,d))*len*len;
        float bloom=max(0.,1.-d)*len;
        o=vec4(kol.rgb*(bloom*bloom*.65+core)+kol2*(core*.83),.54*core)*kol.a;
    } else if (rodz >= 24) {
        // ModelOffset.y: swiatla z pikseli. Liczba to ile pikseli ma obrazek w poprzek.
        float ile = ModelOffset.y < 0.5 ? 0.0 : rodz == 40 ? 3.0 : rodz == 41 ? 9.0 : rodz == 48 ? 11.0 : rodz == 49 ? 44.0 : rodz == 50 ? 29.0 : rodz >= 54 && rodz <= 56 ? 40.0 : 0.0;
        if (ile > 0.0) {
            vec2 q = (floor((uv * 0.5 + 0.5) * ile) + 0.5) / ile * 2.0 - 1.0;
            if (rodz >= 49) { float c = cos(par * 2.0 * PI), s = sin(par * 2.0 * PI); q = vec2(q.x * c + q.y * s, q.y * c - q.x * s); }
            if (rodz == 40) { bool sr = max(abs(q.x), abs(q.y)) < 0.3; if (min(abs(q.x), abs(q.y)) > 0.3) discard; o = vec4(sr ? zar(1.2) : zar(0.55), 0.9) * kol.a; }
            else {
                o = obrazek(q); float L = min(max(o.a, max(o.r, max(o.g, o.b))), 1.0), K = floor(L * 5.0 + 0.45) / 5.0; if (K < 0.1) discard;
                o *= K / L; o.a = max(o.a, K * 0.85);
            }
        } else o = obrazek(uv);
    }
    else if (rodz == 18) o = promien(uv.x, v, wiek) * kol.a;
    else if (rodz == 19) o = blona(uv.x, v, wiek) * kol.a;
    else if (rodz == 1) o = ciecie(uv.x, v, wiek) * kol.a;
    else if (rodz == 2) o = tusz(uv.x, v, wiek) * kol.a;
    else if (rodz == 3) o = jedwab(uv.x, v, wiek) * kol.a;
    else if (rodz == 4) o = helisa(uv.x, v, wiek) * kol.a;
    else if (rodz == 5) o = piorun(uv.x, v, wiek) * kol.a;
    else if (rodz == 6) o = kometa(uv.x, v, wiek) * kol.a;
    else if (rodz == 7) o = ogien(uv.x, v, wiek) * kol.a;
    else if (rodz == 8) o = gwiezdny(uv.x, v, wiek) * kol.a;
    else if (rodz == 9) o = energia(uv.x, v, wiek) * kol.a;
    else if (rodz == 15) o = ostrze(uv.x, v, wiek) * kol.a;
    else if (rodz == 16) o = ognik(uv.x, v, wiek) * kol.a;
    else if (rodz == 17) { // karp; wiek to swiatlo, par to poswiata
        int n = int(ziarno) & 3; vec4 t = zywe(vec2(n, 2.0), vec2(1.0 - uv.x, 0.5 - v * 0.5)); if (int(ziarno) > 15) t = barwij(t, 1.0); t.rgb *= mix(wiek * 1.25, 1.0, par * 0.8); float po = 0.10 * par * exp(-v * v * 3.0) * sin(PI * uv.x); o = vec4(t.rgb + mix(kol2, kol.rgb, 0.5) * po, t.a) * kol.a;
    } else if (rodz == 10) { // nitka: wiek 0 glowa, 1 koniec ogona
        float g = mix(0.20, 0.05, wiek), s = kreska(v, g) * pow(1.0 - wiek, 1.4) * (1.0 - smoothstep(0.75, 1.0, abs(v))); o = swiec(zar(s * 1.15), s * kol.a, 0.45);
    } else if (rodz == 11) { // odcinek zygzaka: odleglosc od kreski z okraglymi koncami, par to dlugosc w szerokosciach
        float L = par * 64.0, x = uv.x < 0.0 ? uv.x : max(0.0, uv.x - L), d = length(vec2(x, v)), s = kreska(d, 0.17) * (1.0 - smoothstep(0.6, 1.0, d)) * pow(1.0 - wiek, 1.2); o = swiec(zar(s * 1.2), s * kol.a, 0.45);
    } else if (rodz == 12) { // wiatr: cienkie biale nitki
        float s = (kreska(v - 0.15 * sin(uv.x * 2.0), 0.07) + 0.5 * kreska(v - 0.55 + 0.1 * sin(uv.x * 3.1), 0.04)) * smoothstep(0.0, 0.18, wiek) * (1.0 - smoothstep(0.55, 1.0, wiek)) * (1.0 - smoothstep(0.8, 1.0, abs(v))); o = swiec(mix(kol.rgb, vec3(1.0), 0.4), s * kol.a, 0.35);
    } else if (rodz == 13) { // meteor
        float sz = mix(0.75, 0.05, sqrt(wiek)), d = v / sz, s = (exp(-d * d * 3.0) * 0.55 + exp(-d * d * 30.0)) * pow(1.0 - wiek, 2.0) * smoothstep(0.0, 0.015, wiek); s += 0.5 * step(0.94, los(floor(vec2(uv.x * 2.0, v * 5.0 + 9.0)))) * (1.0 - wiek) * (1.0 - v * v) * wiek; o = swiec(zar(s * 1.2), s * kol.a, 0.5);
    } else { // sciana swiatla nad kregiem; v w gore od 0 do 1
        float n = szum(vec2(uv.x * 26.0 + ziarno, v * 1.5 - czas * 2.0)) * 0.6 + szum(vec2(uv.x * 70.0, v * 2.0 - czas * 3.0)) * 0.4, s = pow(1.0 - v, 2.4) * (0.25 + 0.95 * smoothstep(0.35, 0.8, n)) + exp(-v * 22.0) * 0.6; o = swiec(zar(s), s * kol.a, 0.35);
    }
    o *= ColorModulator.a;
    if (o.a + o.r + o.g + o.b < 0.004) discard;
    fragColor = o;
}
#else
// ------------------------------------------------------------------ kregi: obraz rzucony na ziemie, uklada sie na schodkach i zboczach
vec2 pekniecia(vec2 x) {
    vec2 n = floor(x), f = fract(x), mg = vec2(0.0), mr = vec2(0.0); float md = 8.0;
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) { vec2 g = vec2(i, j), o = vec2(los(n + g + ziarno), los(n + g + ziarno + 57.0)), r = g + o - f; float d = dot(r, r); if (d < md) { md = d; mr = r; mg = g; } }
    md = 8.0;
    for (int j = -2; j <= 2; j++) for (int i = -2; i <= 2; i++) { vec2 g = mg + vec2(i, j), o = vec2(los(n + g + ziarno), los(n + g + ziarno + 57.0)), r = g + o - f; if (dot(mr - r, mr - r) > 0.00001) md = min(md, dot(0.5 * (mr + r), normalize(r - mr))); }
    return vec2(md, los(n + mg));
}
float odc(vec2 p, vec2 a, vec2 b) { vec2 d = b - a, q = p - a; return length(q - d * clamp(dot(q, d) / dot(d, d), 0.0, 1.0)); }
float runa(vec2 k, float nr) { // odleglosc od kresek runy: slup i trzy ukosne ciecia
    vec2 p = k * 2.0 - 1.0; if (abs(p.x) > 1.25 || abs(p.y) > 1.25) return 9.0; float x = (floor(los(vec2(nr, 2.0)) * 3.0) - 1.0) * 0.42, d = odc(p, vec2(x, -0.88), vec2(x, 0.88));
    for (int i = 0; i < 3; i++) { float f = float(i), l = los(vec2(nr, 5.0 + f)), y = 0.62 - 0.55 * f, s = x > 0.1 ? -1.0 : x < -0.1 ? 1.0 : l > 0.5 ? 1.0 : -1.0; if (i == 0 || los(vec2(nr, 11.0 + f)) > 0.30) d = min(d, odc(p, vec2(x, y), vec2(x + s * 0.72, y + (fract(l * 7.0) > 0.5 ? 0.40 : -0.40)))); }
    return d;
}
float znak(vec2 k, float nr) { // znak z siatki 5 na 5, symetryczny jak runa
    vec2 i = floor(k * 5.0); if (i.x < 0.0 || i.y < 0.0 || i.x > 4.0 || i.y > 4.0) return 0.0;
    i.x = abs(i.x - 2.0); return step(i.x < 0.5 ? 0.30 : 0.52, los(vec2(i.x + nr * 7.0, i.y + nr * 13.0 + 1.0)));
}

void main() {
    vec2 ek = gl_FragCoord.xy / vec2(textureSize(Sampler0, 0));
    float g = texelFetch(Sampler0, ivec2(gl_FragCoord.xy), 0).r;
    vec4 h = odwrotna * vec4(vec3(ek, g) * 2.0 - 1.0, 1.0);
    vec3 m = h.xyz / h.w, n = normalize(cross(dFdx(m), dFdy(m))), l = m - srodek;
    vec2 q = l.xz / roz.x;
    float r = length(q);
    if (g >= 1.0 || r > 1.0 || abs(l.y) > roz.y) discard;
    float w = wiek, e = 1.0 - pow(1.0 - w, 3.0), zyje = 1.0 - smoothstep(0.45, 1.0, w), k = atan(q.y, q.x), s = 0.0, cien = 0.0;
    float c1 = cos(par * 6.28318), s1 = sin(par * 6.28318);
    vec2 o = mat2(c1, -s1, s1, c1) * q;
    vec3 c = vec3(-1.0);
    if (rodz == 0) { // naciecie: dwa sierpy pedza po okregu i ciagna smugi
        float rr = 0.90 * e + 0.02, f = k + w * 5.0 + ziarno, sr = pow(0.5 + 0.5 * cos(f * 2.0), 1.6), gr = mix(0.016, 0.130, sr) * (1.0 - 0.70 * w);
        float d = rr - r; s = smoothstep(-0.012, 0.006, d) * exp(-max(d, 0.0) / gr) * (0.55 + 1.05 * sr);
        float sm = szum(vec2(cos(f), sin(f)) * 11.0 + r * 1.2) * 0.6 + szum(vec2(cos(f), sin(f)) * 27.0) * 0.4;
        s += smoothstep(0.46, 0.80, sm) * smoothstep(rr - 0.52, rr, r) * step(r, rr) * 0.95 * (0.35 + sr) + kreska(r - rr * 0.70, 0.008) * 0.75 * smoothstep(0.3, 0.8, sr);
    } else if (rodz == 1) { // zrenica: oko otwiera sie na ziemi
        float ot = smoothstep(0.0, 0.22, w) * (1.0 - smoothstep(0.72, 0.98, w)), po = 0.62 * ot * (1.0 - o.x * o.x) + 0.001, d = po - abs(o.y); vec2 z = o / 0.52; float rz = length(z), wl = szum(vec2(atan(z.y, z.x) * 9.0, rz * 3.0)) * 0.6 + szum(vec2(atan(z.y, z.x) * 24.0, rz * 5.0 - w * 4.0)) * 0.4;
        float te = smoothstep(0.0, 0.015, d) * step(rz, 1.0), zr = (1.0 - smoothstep(0.88, 1.0, length(z * vec2(mix(2.6, 6.5, smoothstep(0.2, 0.6, w)), 1.12))));
        s = te * (0.30 + 0.75 * wl) * (0.45 + 0.65 * rz) * (1.0 - zr) + te * exp(-pow((rz - 0.95) / 0.05, 2.0)) * 0.7 + (exp(-abs(d) / 0.012) + 0.25 * exp(-abs(d) / 0.06)) * step(abs(o.x), 0.999) * smoothstep(0.0, 0.1, ot);
        cien = smoothstep(0.0, 0.02, d) * (rz > 1.0 ? 0.55 : 0.30 + 0.62 * zr); zyje = 1.0 - smoothstep(0.88, 1.0, w);
    } else if (rodz == 2) { // fala
        float fa = 0.035 * (szum(vec2(cos(k), sin(k)) * 3.0 + w * 2.0) - 0.5); for (int i = 0; i < 3; i++) { float rr = 0.96 * (1.0 - pow(1.0 - clamp(w * 1.25 - float(i) * 0.13, 0.0, 1.0), 2.4)), d = rr - r + fa, mo = 1.0 - float(i) * 0.28; s += (smoothstep(-0.02, 0.0, d) * exp(-max(d, 0.0) / 0.055) + kreska(d, 0.012) * 0.5) * mo * step(0.02, rr); }
        s *= 0.70 + 0.45 * szum(vec2(cos(k), sin(k)) * 9.0 + r * 6.0); zyje = 1.0 - smoothstep(0.35, 0.95, w);
    } else if (rodz == 3) { // runy
        float p = smoothstep(0.0, 0.30, w), R = 0.35 + 0.60 * (1.0 - pow(1.0 - p, 3.0)), f = k + czas * 0.55; vec2 z = q / R; float rz = length(z);
        float pl = 0.55 + 0.75 * pow(0.5 + 0.5 * cos(k - czas * 2.4), 3.0), my = fbm(vec2(cos(k + rz * 2.2 - czas * 0.5), sin(k + rz * 2.2 - czas * 0.5)) * 2.4 + rz * 3.0 - czas * 0.35);
        s = kreska(rz - 0.965, 0.015) * pl + kreska(rz - 0.735, 0.010) * (1.35 - pl * 0.6) + kreska(rz - 0.45, 0.009) * 0.7;
        float N = 14.0, a = (f + 8.0 * PI) / (2.0 * PI) * N, nr = floor(mod(a, N)); s += kreska(runa(vec2((fract(a) - 0.20) / 0.60, (rz - 0.775) / 0.150), nr + ziarno), 0.13) * (0.40 + 0.85 * pl);
        s += smoothstep(0.42, 0.85, my) * 0.50 * smoothstep(0.10, 0.70, rz) * (1.0 - smoothstep(0.90, 0.97, rz));
        float c2 = cos(-czas * 0.7), s2 = sin(-czas * 0.7); vec2 y = mat2(c2, -s2, s2, c2) * z; float t = 9.0; for (int i = 0; i < 6; i++) { float a0 = float(i) * PI / 3.0, a1 = a0 + 2.0 * PI / 3.0; t = min(t, odc(y, vec2(cos(a0), sin(a0)) * 0.73, vec2(cos(a1), sin(a1)) * 0.73)); }
        s += kreska(t, 0.011) * 0.70 * smoothstep(0.12, 0.45, w); s += 0.12 * (1.0 - smoothstep(0.7, 1.0, rz)) + 0.30 * exp(-rz * rz * 18.0); cien = 0.45 * (1.0 - smoothstep(0.60, 1.0, rz)) * smoothstep(0.0, 0.2, w); zyje = smoothstep(0.0, 0.08, w) * (1.0 - smoothstep(0.70, 1.0, w));
    } else if (rodz == 4) { // rozlam
        float rr = 0.96 * e, od = smoothstep(rr, rr - 0.20, r + 0.18 * (szum(q * 5.0 + ziarno) - 0.5)); vec2 z = pekniecia(q * roz.x * 1.05 + (vec2(szum(q * 6.0), szum(q * 6.0 + 9.0)) - 0.5) * 0.5); float gr = 0.030 * (1.0 - r) * (1.0 - 0.5 * w) + 0.006, zar1 = 1.0 - smoothstep(0.40, 1.05, w + r * 0.25);
        s = (exp(-z.x * z.x / (gr * gr)) * 1.25 + 0.18 * exp(-z.x / (gr * 3.0))) * mix(0.62, 1.0, smoothstep(0.05, 0.40, r)) * od * zar1 + kreska(r - rr, 0.014) * 0.55 * (1.0 - smoothstep(0.0, 0.4, w)); cien = od * smoothstep(gr * 3.6, gr, z.x) * 0.80 * (1.0 - smoothstep(0.7, 1.0, w)); zyje = 1.0;
    } else if (rodz == 5) { // podmuch: luki wiatru
        for (int i = 0; i < 7; i++) { float fi = float(i), l1 = los(vec2(fi, ziarno)), l2 = los(vec2(fi + 9.0, ziarno)), rr = (0.30 + 0.66 * l1) * (0.35 + 0.65 * e), a = mod(k - fi * 0.8976 - l2 * 2.0 - w * (3.5 + 3.0 * l1), 2.0 * PI), dl = (1.1 + 1.6 * l2) * (0.4 + 0.8 * smoothstep(0.0, 0.3, w)), t = a / dl; if (t < 1.0) s += kreska(r - rr - 0.05 * t, 0.007 + 0.016 * sin(PI * t)) * sin(PI * t) * 1.1; }
        zyje = smoothstep(0.0, 0.1, w) * (1.0 - smoothstep(0.5, 1.0, w));
    } else if (rodz == 6) { // kwiat
        for (int i = 0; i < 3; i++) { float N = 6.0, a = k + float(i) * PI / N + w * (1.6 - float(i) * 0.5) + ziarno, ro = (0.96 - float(i) * 0.27) * (1.0 - pow(1.0 - clamp(w * 1.5 - float(i) * 0.08, 0.0, 1.0), 3.0)) + 0.001, ks = pow(abs(cos(a * N * 0.5)), 0.65), br = ro * (0.45 + 0.55 * ks), d = br - r; s += kreska(d, 0.010) * (0.9 - float(i) * 0.15) + smoothstep(0.0, 0.02, d) * 0.22 * smoothstep(br * 0.3, br, r) + 0.35 * kreska(abs(sin(a * N * 0.5)) * r, 0.006) * step(r, br * 0.88) * 0.6; }
    } else if (rodz == 7) { // piksele rowno z klockami
        vec2 z = (floor(l.xz * 16.0 + 0.001) + 0.5) / 16.0; float R = length(z) / roz.x, rr = floor(0.94 * e * roz.x * 16.0) / 16.0 / roz.x, px = 1.0 / 16.0 / roz.x, d = (rr - R) / px; s = d > -0.5 && d < 1.5 ? 1.15 : d >= 1.5 && d < 7.5 ? 0.62 * (1.0 - floor((d - 1.5) / 2.0) / 3.4) * step(0.42, los(floor(z * 16.0) + ziarno)) : 0.0; zyje = ceil((1.0 - w) * 6.0) / 6.0;
    } else if (rodz == 12) { // kaluza cienia: czarna, z zarem na brzegu, w srodku cos sie rusza
        float od = smoothstep(0.0, 0.16, w) * (1.0 - smoothstep(0.80, 1.0, w)), br = 0.90 * od * (0.88 + 0.13 * szum(vec2(cos(k), sin(k)) * 2.6 + czas * 0.7) + 0.05 * szum(vec2(cos(k), sin(k)) * 9.0 - czas)), d = br - r, wi = fbm(q * 3.0 + vec2(cos(r * 5.0 - czas), sin(r * 5.0 - czas)) * 0.6);
        cien = smoothstep(0.0, 0.05, d) * 1.05; s = (exp(-abs(d) / 0.020) * 1.15 + 0.30 * exp(-max(-d, 0.0) / 0.07)) * step(0.02, od) + smoothstep(0.62, 0.85, wi) * 0.35 * smoothstep(0.05, 0.3, d); zyje = 1.0;
    } else if (rodz == 13) { // szczeliny, z ktorych wychodza korzenie
        float e2 = smoothstep(0.0, 0.18, w) * (1.0 - smoothstep(0.86, 1.0, w)); for (int i = 0; i < 3; i++) { float a = float(i) * 2.0944 + ziarno * 0.1; vec2 z = vec2(cos(a) * q.x + sin(a) * q.y, -sin(a) * q.x + cos(a) * q.y); float y = z.y + 0.10 * (szum(vec2(z.x * 6.0 + float(i) * 9.0, ziarno)) - 0.5) + 0.05 * (szum(vec2(z.x * 17.0, float(i))) - 0.5), g = 0.050 * (1.0 - z.x / 0.98) * e2; float st = step(0.0, z.x) * step(z.x, 0.97 * e2); cien = max(cien, st * smoothstep(g + 0.030, g, abs(y))); s += st * (exp(-abs(abs(y) - g) / 0.012) * 0.9 + 0.35 * exp(-abs(y) / 0.06)); }
        cien *= 1.1; zyje = 1.0;
    } else if (rodz >= 9) { // znak energii wypalony w ziemi za biegnacym
        float d = znakEnergii(rodz - 9, o * vec2(1.0, -1.0) * 1.15, 1.0), wyp = szum(o * 6.0 + ziarno) * 0.6 + szum(o * 15.0) * 0.4, th = mix(-0.2, 1.1, smoothstep(0.25, 1.0, w)), zy = smoothstep(th - 0.03, th + 0.08, wyp);
        s = (exp(-abs(d) / 0.022) * 0.95 + smoothstep(0.012, -0.012, d) * mix(0.62, 0.26, smoothstep(0.0, 0.35, w)) * (0.30 + 1.25 * smoothstep(0.30, 0.75, fbm(o * 7.0 + vec2(0.0, czas * 0.6)))) + 0.22 * exp(-max(d, 0.0) / 0.10)) * zy; cien = 0.62 * smoothstep(0.03, -0.02, d) * zy; zyje = 1.0;
    } else { // cel: krag pod przeciwnikiem, kreci sie i pulsuje
        float f = k + czas * 1.6 * (par * 2.0), a = mod(f, 2.0 * PI / 3.0) / (2.0 * PI / 3.0), pu = 0.03 * sin(czas * 5.0); s = kreska(r - 0.86 - pu, 0.020) * smoothstep(0.06, 0.10, a) * (1.0 - smoothstep(0.80, 0.86, a)) + kreska(r - 0.70 + pu, 0.008) * 0.55; float b = abs(mod(-k + czas * 1.1, PI / 2.0) - PI / 4.0) * r; s += (1.0 - smoothstep(0.0, 0.02, b - (r - 0.42) * 0.32)) * step(0.42, r) * (1.0 - smoothstep(0.58, 0.60, r)) * 0.95; s += 0.13 * (1.0 - smoothstep(0.2, 1.0, r)); zyje = 1.0 - smoothstep(0.7, 1.0, w);
    }
    float plasko = smoothstep(0.30, 0.75, abs(n.y)), wys = 1.0 - smoothstep(0.55, 1.0, abs(l.y) / roz.y);
    s *= zyje * wys * mix(0.16 * exp(-abs(l.y) * 1.6), 1.0, plasko) * (1.0 - smoothstep(0.985, 1.0, r)) * kol.a;
    cien *= zyje * wys * plasko * kol.a;
    vec4 x = swiec(zar(s * 1.1), s, 0.60);
    x = vec4(vec3(0.045, 0.036, 0.024) * cien * (1.0 - x.a) + x.rgb, x.a + cien * (1.0 - x.a)) * ColorModulator.a;
    if (x.a + x.r + x.g + x.b < 0.004) discard;
    fragColor = x;
}
#endif
