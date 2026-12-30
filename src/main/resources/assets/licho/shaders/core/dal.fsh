#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

uniform sampler2D Sampler0;

in vec2 uv;

out vec4 fragColor;

// ColorModulator: kolor horyzontu + sila, ModelOffset: zasieg widzenia, przyciemnienie swiata
void main() {
    float g = texture(Sampler0, uv).r;
    if (g >= 1.0) discard;
    float z = ProjMat[3][2] / (g * 2.0 - 1.0 + ProjMat[2][2]);
    vec2 bok = (uv * 2.0 - 1.0) * z / vec2(ProjMat[0][0], ProjMat[1][1]);
    float f = smoothstep(0.30, 1.0, length(vec3(bok, z)) / ModelOffset.x);
    f *= (2.0 - f) * 0.94 * ColorModulator.a;
    fragColor = vec4(ColorModulator.rgb * f, 1.0 - (1.0 - f) * ModelOffset.y);
}
