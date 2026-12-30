#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;
uniform sampler2D Sampler4;

in vec2 uv;
in vec3 nor;
in vec3 poz;
in vec3 model;

out vec4 fragColor;

// TextureMat: [0] kolor poswiaty + sila, [1] czas, przod fali, rozblysk, zapal, [2] barwa stali + ile, [3] swiatlo blok/niebo, obrot kamery, styl
// ColorModulator: poczatek ostrza, dlugosc, jasnosc odbic, 1 dla duzej broni albo bok obrazka * 10 + 2 + sposob swiecenia

float los(vec2 p) { return fract(sin(dot(p, vec2(41.3, 289.1))) * 43758.55); }
float szum(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(los(i), los(i + vec2(1, 0)), f.x), mix(los(i + vec2(0, 1)), los(i + vec2(1, 1)), f.x), f.y);
}

float okno(float x, float a, float b, float m) { return smoothstep(a - m, a + m, x) * (1.0 - smoothstep(b - m, b + m, x)); }

// Studio: kilka miekkich lamp ustawionych dookola gracza. Dzieki nim metal lapie blask, gdy bron sie obraca.
vec3 studio(vec3 r, float sz) {
    float az = atan(r.x, r.z), el = r.y, m = 0.05 + sz * 0.5;
    vec3 c = mix(vec3(0.10, 0.108, 0.125), vec3(0.50, 0.53, 0.60), smoothstep(-0.45, 0.9, el));
    // szeroka miekka lampa za plecami gracza: plaska strona ostrza jest dzieki niej jasna
    c += vec3(0.20, 0.20, 0.195) * okno(az, -1.1, 0.95, 0.42) * okno(el, -0.70, 0.75, 0.30) + vec3(0.56, 0.55, 0.52) * okno(az, -0.62, 0.40, 0.16 + sz * 0.3) * okno(el, -0.06, 0.46, 0.05 + sz * 0.3);
    c += vec3(1.55, 1.48, 1.36) * okno(az, -1.35, -0.75, m) * okno(el, -0.25, 0.85, m);
    c += vec3(0.75, 0.86, 1.05) * okno(az, 1.15, 1.42, m) * okno(el, -0.6, 0.9, m);
    c += vec3(1.25) * okno(az, 0.12, 0.22, m * 0.7) * okno(el, -0.2, 0.8, m);
    c += vec3(1.1, 1.05, 0.98) * smoothstep(0.80 - m, 0.93 + m, el);
    c += vec3(0.6, 0.62, 0.68) * okno(az, 2.4, 2.9, m) * okno(el, -0.5, 0.5, m);
    return c;
}

void main() {
    vec4 t0 = texture(Sampler0, uv), t1 = texture(Sampler1, uv);
    float ao = t1.r, sz = t1.g, met = t1.b, stal = t1.a, e = t0.a;
    ao = mix(ao, max(ao, 0.88), stal);
    float wys = model.y, wsz = model.x, czas = TextureMat[1].x;
    // Obrazek 16x16: swiatlo skacze z punktu na punkt, a obrys swieci mocniej niz srodek.
    bool mini = ColorModulator.w > 5.0;
    float bok = floor(ColorModulator.w / 10.0), tryb = ColorModulator.w - bok * 10.0, halo = 1.0, zar2 = 0.0;
    if (mini) {
        vec2 p = floor(uv * bok) + 0.5;
        float c = 48.0 / bok * 0.70711;
        wys = (p.x + bok - p.y) * c - 10.6; wsz = (p.x - bok + p.y) * c;
        float obrys = step(0.9, e), srodek = step(0.3, e) - obrys;
        // Obrys to cienka kreska na samym brzegu ksztaltu. Rysunek z gry zostaje nietkniety.
        float brzeg = 0.0, gr = 0.20 * bok / 16.0;
        vec3 mz = fwidth(model);
        // Boczne scianki zostaja bez kreski, bo z bliska robila sie z niej kratka.
        if ((tryb < 2.5 || tryb > 4.5) && obrys > 0.5 && mz.z < 0.05 * (mz.x + mz.y)) {
            vec2 f = fract(uv * bok);
            for (int i = 0; i < 9; i++) {
                vec2 o = vec2(float(i % 3) - 1.0, float(i / 3) - 1.0), q = (p + o) / bok;
                if (i == 4 || (q.x > 0.0 && q.y > 0.0 && q.x < 1.0 && q.y < 1.0 && textureLod(Sampler0, q, 0.0).a > 0.3)) continue;
                vec2 od = vec2(o.x < 0.0 ? f.x : o.x > 0.0 ? 1.0 - f.x : 0.0, o.y < 0.0 ? f.y : o.y > 0.0 ? 1.0 - f.y : 0.0);
                brzeg = max(brzeg, 1.0 - smoothstep(gr * 0.45, gr, length(od)));
            }
        }
        if (tryb < 2.5) e = brzeg * 0.92;
        else if (tryb < 3.5) e = obrys * 0.70 + srodek * 0.42;
        else if (tryb < 4.5) { e = 0.0; halo = obrys + srodek * 0.5; }
        else {
            // Efekty na samym ostrzu, plynne, bez kratek.
            vec2 g = uv * bok;
            float a = (g.x + bok - g.y) * c - 10.6, b = (g.x - bok + g.y) * c, t = czas, d2 = (a - ColorModulator.x) / ColorModulator.y, w = 0.0, pas = step(0.3, e);
            if (tryb < 5.5) {
                float n = szum(vec2(b * 0.55, a * 0.30 - t * 5.0)) * 0.62 + szum(vec2(b * 1.4 + 3.0, a * 0.75 - t * 9.0)) * 0.38;
                w = smoothstep(0.40, 0.78, n + abs(b) * 0.035); zar2 = smoothstep(0.62, 0.95, n);
            } else if (tryb < 6.5) {
                for (int i = 0; i < 2; i++) {
                    float k = floor(t * 13.0 + float(i) * 0.5), s = float(i) * 17.0;
                    float x = (szum(vec2(a * 0.42 + k * 3.7, s)) - 0.5) * 7.0 + (szum(vec2(a * 1.5 - k * 1.9, s + 5.0)) - 0.5) * 2.4;
                    w = max(w, step(0.42, los(vec2(k, s + 2.0))) * 0.16 / (0.12 + (b - x) * (b - x) * 1.8));
                }
                w = min(w, 1.0); zar2 = w * w;
            } else if (tryb < 7.5) {
                vec2 q = vec2(a, b) * 0.62; vec2 i = floor(q), f = fract(q) - 0.5;
                float l = los(i), mig = 0.5 + 0.5 * sin(t * (2.0 + 4.0 * l) + l * 40.0);
                vec2 o = (vec2(los(i + 3.1), los(i + 7.7)) - 0.5) * 0.6;
                w = step(0.45, l) * mig * smoothstep(0.30, 0.02, length(f - o)); zar2 = w;
                w = max(w, 0.42 * smoothstep(0.45, 0.80, szum(vec2(a * 0.16 + t * 0.35, b * 0.30 - t * 0.2)) * 0.7 + szum(vec2(a * 0.45 - t * 0.3, b * 0.7)) * 0.3));
            } else {
                float r2 = (fract(t * 0.55) * 1.7 - 0.3 - d2) * 7.0 + b * 0.05;
                w = exp(-r2 * r2) + 0.30 * exp(-pow(r2 - 1.3, 2.0) * 2.0); w = min(w, 1.0) * 0.85; zar2 = w * w * 0.35;
            }
            e = max(w * pas, brzeg * 0.7);
            zar2 *= pas;
        }
    }
    float dl = (wys - ColorModulator.x) / ColorModulator.y;

    float zapal = clamp((TextureMat[1].w - dl) / 0.08, 0.0, 1.0), r = TextureMat[1].y - dl;
    float fala = pow(clamp(min(1.0 - r / 0.45, 1.0 + r / 0.06), 0.0, 1.0), 1.7);
    float plyn = szum(vec2(wys * 1.1 - czas * 2.6, wsz * 2.4 + (mini ? 0.0 : model.z))) * 0.6 + szum(vec2(wys * 2.7 - czas * 4.4, wsz * 5.0 + 7.0)) * 0.4;
    if (TextureMat[3].w > 1.5) { fala = 0.0; plyn = 0.75; }
    else if (TextureMat[3].w > 0.5) { fala = 0.0; plyn *= 0.7 + 0.5 * TextureMat[1].y; }
    float goraco = max(clamp(fala + TextureMat[1].z, 0.0, 1.0) * (mini ? 0.45 : 1.0), zar2), moc = e * TextureMat[0].w * zapal;
    vec3 zar = mix(TextureMat[0].rgb * (0.62 + 0.75 * plyn), vec3(1.0, 0.985, 0.90) * 1.25, goraco * 0.85);

#ifdef BLASK
    if (mini && tryb > 3.5 && tryb < 4.5) moc = halo * TextureMat[0].w * zapal;
    fragColor = vec4(zar * moc * (0.42 + 0.30 * plyn + 0.85 * goraco) * (mini ? 0.62 : 1.0), 1.0);
#else
    vec3 n = normalize(nor), v = normalize(-poz);
    vec3 dx = dFdx(poz), dy = dFdy(poz);
    vec2 ux = dFdx(uv), uy = dFdy(uv);
    vec3 tn = texture(Sampler2, uv).xyz * 2.0 - 1.0;
    vec3 a = cross(dy, n), b = cross(n, dx), T = a * ux.x + b * uy.x, B = a * ux.y + b * uy.y;
    float q = inversesqrt(max(max(dot(T, T), dot(B, B)), 1e-12));
    n = normalize(T * q * tn.x - B * q * tn.y + n * max(tn.z, 0.05));
    if (dot(n, v) < 0.0) n = normalize(n - v * dot(n, v) * 1.02);

    vec3 kol = pow(t0.rgb, vec3(2.2));
    if (TextureMat[2].a > 1.5) {
        // Zwykla tekstura w innym kolorze: jasnosc punktu wybiera miejsce miedzy cieniem, kolorem i odblaskiem.
        float q = t0.r;
        if (stal > 0.5) kol = pow(mix(TextureMat[2].rgb * (0.16 + 0.84 * min(q / 0.62, 1.0)), vec3(1.0), max(0.0, (q - 0.62) / 0.38) * 0.50), vec3(2.2));
    } else kol = mix(kol, kol * TextureMat[2].rgb, stal * TextureMat[2].a);
    vec3 swiat = texture(Sampler4, clamp(TextureMat[3].xy, 0.5 / 16.0, 15.5 / 16.0)).rgb;
    swiat = mix(swiat, vec3(dot(swiat, vec3(0.33))), 0.35) * 0.93 + 0.07;

    if (mini) {
        vec3 l = normalize(vec3(-0.45, 0.8, 0.5));
        vec3 m = kol * swiat * (0.70 + 0.42 * max(dot(n, l), 0.0) + 0.10 * abs(n.z));
        m += (kol + 0.15) * swiat * stal * pow(max(dot(reflect(-v, n), l), 0.0), 18.0) * 0.55;
        m = pow(clamp(m, 0.0, 1.0), vec3(1.0 / 2.2));
        // Rysunek ostrza zostaje widoczny pod swiatlem.
        fragColor = vec4(mix(m, zar * (0.72 + 0.5 * dot(m, vec3(0.33))), clamp(moc * (0.85 + 0.15 * goraco), 0.0, 0.9)), 1.0);
        return;
    }
    vec3 o = reflect(-v, n);
    float kc = cos(TextureMat[3].z), ks = sin(TextureMat[3].z);
    vec3 os = vec3(o.x, o.y, o.z);
    vec3 st = studio(os, sz) * swiat;
    float ruch = 0.75 + 0.5 * szum(vec2(atan(o.x * kc - o.z * ks, o.x * ks + o.z * kc) * 2.0, o.y * 2.0));
    vec2 mk = clamp(vec2(0.5) + n.xy * vec2(0.46, 0.44) + tn.xy * 0.02, 0.01, 0.99);
    vec3 sc = pow(texture(Sampler3, mk).rgb, vec3(2.0)) * ColorModulator.z;
    vec3 odb = st * ruch * 0.85 + sc * (1.0 - 0.55 * sz) * 0.95;

    float nv = max(dot(n, v), 0.0);
    vec3 f0 = mix(vec3(0.04), kol, met), fr = f0 + (max(vec3(1.0 - sz), f0) - f0) * pow(1.0 - nv, 5.0);
    float cien = mix(1.0, ao, 0.85);
    vec3 lampa = normalize(vec3(-0.45, 0.8, 0.5));
    vec3 roz = kol * (1.0 - met) * swiat * (0.42 + 0.75 * max(dot(n, lampa), 0.0) + 0.16 * max(n.x, 0.0)) * cien;
    vec3 c = roz + odb * fr * cien * mix(1.0, ao, 0.5);
    c += kol * met * swiat * 0.10 * cien;
    c = c / (1.0 + max(max(c.r, max(c.g, c.b)) - 0.75, 0.0));
    c = pow(max(c, 0.0), vec3(1.0 / 2.2));
    c = mix(c, zar, clamp(moc * (0.80 + 0.2 * goraco), 0.0, 1.0));
    fragColor = vec4(c, 1.0);
#endif
}
