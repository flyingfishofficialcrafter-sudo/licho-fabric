#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;
in vec3 Normal;

out vec2 uv;
out vec3 nor;
out vec3 poz;
out vec3 model;

void main() {
    vec4 p = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * p;
    poz = p.xyz;
    model = Position;
    uv = UV0;
    nor = mat3(ModelViewMat) * Normal;
}
