#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

// Cala pogoda liczy sie tutaj: kazda kropla zna swoj numer, a z niego i z czasu wynika, gdzie teraz jest. Procesor nie wysyla zadnych wierzcholkow.
// kolumny TextureMat: (kamera modulo pudelko, krycie) (rog mapy wysokosci, y kamery, rog, jasnosc) (wiatr x, wiatr z, predkosc, kolysanie) (promien, wysokosc, wielkosc piksela, obrazki)
uniform sampler2D Sampler1;

out vec2 uv;
flat out float krycie;
flat out vec3 kol;
flat out vec3 kol2;
flat out int ksztalt;
flat out int obraz;
flat out float odcien;
flat out float wiek;
flat out float dlugosc;
flat out float swiatlo;
flat out float biel;

const float PI = 3.14159265;
const vec2 ROG[6] = vec2[6](vec2(0.0, 0.0), vec2(1.0, 0.0), vec2(1.0, 1.0), vec2(0.0, 0.0), vec2(1.0, 1.0), vec2(0.0, 1.0));
const ivec2 ROZ[30] = ivec2[30](ivec2(4, 3), ivec2(3, 3), ivec2(5, 4), ivec2(7, 7), ivec2(7, 7), ivec2(5, 5), ivec2(7, 4), ivec2(3, 3), ivec2(3, 3), ivec2(2, 2), ivec2(5, 13), ivec2(11, 4), ivec2(1, 1), ivec2(2, 2), ivec2(3, 3), ivec2(5, 5), ivec2(7, 7), ivec2(9, 2), ivec2(9, 3), ivec2(9, 4), ivec2(9, 4), ivec2(5, 5), ivec2(7, 7), ivec2(10, 12), ivec2(10, 12), ivec2(10, 10), ivec2(10, 10), ivec2(2, 2), ivec2(3, 5), ivec2(1, 1));
#define czas ModelOffset.x
#define T0 TextureMat[0]
#define T1 TextureMat[1]
#define T2 TextureMat[2]
#define T3 TextureMat[3]

float los(int n, int j) { uint h = uint(n) * 374761393u + uint(j) * 668265263u; h = (h ^ (h >> 13)) * 1274126177u; return float((h ^ (h >> 16)) & 65535u) / 65535.0; }
// wysokosc ziemi pod niebem wzgledem kamery; tam, gdzie mapa nie siega, -1000
float ziemia(vec2 p) {
    if (T1.x > 1e5) return -T1.y;
    ivec2 k = ivec2(floor(p + T1.xz));
    if (k.x < 0 || k.y < 0 || k.x > 63 || k.y > 63) return -1000.0;
    vec4 h = floor(texelFetch(Sampler1, k, 0) * 255.0 + 0.5);
    return h.r * 256.0 + h.g - 64.0 - T1.y - (h.b > 100.0 ? 0.11 : 0.0);
}
void nic() { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); }

vec3 grom(int s, int k, float H) { // punkt k z 24 na glownej galezi
    float u = float(k) / 24.0;
    return vec3((los(s, k) - 0.5) * 7.0 * sqrt(1.0 - u) + (los(s, 99) - 0.5) * 16.0 * (1.0 - u), H * (1.0 - u), (los(s, k + 40) - 0.5) * 7.0 * sqrt(1.0 - u) + (los(s, 98) - 0.5) * 16.0 * (1.0 - u));
}

void main() {
    int co = int(ModelOffset.y + 0.5), poz = co & 7, rog = gl_VertexID % 6, q = gl_VertexID / 6, d565 = int(ModelOffset.z + 0.5), ob = int(T3.w + 0.5);
    ksztalt = co >> 4 & 15; int zi = co >> 9;
    vec2 c = ROG[rog];
    int dz = ksztalt == 6 ? 6 : ksztalt == 7 ? 32 : 1, n = q / dz, m = q % dz, o0 = ob & 63, oN = max(ob >> 6, 1);
    if (poz != 3) n += zi * 6007; float t = czas, R = T3.x, H = T3.y, px = T3.z, dodat = ColorModulator.a;
    bool swieci = (co & 256) != 0; biel = (co & 8) != 0 ? 0.0 : 1.0;
    kol = ColorModulator.rgb; kol2 = vec3(float(d565 >> 11), float(d565 >> 5 & 63) * 0.5, float(d565 & 31)) / 31.0;
    krycie = T0.w; odcien = 0.0; wiek = 0.0; dlugosc = 1.0; swiatlo = swieci ? 1.0 : T1.w; uv = c; obraz = 0;
    vec3 w = vec3(T2.x, 0.0, T2.y), p = vec3(0.0), prawo = vec3(ModelViewMat[0][0], ModelViewMat[1][0], ModelViewMat[2][0]), gora = vec3(ModelViewMat[0][1], ModelViewMat[1][1], ModelViewMat[2][1]), v = vec3(0.0, -1.0, 0.0);

    if (poz == 0) { // pada albo unosi sie
        vec3 L = vec3(2.0 * R, H, 2.0 * R); float mn = 0.8 + 0.4 * los(n, 3), f = 0.6 + los(n, 4);
        v = vec3(w.x * mn, -T2.z * mn, w.z * mn);
        p = mod(vec3(los(n, 0), los(n, 1), los(n, 2)) * L + v * t - T0.xyz, L) - vec3(R, H * 0.42, R);
        vec2 k = T2.w * vec2(sin(t * f * 1.7 + float(n)), cos(t * f * 1.3 + float(n) * 2.0)); p.xz += k;
        float r = length(p.xz) / R, y = p.y / H;
        krycie *= smoothstep(1.0, 0.70, r) * smoothstep(0.58, 0.48, y) * smoothstep(-0.42, -0.34, y) * smoothstep(ksztalt == 0 ? 0.35 : 0.7, ksztalt == 0 ? 1.3 : 2.4, length(p));
        if (krycie < 0.02 || p.y < ziemia(p.xz)) { nic(); return; }
    } else if (poz == 1 || poz == 2) { // pojawia sie na ziemi, zyje chwile i zjawia sie gdzie indziej
        float ok = max(dodat, 0.05) * (0.7 + 0.6 * los(n, 3)), ft = t / ok + los(n, 4); int s = n + int(floor(ft)) * 7919;
        wiek = fract(ft);
        p.xz = mod(vec2(los(s, 0), los(s, 1)) * 2.0 * R - T0.xz, vec2(2.0 * R)) - R;
        float z = ziemia(p.xz); if (z < -200.0) { nic(); return; }
        p.y = z; krycie *= smoothstep(1.0, 0.75, length(p.xz) / R);
        if (abs(p.y) > H || krycie < 0.02) { nic(); return; }
        n = s;
    }

    if (ksztalt == 0) { // kreska wzdluz ruchu
        vec3 a = normalize(v), b = normalize(cross(a, p)); dlugosc = dodat * (0.75 + 0.5 * los(n, 6));
        float g = px * (oN > 1 ? float(oN) : 1.0);
        uv = vec2(c.x * float(oN), c.y * dlugosc);
        p += b * (c.x - 0.5) * g - a * c.y * dlugosc * px;
    } else if (ksztalt == 1 || ksztalt == 2 || ksztalt == 3 || ksztalt == 4) {
        obraz = o0 + (ksztalt == 3 ? min(int(wiek * float(oN)), oN - 1) : int(los(n, 7) * 0.999 * float(oN)));
        vec2 r = vec2(ROZ[obraz]), h = r * px * 0.5 * (ksztalt == 3 ? 1.0 : 0.8 + 0.5 * los(n, 8)); vec3 a, b; uv = vec2(c.x, 1.0 - c.y) * r;
        if (ksztalt == 1) { // obraca sie w locie; od przechylu zalezy odcien
            float A = t * (0.6 + 1.5 * los(n, 9)) + float(n), B = t * (1.0 + 2.2 * los(n, 10)) + float(n) * 1.7; a = vec3(cos(A), sin(B) * 0.35, sin(A)); b = vec3(-sin(A) * cos(B), sin(B), cos(A) * cos(B));
            odcien = cos(B) > 0.3 ? 1.0 : cos(B) < -0.5 ? -1.0 : 0.0;
        } else if (ksztalt == 4) { // lezy
            float A = float(int(los(n, 9) * 16.0)) * PI / 8.0; a = vec3(cos(A), 0.0, sin(A)); b = vec3(-sin(A), 0.0, cos(A)); p.y += 0.02 + 0.015 * los(n, 10);
            krycie *= smoothstep(0.0, 0.10, wiek) * smoothstep(1.0, 0.80, wiek);
        } else if (ksztalt == 3) { a = normalize(vec3(-p.z, 0.0, p.x)); b = vec3(0.0, 1.0, 0.0); p.y += h.y; }
        else { a = prawo; b = gora; if (swieci) odcien = sin(t * (3.0 + 5.0 * los(n, 9)) + float(n)) > 0.2 ? 0.0 : -1.0; }
        p += a * (c.x - 0.5) * 2.0 * h.x + b * (c.y - 0.5) * 2.0 * h.y;
    } else if (ksztalt == 5) { uv = c * 14.0; p += vec3(c.x - 0.5, 0.0, c.y - 0.5) * 14.0 * px; p.y += 0.02; }
    else if (ksztalt == 6) { // lampion: szesc scian, kazda ma swoj odcien
        float A = float(n) + t * 0.25 * (los(n, 9) - 0.5) + 0.3 * sin(t * 0.7 + float(n)), ca = cos(A), sa = sin(A), s = px * (0.8 + 0.5 * los(n, 8)); vec3 X = vec3(ca, 0.0, sa) * 5.0 * s, Y = vec3(0.0, 6.0 * s, 0.0), Z = vec3(-sa, 0.0, ca) * 5.0 * s;
        vec3 N = m == 0 ? Z : m == 1 ? X : m == 2 ? -Z : m == 3 ? -X : m == 4 ? -Y : Y, a = m == 0 ? X : m == 1 ? -Z : m == 2 ? -X : m == 3 ? Z : X, b = m < 4 ? Y : Z;
        if (dot(N, p + N) > 0.0) { nic(); return; }
        obraz = o0 + (m < 4 ? (n % 3 == 0 ? 1 : 0) : m == 4 ? 2 : 3); vec2 r = vec2(ROZ[obraz]); uv = vec2(c.x, 1.0 - c.y) * r; odcien = m < 4 && (m & 1) == 1 ? -1.0 : 0.0;
        if (sin(t * 7.0 + float(n) * 3.0) * sin(t * 3.1 + float(n)) > 0.55) odcien -= 1.0;
        p += N + a * (c.x - 0.5) * 2.0 + b * (c.y - 0.5) * 2.0;
    } else if (ksztalt == 9) { uv = c * 2.0 - 1.0; p += (prawo * uv.x + gora * uv.y) * dodat; dlugosc = dodat / px; }
    else if (ksztalt == 7) { // podmuch: smuga leci z wiatrem i raz robi petle
        vec3 d = length(w) > 0.01 ? normalize(w) : vec3(1.0, 0.0, 0.0); float dr = 7.0 + 5.0 * los(n, 5), rp = 0.35 + 0.5 * los(n, 6), wy = 0.4 + 3.2 * los(n, 7) * los(n, 8), fa = los(n, 9) * 6.28; vec3 P[2];
        for (int j = 0; j < 2; j++) { float u = wiek * 1.3 + float(m + j) / 32.0 * 0.45, A = 2.0 * PI * smoothstep(0.62, 0.92, u); P[j] = p + d * ((u - 0.8) * dr + rp * sin(A)) + vec3(0.0, wy + rp * (1.0 - cos(A)) + 0.18 * sin(u * 9.0 + fa), 0.0); }
        vec3 b = normalize(cross(P[1] - P[0], P[0])); float g = float(oN);
        uv = vec2((float(m) + c.x) / 32.0, (c.y - 0.5) * g); p = P[0] + (P[1] - P[0]) * c.x + b * (c.y - 0.5) * g * px;
        krycie *= sin(PI * wiek) * smoothstep(0.4, 1.6, length(p));
    } else if (ksztalt == 8) { // piorun: glowna galaz i trzy boczne
        int s = ob; vec3 A, B; float g = 1.0; wiek = T1.w; swiatlo = 1.0;
        if (q < 24) { A = grom(s, q, H); B = grom(s, q + 1, H); g = 1.0; }
        else { int b = (q - 24) / 8, j = (q - 24) % 8; vec3 od = grom(s, 3 + b * 6, H), ki = normalize(vec3(los(s, 60 + b) - 0.5, -0.45, los(s, 64 + b) - 0.5)); vec3 J0 = vec3(los(s, 70 + b * 9 + j) - 0.5, 0.0, los(s, 170 + b * 9 + j) - 0.5) * 2.4, J1 = vec3(los(s, 71 + b * 9 + j) - 0.5, 0.0, los(s, 171 + b * 9 + j) - 0.5) * 2.4;
            float kr = H / 28.0; A = od + ki * float(j) * kr + (j == 0 ? vec3(0.0) : J0); B = od + ki * float(j + 1) * kr + J1; g = 0.55 * (1.0 - float(j) / 9.0); }
        A += T0.xyz; B += T0.xyz; float sz = 14.0 * g; vec3 e = normalize(cross(B - A, A));
        uv = vec2(c.x * 8.0, (c.y - 0.5) * sz); dlugosc = sz; p = A + (B - A) * c.x + e * (c.y - 0.5) * sz * px;
        krycie = T0.w * (wiek < 0.35 ? 1.0 : wiek < 0.48 ? 0.15 : wiek < 0.70 ? 0.9 : 0.9 * (1.0 - (wiek - 0.70) / 0.30));
    }
    gl_Position = ProjMat * ModelViewMat * vec4(p, 1.0);
}
