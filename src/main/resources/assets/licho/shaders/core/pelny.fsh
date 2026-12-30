#version 330

uniform sampler2D Sampler0;
#ifdef EKRAN
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
#endif

in vec2 uv;

out vec4 fragColor;

#ifdef EKRAN
// Gladkie powiekszenie malego obrazka: osiem probek zamiast widocznych kwadratow.
vec3 gladko(sampler2D s) {
    vec2 p = 1.0 / vec2(textureSize(s, 0));
    vec3 c = texture(s, uv + p * vec2(-1.0, 0.0)).rgb + texture(s, uv + p * vec2(1.0, 0.0)).rgb + texture(s, uv + p * vec2(0.0, -1.0)).rgb + texture(s, uv + p * vec2(0.0, 1.0)).rgb;
    c += 2.0 * (texture(s, uv + p * vec2(-0.5, -0.5)).rgb + texture(s, uv + p * vec2(0.5, -0.5)).rgb + texture(s, uv + p * vec2(-0.5, 0.5)).rgb + texture(s, uv + p * vec2(0.5, 0.5)).rgb);
    return c / 12.0;
}
#endif

void main() {
#ifdef EKRAN
    vec3 c = gladko(Sampler0) + 1.35 * gladko(Sampler1) + 1.65 * gladko(Sampler2);
    // Odrobina szumu, zeby w ciemnosci nie bylo widac schodkow koloru.
    c *= 1.15;
    c += (fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5) / 255.0 * step(0.002, max(c.r, max(c.g, c.b)));
    fragColor = vec4(c, 1.0);
#else
    vec2 p = 1.0 / vec2(textureSize(Sampler0, 0));
    vec3 c = texture(Sampler0, uv).rgb * 4.0;
    c += texture(Sampler0, uv + p * vec2(-1.0, -1.0)).rgb + texture(Sampler0, uv + p * vec2(1.0, -1.0)).rgb + texture(Sampler0, uv + p * vec2(-1.0, 1.0)).rgb + texture(Sampler0, uv + p * vec2(1.0, 1.0)).rgb;
    fragColor = vec4(c / 8.0, 1.0);
#endif
}
