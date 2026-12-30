#version 330

#moj_import <minecraft:dynamictransforms.glsl>

// Scena 3D z tapety. ModelViewMat: cala kamera. TextureMat: [0] czas, rozmiar mapy swiatla, 1 = odbicie w wodzie | [1] mgla bliska | [2] poczatek i dlugosc mgly, jej moc, lustro | [3] kamera i sila wiatru
in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV2;

uniform sampler2D Sampler2; // spis materialow

out vec2 uv;
out vec2 sw;
out vec3 poz;
flat out vec4 barwa;  // kolor, rodzaj
flat out vec4 blask;  // kolor swiecenia, moc
flat out vec4 cechy;  // prog, mieszanie, szorstkosc, znaki
flat out vec4 kafel;  // miejsce obrazka w atlasie
flat out float daleko;

void main() {
    int m = int(Color.r * 255.0 + 0.5), f = int(Color.g * 255.0 + 0.5);
    barwa = texelFetch(Sampler2, ivec2(m, 0), 0); barwa.rgb *= barwa.rgb * 1.0; barwa.a = floor(barwa.a * 255.0 + 0.5);
    blask = texelFetch(Sampler2, ivec2(m, 1), 0); blask.rgb *= blask.rgb; blask.a *= 16.0;
    cechy = texelFetch(Sampler2, ivec2(m, 2), 0); cechy.a = floor(cechy.a * 255.0 + 0.5);
    vec4 k = floor(texelFetch(Sampler2, ivec2(m, 3), 0) * 255.0 + 0.5), w = floor(texelFetch(Sampler2, ivec2(m, 4), 0) * 255.0 + 0.5);
    kafel = vec4(k.x + k.y * 256.0, k.z + k.w * 256.0, w.x + w.y * 256.0, w.z + w.w * 256.0);
    daleko = float(f & 1);
    vec3 p = Position;
    float t = TextureMat[0].x;
    if ((f & 2) != 0) p += TextureMat[3].w * vec3(sin(t * 1.3 + p.x * 0.9 + p.z * 0.7), 0.6 * sin(t * 1.1 + p.y * 0.8 + p.x * 0.5), 0.35 * sin(t * 1.7 + p.x + p.y));
    uv = UV0; sw = vec2(UV2) / 8.0 / TextureMat[0].yz; poz = p;
    if (TextureMat[0].w > 0.5) p.z = 2.0 * TextureMat[2].w - p.z;
    gl_Position = ModelViewMat * vec4(p, 1.0);
}
