#version 330

in vec2 uv;
flat in float krycie;
flat in vec3 kol;
flat in vec3 kol2;
flat in int ksztalt;
flat in int obraz;
flat in float odcien;
flat in float wiek;
flat in float dlugosc;
flat in float swiatlo;
flat in float biel;
uniform sampler2D Sampler0;

out vec4 fragColor;

float krata(vec2 p) { ivec2 i = ivec2(mod(p, 4.0)); const int M[16] = int[16](0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5); return (float(M[i.x + i.y * 4]) + 0.5) / 16.0; }
vec3 ton(float t) {
    vec3 a = kol2, b = kol; t = floor(clamp(t, 0.0, 5.0) + 0.001);
    return t < 0.5 ? a * 0.55 : t < 1.5 ? a : t < 2.5 ? mix(a, b, 0.5) : t < 3.5 ? b : t < 4.5 ? mix(b, vec3(1.0, 0.99, 0.95), 0.45 * biel) : mix(min(b * 1.25, vec3(1.0)), vec3(1.0, 0.99, 0.95), biel);
}

void main() {
    vec3 c = kol; float a = krycie, kryje = 1.0;
    if (ksztalt == 0) { float u = (floor(uv.y) + 0.5) / dlugosc; c = ton(u < 0.14 ? 5.0 : u < 0.45 ? 4.0 : u < 0.75 ? 3.0 : 2.0); a *= 1.0 - floor(u * 5.0) * 0.18; }
    else if (ksztalt == 5) { float r = length(floor(uv) - 6.5), g = 1.0 + floor(wiek * 6.0); if (abs(r - g) > 0.55) discard; c = ton(4.0); a *= 0.8 * (1.0 - wiek); }
    else if (ksztalt == 7) { float k = sin(3.14159 * uv.x); a *= floor(k * 6.0) / 6.0; c = ton(4.0); kryje = 0.6; }
    else if (ksztalt == 8) { float d = abs(floor(uv.y) + 0.5); if (d < 1.0) c = vec3(1.0); else if (d < 2.0) c = ton(4.0); else { c = ton(3.0); kryje = 0.0; a *= 0.45 * pow(max(0.0, 1.0 - (d - 2.0) / max(dlugosc * 0.5 - 2.0, 0.5)), 1.6); } }
    else if (ksztalt == 9) { vec2 q = (floor(uv * dlugosc) + 0.5) / dlugosc; float r = length(q); if (r > 1.0) discard; float s = pow(1.0 - r, 2.0); a *= floor(s * 12.0 + krata(floor(uv * dlugosc))) / 12.0; kryje = 0.0; }
    else {
        vec4 x = texelFetch(Sampler0, ivec2(obraz % 8 * 16, obraz / 8 * 16) + ivec2(clamp(floor(uv), vec2(0.0), vec2(15.0))), 0);
        if (x.a < 0.5) discard;
        c = ton(clamp(floor(x.r * 12.75 + 0.5) + odcien, 0.0, 5.0));
    }
    a = clamp(a, 0.0, 1.0); if (a < 0.01) discard;
    fragColor = vec4(c * swiatlo * a, a * kryje);
}
