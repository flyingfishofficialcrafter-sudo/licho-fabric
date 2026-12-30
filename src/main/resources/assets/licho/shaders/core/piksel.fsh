#version 330

flat in vec3 barwa;

out vec4 fragColor;

void main() { fragColor = vec4(barwa, 1.0); }
