#version 330

#moj_import <minecraft:dynamictransforms.glsl>

out vec4 fragColor;

// TextureMat: [0] kolor przy horyzoncie i czas, [1] kolor nad głową i noc
#ifdef NIEBO
in vec3 kier;

float los(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float szum(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(los(i), los(i + vec2(1, 0)), f.x), mix(los(i + vec2(0, 1)), los(i + vec2(1, 1)), f.x), f.y);
}

void main() {
    vec3 d = normalize(kier), dol = TextureMat[0].rgb, gora = TextureMat[1].rgb;
    float h = max(d.y, 0.0), noc = TextureMat[1].a;
    vec3 c = mix(dol, gora, 1.0 - exp(-h * 3.4));
    if (noc > 0.0 && d.y > 0.02) {
        vec3 a = abs(d);
        vec2 s = a.y > a.x && a.y > a.z ? d.xz / a.y : a.x > a.z ? d.yz / a.x + 7.0 : d.xy / a.z + 13.0;
        vec2 k = floor(s * 46.0);
        c += noc * step(0.982, los(k)) * (0.35 + 0.65 * los(k + 3.0)) * smoothstep(0.02, 0.3, d.y);
    }
    if (d.y > 0.02) {
        vec2 p = floor((d.xz / d.y * 34.0 + vec2(TextureMat[0].a * 0.7, 9.0)) / 6.0);
        float n = szum(p * 0.34) * 0.72 + los(p) * 0.28;
        c = mix(c, mix(vec3(1.0), vec3(0.20, 0.23, 0.33), noc), step(0.56, n) * 0.82 * smoothstep(0.03, 0.22, d.y));
    }
    fragColor = vec4(c, 1.0);
}
#else
uniform sampler2D Sampler0;

in vec2 uv;
in vec4 kol;
in vec3 poz;

void main() {
    vec4 t = texture(Sampler0, uv);
    if (t.a < 0.5) discard;
    vec3 c = t.rgb * kol.rgb * ColorModulator.rgb;
    fragColor = vec4(mix(c, TextureMat[0].rgb, smoothstep(17.0, 34.0, length(poz)) * ColorModulator.a), 1.0);
}
#endif
