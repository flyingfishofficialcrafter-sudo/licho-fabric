#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

out vec2 uv;
out vec4 barwa;
out vec3 norm;
out vec3 rel;
out vec3 poz;
out vec2 plask;
out vec4 flake;

#define tryb int(TextureMat[0].w + 0.5)
#define czas TextureMat[1].x
#define postep TextureMat[1].y

mat3 obrot(vec3 o, float k) {
    float s = sin(k), c = cos(k), n = 1.0 - c;
    return mat3(n * o.x * o.x + c, n * o.x * o.y + o.z * s, n * o.z * o.x - o.y * s, n * o.x * o.y - o.z * s, n * o.y * o.y + c, n * o.y * o.z + o.x * s, n * o.z * o.x + o.y * s, n * o.y * o.z - o.x * s, n * o.z * o.z + c);
}

void main() {
    vec3 p = Position, stopy = TextureMat[0].xyz, l = Color.rgb * 2.0 - 1.0, od = vec3(UV1.x, UV1.y, UV2.x) / 8192.0, n = Normal;
    rel = p - stopy;
    flake = vec4(0.);
    if (tryb == 12) {
        // czarna dziura: im blizej srodka, tym wczesniej; po drodze ciagnie sie i zakreca
        vec3 c = TextureMat[3].xyz, d = rel - c;
        float q = length(d), s = clamp((postep * 1.9 - q * 0.62) * 1.25, 0.0, 1.0); s = s * s * (3.0 - 2.0 * s);
        d = obrot(normalize(vec3(0.25, 1.0, 0.15)), s * s * 7.5) * d;
        d *= mix(1.0, 0.0, s) * (1.0 + 0.55 * s * (1.0 - s));
        p = stopy + c + d;
    } else if (tryb == 21 || tryb == 22) {
        // The discharge starts at the sternum. Heat instead climbs from the ground.
        bool arc=tryb==21;
        vec3 center=rel-od;
        float height=max(.3,TextureMat[1].w);
        float h=clamp(center.y/height,0.,1.);
        float delay=arc ? .105+.13*abs(h-.59)+.14*Color.b : .052+.52*h+.11*Color.b;
        float life=arc ? .39+.28*Color.g : .21+.12*Color.g;
        float t=clamp((postep-delay)/life,0.,1.);
        flake=vec4(od,t);
        vec3 v;
        if(arc) {
            vec3 dir=normalize(vec3(center.x,(h-.51)*.65,center.z)+l*.52+.002);
            v=dir*(.54+1.57*Color.r)*t*(2.-t);
            v.y+=t*(1.71+Color.g)-3.4*t*t;
            v.y=max(.034-center.y,v.y);
        } else {
            v=TextureMat[3].xyz*(.21+1.55*Color.r)*t*t;
            v+=vec3(.23*sin(t*7.+l.z*3.),.76+Color.r,.24*cos(t*6.+l.x*3.))*t;
        }
        float size=(1.-smoothstep(.0,.32,t)*(arc?.37:.56))*(1.-smoothstep(.28,1.,t));
        mat3 rot=obrot(normalize(l+.005),t*(5.+7.*Color.g));
        p=stopy+center+v+rot*od*size;
        n=rot*n;
    } else if (tryb == 18 || tryb == 19) {
        // Release a whole patch together. Its original local coordinates drive erosion.
        int scene = int(TextureMat[1].w + .5);
        bool frozen = tryb == 19, heavy = frozen || scene == 18 || scene == 20;
        vec3 center = rel - od;
        float h = clamp(center.y * .52, 0., 1.);
        float delay = heavy ? Color.r * .092 : .44*h + .28*Color.r + .08*sin(center.x*6.+center.z*4.);
        float t = max(0., postep - max(0., delay));
        flake = vec4(od, t);
        vec3 direction = normalize(vec3(center.x, .17, center.z) + l*.53 + .001);
        vec3 speed = direction * TextureMat[2].w * (.43 + Color.g) + TextureMat[3].xyz * (.51 + .8*Color.b);
        vec3 offset = speed*t*(1.55-.61*min(1.,t));
        offset.y -= TextureMat[3].w*t*t;
        if (heavy) {
            offset.y = max(.026 - center.y, offset.y);
        } else {
            float turn = scene == 25 ? 4.7 : scene == 9 ? -3.4 : scene == 21 ? 2. : .43;
            offset.xz += t*.18*sin(vec2(8.,6.)*t+6.*l.xz);
            offset = obrot(vec3(0.,1.,0.),turn*t) * offset;
            if (scene == 12) offset.y += 1.65*t*Color.r;
        }
        float release = smoothstep(0., frozen ? .28 : .20, t);
        float shrink = (1.-release*(frozen ? .31 : .45+.36*Color.b)) *
                       (1.-smoothstep(.24, .69+.31*Color.g, t));
        mat3 rotation = obrot(normalize(l+.01), t*(4.+9.*Color.g));
        p = stopy + center + offset + rotation*od*shrink;
        n = rotation*n;
    } else if (tryb == 13 || tryb == 14) {
        // plytki odpadaja od calosci; TextureMat[3]: kierunek odlotu i sila ciezaru
        vec3 sr = rel - od; float op = tryb == 14 ? sr.y / 2.0 * 0.45 + Color.r * 0.25 : Color.r * 0.06, t = max(0.0, postep - op);
        vec3 s = p - od, na = normalize(vec3(sr.x, 0.15, sr.z) + l * 0.55 + 0.001), v = na * TextureMat[2].w * (0.55 + 0.9 * Color.g) + TextureMat[3].xyz * (0.6 + 0.8 * Color.b);
        float zn = tryb == 14 ? 1.0 - smoothstep(0.25, 1.05, t) : 1.0 - smoothstep(0.55, 1.15, t);
        s += v * t * (1.6 - 0.6 * min(t, 1.0)); s.y -= TextureMat[3].w * t * t;
        if (tryb == 13) s.y = max(s.y, stopy.y + 0.02 + 0.02 * Color.b);
        mat3 o = obrot(normalize(l + 0.01), t * (tryb == 14 ? 3.0 : 7.0) * (0.4 + Color.g));
        p = s + o * od * mix(1.0, zn, step(0.001, t)); n = o * n;
    }
    p += ModelOffset;
    poz = p;
    // kopia stoi dokladnie tam, gdzie prawdziwa postac: odrobina w strone oka i wygrywa z nia bez migania
    if (tryb == 0) p *= 0.9982;
    gl_Position = ProjMat * ModelViewMat * vec4(p, 1.0);
    uv = UV0;
    barwa = Color;
    norm = n;
    plask = (mat3(ModelViewMat) * (rel - vec3(0.0, 0.95, 0.0))).xy;
}
