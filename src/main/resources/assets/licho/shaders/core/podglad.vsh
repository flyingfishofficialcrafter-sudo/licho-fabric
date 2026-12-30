#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

#ifdef NIEBO
out vec3 kier;

void main() {
    vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2) * 2.0 - 1.0;
    gl_Position = vec4(p, 0.0, 1.0);
    vec4 d = inverse(ProjMat * ModelViewMat) * vec4(p, 1.0, 1.0);
    kier = d.xyz / d.w;
}
#else
in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 uv;
out vec4 kol;
out vec3 poz;

void main() {
    poz = Position - ModelOffset;
    gl_Position = ProjMat * ModelViewMat * vec4(poz, 1.0);
    uv = UV0;
    kol = Color;
}
#endif
