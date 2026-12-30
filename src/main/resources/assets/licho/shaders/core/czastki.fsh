#version 330

in vec2 uv;
in vec4 kol;
in float wiek;
in float par;
flat in vec3 kol2;
flat in int rodz;
flat in float ziarno;
uniform sampler2D Sampler0;

out vec4 fragColor;

// Zabojstwa i male aury. Kolor jest juz pomnozony przez krycie, wiec jedno rysowanie miesza zwykle rzeczy ze swieceniem.
float los(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float szum(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(los(i), los(i + vec2(1, 0)), f.x), mix(los(i + vec2(0, 1)), los(i + vec2(1, 1)), f.x), f.y); }
vec4 klatka() { return mix(texture(Sampler0, uv), texture(Sampler0, vec2(uv.x + 0.0625, uv.y)), wiek); }
vec3 zar(float h) { return mix(mix(kol2, kol.rgb, smoothstep(0.03, 0.5, h)), vec3(1.0, 0.97, 0.88), smoothstep(0.55, 1.0, h)); }

void main() {
    vec3 c; float a, swieci = par;
    if (rodz == 0) { vec4 t = texture(Sampler0, uv); c = t.rgb * kol.rgb; a = t.a * kol.a; }
    else if (rodz == 1) { vec4 t = klatka(); c = zar(t.r) * 1.15; a = t.a * kol.a; }
    else if (rodz == 2) { // chmura znika od rzadkich miejsc, wiec sie rozwiewa, a nie blednie
        vec4 t = klatka(); float e = (1.0 - kol.a) * 0.75;
        a = smoothstep(e, e + 0.45, t.a) * min(1.0, kol.a * 1.5);
        c = kol.rgb * (0.18 + t.r) + mix(kol2, vec3(1.0, 0.95, 0.8), smoothstep(0.5, 1.0, t.g)) * t.g * 1.5;
    } else if (rodz == 3) { // scianka krysztalu
        float k = smoothstep(0.72, 1.0, abs(uv.x)), g = szum(vec2(uv.x * 2.0 + ziarno, uv.y * 5.0));
        c = kol.rgb * (0.75 + 0.5 * g) + mix(kol2, vec3(1.0), 0.35) * (k * 0.5 + uv.y * 0.22) + vec3(par);
        a = kol.a * min(1.0, 0.5 + 0.35 * k + 0.5 * par + 0.15 * g); swieci = 0.35;
    } else if (rodz == 4) { // wstega swiatla: uv.y 0 to ogon, 1 glowa
        float x = uv.x * uv.x; c = mix(kol2, kol.rgb, uv.y) * (exp(-x * 5.0) - 0.0067) + vec3(1.0, 0.98, 0.94) * exp(-x * 34.0) * par; float g = clamp((1.0 - uv.y) * 9.0, 0.0, 1.0); a = kol.a * smoothstep(x * 0.9, x * 0.9 + 0.35, g); swieci = 1.0;
    } else if (rodz == 5) { float r = length(uv); if (r > 1.0) discard; float g = 1.0 - r; c = kol.rgb * g * g * (0.35 + 0.65 * g) + vec3(1.0, 0.98, 0.94) * exp(-r * r * 26.0) * par; a = kol.a; swieci = 1.0; }
    else if (rodz == 6) { // rozchodzacy sie krag
        float r = length(uv); if (r > 1.0) discard; float d = (r - wiek) / par, g = d > 0.0 ? exp(-d * d * 9.0) : exp(d * 1.5);
        g *= (0.7 + 0.5 * szum(vec2(atan(uv.y, uv.x) * 9.0, ziarno + r * 3.0))) * (1.0 - smoothstep(0.94, 1.0, r));
        c = mix(kol2, kol.rgb, clamp(1.0 + d * 0.5, 0.0, 1.0)) * g + vec3(1.0) * exp(-d * d * 40.0) * 0.7; a = kol.a; swieci = 1.0;
    } else if (rodz == 7) { // zorza
        float x = uv.x * 7.0 + ziarno, p = szum(vec2(x * 2.3 + wiek * 3.0, wiek * 2.0)) * 0.6 + szum(vec2(x * 7.0 - wiek * 5.0, 3.0)) * 0.4, y = uv.y;
        float g = smoothstep(0.0, 0.07, y) * exp(-y * (1.6 + 2.6 * (1.0 - p))) * (0.25 + 1.5 * p * p) * (1.0 - smoothstep(0.7, 1.0, y));
        c = mix(kol.rgb, kol2, smoothstep(0.1, 0.75, y + p * 0.15)) * g * 1.5 + vec3(0.8, 1.0, 0.9) * exp(-pow(abs(y - 0.06) * 22.0, 2.0)) * p * 0.45; a = kol.a; swieci = 1.0;
    } else if (rodz == 9) {
        // Zakryta tarcza ze zmienną koroną i pojedynczym rozbłyskiem na brzegu.
        float r = length(uv);
        if (r > 1.0) discard;
        vec2 n = uv / max(r, .001);
        float d = r - .435;
        float g = szum(n * 8.0 + wiek * 4.0) + .42 * szum(n * 31.0 - wiek * 6.0);
        float glow = exp(-abs(d) * (15.0 - g * 8.0)) * (1.0 - smoothstep(.70, 1.0, r));
        vec2 pt = uv - .435 * vec2(cos(wiek * 5.0), sin(wiek * 5.0));
        float star = exp(-abs(pt.x)*7.0 - abs(pt.y)*100.0) + exp(-length(pt)*22.0);
        float disc = 1.0 - smoothstep(-.012, .008, d);
        c = mix(kol2, kol.rgb, clamp(glow, 0.0, 1.0)) * glow * (.45 + g);
        c += vec3(1.0, .94, .72) * (star + exp(-abs(d)*100.0));
        c += vec3(.035, .018, .075) * disc;
        a = kol.a; swieci = 1.0 - disc;
    } else { // banka
        float r = length(uv); if (r > 1.0) discard; float o = smoothstep(0.45, 0.97, r) * (1.0 - smoothstep(0.95, 1.0, r));
        c = 0.55 + 0.45 * cos(6.2832 * (r * 1.4 + uv.y * 0.35 + wiek + szum(uv * 2.0 + ziarno) * 0.5 + vec3(0.0, 0.33, 0.67)));
        float b = exp(-dot(uv - vec2(-0.42, 0.45), uv - vec2(-0.42, 0.45)) * 55.0) + 0.45 * exp(-dot(uv - vec2(0.5, -0.5), uv - vec2(0.5, -0.5)) * 80.0);
        a = (o * 0.75 + b + 0.06) * kol.a; c = mix(c * kol.rgb, vec3(1.0), clamp(b, 0.0, 1.0)); swieci = 0.55;
    }
    if (a < 0.003) discard;
    c = c * a + (los(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(max(c, 0.0), a * (1.0 - swieci));
}
