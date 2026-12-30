#version 330

#moj_import <minecraft:dynamictransforms.glsl>

// Tapeta: niebo z ksiezycem, przed nim scena 3D z wlasna glebia, a w powietrzu deszcz i platki.
uniform sampler2D Sampler0; // niebo, z zapasem po bokach
uniform sampler2D Sampler1; // scena, liniowo jako sqrt(c / (1 + c)), a w alfie krycie
uniform sampler2D Sampler2; // glebia sceny
uniform sampler2D Sampler3; // poswiata waska
uniform sampler2D Sampler4; // poswiata srednia
uniform sampler2D Sampler5; // poswiata szeroka

in vec2 uv;
out vec4 fragColor;

// TextureMat: [0] czas, przesuniecie nieba x, y, proporcje ekranu | [1] ksiezyc x, y, promien, deszcz | [2] zapas nieba, najblizszy i najdalszy punkt, moc poswiaty | [3] powieka, zrenica x, y, rodzaj platkow
// ColorModulator: horyzont, jasnosc, ekspozycja, blysk | ModelOffset: przyciecie x, y, numer twarzy albo -1
// ModelViewMat: [0] kolor i sila chmur | [1] kolor i sila mgly | [2] przyciemnienie lewej strony, ruch kamery x, y
#define CHM ModelViewMat[0]
#define MGL ModelViewMat[1]
#define CZAS TextureMat[0].x
#define PROP TextureMat[0].w
#define KS TextureMat[1].xyz
#define DESZCZ TextureMat[1].w
#define HOR ColorModulator.x

const float PRZOD = 11.0;
vec3 liniowo(vec3 e) { e = min(e, vec3(0.9975)); e *= e; return e / (1.0 - e); }
vec3 film(vec3 x) { return pow(clamp(x * (2.51 * x + 0.03) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0), vec3(1.0 / 2.2)); }
vec3 miekko(sampler2D t, vec2 p) {
    vec2 q = 1.0 / vec2(textureSize(t, 0)); vec3 s = liniowo(texture(t, p).rgb) * 4.0;
    for (int i = 0; i < 4; i++) { float k = float(i) * 1.5708; vec2 d = vec2(cos(k), sin(k)); s += liniowo(texture(t, p + d * q).rgb) * 2.0 + liniowo(texture(t, p + vec2(d.x - d.y, d.x + d.y) * q).rgb); }
    return s / 16.0;
}

float los(vec2 p) { p = fract(p * vec2(0.1031, 0.1030)); p += dot(p, p.yx + 33.33); return fract((p.x + p.y) * p.x * 7.31); }
float szum(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(los(i), los(i + vec2(1, 0)), f.x), mix(los(i + vec2(0, 1)), los(i + vec2(1, 1)), f.x), f.y);
}
float chmury(vec2 p) { return szum(p) * 0.5 + szum(p * 2.1 + 7.3) * 0.27 + szum(p * 4.3 + 1.7) * 0.15 + szum(p * 8.9) * 0.08; }

const int CIALO[48] = int[48](8196, 20748, 22793, 27035, 15518, 8184, 16380, 28686, 24582, 24582, 24582, 28686, 32766, 16380, 15324, 4488, 0, 8772, 12876, 6120, 8184, 30750, 57351, 49155, 49155, 49155, 57351, 30750, 8184, 2016, 0, 0, 16386, 24582, 24582, 12300, 15324, 8184, 16380, 32766, 20466, 16962, 24582, 30750, 32766, 16380, 13932, 8772);
const int BIALKO[48] = int[48](0, 0, 0, 0, 0, 0, 0, 4080, 7800, 7800, 7800, 4080, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2016, 8184, 15996, 15996, 15996, 7800, 2016, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12300, 15420, 7800, 1632, 0, 0, 0, 0);
const int ZRENICA[48] = int[48](0, 0, 0, 0, 0, 0, 0, 0, 384, 384, 384, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 384, 384, 384, 384, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 384, 384, 384, 0, 0, 0, 0);
float bit(int w, vec2 c) { return c.x < 0.0 || c.x > 15.0 ? 0.0 : float((w >> int(c.x)) & 1); }
#define PIKSEL(T, c) (c.y < 0.0 || c.y > 15.0 ? 0.0 : bit(T[nr * 16 + int(c.y)], c))

// Twarz Licha na tarczy ksiezyca. Lezy na tej samej siatce 40 na 40 co ksiezyc, a oko patrzy na kursor i mruga.
vec3 twarz(vec3 c, vec2 k, int nr) {
    if (dot(k, k) > 1.0) return c;
    vec2 t = floor((k + 1.0) * 20.0) - 4.0, p = floor(t * 0.5), z = floor((t - floor(TextureMat[3].yz * 2.0 + 0.5)) * 0.5);
    float cialo = PIKSEL(CIALO, p), oko = max(PIKSEL(BIALKO, p), PIKSEL(ZRENICA, p)), zr = PIKSEL(ZRENICA, z);
    if (max(cialo, oko) < 0.5) return c;
    float mn = 16.0, mx = 0.0;
    for (int i = 0; i < 16; i++) if (BIALKO[nr * 16 + i] != 0) { mn = min(mn, float(i)); mx = max(mx, float(i)); }
    // powieka zamyka sie z gory i z dolu, po jednym rzedzie
    float sr = mn + mx + 0.5, pol = mx - mn + 1.0, otw = oko * step(abs(t.y - sr), pol * (1.0 - TextureMat[3].x));
    float jas = dot(c, vec3(0.3, 0.59, 0.11));
    c = mix(vec3(0.16, 0.105, 0.05), vec3(0.24, 0.16, 0.07), jas * jas);
    if (otw > 0.5) c = zr > 0.5 ? vec3(0.07, 0.045, 0.03) : vec3(1.0, 0.86, 0.34) * (0.95 + 0.05 * sin(CZAS * 1.7));
    return c;
}

// Jedna warstwa deszczu w podanej odleglosci od kamery. Blizej kropla jest dluzsza i szybsza.
float krople(vec2 p, float z, float ile, float nr) {
    float v = 17.0 / z, sm = 0.34 / z, kom = sm * 3.4, szer = 0.30 / z, gr = max(0.0009, 0.0048 / z);
    p.x += p.y * 0.10;
    vec2 q = vec2(p.x / szer, 0.0);
    float kol = floor(q.x), l = los(vec2(kol, nr));
    q.y = p.y / kom - CZAS * v / kom * (0.88 + 0.24 * l) + l * 31.0;
    float r = los(vec2(kol + nr * 3.0, floor(q.y)));
    if (r > ile) return 0.0;
    float x = abs(fract(q.x) - 0.5 - (r / ile - 0.5) * 0.7) * szer, y = fract(q.y) * 3.4;
    return smoothstep(gr, gr * 0.25, x) * smoothstep(0.0, 0.8, y) * smoothstep(1.0, 0.92, y);
}

// Kregi na mokrej ziemi, policzone w rzucie na plaska ziemie.
vec3 kregi(vec2 s) {
    float gl = 1.0 / max(s.y - HOR, 0.012);
    vec2 g = vec2((s.x - 0.5) * PROP * gl, gl) * 1.15, d = vec2(0.0);
    float jasny = 0.0, zan = smoothstep(22.0, 5.0, gl);
    for (int i = 0; i < 3; i++) {
        vec2 h = g * (1.0 + float(i) * 0.37) + float(i) * 13.7, k = floor(h);
        float f = CZAS * 1.25 + los(k + 3.0) * 7.0, ob = floor(f), t = fract(f);
        vec2 o = vec2(los(k + ob * 1.7), los(k.yx + ob * 2.3)) * 0.6 + 0.2, r = fract(h) - o;
        float a = length(r), w = (a - t * 0.40) * 30.0, e = exp(-w * w * 0.5) * (1.0 - t) * smoothstep(0.02, 0.10, t);
        d += r / max(a, 0.01) * e * cos(w * 1.6); jasny += e * 0.6 + smoothstep(0.05, 0.0, a) * step(t, 0.10) * 1.2;
    }
    return vec3(d, jasny) * zan;
}

vec4 platek(vec2 p, vec2 sr, float kat, float obr, float r) {
    p -= sr; float c = cos(kat), s = sin(kat); p = mat2(c, -s, s, c) * p / r; p.y /= max(0.22, abs(cos(obr)));
    float u = p.x * 0.5 + 0.5, w = 0.66 * pow(clamp(u, 0.0, 1.0), 0.6) * sqrt(max(0.0, 1.0 - pow(u, 5.0))); // waski u nasady, szeroki z wcieciem na czubku
    float a = smoothstep(0.0, 0.12, w - abs(p.y)) * smoothstep(0.0, 0.10, 1.0 - 0.22 * max(0.0, 1.0 - abs(p.y) / 0.26) - u) * step(0.0, u);
    return vec4(vec3(0.95 + 0.05 * cos(obr)) * mix(vec3(0.93, 0.72, 0.80), vec3(1.0), smoothstep(0.0, 0.65, u)), a);
}

void main() {
    vec2 s = (uv - 0.5) * ModelOffset.xy + 0.5, m = ModelViewMat[2].yz;
    float t = CZAS;
#ifdef WLASNA
    vec3 c = texture(Sampler0, s - TextureMat[0].yz).rgb;
    float zp = 1000.0;
    vec3 sw = c * 0.35;
#else
    // -------------------------------------------------- niebo
    vec2 b = s - TextureMat[0].yz;
    vec3 c = texture(Sampler0, (b - 0.5) / TextureMat[2].x + 0.5).rgb;
    float d = 9.0, bl = 0.0;
    if (KS.z > 0.0) {
        vec2 k = (b - KS.xy) * vec2(16.0 / 9.0, 1.0) / KS.z;
        if (ModelOffset.z > -0.5) c = twarz(c, k, int(ModelOffset.z + 0.5));
        d = length(k); bl = exp(-max(d - 0.2, 0.0) * 0.9);
    }
    if (CHM.a > 0.0) {
        float ge = smoothstep(0.50, 0.80, chmury(b * vec2(2.6, 7.0) + vec2(t * 0.012, t * 0.002)));
        c = mix(c, mix(CHM.rgb, vec3(0.80, 0.60, 0.34), bl * 0.6) + ColorModulator.w * vec3(0.55, 0.60, 0.75), ge * CHM.a * mix(1.0, 0.45, smoothstep(1.1, 0.8, d)));
    }
    c += ColorModulator.w * vec3(0.20, 0.23, 0.32) * (1.0 - s.y);
    vec3 b1 = miekko(Sampler3, uv), b2 = miekko(Sampler4, uv), b3 = miekko(Sampler5, uv), sw = film(b2 * 0.5 + b3 * 0.9) * 0.8;
    float mg = exp(-pow((s.y - HOR + 0.04) / 0.14, 2.0)) * (0.35 + 0.65 * chmury(s * vec2(3.0, 5.0) + vec2(t * 0.02, 0.0)));
    c = mix(c, MGL.rgb + sw * 0.5, mg * MGL.a);

    // -------------------------------------------------- scena
    vec4 e4 = texture(Sampler1, uv);
    float kr = e4.a, zn = texture(Sampler2, uv).r * 2.0 - 1.0, zp = 2.0 * TextureMat[2].y * TextureMat[2].z / (TextureMat[2].z + TextureMat[2].y - zn * (TextureMat[2].z - TextureMat[2].y));
    vec3 po = TextureMat[2].w * (0.10 * b1 + 0.055 * b2 + 0.030 * b3);
    c *= 1.0 - kr;
    vec3 pe = c + film((liniowo(e4.rgb / sqrt(max(kr, 0.001))) + po) * ColorModulator.z) * kr; pe += film(po) * (1.0 - kr) * (1.0 - pe);
    c = mix(c + film(po + e4.rgb) * (1.0 - c), pe, smoothstep(0.0, 0.5, kr)); // samo swiatlo i rzadki dym tylko rozjasniaja niebo

    // mgielka od deszczu tuz nad ziemia
    float ni = exp(-pow((s.y - HOR - 0.05) / 0.10, 2.0)) * chmury(s * vec2(4.0, 9.0) + vec2(-t * 0.05, t * 0.01));
    c = mix(c, MGL.rgb + sw * 0.4, ni * MGL.a * (0.16 + 0.44 * DESZCZ) * smoothstep(8.0, 40.0, zp));
#endif

    // -------------------------------------------------- deszcz za postacia i przed nia
    vec2 e = vec2(s.x * PROP, s.y);
    vec3 kd = vec3(0.17, 0.21, 0.28) + sw * 1.15;
    if (DESZCZ > 0.0) {
        const float Z[4] = float[4](36.0, 24.0, 17.0, 12.5);
        for (int i = 0; i < 4; i++) if (zp > Z[i]) c += kd * krople(e - m * vec2(PROP, 1.0) * PRZOD / Z[i], Z[i], 0.62 * DESZCZ, float(i) * 11.0) * (0.42 + 0.10 * float(i));
    }
    if (DESZCZ > 0.0) {
        const float Z[3] = float[3](9.0, 6.0, 3.4);
        for (int i = 0; i < 3; i++) if (zp > Z[i]) c += kd * krople(e - m * vec2(PROP, 1.0) * PRZOD / Z[i], Z[i], (0.55 - 0.12 * float(i)) * DESZCZ, 50.0 + float(i) * 11.0) * (0.40 - 0.09 * float(i));
    }

    // -------------------------------------------------- w powietrzu: 1 platki, 2 iskry, 3 snieg, 4 swietliki, 5 babelki, 6 liscie
    int rodz = int(TextureMat[3].w + 0.5), ile = rodz == 3 ? 90 : rodz == 4 ? 22 : 34;
    if (rodz > 0) for (int i = 0; i < ile; i++) {
        float n = float(i), l = los(vec2(n, 3.0)), l2 = los(vec2(n, 8.0)), bk = i < 5 ? 1.0 : 0.0, bz = 1.0 + 1.6 * bk;
        float v = (0.045 + 0.05 * l) * (1.0 + 0.8 * bk) * (rodz == 3 ? 0.85 : rodz == 5 ? 1.3 : 1.0), zycie = t * v + l2 * 9.0, k = fract(zycie), x0 = los(vec2(n, floor(zycie)));
        vec2 o;
        if (rodz == 1 || rodz == 6) o = vec2(1.12 - k * 0.55 + x0 * 1.1 - 0.55, k * 1.2 - 0.1);
        else if (rodz == 3) o = vec2(x0 * 1.15 - 0.03 - k * 0.10, k * 1.1 - 0.05);
        else if (rodz == 4) o = vec2(l + 0.07 * sin(t * (0.21 + 0.2 * l2) + n), 0.52 + 0.40 * l2 + 0.05 * sin(t * (0.33 + 0.2 * l) + n * 2.0));
        else o = vec2(x0 + 0.06 * sin(t * 0.8 + l * 30.0), 1.08 - k * 1.2);
        o = vec2(o.x * PROP + 0.03 * sin(t * (1.0 + l) + l2 * 20.0), o.y + 0.012 * sin(t * 1.7 + l * 40.0)) + m * vec2(PROP, 1.0) * (0.6 + 2.4 * bk);
        if (zp < (bk > 0.5 ? 1.5 : 4.0 + 12.0 * l2)) continue; // chowa sie za tym, co blizej
        vec2 r = e - o;
        float pr = 0.0085 * bz * (0.7 + 0.6 * l2);
        if (dot(r, r) > (rodz == 2 || rodz == 4 ? 0.02 : 4.0 * pr * pr)) continue;
        if (rodz == 1 || rodz == 6) {
            vec4 pl = platek(e, o, t * (0.6 + l) + l2 * 6.0, t * (1.4 + 1.6 * l2) + l * 9.0, pr * (rodz == 6 ? 1.3 : 1.0));
            vec3 kol = rodz == 1 ? vec3(1.0, 0.76, 0.85) : mix(vec3(0.90, 0.36, 0.08), vec3(0.94, 0.68, 0.16), l);
            c = mix(c, (kol * 0.92 + sw * 0.4) * pl.rgb, pl.a * (0.95 - 0.40 * bk));
        } else if (rodz == 3) {
            float q = length(r) / (pr * 0.42);
            c = mix(c, vec3(0.90, 0.94, 1.0), smoothstep(1.0, 0.35 - 0.3 * bk, q) * (0.85 - 0.50 * bk));
        } else if (rodz == 5) {
            float q = length(r) / (pr * 0.75);
            c += vec3(0.55, 0.85, 0.90) * (smoothstep(0.28, 0.0, abs(q - 0.84)) * 0.42 + smoothstep(1.0, 0.7, q) * 0.08 + smoothstep(0.32, 0.1, length(r / (pr * 0.75) + vec2(0.36, 0.38))) * 0.7) * (1.0 - 0.45 * bk);
        } else {
            float q = length(r) / (0.0016 * (0.7 + l) * bz), bly = rodz == 2 ? smoothstep(1.0, 0.7, k) * (0.6 + 0.4 * sin(t * 9.0 + l * 50.0)) : smoothstep(0.1, 0.9, 0.5 + 0.5 * sin(t * (0.9 + l) + l2 * 40.0));
            c += (rodz == 2 ? vec3(1.0, 0.48, 0.10) : vec3(0.80, 1.0, 0.24)) * (exp(-q * q) * 1.6 + 0.10 / (1.0 + q * q * 0.12)) * smoothstep(0.02, 0.0, dot(r, r)) * bly;
        }
    }

    float lw = smoothstep(0.62, 0.02, uv.x) * ModelViewMat[2].x; // spokojniej pod napisami po lewej
    c = mix(c, vec3(0.045, 0.042, 0.034) + c * 0.22, lw);
    c *= ColorModulator.y * (1.0 - 0.34 * dot(uv - 0.5, uv - 0.5));
    fragColor = vec4(c + (los(gl_FragCoord.xy + fract(t) * 91.0) - 0.5) / 255.0, 1.0);
}
