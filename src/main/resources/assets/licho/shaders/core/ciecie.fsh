#version 330

#moj_import <minecraft:dynamictransforms.glsl>

in vec2 uv;
in vec4 kol;

out vec4 fragColor;

// uv.x < 2: smuga ciecia (wzdluz drogi, w poprzek), 3: iskra, od 4: gwiazdka na stali. kol.r wiek miejsca, kol.g moc, kol.b krycie, kol.a ziarno
float los(vec2 p) { return fract(sin(dot(p, vec2(41.3, 289.1))) * 43758.55); }
float szum(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(los(i), los(i + vec2(1, 0)), f.x), mix(los(i + vec2(0, 1)), los(i + vec2(1, 1)), f.x), f.y);
}

void main() {
    // Bron z pikseli: ColorModulator.a = 2, a w TextureMat[0..2] sa trzy barwy ostrza. Zadnych przejsc i rozmyc.
    if (ColorModulator.a > 1.5) {
        vec3 jasna = TextureMat[0].rgb, srodek = TextureMat[1].rgb, ciemna = TextureMat[2].rgb;
        if (uv.x > 3.5) {
            // gwiazdka na kratce 9x9: rosnacy i malejacy krzyzyk
            ivec2 q = abs(ivec2(floor(vec2(uv.x - 4.0, uv.y) * 9.0)) - 4);
            int r = int(floor(4.5 * sin(clamp(kol.r, 0.0, 1.0) * 3.1416) * (0.45 + 0.55 * kol.g)));
            if (min(q.x, q.y) != 0 || q.x + q.y > r) discard;
            fragColor = vec4(q.x + q.y < 2 ? jasna : srodek, 1.0);
        } else if (uv.x >= 2.0) fragColor = vec4(kol.g > 0.45 ? jasna : kol.g > 0.15 ? srodek : ciemna, 1.0);
        else fragColor = vec4(uv.y > 0.8 ? jasna : uv.y > 0.45 ? srodek : ciemna, (uv.y > 0.8 ? 0.92 : uv.y > 0.45 ? 0.62 : 0.34) * min(1.0, kol.b) * (kol.r > 0.55 ? 0.6 : 1.0));
        return;
    }
    vec3 zolty = ColorModulator.rgb * vec3(1.0, 0.88, 0.62), bialy = vec3(1.0, 0.965, 0.82), bursztyn = ColorModulator.rgb * vec3(1.0, 0.56, 0.22);
    float a;
    vec3 c;
    if (uv.x > 3.5) {
        // cztery dlugie promienie, dwa krotkie na ukos i jasny srodek; gwiazdka lekko sie obraca i gasnie
        vec2 p = vec2(uv.x - 5.0 + 0.5, uv.y - 0.5) * 2.0;
        float w = kol.r, k = w * 0.55 - 0.18, roz = 0.35 + 0.65 * smoothstep(0.0, 0.22, w);
        p = mat2(cos(k), -sin(k), sin(k), cos(k)) * p / roz;
        vec2 q = abs(p), s = abs(vec2(p.x + p.y, p.x - p.y) * 0.7071);
        float r = length(p), prom = pow(max(0.0, 1.0 - q.x), 2.2) * exp(-q.y * 34.0) + pow(max(0.0, 1.0 - q.y), 2.2) * exp(-q.x * 34.0);
        float skos = pow(max(0.0, 1.0 - s.x * 2.1), 2.0) * exp(-s.y * 40.0) + pow(max(0.0, 1.0 - s.y * 2.1), 2.0) * exp(-s.x * 40.0);
        float jest = smoothstep(0.0, 0.10, w) * (1.0 - smoothstep(0.35, 1.0, w));
        a = clamp(prom + 0.55 * skos + 0.9 * exp(-r * r * 170.0) + 0.07 * exp(-r * r * 9.0), 0.0, 1.0) * jest * kol.b;
        c = mix(zolty, bialy, clamp(1.3 - r * 2.2, 0.0, 1.0));
    } else if (uv.x >= 2.0) {
        a = kol.b;
        c = kol.g > 0.5 ? mix(zolty, bialy, kol.g * 2.0 - 1.0) : mix(bursztyn, zolty, kol.g * 2.0);
    } else {
        float wiek = kol.r, v = uv.y, u = uv.x;
        // smugi powietrza biegna wzdluz ciecia, wiec szum jest bardzo rozciagniety
        float pasma = szum(vec2(u * 3.0 + kol.a * 37.0, v * 13.0)) * 0.55 + szum(vec2(u * 7.0 + kol.a * 5.0, v * 31.0)) * 0.45;
        // z wiekiem ksiezyc chudnie od wewnatrz, az zostaje sama cienka krawedz
        float zjada = wiek * 1.02 - 0.10, cialo = smoothstep(zjada, zjada + 0.42, v) * (0.12 + 0.88 * smoothstep(0.22, 0.78, pasma + 0.25 * v));
        float brzeg = smoothstep(0.86, 0.955, v) * (1.0 - smoothstep(0.985, 1.0, v) * 0.5);
        float zyje = 1.0 - smoothstep(0.30, 1.0, wiek), swieze = 1.0 - smoothstep(0.0, 0.42, wiek);
        a = max(brzeg * (0.55 + 0.45 * swieze), cialo * (0.16 + 0.50 * v)) * zyje * kol.g * kol.b;
        c = mix(bursztyn, zolty, clamp(v * 1.15 - wiek * 0.7 + pasma * 0.25, 0.0, 1.0));
        c = mix(c, bialy, clamp(brzeg * swieze + (1.0 - smoothstep(0.0, 0.10, wiek)) * 0.35 * v, 0.0, 1.0));
    }
    a = clamp(a * ColorModulator.a, 0.0, 1.0);
#ifdef BLASK
    fragColor = vec4(c * a * TextureMat[0].w * 0.55, 1.0);
#else
    fragColor = vec4(c, a);
#endif
}
