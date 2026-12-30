#version 330

#moj_import <minecraft:dynamictransforms.glsl>

// Bloki z tekstur gry, a swiatlo policzone wczesniej w Blenderze. Wynik jest liniowy, zapisany jako sqrt(c / (1 + c)).
uniform sampler2D Sampler0; // atlas tekstur
uniform sampler2D Sampler1; // mapa swiatla
uniform sampler2D Sampler3; // odbicie sceny w wodzie i kaluzach

in vec2 uv;
in vec2 sw;
in vec3 poz;
flat in vec4 barwa;
flat in vec4 blask;
flat in vec4 cechy;
flat in vec4 kafel;
flat in float daleko;
out vec4 fragColor;

#define CZAS TextureMat[0].x
#define ODBICIE TextureMat[0].w
#define LUSTRO TextureMat[2].w
#define KAM TextureMat[3].xyz

vec3 lin(vec3 c) { return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c)); }
vec3 swiatlo(vec2 p) { vec3 e = min(texture(Sampler1, p).rgb, vec3(0.9975)); e *= e; return e / (1.0 - e); }
vec4 obraz(vec2 u) {
    if (kafel.z < 0.5) return vec4(1.0);
    vec2 roz = vec2(textureSize(Sampler0, 0)), px = u * kafel.zw;
    vec2 dx = dFdx(px), dy = dFdy(px);
    float po = clamp(0.5 * log2(max(dot(dx, dx), dot(dy, dy))) - 0.35, 0.0, 4.0), br = 0.5 * exp2(floor(po + 0.5));
    px = clamp(fract(u) * kafel.zw, vec2(min(br, 0.5 * kafel.z)), kafel.zw - min(vec2(br), 0.5 * kafel.zw));
    return textureLod(Sampler0, (kafel.xy + px) / roz, po);
}
float los(vec2 p) { p = fract(p * vec2(0.1031, 0.1030)); p += dot(p, p.yx + 33.33); return fract((p.x + p.y) * p.x * 7.31); }
float szum(vec2 p) {
    vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(los(i), los(i + vec2(1, 0)), f.x), mix(los(i + vec2(0, 1)), los(i + vec2(1, 1)), f.x), f.y);
}
vec4 odbite(vec2 ruch) {
    vec2 s = gl_FragCoord.xy / vec2(textureSize(Sampler3, 0)) * ColorModulator.w; s.y = 1.0 - s.y;
    vec4 o = texture(Sampler3, s + ruch); o.rgb *= o.rgb; o.rgb = o.rgb / max(1.0 - o.rgb, 0.004); return o;
}

void main() {
    int rodz = int(barwa.a), znak = int(cechy.a);
    if (ODBICIE > 0.5 && poz.z < LUSTRO - 0.02) discard;
    vec4 tx = obraz(uv);
    vec3 c = vec3(0.0); float a = 1.0;
    vec3 oko = poz - KAM; float odl = length(oko);
    if (rodz <= 1) {
        if ((znak & 1) != 0 && tx.a < 0.5) discard;
        vec3 kol = lin(tx.rgb) * barwa.rgb;
        if (rodz == 1) c = swiatlo(sw);
        else {
            c = kol * swiatlo(sw);
            if (blask.a > 0.0) {
                float j = dot(lin(tx.rgb), vec3(0.2126, 0.7152, 0.0722)), s = (znak & 16) != 0 ? dot(tx.rgb, vec3(0.2126, 0.7152, 0.0722)) : (znak & 32) != 0 ? 1.0 : clamp((j - cechy.x) / (0.62 - cechy.x), 0.0, 1.0);
                c += mix((znak & 48) != 0 ? blask.rgb : kol, blask.rgb, cechy.y) * s * blask.a;
            }
            if ((znak & 2) != 0 && ODBICIE < 0.5 && abs(poz.z - LUSTRO) < 1.6 && abs(dFdx(poz.z)) + abs(dFdy(poz.z)) < 0.0005) {
                float ka = smoothstep(0.42, 0.62, szum(poz.xy * 0.42) * 0.65 + szum(poz.xy * 1.3) * 0.35);
                float bli = clamp(7.0 / odl, 0.0, 1.0);
                vec2 r = (vec2(szum(poz.xy * 5.0 + CZAS * 0.4), szum(poz.yx * 5.0 - CZAS * 0.3)) - 0.5) * (0.006 + 0.012 * (1.0 - ka)) * bli * bli;
                vec3 od = vec3(0.0); float ws = 0.0, dl = (0.004 + 0.020 * (1.0 - ka)) * (0.35 + 0.65 * bli); // mokry kamien rozciaga swiatla w pionie
                for (int i = -3; i <= 3; i++) { float w = 4.0 - abs(float(i)); od += min(odbite(r + vec2(0.0, float(i) * dl)).rgb, vec3(6.0)) * w; ws += w; }
                od /= ws;
                float fr = 0.04 + 0.96 * pow(1.0 - clamp(-oko.z / odl, 0.0, 1.0), 5.0);
                c += od * mix(0.35, 0.95, ka) * mix(fr, 1.0, 0.12);
            }
        }
    } else if (rodz == 2) {
        vec2 r = vec2(szum(poz.xy * vec2(0.7, 2.2) + CZAS * 0.35), szum(poz.yx * vec2(2.0, 0.9) - CZAS * 0.28)) - 0.5;
        r += 0.45 * (vec2(szum(poz.xy * vec2(2.4, 6.0) - CZAS * 0.6), szum(poz.yx * vec2(5.0, 2.8) + CZAS * 0.5)) - 0.5);
        float ku = clamp(-oko.z / odl, 0.0, 1.0), fr = 0.03 + 0.97 * pow(1.0 - ku, 4.0);
        vec4 o = odbite(r * vec2(0.012, 0.05) * clamp(9.0 / odl, 0.15, 1.0));
        c = lin(tx.rgb) * barwa.rgb * swiatlo(sw) * (1.0 - fr) + o.rgb * fr;
        a = 1.0 - fr * (1.0 - o.a) ; // tam, gdzie odbija sie samo niebo, przeswituje obraz nieba
    } else if (rodz == 3) {
        vec4 w = obraz(vec2(uv.x, uv.y - CZAS * 1.1));
        float j = clamp((dot(lin(w.rgb), vec3(0.2126, 0.7152, 0.0722)) - 0.3636) / 0.1242, 0.0, 1.0);
        vec3 k = mix(vec3(0.075, 0.27, 0.40), blask.rgb, j); c = k * (swiatlo(sw) + blask.a); a = 0.96; c *= a;
    } else if (rodz == 4) {
        a = tx.a; if (a < 0.02) discard; c = lin(tx.rgb) * barwa.rgb * swiatlo(sw) * a;
    } else if (rodz == 5) {
        float g = max(0.0, 1.0 - length(uv * 2.0 - 1.0)); a = min(1.0, pow(g, 1.9) * blask.a * 0.8) * smoothstep(0.4, 2.5, odl); c = blask.rgb * a;
    } else if (rodz == 6) {
        c = blask.rgb * blask.a * pow(max(sin(uv.x * 3.14159), 0.0), 1.6) * pow(clamp(uv.y, 0.0, 1.0), max(cechy.x * 4.0, 0.2)) * (0.85 + 0.15 * sin(CZAS * 0.5 + poz.x)); a = 0.0;
    } else {
        float h = clamp(1.0 - uv.y, 0.0, 1.0), pr = szum(vec2(uv.x * 9.0 + CZAS * 0.12, h * 1.1)) * 0.6 + szum(vec2(uv.x * 27.0 - CZAS * 0.2, h * 2.0)) * 0.4;
        c = mix(barwa.rgb, blask.rgb, smoothstep(0.10, 0.55, h)) * smoothstep(0.0, 0.06, h) * pow(1.0 - h, 1.6) * mix(0.12, blask.a, smoothstep(0.32, 0.72, pr)) * 0.34; a = 0.0;
    }
    // mgla z odlegloscia, dokladnie taka jak w Blenderze
    vec4 mg = TextureMat[1]; vec3 me = TextureMat[2].xyz;
    if (daleko > 0.5) { mg = vec4(ColorModulator.rgb, 1.0); me = vec3(60.0, 420.0, 0.95); }
    if (rodz < 5) { float f = (1.0 - exp(-clamp((odl - me.x) / me.y, 0.0, 1.0) * mg.a * 3.0)) * me.z; c = c * (1.0 - f) + mg.rgb * f * a; }
    vec3 e = sqrt(max(c, 0.0) / (1.0 + max(c, 0.0)));
    if (a > 0.0 && a < 0.999) { vec3 q = max(c, 0.0) / a; e = mix(e, sqrt(q / (1.0 + q)) * a, 0.6); } else if (a <= 0.0) e = min(max(c, 0.0), 1.0); // samo swiatlo dodaje sie wprost
    fragColor = vec4(e + (los(gl_FragCoord.xy + fract(CZAS) * 91.0) - 0.5) / 255.0 * step(0.001, a), a);
}
