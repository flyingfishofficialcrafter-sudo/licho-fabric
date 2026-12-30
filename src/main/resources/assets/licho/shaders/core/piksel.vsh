#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler4;

in vec3 Position;
in vec2 UV0;
in vec3 Normal;

flat out vec3 barwa;

// ColorModulator: rzad palety, rozblysk, polozenie blysku na ostrzu (ponizej -1: brak), zaklecie; TextureMat[0]: swiatlo z klockow, z nieba, czas
void main() {
    vec4 p = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * p;
    vec3 n = normalize(mat3(ModelViewMat) * Normal);
    int kod = int(UV0.x + 0.5), ton = kod % 6;
    float f = UV0.y, zakl = 0.0;
    if (f >= 0.0) {
        float d = abs(f - ColorModulator.z);
        ton += d < 0.05 ? 2 : d < 0.11 ? 1 : 0;
        ton += ColorModulator.y > 0.6 ? 2 : ColorModulator.y > 0.2 ? 1 : 0;
        ton = min(ton, 5);
        float k = fract(f * 1.6 - TextureMat[0].z * 0.24);
        zakl = ColorModulator.w * (k < 0.10 ? 0.42 : k < 0.24 ? 0.24 : 0.0);
    }
    // Swiatlo z lewej z gory: kazda scianka ma jeden odcien, a stal blyska, gdy obroci sie do swiatla.
    vec3 swiatlo = vec3(-0.41, 0.76, 0.50);
    float d = max(dot(n, swiatlo), 0.0), sp = pow(max(dot(n, normalize(swiatlo + normalize(-p.xyz))), 0.0), 26.0);
    bool stal = kod < 18;
    if (stal && sp > 0.30) ton = min(ton + 1, 5);
    vec3 c = texelFetch(Sampler0, ivec2(kod - kod % 6 + ton, int(ColorModulator.x + 0.5)), 0).rgb;
    if (stal) c = mix(c, vec3(1.0), sp > 0.72 ? 0.34 : 0.0);
    c = mix(c, vec3(0.66, 0.40, 1.0), zakl);
    float s = min(1.08, 0.60 + 0.44 * d + 0.16 * abs(n.z));
    vec3 l = texture(Sampler4, TextureMat[0].xy).rgb;
    if (kod >= 54) l = max(l, vec3(0.92));
    barwa = c * s * l;
}
