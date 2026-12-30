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

// Aury z pikseli: wszystko liczy sie na siatce szesnastu pikseli na kratke, a kolory maja szesc odcieni, jak w teksturach gry.
const float PI = 3.14159265;
#define czas ModelOffset.x

float los(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
// szum, ktory w poziomie zawija sie co ok kratek, wiec pierscien nie ma szwu
float szum(vec2 p, float ok) {
    vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    float a = mod(i.x, ok), b = mod(i.x + 1.0, ok), c = mod(i.y, 389.0), d = mod(i.y + 1.0, 389.0);
    return mix(mix(los(vec2(a, c)), los(vec2(b, c)), f.x), mix(los(vec2(a, d)), los(vec2(b, d)), f.x), f.y);
}
float krata(vec2 p) { // przejscia z kropek zamiast mgly
    ivec2 i = ivec2(mod(p, 4.0)); const int M[16] = int[16](0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5);
    return (float(M[i.x + i.y * 4]) + 0.5) / 16.0;
}
vec3 ton(float t) {
    if (t > 5.5) return mix(vec3(0.045, 0.040, 0.046), vec3(0.42, 0.39, 0.40), (floor(t + 0.001) - 6.0) / 3.0);
    vec3 a = kol2, b = kol.rgb; t = floor(clamp(t, 0.0, 5.0) + 0.001);
    return t < 0.5 ? a * a * 0.45 : t < 1.5 ? a * 0.78 : t < 2.5 ? mix(a, b, 0.42) : t < 3.5 ? b : t < 4.5 ? mix(b, vec3(1.0, 0.98, 0.90), 0.50) : vec3(1.0, 0.99, 0.95);
}
vec4 daj(vec3 c, float a, float kryje) { return vec4(c * a, a * kryje); }

#ifndef DEKAL
// uv w pikselach; sciany: wiek to wysokosc / 64, par to obwod / 512
// jezyki: kazdy ma wlasna wysokosc, faluje i zweza sie ku gorze
float jezyki(vec2 p, float H, float N, float K, float t, float s, float moc, float fala) {
    float h = (p.y + 0.5) / H, q = p.x / N * K, x = q + s * 0.37 + (szum(vec2(q + s, p.y / 9.0 - t * 2.4 + s), K) - 0.5) * fala * smoothstep(0.0, 0.5, h);
    float i = floor(x), f = abs(x - i - 0.5) * 2.0, w = los(vec2(mod(i, K), s));
    return moc * (0.13 + (0.42 + 0.58 * szum(vec2(w * 91.0 + s, t * (0.9 + 1.1 * w)), 389.0)) * 0.87 * (1.0 - pow(f, 1.5))) - h;
}
vec4 ogien(vec2 p, float H, float N, float moc) {
    float t = floor(czas * 20.0) / 20.0, h = (p.y + 0.5) / H, K = max(4.0, floor(N / 10.0)), M = floor(N / 3.0);
    float d = szum(vec2(p.x / N * M, (p.y - floor(t * 30.0)) / 4.5 + ziarno), M);
    float z = max(jezyki(p, H, N, K, t * 1.6, ziarno, moc, 1.5), jezyki(p, H, N, floor(K * 1.7), t * 2.1, ziarno + 31.0, moc * 0.72, 1.2)) + (d - 0.5) * 0.16 * moc;
    if (z < 0.0) { if (z > -0.26 * moc && d > 0.83 && h > 0.10) return daj(ton(2.0), 1.0, 0.9); discard; }
    if (p.y < 3.0 && d < 0.62 - p.y * 0.16) discard;
    float c = z < 1.3 / H ? 1.0 : z < 3.2 / H ? 2.0 : 2.75 + z * 3.0 + (d - 0.5) * 2.6 - h * 0.7;
    return daj(ton(min(c, 4.9)), 1.0, 0.92);
}
vec4 dym(vec2 p, float H, float N, float moc) {
    float t = floor(czas * 14.0) / 14.0, h = (p.y + 0.5) / H, K = max(4.0, floor(N / 13.0)), M = floor(N / 4.0);
    float d = szum(vec2(p.x / N * M, (p.y - floor(t * 11.0)) / 5.0 + ziarno), M);
    float z = max(jezyki(p, H, N, K, t * 0.75, ziarno, moc, 1.9), jezyki(p, H, N, floor(K * 1.6), t * 0.95, ziarno + 31.0, moc * 0.75, 1.6)) + (d - 0.5) * 0.30 * moc;
    if (z < 0.0) { if (z > -0.24 * moc && d > 0.80 && h > 0.08) return daj(ton(0.0), 1.0, 1.0); discard; }
    if (p.y < 2.0 && d < 0.50 - p.y * 0.12) discard;
    if (z < 1.2 / H) return daj(ton(1.0), 1.0, 1.0);
    if (z < 2.4 / H) return daj(ton(0.0), 1.0, 1.0);
    return daj(mix(vec3(0.020, 0.016, 0.028), kol2 * 0.22 + vec3(0.02, 0.015, 0.035), floor(d * 3.4) / 3.0), 0.97, 1.0);
}
// wielki cien za plecami: brzeg faluje jak dym
vec4 duch(vec2 p) {
    float t = floor(czas * 12.0) / 12.0; p.x += floor(1.6 * sin(p.y * 0.17 - t * 2.1) * smoothstep(60.0, 8.0, p.y) + 1.4 * sin(p.y * 0.31 + t * 1.4) + 0.5);
    if (p.x < 0.0 || p.y < 0.0 || p.x > 63.0 || p.y > 63.0) discard;
    float g = texelFetch(Sampler0, ivec2(p) + ivec2(0, 128), 0).r, d = szum(vec2(p.x / 4.0 + 7.0, (p.y + floor(t * 13.0)) / 4.5), 389.0) * 0.65 + szum(vec2(p.x / 2.0, (p.y + floor(t * 19.0)) / 2.5), 389.0) * 0.35;
    float z = g - 0.5 + (d - 0.5) * (0.16 + 0.55 * smoothstep(34.0, 60.0, p.y)), wid = kol.a;
    if (z < 0.0) { if (z > -0.10 && d > 0.74) return daj(ton(0.0), wid, 1.0); discard; }
    if (z < 0.055) return daj(ton(p.y < 40.0 ? 1.0 : 0.0), wid, 1.0);
    if (z < 0.10) return daj(ton(0.0), wid, 1.0);
    return daj(mix(vec3(0.018, 0.014, 0.026), kol2 * 0.20 + vec3(0.02, 0.012, 0.03), floor(d * 3.2) / 3.0), wid * 0.97, 1.0);
}
// wstegi: uv.x wzdluz, uv.y w poprzek w pikselach, wiek 0 na poczatku, par to pol szerokosci / 32
vec4 ogon(vec2 p, float sz) {
    float t = floor(czas * 20.0) / 20.0, d = abs(p.y + 0.5) / max(sz, 0.5);
    float n = szum(vec2((p.x - floor(t * 30.0)) / 7.0 + ziarno, p.y / 3.0), 4096.0) * 0.6 + szum(vec2((p.x - floor(t * 44.0)) / 3.0, p.y / 2.0 + 9.0), 4096.0) * 0.4;
    float z = 1.02 - d * 0.90 - wiek * 0.62 + (n - 0.5) * (0.5 + 1.1 * wiek);
    if (z < 0.0) discard;
    return daj(ton(z < 0.10 ? 1.0 : z < 0.24 ? 2.0 : z * 2.2 + 2.3), 1.0, 0.90);
}
vec4 macka(vec2 p, float sz) {
    float d = (p.y + 0.5) / max(sz, 0.5), a = abs(d);
    if (a > 1.0) discard;
    float r = 1.2 / max(sz, 0.5);
    if (d > 1.0 - r) return daj(ton(wiek > 0.86 ? 3.0 : 1.0), 1.0, 1.0);
    if (d < -1.0 + r) return daj(ton(0.0), 1.0, 1.0);
    return daj(mix(vec3(0.020, 0.016, 0.028), kol2 * 0.30 + vec3(0.02, 0.015, 0.035), floor(clamp(1.3 + d * 1.5 + (los(floor(p / 2.0) + ziarno) - 0.5), 0.0, 3.0)) / 3.0), 1.0, 1.0);
}
float znak(float nr, vec2 q) { // znak z obrazka: jasnosc 0..5 albo -1
    if (q.x < 0.0 || q.y < 0.0 || q.x > 15.0 || q.y > 15.0) return -1.0;
    vec4 x = texelFetch(Sampler0, ivec2(mod(nr, 8.0) * 16.0 + q.x, floor(nr / 8.0) * 16.0 + q.y), 0);
    return x.a < 0.5 ? -1.0 : floor(x.r * 12.75 + 0.5);
}
vec4 pas(vec2 p, float H, float N) { // obrecz z runami
    float pu = 0.5 + 0.5 * cos((p.x / N) * 4.0 * PI - czas * 3.2 + ziarno), k = floor(p.x / 9.0);
    if (p.y < 1.0 || p.y >= H - 1.0) return daj(ton(3.0 + 1.6 * pu), 1.0, 0.95);
    float z = znak(floor(los(vec2(k, ziarno + 3.0)) * 16.0), vec2(mod(p.x, 9.0) - 1.0, H - 2.0 - p.y));
    float mig = los(vec2(k, floor(czas * 6.0) + ziarno)) > 0.95 ? 1.5 : 0.0;
    if (z >= 0.0) return daj(ton(2.6 + 2.3 * pu + mig), 1.0, 0.95);
    return daj(ton(1.0), 0.10 + 0.10 * pu, 0.6);
}
vec4 wiatr(vec2 p, float sz) {
    float d = abs(p.y + 0.5), a = sin(PI * wiek) * step(0.22, los(vec2(floor((p.x - floor(czas * 18.0)) / 6.0), floor(p.y) + ziarno)));
    if (abs(uv.y) > 0.5 || a < 0.12) discard;
    return daj(ton(3.0), floor(a * 5.0) / 5.0 * 0.75 * kol.a, 0.7);
}
vec4 piorun(vec2 p, float sz) {
    float d = abs(floor(uv.y * 2.0) * 0.5 + 0.25), g = sz > 4.0 ? 0.5 : 0.0;
    if (d < 0.5 + g) return daj(vec3(1.0), 1.0, 1.0);
    if (d < 1.0 + g) return daj(ton(3.0), 1.0, 0.95);
    return daj(ton(2.0), 0.55 * pow(max(0.0, 1.0 - (d - 1.0 - g) / max(sz - 1.0 - g, 0.5)), 2.2), 0.0);
}
vec4 snop(vec2 p, float H, float sz) { // slup swiatla
    float h = (p.y + 0.5) / H, d = abs(p.x + 0.5 - sz) / sz, a = pow(1.0 - h, 1.3) * (1.0 - d * 0.55) * (0.65 + 0.35 * los(vec2(p.x, ziarno)));
    float bl = step(0.90, los(vec2(p.x + ziarno, floor((p.y - floor(czas * 26.0)) / 3.0))));
    if (a + bl * 0.25 * (1.0 - h) < krata(p) * 0.9) discard;
    return daj(ton(2.4 + 1.6 * (1.0 - d) + bl * 2.0), 0.70, 0.35);
}

void main() {
    vec4 x; vec2 p = floor(uv);
    if (rodz == 0) x = ogien(p, wiek * 64.0, par * 512.0, kol.a);
    else if (rodz == 1) x = ogon(p, par * 32.0);
    else if (rodz == 2) x = dym(p, wiek * 64.0, par * 512.0, kol.a);
    else if (rodz == 3) x = macka(p, par * 32.0);
    else if (rodz == 4) x = pas(p, wiek * 64.0, par * 512.0);
    else if (rodz == 5) { // obrazek; wiek przesuwa odcien, par to ile go widac
        float z = znak(mod(ziarno, 64.0), vec2(p.x, 15.0 - p.y)); if (z < 0.0) discard;
        x = daj(ton(z > 5.5 ? z + floor((wiek - 0.5) * 8.0 + 0.5) : clamp(z + floor((wiek - 0.5) * 8.0 + 0.5), 0.0, 5.0)), floor(par * 5.0 + 0.6) / 5.0, 1.0);
    } else if (rodz == 6) { // piksel
        x = daj(ton(wiek * 10.0), par, 0.85);
    } else if (rodz == 7) x = wiatr(p, par * 32.0);
    else if (rodz == 8) x = piorun(p, par * 32.0);
    else if (rodz == 9) x = snop(p, wiek * 64.0, par * 32.0);
    else if (rodz == 11) x = duch(p);
    else { // poswiata za postacia
        float R = par * 64.0; vec2 q = (floor(uv * R) + 0.5) / R; float r = length(q); if (r > 1.0) discard;
        float a = pow(1.0 - r, 2.0); a = floor(a * 14.0 + krata(floor(uv * R))) / 14.0; x = daj(mix(kol2, kol.rgb, a), a * kol.a, 0.0);
    }
    x.rgb *= ColorModulator.a;
    fragColor = x;
}
#else
float znak(float nr, vec2 q) {
    if (q.x < 0.0 || q.y < 0.0 || q.x > 6.0 || q.y > 6.0) return -1.0;
    // na ziemi Sampler0 to glebia, wiec runa liczy sie sama: symetryczna siatka
    q = floor(q); q.x = abs(q.x - 3.0); return q.x < 0.5 ? 3.0 : los(vec2(q.x + nr * 7.0, floor(q.y / 1.5) + nr * 13.0)) > 0.56 ? 3.0 : -1.0;
}
vec2 pekniecia(vec2 p) {
    vec2 n = floor(p), f = fract(p), mg, mr; float md = 8.0;
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) { vec2 g = vec2(i, j), r = g + vec2(los(n + g + ziarno), los(n + g + ziarno + 57.0)) - f; float d = dot(r, r); if (d < md) { md = d; mr = r; mg = g; } }
    md = 8.0;
    for (int j = -2; j <= 2; j++) for (int i = -2; i <= 2; i++) { vec2 g = mg + vec2(i, j), r = g + vec2(los(n + g + ziarno), los(n + g + ziarno + 57.0)) - f; if (dot(mr - r, mr - r) > 0.00001) md = min(md, dot(0.5 * (mr + r), normalize(r - mr))); }
    return vec2(md, los(n + mg));
}
float odc(vec2 p, vec2 a, vec2 b) { vec2 d = b - a, q = p - a; return length(q - d * clamp(dot(q, d) / dot(d, d), 0.0, 1.0)); }

void main() {
    float g = texelFetch(Sampler0, ivec2(gl_FragCoord.xy), 0).r;
    vec4 h = odwrotna * vec4(vec3(gl_FragCoord.xy / vec2(textureSize(Sampler0, 0)), g) * 2.0 - 1.0, 1.0);
    vec3 m = h.xyz / h.w, n = normalize(cross(dFdx(m), dFdy(m))), l = m - srodek;
    float PX = 16.0 / max(par * 4.0, 0.1), R = floor(roz.x * PX);
    vec2 i = floor(l.xz * PX + 0.001), q = i + 0.5;
    float r = length(q), u = r / R, k = atan(q.y, q.x), kr = krata(i), a = 0.0, cien = 0.0, sw = 0.0, tt = 3.0, t = floor(czas * 20.0) / 20.0;
    if (g >= 1.0 || u > 1.0 || abs(l.y) > roz.y) discard;
    float mig = 0.90 + 0.10 * sin(czas * 9.0) * sin(czas * 5.3);
    if (rodz == 0 || rodz == 3) { // wypalona ziemia z zarem w peknieciach
        float w = u + 0.10 * (szum(q / 5.0 + ziarno, 4096.0) - 0.5); vec2 z = pekniecia(q / 7.5);
        cien = smoothstep(0.80, 0.30, w) * 0.72; if (cien < kr * 0.55) cien = 0.0;
        float zar = 0.55 + 0.45 * sin(czas * 2.6 + z.y * 20.0) ;
        if (z.x < 0.085 && w < 0.72 && kr < 1.25 - w) { a = 1.0; tt = z.x < 0.045 ? 3.4 + zar * 1.5 - w * 2.0 : 1.0 + zar; }
        if (rodz == 3) { float sp = fract((k / PI + 1.0) * 2.5 + u * 1.9 - czas * 0.45); if (sp < 0.16 && u > 0.22 && u < 0.92 && kr < 1.1 - u * 0.75) { a = 1.0; tt = sp < 0.06 ? 4.0 : 2.0; } }
        sw = 0.85 * pow(max(0.0, 1.0 - u), 1.35) * mig;
    } else if (rodz == 1) { // czarna kaluza
        float br = 0.74 + 0.12 * (szum(vec2((k / PI + 1.0) * 5.0, t * 0.9), 10.0) - 0.5) * 2.0 + 0.03 * sin(k * 9.0 + czas * 2.0), d = (br - u) * R;
        if (d > 0.0) { cien = 0.97; float wi = szum(vec2((k / PI + 1.0) * 6.0 + floor(t * 4.0) / 4.0 + u * 9.0, u * 8.0 - t), 12.0); if (d < 1.2) { a = 1.0; tt = 4.0; } else if (d < 2.3) { a = 1.0; tt = 1.0; } else if (wi > 0.80) { a = 1.0; tt = wi > 0.90 ? 1.0 : 0.0; } }
        else sw = 0.55 * pow(max(0.0, 1.0 - (u - br) / (1.0 - br + 0.001)), 2.0);
    } else if (rodz == 2) { // krag z run
        float pu = 0.5 + 0.5 * cos(k * 2.0 - czas * 3.0), o = k + czas * 0.45; cien = u < 0.93 ? 0.34 : 0.0;
        if (abs(r - R * 0.96) < 1.0 || abs(r - R * 0.70) < 0.5) { a = 1.0; tt = 3.0 + 1.6 * pu; }
        float N = 14.0, f = fract((o + 8.0 * PI) / (2.0 * PI) * N), nr = floor(mod((o + 8.0 * PI) / (2.0 * PI) * N, N)), sz = R * 0.825 * 2.0 * PI / N;
        if (znak(nr + 2.0, vec2((f - 0.5) * sz + 3.5, (r - R * 0.825) + 3.5)) > 0.0) { a = 1.0; tt = 3.4 + 1.5 * pu; }
        float c = cos(-czas * 0.6), s = sin(-czas * 0.6); vec2 y = mat2(c, -s, s, c) * q / (R * 0.69); float d = 9.0;
        for (int j = 0; j < 6; j++) { float a0 = float(j) * PI / 3.0, a1 = a0 + 2.0 * PI / 3.0; d = min(d, odc(y, vec2(cos(a0), sin(a0)), vec2(cos(a1), sin(a1)))); }
        if (d * R * 0.69 < 0.52) { a = 1.0; tt = 2.0; }
        sw = (0.26 + 0.34 * exp(-u * u * 7.0)) * (1.0 - smoothstep(0.90, 1.0, u)) * mig;
    } else if (rodz == 4) { // wir z platkow
        float sp = fract((k / PI + 1.0) * 1.5 - log(max(u, 0.02)) * 0.9 - czas * 0.32), l1 = los(floor(q / vec2(2.0, 1.0)));
        if (sp < 0.30 && u > 0.12 && l1 > 0.52 + u * 0.30) { a = 1.0; tt = 1.0 + floor(l1 * 2.9); }
        if (los(floor(q / vec2(1.0, 2.0)) + 71.0) > 0.970 && u < 0.95) { a = 1.0; tt = 2.0; }
        sw = 0.46 * pow(max(0.0, 1.0 - u), 1.2);
    } else { // burza: prad chodzi po ziemi
        float kl = floor(czas * 11.0); vec2 z = pekniecia(q / 8.0 + vec2(los(vec2(kl, 2.0)), los(vec2(kl, 7.0))) * 9.0);
        float bl = los(vec2(floor(k * 3.0), kl)); cien = u < 0.8 ? 0.45 * step(kr, 1.15 - u) : 0.0;
        if (z.x < 0.060 && bl > 0.45 && u < 0.90) { a = 1.0; tt = z.x < 0.030 ? 5.0 : 3.0; }
        sw = (0.32 + 0.55 * step(0.72, los(vec2(floor(czas * 14.0), 3.0)))) * pow(max(0.0, 1.0 - u), 1.3);
    }
    float plasko = smoothstep(0.30, 0.75, abs(n.y)), wys = 1.0 - smoothstep(0.45, 1.0, abs(l.y) / roz.y);
    sw = floor(sw * 16.0 + kr) / 16.0;
    a *= plasko * wys * kol.a; cien *= plasko * wys * kol.a; sw *= wys * mix(0.55, 1.0, plasko) * kol.a;
    vec4 x = daj(mix(kol2, kol.rgb, 0.45), sw * 0.62, 0.0);
    x = vec4(vec3(0.030, 0.024, 0.032) * cien + x.rgb, cien);
    x = mix(x, vec4(ton(tt), 1.0), a);
    x.rgb *= ColorModulator.a;
    if (x.a + x.r + x.g + x.b < 0.004) discard;
    fragColor = x;
}
#endif
