#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

#ifndef DOL
out vec2 lok;
flat out float glebia;
flat out float jedn;
#endif

// Plansza zwrocona do kamery, tylko tak duza jak postac z poswiata. TextureMat[3]: polowa szerokosci, polowa wysokosci i gruba polowa postaci.
void main() {
#ifdef DOL
    gl_Position = vec4(gl_VertexID == 1 ? 3.0 : -1.0, gl_VertexID == 2 ? 3.0 : -1.0, 0.0, 1.0);
#else
    vec2 r = vec2(gl_VertexID == 1 || gl_VertexID == 2 || gl_VertexID == 4 ? 1.0 : -1.0, gl_VertexID == 2 || gl_VertexID == 4 || gl_VertexID == 5 ? 1.0 : -1.0);
    vec4 s = ModelViewMat * vec4(ModelOffset, 1.0);
    float b = min(s.z + TextureMat[3].z, -0.08);
    vec4 g = ProjMat * vec4(0.0, 0.0, b, 1.0);
    glebia = g.z / g.w * 0.5 + 0.5;
    jedn = ProjMat[1][1] * 0.5 / max(0.3, -s.z);
    lok = r * TextureMat[3].xy;
    vec4 p = ProjMat * vec4(s.xy + lok, s.z, 1.0);
    // oko prawie w postaci: plansza na caly ekran
    gl_Position = s.z > -TextureMat[3].x * 0.6 ? vec4(r, 0.0, 1.0) : vec4(p.xy, 0.0, p.w);
#endif
}
