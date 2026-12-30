#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler4;

in vec2 uv;
in vec3 nor;
in vec3 poz;

out vec4 fragColor;

// TextureMat: [0] kolor poswiaty + rozblysk, [1] poczatek rekojesci + jej grubosc, [2] koniec rekojesci + druga warstwa skorki (0 brak, 1 prawa, 2 lewa), [3] swiatlo blok/niebo
// Dlugosc normalnej to cien policzony razem z bryla. uv.x > 1 oznacza rekaw z drugiej warstwy skorki.
void main() {
    bool rekaw = uv.x > 1.0;
    vec4 t = texture(Sampler0, vec2(rekaw ? uv.x - 1.0 : uv.x, uv.y));
    if (rekaw) { if (t.a < 0.1) discard; }
    else if (TextureMat[2].w > 0.5) {
        vec4 w = texture(Sampler0, uv + (TextureMat[2].w > 1.5 ? vec2(0.25, 0.0) : vec2(0.0, 0.25)));
        t.rgb = mix(t.rgb, w.rgb, step(0.1, w.a) * w.a);
    }
#ifdef BLASK
    fragColor = vec4(0.0, 0.0, 0.0, 1.0);
#else
    float ao = clamp(length(nor), 0.0, 1.0);
    vec3 n = normalize(nor), v = normalize(-poz);
    // cien rekojesci na skorze: tylko tam, gdzie skora patrzy na rekojesc
    vec3 a = TextureMat[1].xyz, o = TextureMat[2].xyz - a;
    vec3 k = a + o * clamp(dot(poz - a, o) / max(dot(o, o), 1e-6), 0.0, 1.0) - poz;
    float odl = length(k), gr = TextureMat[1].w;
    float cien = 1.0 - 0.50 * clamp(dot(n, k / max(odl, 1e-5)) * 1.5, 0.0, 1.0) * (1.0 - smoothstep(gr * 1.1, gr * 3.6, odl));
    vec3 swiat = texture(Sampler4, clamp(TextureMat[3].xy, 0.5 / 16.0, 15.5 / 16.0)).rgb;
    float s = 0.55 + 0.42 * max(dot(n, normalize(vec3(-0.35, 0.85, 0.40))), 0.0) + 0.20 * max(dot(n, normalize(vec3(-0.6, 0.1, 0.8))), 0.0);
    float c0 = ao * cien;
    vec3 c = t.rgb * swiat * s * vec3(c0, pow(c0, 1.12), pow(c0, 1.18));
    vec3 h = normalize(v + normalize(vec3(-0.35, 0.85, 0.40)));
    c += swiat * 0.045 * pow(max(dot(n, h), 0.0), 14.0) * ao;
    c += TextureMat[0].rgb * TextureMat[0].w * 0.24 * pow(1.0 - max(dot(n, v), 0.0), 2.0);
    fragColor = vec4(c, 1.0);
#endif
}
