#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;

out vec2 uv;
out vec3 kier;

void main() {
    vec4 p = ProjMat * ModelViewMat * vec4(Position * 400.0, 1.0);
    gl_Position = p.xyww;
    uv = UV0;
    kier = Position;
}
