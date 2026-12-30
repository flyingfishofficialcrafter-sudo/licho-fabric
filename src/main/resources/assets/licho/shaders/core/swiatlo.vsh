#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;

out vec2 uv;
out vec4 kol;
out float wiek;
out float par;
flat out vec3 kol2;
flat out int rodz;
flat out float ziarno;
#ifdef DEKAL
flat out mat4 odwrotna;
flat out vec3 srodek;
flat out vec2 roz;
#endif

void main() {
    int a = UV1.x & 0xFFFF, k = UV2.y & 0xFFFF;
    rodz = a & 63;
    ziarno = float(a >> 6);
    wiek = float(UV1.y) / 32767.0;
    par = float(UV2.x) / 32767.0;
    kol = Color;
    kol2 = vec3(float(k >> 11), float(k >> 5 & 63) * 0.5, float(k & 31)) / 31.0;
    uv = UV0;
#ifdef DEKAL
    // Position to srodek, a numer rogu pudelka siedzi w UV0.y
    int r = int(UV0.y) & 7;
    roz = vec2(UV0.x, floor(UV0.y / 8.0) / 16.0);
    srodek = Position;
    odwrotna = inverse(ProjMat * ModelViewMat);
    vec3 b = vec3((r & 1) == 0 ? -1.0 : 1.0, (r & 2) == 0 ? -1.0 : 1.0, (r & 4) == 0 ? -1.0 : 1.0);
    gl_Position = ProjMat * ModelViewMat * vec4(Position + b * vec3(roz.x, roz.y, roz.x), 1.0);
#else
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
#endif
}
