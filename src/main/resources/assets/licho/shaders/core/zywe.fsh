#version 330

#moj_import <minecraft:dynamictransforms.glsl>

// Niebo na zywo. Liczy sie po malym kafelku na raz do atlasu szescianu, a gra bierze gotowy obraz.
// Wynik: kolor chmur i powietrza, a w alfie to, ile widac przez nie gwiazd, slonca i ksiezyca.
uniform sampler2D Sampler0; // bryla szumu 64 na 64 na 64 w plastrach

out vec4 fragColor;

#define czas ModelOffset.x
#define WIATR ModelOffset.yz
#define POKRYCIE TextureMat[0].x
#define GESTOSC TextureMat[0].y
#define SPOD TextureMat[0].z
#define GORA TextureMat[0].w
#define SLONCE TextureMat[1].xyz
#define MOC TextureMat[1].w
#define SWIATLO TextureMat[2].xyz
#define MGLA TextureMat[2].w
#define OTOCZENIE TextureMat[3].xyz
#define POWIETRZE TextureMat[3].w
#define KROKI ColorModulator.x
#define EKSPOZYCJA ColorModulator.y
#define SCIANA ColorModulator.z

const float PI = 3.14159265, Z = 6371.0;

float los(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
vec3 bryla(vec3 p) {
    p = fract(p) * 64.0; float z = p.z - 0.5, a = floor(z), f = z - a; a = mod(a + 64.0, 64.0); float b = mod(a + 1.0, 64.0);
    return mix(textureLod(Sampler0, (vec2(mod(a, 8.0), floor(a / 8.0)) * 66.0 + 1.0 + p.xy) / 528.0, 0.0).rgb, textureLod(Sampler0, (vec2(mod(b, 8.0), floor(b / 8.0)) * 66.0 + 1.0 + p.xy) / 528.0, 0.0).rgb, f);
}
float prze(float v, float a, float b) { return clamp((v - a) / (b - a), 0.0, 1.0); }

vec3 kierunek() {
    vec2 u = gl_FragCoord.xy / SCIANA, k = floor(u), f = fract(u) * 2.0 - 1.0; int s = int(k.x) + 3 * int(k.y); vec3 p = vec3(f.x, -1.0, f.y);
    if (s == 1) p = vec3(p.x, -p.z, p.y); else if (s == 2) p = vec3(p.x, p.z, -p.y); else if (s == 3) p = vec3(p.x, -p.y, -p.z); else if (s == 4) p = vec3(-p.y, p.x, p.z); else if (s == 5) p = vec3(p.y, -p.x, p.z);
    return normalize(p);
}
vec2 kula(vec3 o, vec3 d, float r) { float b = dot(o, d), c = dot(o, o) - r * r, h = b * b - c; if (h < 0.0) return vec2(1e9, -1e9); h = sqrt(h); return vec2(-b - h, -b + h); }

// powietrze: swiatlo rozproszone na czasteczkach (blekit) i na pyle (zloto wokol slonca)
vec3 powietrze(vec3 d, vec3 s) {
    const float A = 6471.0, bM = 0.021; const vec3 bR = vec3(0.0058, 0.0135, 0.0331);
    vec3 o = vec3(0.0, Z + 0.8, 0.0); d = normalize(vec3(d.x, max(d.y, 0.006), d.z)); float t = kula(o, d, A).y, dt = t / 14.0, mu = dot(d, s), g = 0.76;
    float pR = 0.0596831 * (1.0 + mu * mu), pM = 0.1193662 * (1.0 - g * g) * (1.0 + mu * mu) / ((2.0 + g * g) * pow(1.0 + g * g - 2.0 * g * mu, 1.5));
    vec3 sR = vec3(0.0), sM = vec3(0.0); float oR = 0.0, oM = 0.0;
    for (int i = 0; i < 14; i++) {
        vec3 p = o + d * (float(i) + 0.5) * dt; float h = max(0.0, length(p) - Z), hr = exp(-h / 8.0) * dt, hm = exp(-h / 1.2) * dt; oR += hr; oM += hm;
        float dl = kula(p, s, A).y / 6.0, lR = 0.0, lM = 0.0; for (int j = 0; j < 6; j++) { float q = max(0.0, length(p + s * (float(j) + 0.5) * dl) - Z); lR += exp(-q / 8.0) * dl; lM += exp(-q / 1.2) * dl; }
        vec3 a = exp(-(bR * (oR + lR) + bM * 1.1 * (oM + lM) + vec3(0.00065, 0.00188, 0.000085) * (oR + lR))); sR += hr * a; sM += hm * a;
    }
    return sR * bR * pR + sM * bM * pM;
}

// chmury: gestosc w punkcie; h to polozenie w warstwie od 0 (spod) do 1 (szczyt)
float chmura(vec3 p, float h, float dal, bool drobne) {
    vec2 w = p.xz + WIATR;
    float pog = bryla(vec3(w / 52.0, 0.37)).r * 0.65 + bryla(vec3(w / 23.0, 0.81)).g * 0.35, cov = clamp(POKRYCIE + (pog - 0.5) * 1.15, 0.0, 1.0);
    if (cov <= 0.02) return 0.0;
    vec3 q = vec3(w.x + h * 0.55, w.y, p.y) / 9.5; vec3 n = bryla(q + vec3(0.0, 0.0, czas * 0.0011));
    float baza = prze(n.r, (n.g * 0.5 - 0.5) * 0.45, 1.0), wys = mix(0.34, 0.96, smoothstep(0.25, 0.95, cov)), prof = smoothstep(0.0, 0.10, h) * smoothstep(wys, wys * 0.38, h);
    float d = prze(baza * prof, 1.0 - cov, 1.0) * cov;
    if (d <= 0.0 || !drobne) return d * GESTOSC;
    vec3 e = bryla(q * 4.3 + vec3(czas * 0.004, 0.0, -czas * 0.003)); float x = e.g * 0.62 + e.b * 0.38; if (dal < 14.0) x = mix(x, bryla(q * 13.7).b * 0.6 + x * 0.4, 0.38 * (1.0 - dal / 14.0));
    x = mix(x, 1.0 - x, clamp(h * 5.0, 0.0, 1.0));
    return prze(d, x * 0.46 * (1.0 - d * 0.5), 1.0) * GESTOSC;
}
float faza(float mu, float g) { return (1.0 - g * g) / (12.566 * pow(1.0 + g * g - 2.0 * g * mu, 1.5)); }

vec3 ton(vec3 x) { x *= EKSPOZYCJA; return pow(clamp(x * (2.51 * x + 0.03) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0), vec3(1.0 / 2.2)); }

#ifdef ZORZA
float trojkat(float x) { return abs(fract(x) - 0.5); }
float kurtyna(vec2 p, float t) { // zaslony swiatla: faldy, ktore skrecaja sie i plyna
    // dwie dlugie wstegi, ktore wija sie jak rzeka, z drobnymi faldami na sobie
    float s = 0.0;
    for (int i = 0; i < 3; i++) {
        float fi = float(i), k = 0.5 + fi * 1.13; vec2 q = mat2(cos(k), sin(k), -sin(k), cos(k)) * p; float m = 5.2 * sin(q.x * 0.16 + t * 0.020 + fi * 2.0) + 2.4 * sin(q.x * 0.37 - t * 0.031 + fi) + 0.85 * sin(q.x * 0.95 + t * 0.055) + 0.32 * sin(q.x * 2.3 - t * 0.09 + fi * 3.0);
        float d = q.y - m + (fi - 1.0) * 6.5, jas = smoothstep(0.28, 0.72, bryla(vec3(q.x * 0.035 + fi * 0.3, t * 0.0035, 0.2 + fi * 0.21)).g); s += exp(-d * d / 0.085) * jas * (1.0 - 0.22 * fi) + 0.085 * exp(-abs(d) * 0.75) * jas;
    }
    return s;
}
#endif

#ifdef DZIURA
// swiatlo ugina sie wokol czarnej dziury, dlatego tyl dysku widac nad nia i pod nia
vec4 dziura(vec3 d) {
    vec3 f = normalize(SLONCE), r = normalize(cross(vec3(0.0, 1.0, 0.0), f)), g = cross(f, r); float c = dot(d, f); if (c < 0.80) return vec4(0.0, 0.0, 0.0, 1.0);
    float pch = 0.30; mat2 pr = mat2(cos(pch), sin(pch), -sin(pch), cos(pch)); vec2 e = pr * vec2(dot(d, r), dot(d, g)) / c;
    vec3 o = vec3(0.0, 0.0, -30.0), v = normalize(vec3(e * 1.04, 1.0)); float na = 0.145; mat2 ob = mat2(cos(na), sin(na), -sin(na), cos(na)); o.yz = ob * o.yz; v.yz = ob * v.yz;
    vec3 kol = vec3(0.0); float prz = 1.0, h2 = dot(cross(o, v), cross(o, v)); o += v * (18.0 + 1.6 * los(gl_FragCoord.xy + fract(czas)));
    for (int i = 0; i < 170; i++) {
        float rr = length(o), dt = clamp(rr * 0.055, 0.03, 0.55); if (rr < 1.0) { prz = 0.0; break; } if (rr > 34.0 && i > 40) break;
        v += -1.5 * h2 * o / pow(rr, 5.0) * dt; vec3 n = o + v * dt; float R = length(o.xz);
        if (R > 2.5 && R < 11.5 && abs(o.y) < 0.34) {
            float k = atan(o.z, o.x), om = 1.9 / pow(R, 1.5), t = czas * 1.4, pas = 0.0;
            for (int j = 0; j < 2; j++) { float ft = fract(t * 0.06 + float(j) * 0.5), kt = k - om * (ft - 0.5) * 16.0; vec3 s1 = bryla(vec3(cos(kt) * R * 0.05 + float(j) * 0.4, sin(kt) * R * 0.05, R * 0.16)), s2 = bryla(vec3(cos(kt) * 0.16, sin(kt) * 0.16 + float(j) * 0.3, R * 0.75)); pas += (s1.r * 0.45 + s2.g * 0.55) * (1.0 - abs(ft * 2.0 - 1.0)); }
            float gr = 0.05 + 0.012 * R, ge = exp(-o.y * o.y / (gr * gr)) * smoothstep(2.5, 3.1, R) * (1.0 - smoothstep(5.0, 11.5, R)) * smoothstep(0.30, 0.78, pas) * 2.6;
            vec3 pred = normalize(vec3(-o.z, 0.0, o.x)); float dop = 1.0 + 0.62 * dot(pred, -normalize(v)) * pow(3.0 / R, 0.5), tem = pow(2.9 / R, 0.85) * dop;
            vec3 ba = mix(vec3(1.0, 0.24, 0.04), mix(vec3(1.0, 0.62, 0.25), vec3(1.0, 0.95, 0.88), smoothstep(0.55, 1.05, tem)), smoothstep(0.15, 0.62, tem)); float a = 1.0 - exp(-ge * dt * 3.2); kol += prz * a * ba * pow(dop, 3.0) * (0.35 + 3.2 * tem * tem); prz *= 1.0 - a * 0.88;
        }
        o = n; if (prz < 0.01) break;
    }
    float b = length(e) ; kol += vec3(1.0, 0.55, 0.25) * 0.030 * exp(-b * 7.0);
    return vec4(kol, prz);
}
#endif

void main() {
    vec3 d = kierunek(); float ziarno = los(gl_FragCoord.xy + fract(czas * 0.37) * 91.0);
    vec3 s = normalize(SLONCE);
#ifdef DZIURA
    vec4 w = dziura(d); fragColor = vec4(ton(w.rgb) + (ziarno - 0.5) / 255.0, w.a); return;
#endif
#ifdef ZORZA
    vec3 sw = vec3(0.0); float dy = max(d.y, 0.0);
    if (d.y > 0.015) {
        float n = KROKI * 1.6;
        for (float i = 0.0; i < n; i++) {
            float h = (i + ziarno) / n, H = 95.0 + 190.0 * h * h, t = H / (d.y + 0.045); vec2 p = d.xz * t * 0.030;
            float k = kurtyna(p, czas), pr = 0.25 + 1.5 * smoothstep(0.25, 0.85, bryla(vec3(p * 0.23, 0.1 + czas * 0.005)).g);
            float dol = smoothstep(0.0, 0.035, h) * exp(-h * 4.2) + 0.05 * exp(-pow((h - 0.55) / 0.26, 2.0)); vec3 c = mix(vec3(0.10, 1.0, 0.42), vec3(0.34, 0.22, 1.0), smoothstep(0.12, 0.45, h)); c = mix(c, vec3(1.0, 0.13, 0.30), smoothstep(0.45, 0.95, h)); c = mix(vec3(0.75, 0.35, 0.95), c, smoothstep(0.0, 0.05, h));
            sw += c * k * mix(1.0, pr, smoothstep(0.02, 0.3, h)) * dol * (2.0 * h + 0.10);
        }
        sw *= 15.0 / n * smoothstep(0.015, 0.22, d.y) * MOC;
    }
    vec3 tlo = mix(vec3(0.010, 0.030, 0.034), vec3(0.0022, 0.0042, 0.011), pow(dy, 0.42)) + vec3(0.0, 0.010, 0.006) * exp(-dy * 9.0); vec3 c0 = ton(tlo + sw * SWIATLO);
    fragColor = vec4(c0 + (ziarno - 0.5) / 255.0, clamp(1.0 - dot(sw, vec3(0.5)), 0.0, 1.0) * smoothstep(-0.01, 0.12, d.y)); return;
#endif
    vec3 nieb = powietrze(d, s) * POWIETRZE * MOC + OTOCZENIE * mix(0.55, 0.22, smoothstep(0.0, 0.7, d.y));
    vec3 kol = vec3(0.0); float prz = 1.0, sr = 0.0, wa = 0.0;
    if (d.y > -0.02 && POKRYCIE > 0.0) {
        vec3 o = vec3(0.0, Z + 0.1, 0.0), dd = normalize(vec3(d.x, max(d.y, 0.004), d.z)); float t0 = kula(o, dd, Z + SPOD).y, t1 = kula(o, dd, Z + GORA).y, sz = GORA - SPOD; t1 = min(t1, t0 + 26.0);
        float n = KROKI, dt = (t1 - t0) / n, t = t0 + dt * ziarno, mu = dot(d, s); float f1 = mix(faza(mu, 0.80), faza(mu, -0.18), 0.32), f2 = mix(faza(mu, 0.42), faza(mu, -0.1), 0.35), f3 = 0.0796;
        for (float i = 0.0; i < n; i++, t += dt) {
            vec3 p = o + dd * t; float h = (length(p) - Z - SPOD) / sz, g = chmura(p, h, t, true); if (g <= 0.001) continue;
            float tau = 0.0, kr = 0.10; vec3 q = p; for (int j = 0; j < 6; j++) { q += s * kr; float hq = (length(q) - Z - SPOD) / sz; if (hq > 1.0 || hq < 0.0) break; tau += chmura(q, hq, t + 20.0 * step(3.0, float(j)), j < 3) * kr; kr *= 1.75; }
            tau *= 9.0; float pu = 1.0 - exp(-g * 14.0), li = exp(-tau) * f1 + 0.55 * exp(-tau * 0.42) * f2 + 0.34 * exp(-tau * 0.15) * f3; li *= mix(1.0, pu * 1.6, 0.45 * (0.5 - 0.5 * mu));
            vec3 L = SWIATLO * li * 9.0 + OTOCZENIE * (0.35 + 0.95 * h) * (0.55 + 0.45 * exp(-g * 3.0)); float a = 1.0 - exp(-g * dt * 9.0);
            kol += prz * a * L; sr += prz * a * t; wa += prz * a; prz *= 1.0 - a; if (prz < 0.006) { prz = 0.0; break; }
        }
        float odl = wa > 0.0 ? sr / wa : 0.0, mg = exp(-max(0.0, odl - 2.0) * MGLA); kol = mix(nieb * wa, kol, mg);
        float zn = smoothstep(0.0, 0.05, d.y); kol = mix(nieb * wa, kol, zn); 
    }
    vec3 c = ton(nieb * prz + kol);
    fragColor = vec4(c + (ziarno - 0.5) / 255.0, prz * smoothstep(-0.01, 0.05, d.y));
}
