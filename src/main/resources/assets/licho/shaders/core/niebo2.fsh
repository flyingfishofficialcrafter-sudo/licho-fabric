#version 330

#moj_import <minecraft:dynamictransforms.glsl>

// Sklada niebo na zywo: gwiazdy i tarcze liczone w pelnej ostrosci, a na nich chmury i powietrze z atlasu.
uniform sampler2D Sampler0; // starszy obraz chmur
uniform sampler2D Sampler1; // nowszy obraz chmur
uniform sampler2D Sampler2; // Droga Mleczna albo wlasny obraz nieba: mglawica, galaktyka, planeta
uniform sampler2D Sampler3; // ksiezyc i Saturn

in vec3 kier;
out vec4 fragColor;

#define czas ModelOffset.x
#define DAL ModelOffset.y
#define WYS_CHMUR ModelOffset.z
#define PRZES0 TextureMat[0].xy
#define PRZES1 TextureMat[0].zw
#define MIESZ TextureMat[1].x
#define ODSLONA TextureMat[1].y
#define KONTRAST TextureMat[1].z
#define NASYC TextureMat[1].w
#define CEL TextureMat[2].xyz
#define ROZMIAR TextureMat[2].w
#define BLYSK_K TextureMat[3].xyz
#define BLYSK TextureMat[3].w

const float PI = 3.14159265;
#ifdef DOBA // zywa doba: slonce, ksiezyc i gwiazdy w jednym, a wschodza same
#define NOCA (1.0 - smoothstep(-0.26, -0.06, CEL.y))
#define GWIAZDY (0.95 * NOCA)
#define DROGA (0.60 * NOCA)
#define KSIEZYC
#define SLONCE
#define BURZA
#undef FAZA
#define FAZA (fract(ROZMIAR) * 2.0 * PI)
#endif
float los(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float los3(vec3 p) { p = fract(p * 0.1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }
float szum(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(los(i), los(i + vec2(1, 0)), f.x), mix(los(i + vec2(0, 1)), los(i + vec2(1, 1)), f.x), f.y); }
float fbm(vec2 p) { return szum(p) * 0.52 + szum(p * 2.03 + 7.1) * 0.27 + szum(p * 4.1 + 3.7) * 0.14 + szum(p * 8.3 + 1.3) * 0.07; }

vec4 kostka(sampler2D t, vec3 d) {
    vec3 a = abs(d); float s, m; vec2 f;
    if (a.y >= a.x && a.y >= a.z) { m = a.y; if (d.y < 0.0) { s = 0.0; f = vec2(d.x, d.z); } else { s = 3.0; f = vec2(d.x, -d.z); } }
    else if (a.z >= a.x) { m = a.z; if (d.z < 0.0) { s = 1.0; f = vec2(d.x, -d.y); } else { s = 2.0; f = vec2(d.x, d.y); } }
    else { m = a.x; if (d.x > 0.0) { s = 4.0; f = vec2(d.y, d.z); } else { s = 5.0; f = vec2(-d.y, d.z); } }
    f = f / m * 0.5 + 0.5; vec2 r = vec2(textureSize(t, 0)) / vec2(3.0, 2.0); f = clamp(f, 0.5 / r, 1.0 - 0.5 / r);
    return textureLod(t, (vec2(mod(s, 3.0), floor(s / 3.0)) + f) / vec2(3.0, 2.0), 0.0);
}
// chmury plyna miedzy jednym a drugim przeliczeniem, bo kierunek przesuwa sie razem z wiatrem
vec4 chmury(sampler2D t, vec3 d, vec2 p) { d.y = max(d.y, -0.004); if (d.y > 0.02) { vec3 q = d / max(d.y, 0.05) * WYS_CHMUR; q.xz += p; d = normalize(mix(d, normalize(q), smoothstep(0.02, 0.12, d.y))); } return kostka(t, d); }

float tarcza(float r, float k) { k = clamp(k, 1e-4, 0.5); return 1.0 - smoothstep(1.0 - k, 1.0 + k, r); }

#ifdef GWIAZDY
vec3 gwiazdy(vec3 d) {
    vec3 a = abs(d); vec2 u; float s; if (a.y >= a.x && a.y >= a.z) { u = d.xz / a.y; s = d.y > 0.0 ? 1.0 : 2.0; } else if (a.x >= a.z) { u = d.yz / a.x; s = d.x > 0.0 ? 3.0 : 4.0; } else { u = d.xy / a.z; s = d.z > 0.0 ? 5.0 : 6.0; }
    vec3 o = vec3(0.0); float px = length(fwidth(d)) * 0.62;
    for (int k = 0; k < 3; k++) {
        float N = k == 0 ? 9.0 : k == 1 ? 26.0 : 72.0; vec2 g = u * N, i = floor(g); float l = los3(vec3(i + 60.0, s + float(k) * 9.0)); if (l > (k == 0 ? 0.30 : k == 1 ? 0.42 : 0.55)) continue;
        vec2 c = (i + 0.22 + 0.56 * vec2(los3(vec3(i + 17.0, s + 3.0)), los3(vec3(i + 41.0, s + 5.0)))) / N; vec3 gd = normalize(s < 2.5 ? vec3(c.x, s < 1.5 ? 1.0 : -1.0, c.y) : s < 4.5 ? vec3(s < 3.5 ? 1.0 : -1.0, c.x, c.y) : vec3(c.x, c.y, s < 5.5 ? 1.0 : -1.0)); float r = length(d - gd), wj = los3(vec3(i + 90.0, s + float(k)));
        float jas = k == 0 ? 0.45 + 0.75 * pow(wj, 3.0) : k == 1 ? 0.10 + 0.55 * pow(wj, 5.0) : 0.04 + 0.26 * pow(wj, 4.0), g1 = max(px, 0.0007 + 0.0009 * jas);
        float mig = 1.0 - (0.08 + 0.42 * (1.0 - smoothstep(0.05, 0.6, d.y))) * (0.5 + 0.5 * sin(czas * (3.0 + l * 30.0) + l * 700.0)); float t = los3(vec3(i + 7.0, s + 11.0)); vec3 b = t < 0.22 ? vec3(1.0, 0.76, 0.56) : t < 0.55 ? vec3(1.0, 0.96, 0.90) : vec3(0.70, 0.82, 1.0);
        o += b * jas * mig * min(1.0, 0.0012 / px + 0.30) * (exp(-r * r / (g1 * g1)) * 1.3 + (k == 0 ? 0.20 * jas * exp(-r / 0.0045) : 0.0));
    }
    return o * smoothstep(0.0, 0.16, d.y);
}
#endif

#ifdef TON
// swiatlo zalamane w wodzie: jasna siatka, ktora plynie i zmienia oczka
float siatka(vec2 p, float t) {
    vec2 i = p; float c = 0.0;
    for (int n = 0; n < 4; n++) { float k = t * (1.0 - 3.5 / float(n + 1)); i = p + vec2(cos(k - i.x) + sin(k + i.y), sin(k - i.y) + cos(k + i.x)); c += 1.0 / length(vec2(p.x / (sin(i.x + k) * 200.0), p.y / (cos(i.y + k) * 200.0))); }
    return pow(abs(1.17 - pow(c / 4.0, 1.4)), 8.0);
}
#endif

void main() {
    vec3 d = normalize(kier), f = normalize(CEL), os0 = vec3(0.0, 1.0, 0.0); float rozm = ROZMIAR;
#ifdef DOBA
    bool noca = CEL.y < -0.025; f = noca ? -f : f; rozm = floor(ROZMIAR) * 0.01 * (noca ? 0.052 : 0.022); os0 = vec3(0.0, 0.0, 1.0);
#endif
    vec3 r = normalize(cross(os0, f)), g = cross(f, r); float c = dot(d, f);
    vec2 q = vec2(dot(d, r), dot(d, g)) / max(c, 1e-3) / rozm; float R = c > 0.0 ? length(q) : 99.0;
#ifdef BEZ_CHMUR
    vec4 ch = vec4(0.0, 0.0, 0.0, 1.0);
#else
    vec4 ch = mix(chmury(Sampler0, d, PRZES0), chmury(Sampler1, d, PRZES1), MIESZ);
#endif
#ifdef KRWAWY // chmury odslaniaja ksiezyc i oko
    ch = mix(ch, vec4(0.0, 0.0, 0.0, 1.0), 0.85 * (1.0 - smoothstep(1.1, 3.2, R)));
#endif
#ifdef OKO
    ch = mix(ch, vec4(0.0, 0.0, 0.0, 1.0), 0.94 * (1.0 - smoothstep(1.7, 3.4, R)));
#endif
    vec3 t = vec3(0.0); float zas = 1.0;
#ifdef DROGA
    vec3 dm = kostka(Sampler2, d).rgb; float jd = dot(dm, vec3(0.33)); dm *= (0.35 + jd) * DROGA; t += dm * (0.62 / (0.62 + dot(dm, vec3(0.33)))) * smoothstep(-0.02, 0.22, d.y); // jasne srodki nie wypalaja sie do bieli
#endif
#ifdef MGLAWICA // obloki gazu, ktore powoli jasnieja i przygasaja
    t += kostka(Sampler2, d).rgb * MGLAWICA * (0.92 + 0.16 * fbm(vec2(atan(d.x, d.z) * 3.0, d.y * 5.0) + czas * 0.02)) * smoothstep(-0.03, 0.12, d.y);
#endif
#ifdef GWIAZDY
    t += gwiazdy(d) * GWIAZDY;
    if (BLYSK > 1.0) { // spadajaca gwiazda
        float nr = floor(BLYSK), u = fract(BLYSK), k0 = los(vec2(nr, 1.0)) * 6.283, h0 = 0.42 + 0.45 * los(vec2(nr, 2.0)), dk = (los(vec2(nr, 3.0)) > 0.5 ? 1.0 : -1.0) * (0.35 + 0.35 * los(vec2(nr, 4.0)));
        vec3 a0 = normalize(vec3(sin(k0), h0, cos(k0))), b0 = normalize(vec3(sin(k0 + dk), h0 - 0.26, cos(k0 + dk))), gl = normalize(mix(a0, b0, 1.0 - (1.0 - u) * (1.0 - u))), sm = normalize(a0 - b0), w = d - gl; float wz = dot(w, sm), pp = length(w - sm * wz), ax = max(length(fwidth(d)) * 0.7, 0.0010);
        float og = wz > 0.0 ? exp(-wz * 13.0) : exp(wz * wz * -2.0e5); t += vec3(0.86, 0.93, 1.0) * og * (exp(-pp * pp / (ax * ax)) * 1.3 + 0.16 * exp(-pp / 0.006)) * sin(PI * min(1.0, u * 1.02)) * GWIAZDY;
    }
#endif
#ifdef KSIEZYC
#ifdef DOBA
    if (noca)
#endif
    { float kr = fwidth(R); vec3 k = texture(Sampler3, vec2(q.x, -q.y) * 0.25 * 0.994 + 0.25).rgb; float zz = sqrt(max(0.0, 1.0 - R * R)), os = smoothstep(-0.06, 0.16, dot(vec3(q, zz), vec3(sin(FAZA), 0.12 * sin(FAZA), cos(FAZA))));
    float wid = 1.0;
#ifdef DOBA
    wid = 1.0 - smoothstep(-0.16, -0.025, CEL.y); os0 = vec3(0.0); // nowy ksiezyc nie ma poswiaty
    wid *= 0.25 + 0.75 * (0.5 + 0.5 * cos(FAZA)); k *= 1.0 - smoothstep(-0.10, -0.025, CEL.y);
#endif
#ifdef KRWAWY // ksiezyc w cieniu Ziemi: miedziany, z jasniejszym brzegiem, skad wraca swiatlo
    float br = smoothstep(-1.05, 1.15, dot(q, vec2(0.62, 0.78))), jk = dot(k, vec3(0.33)); k = mix(vec3(0.34, 0.030, 0.014), vec3(1.25, 0.40, 0.15), br * br) * (0.18 + 1.10 * jk) + vec3(0.55, 0.62, 0.60) * jk * smoothstep(0.93, 1.0, br) * 0.7; os = 0.62 + 0.38 * pow(zz, 0.45);
#define POSWIATA vec3(1.0, 0.24, 0.10)
#else
#define POSWIATA vec3(0.62, 0.74, 1.0)
#endif
    zas = 1.0 - tarcza(R, kr); t = t * zas + k * (os * 1.12 + 0.018) * (1.0 - zas); t += wid * POSWIATA * (0.20 * exp(-max(0.0, R - 1.0) * 1.1) + 0.10 * exp(-max(0.0, R - 1.0) * 0.32)) * zas; }
#endif
#ifdef SLONCE
#ifdef DOBA
    if (!noca)
#endif
    t += vec3(1.0, 0.96, 0.88) * (tarcza(R, 0.06) * 3.0 + 0.55 * exp(-max(0.0, R - 1.0) * 1.3));
#endif
#ifdef ZACMIENIE
    if (R < 14.0) { // zacmienie: czarna tarcza, korona z promieniami wzdluz pola magnetycznego i rozowe wybuchy na brzegu
        float a = atan(q.y, q.x), e = max(R - 1.0, 0.0), kr = fwidth(R); vec2 kk = vec2(cos(a), sin(a)); float fa = 0.18 * sin(a * 3.0 + 0.6) + 0.10 * sin(a * 7.0), sm = fbm(kk * 5.5 + vec2(e * 0.30 + fa, 3.0)), wl = szum(vec2(a * 34.0 + fa * 8.0, e * 1.2 + 4.0)) * 0.55 + szum(vec2(a * 78.0 + sm * 5.0, e * 2.0)) * 0.45, rown = pow(abs(cos(a - 0.35)), 2.0), dl = mix(0.34, 1.55, rown * (0.35 + 1.05 * sm));
        float kor = 1.55 * exp(-e * 7.5) + (0.85 * exp(-e / dl * 1.5) * (0.35 + 1.0 * smoothstep(0.30, 0.72, sm)) * (0.70 + 0.55 * wl)) + 0.16 * exp(-e * 0.42); vec3 bk = mix(vec3(1.0, 0.985, 0.96), vec3(0.76, 0.86, 1.0), smoothstep(0.0, 2.2, e));
        t += bk * kor * step(1.0, R + kr); float pro = 0.0; for (int i = 0; i < 6; i++) { float b = los(vec2(float(i), 4.0)) * 6.283, da = abs(mod(a - b + PI, 2.0 * PI) - PI); pro += exp(-pow(da / (0.030 + 0.03 * los(vec2(float(i), 8.0))), 2.0)) * smoothstep(0.075 * (0.4 + los(vec2(float(i), 2.0))), 0.0, e) * (0.6 + 0.7 * szum(vec2(a * 60.0, e * 60.0 - czas * 0.12))); }
        t += (vec3(1.0, 0.20, 0.34) * (pro * 1.5 + 0.9 * exp(-e * 55.0))) * step(1.0, R + kr); float tar = tarcza(R, kr); t = mix(t, texture(Sampler3, vec2(q.x, -q.y) * 0.25 * 0.99 + 0.25).rgb * vec3(0.020, 0.023, 0.032), tar);
        float dia = exp(-dot(q - vec2(0.72, 0.70), q - vec2(0.72, 0.70)) * 60.0) * (0.75 + 0.25 * sin(czas * 0.6)); t += vec3(1.0, 0.97, 0.92) * dia * 2.6 + vec3(1.0, 0.95, 0.88) * 0.34 * exp(-length(q - vec2(0.72, 0.70)) * 3.4);
    }
#endif
#ifdef SATURN
    { // Saturn: kula z mapa pasow, pierscienie z przerwami i cienie jednego na drugim
        float na = 0.36, ob = -0.42; vec2 e = mat2(cos(ob), sin(ob), -sin(ob), cos(ob)) * q; vec3 sl = normalize(vec3(0.72, 0.30, 0.62)); vec3 os = vec3(0.0, cos(na), sin(na)), oz = vec3(0.0, -sin(na), cos(na));
        float kr = fwidth(R), pr = e.y / sin(na), rp = length(vec2(e.x, pr)), kp = fwidth(rp), up = (rp - 1.24) / 1.03; vec3 rk = texture(Sampler3, vec2(clamp(up, 0.002, 0.998) * 0.5, 0.60)).rgb; float ra = up > 0.0 && up < 1.0 ? texture(Sampler3, vec2(up * 0.5, 0.86)).r : 0.0;
        vec3 pp = vec3(e.x, 0.0, 0.0) + oz * 0.0; pp = vec3(e.x, 0.0, pr); vec3 sr = vec3(sl.x, dot(sl, os), dot(sl, oz)); vec3 ppp = vec3(e.x, 0.0, -pr); float bb = dot(ppp, sr), cc = dot(ppp, ppp) - 1.0, cien = bb < 0.0 ? smoothstep(-0.03, 0.03, cc - bb * bb) : 1.0;
        vec3 pier = rk * (0.22 + 0.95 * cien) * 1.02; bool przed = pr < 0.0; float tar = tarcza(R / 0.985, kr);
        vec3 n = vec3(e, sqrt(max(0.0, 1.0 - R * R))), nn = vec3(n.x, dot(n, os), dot(n, oz)); float sz = nn.y, dg = atan(nn.x, nn.z); vec3 kul = texture(Sampler3, vec2(0.5 + 0.498 * fract(dg / (2.0 * PI) + czas * 0.0012), (0.5 - 0.497 * sz) * 0.5)).rgb; float li = max(0.0, dot(n, sl));
        float tt = nn.y / max(sr.y, 1e-3) * -1.0; vec3 cz = nn + sr * tt; float rc = length(cz.xz), uc = (rc - 1.24) / 1.03, sc = tt > 0.0 && uc > 0.0 && uc < 1.0 ? texture(Sampler3, vec2(uc * 0.5, 0.86)).r : 0.0; kul *= (0.012 + 1.12 * pow(li, 0.72) * (1.0 - 0.80 * sc)) * (0.62 + 0.38 * pow(n.z, 0.4));
        if (!przed) t = mix(t, pier, ra); t = mix(t, kul, tar); if (przed) t = mix(t, pier, ra); t += vec3(0.9, 0.76, 0.5) * 0.05 * exp(-R * 0.9);
    }
#endif
#ifdef GALAKTYKA
    if (abs(q.x) < 1.0 && abs(q.y) < 1.0 && c > 0.0) { vec3 gk = texture(Sampler2, vec2(q.x, -q.y) * 0.5 + 0.5).rgb; t = t * (1.0 - 0.75 * clamp(dot(gk, vec3(0.4)), 0.0, 1.0)) + gk * 1.12; }
#endif
#ifdef PLANETA
    if (R < 3.0) { // wielka planeta: lady, morza z odblaskiem, chmury z cieniem, swiatla miast po ciemnej stronie i cienkie powietrze
        float kr = fwidth(R), tar = tarcza(R, kr); vec3 sl = normalize(vec3(-0.66, 0.50, 0.44)); float zz = sqrt(max(0.0, 1.0 - R * R)), oo = -0.34; vec3 n = vec3(q, zz); vec2 no = mat2(cos(oo), sin(oo), -sin(oo), cos(oo)) * n.xy;
        float dl = atan(no.x, zz) / (2.0 * PI), sz = 0.5 - asin(clamp(no.y, -1.0, 1.0)) / PI; float ob = czas * 0.0011 + 0.14; vec2 m = vec2(fract(dl + ob), sz), mc = vec2(fract(dl + ob * 1.25 + 0.31), sz), mz = vec2(fract(dl + ob * 1.25 + 0.31 + 0.006), sz + 0.004);
        vec3 ld = textureLod(Sampler2, vec2(m.x, clamp(m.y, 0.002, 0.998) * 0.5), 0.0).rgb, dn = textureLod(Sampler2, vec2(m.x, 0.5 + clamp(m.y, 0.002, 0.998) * 0.5), 0.0).rgb; float cm = textureLod(Sampler2, vec2(mc.x, 0.5 + clamp(mc.y, 0.002, 0.998) * 0.5), 0.0).r, cc = textureLod(Sampler2, vec2(mz.x, 0.5 + clamp(mz.y, 0.002, 0.998) * 0.5), 0.0).r;
        ld *= ld; float li = dot(n, sl), dz = smoothstep(-0.10, 0.28, li), sw = max(li, 0.0); vec3 pol = normalize(sl + vec3(0.0, 0.0, 1.0)); float od = pow(max(dot(n, pol), 0.0), 60.0) * dn.b * (1.0 - cm);
        vec3 zm = mix(vec3(1.0, 0.50, 0.26), vec3(1.0, 0.97, 0.93), smoothstep(0.0, 0.34, li)); vec3 kp = ld * (1.0 - 0.55 * cc) * 1.5; kp = mix(kp, vec3(0.93), cm * 0.92) * (pow(sw, 0.80) * 1.30) * zm + vec3(1.0, 0.86, 0.66) * od * 0.55 * dz;
        float brz = pow(1.0 - zz, 2.6); kp += vec3(0.16, 0.40, 1.0) * (0.10 + 1.25 * brz) * pow(dz, 1.2) * (0.35 + 0.65 * sw); kp += vec3(1.0, 0.70, 0.34) * dn.g * (1.0 - smoothstep(-0.14, 0.06, li)) * (1.0 - 0.75 * cm) * pow(zz, 0.5) * 1.1; kp += vec3(0.0003, 0.0005, 0.0012);
        kp = sqrt(kp / (1.0 + max(vec3(0.0), kp - 0.75))); t = mix(t, kp, tar);
        vec2 kk = q / max(R, 1e-3); float lb = smoothstep(-0.35, 0.75, dot(kk, sl.xy / length(sl.xy))), e = max(0.0, R - 1.0); t += (1.0 - tar) * (vec3(0.30, 0.58, 1.0) * (1.05 * exp(-e * 46.0) + 0.30 * exp(-e * 9.0)) * lb + vec3(0.30, 0.50, 1.0) * 0.05 * exp(-e * 2.2));
    }
#endif
#ifdef OKO
    if (R < 5.0) { // oko Licha z rozzarzonych oblokow: wlokna teczowki, pionowa zrenica, ktora idzie za wzrokiem, i powieki z dymu
        vec2 dy = vec2(fbm(q * 2.1 + vec2(czas * 0.020, 3.0)), fbm(q * 2.1 + vec2(9.0, -czas * 0.017))) - 0.5, e = q + dy * 0.16; float x1 = e.x / 1.75, otw = 1.0 - 0.94 * BLYSK_K.z, luk = max(0.0, 1.0 - x1 * x1), gor = 0.86 * pow(luk, 0.80) * otw, dol = 0.70 * pow(luk, 0.95) * mix(1.0, otw, 0.6); float br = e.y > 0.0 ? gor - e.y : dol + e.y, wn = smoothstep(-0.03, 0.13, br) * step(abs(x1), 1.0);
        vec2 s = q + dy * 0.035 - BLYSK_K.xy; float rs = length(s), a = atan(s.y, s.x); vec2 kk = s / max(rs, 1e-3); float w1 = szum(kk * 15.0 + vec2(rs * 1.3, 2.0)), w2 = szum(kk * 34.0 + vec2(5.0, rs * 2.2)), w3 = szum(kk * 58.0 + rs * 3.0), blz = smoothstep(0.06, 0.40, rs), wl = mix(0.62, w1, 0.35 + 0.65 * blz) * 0.46 + mix(0.62, w2, blz) * 0.36 + mix(0.62, w3, blz * blz) * 0.18, fal = fbm(kk * 3.0 + vec2(rs * 5.0 - czas * 0.05, 7.0));
        float te = 1.0 - smoothstep(0.62, 0.70, rs + (wl - 0.5) * 0.05), roz = 0.105 + 0.030 * sin(czas * 0.37) + 0.012 * sin(czas * 1.3), zr = length(vec2(s.x / roz, s.y / 0.60)), cie = 1.0 - smoothstep(0.80, 1.16, zr + (w1 - 0.5) * 0.16);
        vec3 tk = mix(vec3(0.92, 0.33, 0.03), vec3(1.0, 0.74, 0.12), smoothstep(0.66, 0.24, rs)); tk = mix(tk, vec3(1.0, 0.95, 0.62), exp(-max(zr - 1.0, 0.0) * 0.85) * 0.75); tk *= 0.18 + 1.75 * smoothstep(0.22, 0.86, wl) * (0.55 + 0.75 * fal); tk *= 1.0 - 0.80 * smoothstep(0.50, 0.70, rs); tk *= 0.55 + 0.45 * smoothstep(0.0, 0.42, gor - e.y);
        float dm = fbm(q * vec2(1.6, 3.2) + dy * 2.4 + vec2(czas * 0.012, 0.0)); vec3 bi = vec3(0.60, 0.30, 0.05) * dm * dm * (0.50 + 0.9 * exp(-max(rs - 0.68, 0.0) * 2.6)); vec3 ok = mix(bi, tk, te); ok = mix(ok, vec3(0.004, 0.003, 0.002), cie);
        float kan = exp(-abs(br) * 9.0) * smoothstep(1.0, 0.90, abs(x1)) * (0.35 + 1.1 * dm), hal = exp(-max(0.0, length(q * vec2(0.62, 1.0)) - 0.55) * 1.35); t = t * (1.0 - wn * 0.96) + ok * wn; t += vec3(1.0, 0.62, 0.13) * (kan * 0.75 + hal * (0.10 + 0.42 * dm * dm) * (1.0 - wn));
    }
#endif
    vec3 k0 = t * ch.a + ch.rgb;
#ifdef ZACMIENIE
    k0 += vec3(1.0, 0.46, 0.18) * 0.62 * exp(-max(d.y, 0.0) * 9.0) + vec3(0.55, 0.22, 0.30) * 0.30 * exp(-max(d.y, 0.0) * 3.6); // wokol calego widnokregu swieci dalekie slonce
#endif
#ifdef TON
    { // pod woda: granatowe dno, turkus u gory, a na nim plywajaca siatka swiatla
        float h = clamp(d.y, 0.0, 1.0), w = d.y + 0.20; vec2 u = d.xz / w; vec2 wir = vec2(fbm(u * 0.55 + czas * 0.012), fbm(u * 0.55 + 9.0 - czas * 0.010)) - 0.5;
        vec3 toni = mix(vec3(0.085, 0.075, 0.250), vec3(0.018, 0.190, 0.255), smoothstep(0.03, 0.34, h)); toni = mix(toni, vec3(0.035, 0.400, 0.430), smoothstep(0.25, 0.95, h));
        float plat = smoothstep(0.34, 0.74, fbm(u * 0.42 + wir * 1.6 + vec2(czas * 0.010, 4.0))), zan = smoothstep(0.02, 0.22, d.y);
        float s1 = siatka(mod(u * 2.3 + wir * 1.9, 2.0 * PI) - 250.0, czas * 0.32 + 23.0), s2 = siatka(mod(u.yx * 1.15 - wir * 1.4 + 2.0, 2.0 * PI) - 250.0, czas * 0.22 + 61.0);
        k0 = toni * 0.80 + k0 * 0.42; k0 += vec3(0.42, 1.0, 0.96) * (min(s1, 1.5) * 0.30 + min(s2, 1.5) * 0.20) * (0.14 + 0.78 * plat) * zan;
        float sm = atan(d.x, d.z); k0 += vec3(0.20, 0.72, 0.80) * 0.20 * smoothstep(0.52, 0.80, szum(vec2(sm * 7.0 + czas * 0.05, 1.0)) * 0.6 + szum(vec2(sm * 17.0 - czas * 0.07, 5.0)) * 0.4) * smoothstep(0.0, 0.16, d.y) * (1.0 - smoothstep(0.25, 0.75, d.y));
        k0 = k0 / (1.0 + max(vec3(0.0), k0 - 0.55) * 0.75); // jasne miejsca zostaja turkusowe, a nie biale
    }
#endif
#ifdef SREBRO
    { // czern i srebro: jasne brzegi chmur, a dziury miedzy nimi prawie czarne
        float jj = dot(k0, vec3(0.30, 0.50, 0.20)); jj = jj * jj * (3.0 - 2.0 * min(jj, 1.0)); k0 = vec3(jj) * vec3(0.97, 0.99, 1.04);
    }
#endif
#ifdef BURZA
    if (BLYSK > 0.001 && BLYSK <= 1.0) { // blyskawica: rozswietla chmury od srodka i schodzi pod nie poszarpana kreska
        vec3 bf = normalize(vec3(BLYSK_K.x, 0.0, BLYSK_K.z)), br = vec3(bf.z, 0.0, -bf.x); float bc = dot(d, bf), nr = floor(BLYSK_K.x * 977.0), jz = dot(ch.rgb, vec3(0.33)); float od = acos(clamp(dot(d, normalize(BLYSK_K)), -1.0, 1.0));
        k0 += vec3(0.62, 0.70, 1.0) * BLYSK * (0.80 * exp(-od * od * 5.0) + 0.14) * (0.10 + 1.7 * jz) * smoothstep(-0.02, 0.10, d.y);
        if (bc > 0.4) { vec2 w = vec2(dot(d, br), d.y) / bc; float gor = 0.36, y = clamp(w.y / gor, 0.0, 1.0), kr = fwidth(w.x), s1 = 0.0; if (w.y < gor && w.y > 0.0) {
            float x0 = (fbm(vec2(w.y * 7.0, nr)) - 0.5) * 0.30 * (1.05 - y) + (szum(vec2(w.y * 42.0, nr)) - 0.5) * 0.030 + (szum(vec2(w.y * 120.0, nr)) - 0.5) * 0.010; float dd = abs(w.x - x0); s1 = exp(-pow(dd / max(0.0016, kr), 2.0)) * 1.6 + 0.32 * exp(-dd / 0.012);
            for (int i = 0; i < 3; i++) { float yb = 0.35 + 0.18 * float(i), st = los(vec2(nr, float(i))) > 0.5 ? 1.0 : -1.0, dl = (yb - y); if (dl > 0.0 && dl < 0.26) { float xb = (fbm(vec2(yb * gor * 7.0, nr)) - 0.5) * 0.30 * (1.05 - yb) + st * dl * 0.34 + (szum(vec2(w.y * 60.0, nr + float(i))) - 0.5) * 0.030, de = abs(w.x - xb); s1 += (exp(-pow(de / max(0.0010, kr), 2.0)) * 0.9 + 0.12 * exp(-de / 0.008)) * (1.0 - dl / 0.26); } } }
            k0 += vec3(0.80, 0.86, 1.0) * s1 * min(1.0, BLYSK * 1.5) * (1.0 - smoothstep(0.80, 1.0, y)); }
    }
#endif
    // przy samym widnokregu niebo przechodzi w ten sam kolor, w ktorym ginie teren
    vec3 dl = vec3(floor(DAL / 65536.0), floor(mod(DAL, 65536.0) / 256.0), mod(DAL, 256.0)) / 255.0; k0 = mix(k0, dl, 0.92 * (1.0 - smoothstep(-0.05, 0.045, d.y)));
    float j = dot(k0, vec3(0.299, 0.587, 0.114)); k0 = mix(vec3(j), k0, NASYC); k0 = max(vec3(0.0), (k0 - 0.4) * KONTRAST + 0.4);
    float zi = los(gl_FragCoord.xy + 0.5); if (mix(zi, 1.0 - clamp(d.y, 0.0, 1.0), 0.55) > ODSLONA) discard;
    fragColor = vec4(k0 * ColorModulator.rgb + (zi - 0.5) / 255.0, ColorModulator.a);
}
