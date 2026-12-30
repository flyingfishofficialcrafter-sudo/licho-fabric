#version 330

// Kolejne pomniejszenie obrazu na poswiate. Pierwsze bierze ze sceny tylko to, co naprawde swieci.
uniform sampler2D Sampler0;
in vec2 uv;
out vec4 fragColor;
vec3 lin(vec3 e) { e = min(e, vec3(0.9975)); e *= e; return e / (1.0 - e); }
void main() {
    vec2 q = 1.0 / vec2(textureSize(Sampler0, 0)); vec3 s = vec3(0.0);
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec3 c = lin(texture(Sampler0, uv + vec2(x, y) * q * 1.5).rgb); float w = float((2 - abs(x)) * (2 - abs(y)));
#ifdef ZRODLO
        c = min(max(c - 0.55, 0.0), 9.0);
#endif
        s += c * w;
    }
    s /= 16.0; fragColor = vec4(sqrt(s / (1.0 + s)), 1.0);
}
