#version 330
#extension GL_ARB_separate_shader_objects : require

// Every spell effect is drawn here. A quad says what it is (kind.x), and the colour, noise and movement come from this file:
// there are no pictures. The output is premultiplied, so one quad can both glow (alpha 0) and cover (alpha 1).

#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>

layout(location = 0) flat in ivec2 kind;     // what it is, a random seed
layout(location = 1) in vec2 uv;             // -1..1 across it
layout(location = 2) in vec2 arg;            // two numbers whose meaning depends on the kind
layout(location = 3) in vec4 tint;           // the element's colour, how strong
layout(location = 4) in vec3 normal;
layout(location = 5) in vec3 at;             // from the camera
layout(location = 6) in float sphere;
layout(location = 7) in float cylinder;

layout(location = 0) out vec4 fragColor;

const float TAU = 6.2831853;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

vec2 hash2(vec2 p) {
    float n = hash(p);
    return vec2(n, hash(p + n + 17.1));
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

float fbm(vec2 p) {
    float a = 0.5, s = 0.0;
    for (int i = 0; i < 4; i++) {
        s += a * noise(p);
        p = mat2(1.6, 1.2, -1.2, 1.6) * p + 3.7;
        a *= 0.5;
    }
    return s / 0.9375;
}

// how far to the nearest cell's edge, and which cell
vec2 cells(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    float d1 = 9.0, d2 = 9.0, id = 0.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 g = vec2(x, y);
            float d = length(g + hash2(i + g) * 0.9 - f);
            if (d < d1) {
                d2 = d1;
                d1 = d;
                id = hash(i + g + 5.3);
            } else if (d < d2) {
                d2 = d;
            }
        }
    }
    return vec2(d2 - d1, id);
}

float line(float d, float w) {
    float a = max(fwidth(d), 0.004);
    return smoothstep(w + a, w - a, abs(d));
}

// dark -> the element's colour -> white hot
vec3 heat(float h) {
    vec3 c = tint.rgb;
    vec3 deep = c * c * 0.75;
    vec3 white = mix(c, vec3(1.0), 0.85);
    return h < 0.5 ? mix(deep, c, smoothstep(0.05, 0.5, h)) : mix(c, white, smoothstep(0.5, 1.0, h));
}

vec4 glow() {
    float d = max(0.0, 1.0 - length(uv));
    return vec4(tint.rgb * d * d * 0.8 + mix(tint.rgb, vec3(1.0), 0.8) * pow(d, 7.0) * arg.x, 0.0);
}

vec4 flare() {
    float c = cos(arg.y), s = sin(arg.y);
    vec2 p = abs(mat2(c, -s, s, c) * uv);
    float edge = max(0.0, 1.0 - length(uv));
    float rays = exp(-p.x * 30.0) * exp(-p.y * 2.2) + exp(-p.y * 30.0) * exp(-p.x * 2.2);
    vec2 q = vec2(p.x + p.y, abs(p.x - p.y)) * 0.707;
    rays += 0.45 * exp(-q.y * 38.0) * exp(-q.x * 5.0);
    float core = exp(-dot(uv, uv) * 46.0);
    return vec4((tint.rgb * rays * 1.5 + mix(tint.rgb, vec3(1.0), 0.8) * (core * 1.4 + rays * rays * 0.8)) * edge, 0.0);
}

// arg.x: age 0..1, arg.y: how much of it turns to smoke
vec4 fire(float t, vec2 seed) {
    float n = fbm(uv * 1.5 + seed + vec2(0.0, -t * 1.1));
    float n2 = fbm(uv * 3.4 - seed + vec2(t * 0.3, -t * 2.0));
    float body = smoothstep(1.0, 0.1, length(uv) + (n - 0.5) * 1.1 + arg.x * 0.35) * smoothstep(1.0, 0.75, length(uv));
    float h = clamp(body * (1.02 - arg.x * 0.85) + (n2 - 0.5) * 1.15 * body, 0.0, 1.0);
    float smoke = body * arg.y * smoothstep(0.25, 0.8, arg.x) * (1.0 - smoothstep(0.75, 1.0, arg.x)) * 0.6;
    return vec4(heat(h) * h * body * 1.25 + vec3(0.03, 0.026, 0.024) * smoke, smoke + h * body * 0.25);
}

vec4 smoke(float t, vec2 seed) {
    float n = fbm(uv * 1.3 + seed + vec2(t * 0.15, -t * 0.25));
    float body = smoothstep(1.0, 0.15, length(uv) + (n - 0.5) * 1.1) * smoothstep(1.0, 0.7, length(uv));
    float light = 0.55 + 0.9 * (n - 0.3) + uv.y * 0.18;
    return vec4(tint.rgb * light * body, body);
}

// arg.x: how wide the band is, arg.y: how broken up
vec4 ring(float t, vec2 seed) {
    float d = length(uv);
    float a = atan(uv.y, uv.x);
    float n = fbm(vec2(cos(a), sin(a)) * 4.0 + seed + d * 2.0 - t * 0.5);
    float x = (d - (1.0 - arg.x)) / arg.x;
    float i = x < 0.0 ? 0.0 : pow(clamp(x, 0.0, 1.0), 1.7) * smoothstep(1.0, 0.9, x);
    i *= mix(1.0, smoothstep(0.25, 0.7, n) * 1.4, arg.y);
    return vec4(heat(clamp(i, 0.0, 1.0)) * i * 1.3, 0.0);
}

float star(vec2 p, float n, float inner, float spin) {
    float a = atan(p.y, p.x) + spin, w = TAU / n;
    return cos(floor(0.5 + a / w) * w - a) * length(p) - inner;
}

// a magic circle; arg.x: how much of it has been written, arg.y: which one
vec4 sigil(float t, vec2 seed) {
    float r = length(uv), a = atan(uv.y, uv.x);
    int which = int(arg.y + 0.5);
    float s = line(r - 0.965, 0.012) + 0.7 * line(r - 0.9, 0.005) + line(r - 0.655, 0.008);
    float g = a / TAU * 26.0 + t * 0.5, row = (r - 0.685) / 0.19;
    if (row > 0.0 && row < 1.0) {
        vec2 b = floor(vec2(fract(g) * 6.0, row * 5.0));
        float id = floor(mod(g, 26.0));
        if (b.x < 5.0) {
            b.x = min(b.x, 4.0 - b.x);
            s += step(0.46, hash(vec2(id * 1.37 + seed.x, 3.1) + b * vec2(1.9, 2.7))) * 0.75;
        }
    }
    float spin = -t * 0.35;
    if (which == 1) {
        s += line(star(uv, 3.0, 0.325, spin), 0.01) * step(r, 0.655) + line(star(uv, 3.0, 0.325, spin + TAU / 6.0), 0.01) * step(r, 0.655) + line(r - 0.3, 0.01);
    } else if (which == 2) {
        float w = TAU / 6.0, k = abs(mod(a + spin + w * 0.5, w) - w * 0.5);
        vec2 q = r * vec2(cos(k), sin(k));
        s += (line(q.y, 0.012) + line(q.y - (q.x - 0.3) * 0.6, 0.009) * step(0.3, q.x) * step(q.x, 0.46) + line(q.y - (q.x - 0.45) * 0.6, 0.009) * step(0.45, q.x) * step(q.x, 0.56)) * step(r, 0.62);
        s += line(star(uv, 6.0, 0.2, spin), 0.01);
    } else if (which == 3) {
        float w = TAU / 4.0, k = abs(mod(a + spin + w * 0.5, w) - w * 0.5);
        vec2 q = r * vec2(cos(k), sin(k));                       // four arrowheads pointing in, a cross in the middle
        s += (line(q.y - (q.x - 0.34) * 0.55, 0.014) * step(0.34, q.x) + line(q.y - (q.x - 0.42) * 0.55, 0.009) * step(0.42, q.x) + line(q.y, 0.007) * step(0.42, q.x)) * step(r, 0.64);
        s += line(q.y, 0.012) * step(0.06, r) * step(r, 0.17) + line(r - 0.23, 0.009);
    } else if (which == 4) {
        float w = TAU / 7.0, k = abs(mod(a + spin + w * 0.5, w) - w * 0.5);
        vec2 q = r * vec2(cos(k), sin(k));                       // seven thorns around an open eye
        s += (line(q.y - (0.62 - q.x) * 0.42, 0.011) * step(0.36, q.x) + line(q.x - 0.36, 0.008) * step(q.y, 0.11)) * step(r, 0.64);
        vec2 e = abs(uv);
        s += line(length(vec2(e.x, e.y + 0.18)) - 0.30, 0.012) * step(r, 0.34) + smoothstep(0.09, 0.06, r);
    } else {
        s += line(star(uv, 4.0, 0.463, spin), 0.01) * step(r, 0.655) + line(star(uv, 4.0, 0.463, spin + TAU / 8.0), 0.01) * step(r, 0.655) + line(r - 0.42, 0.007);
        s += line(star(uv, 4.0, 0.2, -spin * 1.6), 0.012) * step(r, 0.42);
    }
    float written = smoothstep(arg.x * 1.08, arg.x * 1.08 - 0.08, fract(a / TAU + 0.25 + r * 0.15));
    float pulse = 0.8 + 0.2 * sin(t * 5.0 - r * 9.0);
    float haze = smoothstep(1.0, 0.75, r) * 0.1 + exp(-r * r * 7.0) * 0.16;
    vec3 c = tint.rgb * (s * 1.1 + haze) + vec3(1.0) * s * 0.3;
    return vec4(c * written * pulse * step(r, 0.995), 0.0);
}

// ice over the ground; arg.x: how far it has spread, arg.y: its size in blocks
vec4 frost(float t, vec2 seed) {
    vec2 q = uv * arg.y;
    float d = length(uv) + (fbm(q * 1.3 + seed) - 0.5) * 0.4;
    float cover = smoothstep(arg.x, arg.x - 0.16, d) * smoothstep(1.0, 0.93, length(uv));
    vec2 c1 = cells(q * 1.1 + seed), c2 = cells(q * 3.1 - seed);
    float veins = smoothstep(0.09, 0.0, c1.x) + 0.45 * smoothstep(0.1, 0.0, c2.x);
    float rim = smoothstep(0.2, 0.0, abs(d - arg.x + 0.08)) * cover;
    float glint = step(0.93, hash(floor(q * 14.0) + seed)) * pow(0.5 + 0.5 * sin(t * 3.0 + hash(floor(q * 14.0)) * 40.0), 8.0);
    float a = cover * (0.42 + 0.22 * c1.y + 0.25 * veins);
    vec3 ice = mix(tint.rgb * vec3(0.42, 0.62, 0.78), vec3(0.93, 0.98, 1.0), clamp(veins * 0.85 + c1.y * 0.22 - 0.03, 0.0, 1.0));
    return vec4(ice * a + tint.rgb * (rim * 0.8 + glint * cover * 1.3 + veins * cover * 0.12), a);
}

// molten ground; arg.x: how hot (1 fresh, 0 gone cold), arg.y: its size in blocks
vec4 lava(float t, vec2 seed) {
    vec2 q = uv * arg.y;
    float l = length(uv);
    float d = l + (fbm(q * 0.9 + seed) - 0.5) * 0.5;
    float cover = smoothstep(1.0, 0.72, d) * smoothstep(1.0, 0.9, l);
    vec2 c = cells(q * 0.95 + seed + (fbm(q * 1.7) - 0.5) * 0.35);
    float flow = fbm(q * 1.6 + seed + vec2(t * 0.12, -t * 0.17));
    float pool = smoothstep(0.0, 0.5, arg.x * 1.25 - d + (flow - 0.5) * 0.5);
    float crack = smoothstep(0.2 * arg.x + 0.03, 0.0, c.x) * smoothstep(0.0, 0.3, arg.x);
    float h = clamp(max(crack * (0.45 + arg.x * 0.5), pool * (0.25 + flow * 0.75)), 0.0, 1.0);
    float a = cover * mix(0.82, 0.5, l);
    return vec4(vec3(0.035, 0.028, 0.026) * a + heat(h) * h * cover * 1.2, a * (1.0 - h * 0.5));
}

vec4 scorch(vec2 seed) {
    float a = atan(uv.y, uv.x), l = length(uv);
    float streak = noise(vec2(a * 5.0 + seed.x * 3.0, seed.y)) * 0.5 + noise(vec2(a * 13.0, seed.x)) * 0.25;
    float body = smoothstep(1.0, 0.0, l + streak * 0.7 + (fbm(uv * 4.0 + seed) - 0.5) * 0.4);
    return vec4(vec3(0.02) * body, body * 0.75);
}

float hexagon(vec2 p) {
    p = abs(p);
    return max(p.x * 0.866 + p.y * 0.5, p.y);
}

// a shell of light; tint.a already says how much we look along it
vec4 shell(float t, vec2 seed) {
    vec2 s = vec2(1.0, 1.7320508);
    vec2 a = mod(uv, s) - s * 0.5, b = mod(uv - s * 0.5, s) - s * 0.5;
    vec2 g = dot(a, a) < dot(b, b) ? a : b;
    vec2 id = uv - g;
    float edge = smoothstep(0.40, 0.5, hexagon(g.yx));
    float lit = pow(0.5 + 0.5 * sin(t * 1.7 + hash(id + seed) * TAU), 6.0);
    float wave = pow(max(0.0, sin(uv.y * 1.3 - t * 3.0)), 10.0);
    return vec4(tint.rgb * (0.16 + edge * 1.0 + lit * 0.3 + wave * 0.4) + vec3(1.0) * edge * wave * 0.4, 0.0);
}

// lightning and trails: uv.y across, arg.x how white the middle is, arg.y how frayed
vec4 beam(float t, vec2 seed) {
    float y = abs(uv.y);
    float n = arg.y > 0.0 ? fbm(vec2(uv.x * 5.0 - t * 6.0, uv.y * 1.6) + seed) : 0.5;
    float g = pow(max(0.0, 1.0 - y), 2.0) * mix(1.0, smoothstep(0.2, 0.75, n) * 1.5, arg.y);
    float core = exp(-y * y * 26.0) * arg.x;
    return vec4(tint.rgb * g + mix(tint.rgb, vec3(1.0), 0.9) * core, 0.0);
}

// a tear in the air; arg.x: how far open
vec4 rift(float t, vec2 seed) {
    vec2 p = uv * vec2(1.0 / max(arg.x, 0.02), 1.0);
    float n = fbm(uv * 2.6 + seed + vec2(0.0, t * 0.8));
    float d = length(p) + (n - 0.5) * 0.45;
    float inside = smoothstep(0.8, 0.62, d);
    float a = atan(uv.y, uv.x), r = length(uv);
    float swirl = fbm(vec2(a * 1.6 + r * 5.0 - t * 1.4, r * 5.0 - t * 1.8) + seed);
    float rim = exp(-abs(d - 0.74) * 15.0);
    float haze = smoothstep(1.0, 0.7, length(uv)) * exp(-max(0.0, d - 0.74) * 5.0) * 0.45;
    float dots = step(0.965, hash(floor(uv * 34.0) + seed)) * inside;
    vec3 c = tint.rgb * (rim * 1.5 + haze + inside * swirl * swirl * 0.75) + vec3(1.0) * (rim * rim * 0.8 + dots * 0.7);
    return vec4(c * smoothstep(1.0, 0.85, length(uv)), inside * 0.92);
}

// tongues of flame standing on the ground: uv.y -1 at their foot
vec4 flame(float t, vec2 seed) {
    float h = uv.y * 0.5 + 0.5;
    float bend = (fbm(vec2(h * 1.3 - t * 1.5, seed.x)) - 0.5) * 1.5 * h;
    float n = fbm(vec2(uv.x * 2.4, h * 2.2 - t * 2.8) + seed);
    float w = 0.72 * pow(max(0.0, 1.0 - h), 0.6) * smoothstep(-0.3, 0.22, h);
    float x = abs(uv.x + bend) + (n - 0.5) * (0.35 + 0.9 * h);
    float body = smoothstep(w, w * 0.1, x) * smoothstep(0.0, 0.12, h) * smoothstep(1.0, 0.62, h + (n - 0.5) * 0.7);
    body *= smoothstep(1.0, 0.7, abs(uv.x));
    float k = clamp(body * (0.92 - h * 0.5) * (0.45 + n), 0.0, 1.0);
    return vec4(heat(k) * k * 1.35, k * 0.15);
}

const vec3 SUN = vec3(0.35, 0.86, 0.37);

// a splinter of ice: uv.x across a facet, uv.y up it
vec4 ice(vec2 seed) {
    float f = dot(normalize(normal), SUN) * 0.5 + 0.5;
    float inner = fbm(uv * vec2(1.4, 2.6) + seed);
    float rim = 1.0 - abs(dot(normalize(normal), normalize(at)));
    float edge = smoothstep(0.84, 1.0, abs(uv.x));
    vec3 c = mix(tint.rgb * 0.35, vec3(0.9, 0.97, 1.0), f * 0.55 + inner * 0.35 - 0.05);
    c += tint.rgb * (pow(rim, 3.0) * 0.5) + vec3(0.9, 0.97, 1.0) * edge * 0.45;
    float a = clamp(0.62 + 0.25 * inner + edge * 0.3 + rim * 0.2, 0.0, 0.96);
    return vec4(c * a, a);
}

// a burning rock
vec4 rock(float t, vec2 seed) {
    vec2 c = cells(uv * 2.1 + seed);
    float f = dot(normalize(normal), SUN) * 0.4 + 0.6;
    float n = fbm(uv * 5.0 + seed);
    float crack = smoothstep(0.17, 0.0, c.x) + smoothstep(0.55, 0.9, fbm(uv * 1.4 - vec2(0.0, t * 0.6))) * 0.8;
    vec3 stone = vec3(0.13, 0.10, 0.09) * f * (0.6 + n);
    return vec4(stone + heat(clamp(crack, 0.0, 1.0)) * crack * 1.1, 1.0);
}

// the path of a blade: a crescent that is swept from one side to the other. arg.x: how far (0..1, on to 2 as it fades),
// arg.y: half its angle
vec4 slash(float t, vec2 seed) {
    float r = length(uv), a = atan(uv.x, uv.y);
    float k = (a + arg.y) / (2.0 * arg.y);                       // 0 where it begins, 1 where it ends
    if (k < 0.0 || k > 1.0) {
        return vec4(0.0);
    }
    float head = min(arg.x, 1.0) * 1.04, tail = max(0.0, arg.x - 1.0) * 1.1;
    float behind = head - k;
    float swept = smoothstep(0.0, 0.025, behind) * smoothstep(tail - 0.02, tail + 0.35, k + 0.02);
    float thick = 0.56 * pow(sin(3.14159 * clamp(k, 0.0, 1.0)), 0.55) + 0.02;
    float in_ = (0.97 - r) / thick;                              // 0 at the edge, 1 at the inner side
    float body = smoothstep(-0.03, 0.02, in_) * smoothstep(1.0, 0.15, in_);
    float hair = 0.35 + 0.9 * noise(vec2(r * 46.0 + seed.x, a * 1.7 + seed.y)) * noise(vec2(r * 17.0, a * 2.3 - t * 2.0) + seed);
    float edge = exp(-abs(in_ - 0.05) * 16.0);
    float lead = exp(-max(0.0, behind) * 9.0);
    float i = swept * body * (hair * (0.45 + 0.75 * lead) + edge * 0.9);
    vec3 c = tint.rgb * i * 1.15 + mix(tint.rgb, vec3(1.0), 0.88) * swept * body * (edge * (0.55 + lead) + lead * lead * 0.6);
    return vec4(c, i * 0.12);
}

// split ground. arg.x: how far the cracks have run, arg.y: half the angle they run into (over 3: all around)
vec4 quake(float t, vec2 seed) {
    float r = length(uv), a = atan(uv.x, uv.y);
    float side = arg.y > 3.0 ? 1.0 : smoothstep(arg.y + 0.10, arg.y - 0.16, abs(a) - (noise(vec2(r * 9.0, seed.x)) - 0.5) * 0.35);
    float wob = (fbm(uv * 3.2 + seed) - 0.5) * 0.55;
    float ray = 0.0;
    for (int i = 0; i < 2; i++) {
        float n = i == 0 ? 9.0 : 17.0, w = TAU / n;
        float g = a + wob * (0.7 + float(i) * 0.5) + seed.x, id = floor(g / w);
        float off = abs(fract(g / w) - 0.5 - (hash(vec2(id, seed.y)) - 0.5) * 0.5) * w * r;
        float reach = (0.55 + 0.5 * hash(vec2(id, seed.y + 3.0))) * (i == 0 ? 1.0 : 0.72);
        float wide = (i == 0 ? 0.034 : 0.016) * smoothstep(reach, reach * 0.2, r) + 0.0015;
        ray = max(ray, smoothstep(wide, wide * 0.35, off) * step(r, reach * arg.x));
    }
    vec2 c = cells(uv * 5.0 + seed + wob * 0.5);
    float net = smoothstep(0.05, 0.0, c.x) * smoothstep(0.75, 0.2, r) * step(r, arg.x) * 0.75;
    float gap = max(ray, net) * side * smoothstep(1.0, 0.9, r);
    float dust = smoothstep(1.0, 0.1, r) * step(r, arg.x + 0.05) * side * (0.22 + 0.16 * noise(uv * 14.0 + seed));
    float hot = gap * smoothstep(1.0, 0.0, r) * (0.55 + 0.45 * sin(t * 6.0 + r * 11.0));
    return vec4(tint.rgb * hot * 0.75, max(gap * 0.95, dust));
}

// spilled blood: uv.x along a wave, uv.y -1 at its foot. arg.x: how much is left of it, arg.y: 1 = lying on the ground
vec4 blood(float t, vec2 seed) {
    vec2 q = arg.y > 0.5 ? uv * 2.4 : vec2(uv.x * 3.0, uv.y * 1.7 + t * 1.3);
    float n = fbm(q + seed), n2 = fbm(q * 2.7 - seed + vec2(t * 0.25, t * 0.4));
    float body;
    if (arg.y > 0.5) {
        body = smoothstep(1.0, 0.8, length(uv) + (n - 0.5) * 0.9 + (1.0 - arg.x) * 0.7);
    } else {
        float h = uv.y * 0.5 + 0.5;
        float crest = 0.60 + 0.5 * (fbm(vec2(uv.x * 4.0 + seed.x, t * 1.6)) - 0.3);
        body = smoothstep(crest, crest - 0.14, h) * smoothstep(1.0, 0.82, abs(uv.x)) * smoothstep(1.0 - arg.x - 0.2, 1.0 - arg.x + 0.05, n * 1.1 + 0.12);
    }
    vec2 w = q * vec2(2.3, 1.2) + seed + (n - 0.5) * 1.6;
    float slope = (noise(w + vec2(0.16, 0.16)) - noise(w)) * 2.6;
    float wet = smoothstep(0.72, 1.05, 0.5 + slope);
    vec3 c = mix(tint.rgb * 0.12, tint.rgb * 0.62, clamp(0.38 + slope * 0.7 + (n2 - 0.5) * 0.35, 0.0, 1.0));
    float rim = body * (1.0 - body) * 4.0;
    float a = body * 0.93;
    return vec4(c * a + vec3(1.0, 0.62, 0.58) * wet * body * 0.38 + tint.rgb * rim * 0.12, a);
}

const vec3 SKY = vec3(0.35, 0.86, 0.37);

// old bone, lit from above
vec4 bone(vec2 seed) {
    float f = dot(normalize(normal), SKY) * 0.42 + 0.58;
    float n = fbm(uv * vec2(3.0, 1.2) + seed), grain = noise(uv * vec2(22.0, 3.0) + seed);
    float pit = smoothstep(0.62, 0.8, fbm(uv * 6.0 - seed));
    vec3 c = mix(vec3(0.60, 0.50, 0.36), vec3(0.95, 0.90, 0.78), clamp(n * 1.1 + 0.1, 0.0, 1.0)) * (0.86 + 0.2 * grain) * (1.0 - pit * 0.45);
    float foot = smoothstep(-0.4, -1.0, uv.y);
    c = mix(c, vec3(0.16, 0.12, 0.09), foot * 0.55);
    c = mix(c, vec3(0.13, 0.11, 0.12) * (0.6 + 0.8 * n), arg.y);          // charred
    float rim = pow(1.0 - abs(dot(normalize(normal), normalize(at))), 3.0);
    return vec4(c * f * 0.92 + tint.rgb * (rim * 0.45 + foot * arg.x * 0.6), 1.0);
}

// broken stone; arg.x: how hot its cracks are
vec4 slab(vec2 seed) {
    float f = dot(normalize(normal), SKY) * 0.45 + 0.55;
    float n = fbm(uv * 2.3 + seed), fine = noise(uv * 15.0 + seed);
    vec2 c = cells(uv * 1.6 + seed);
    float crack = smoothstep(0.07, 0.0, c.x);
    vec3 s = mix(vec3(0.15, 0.145, 0.16), vec3(0.42, 0.40, 0.41), n) * (0.82 + 0.3 * fine) * (1.0 - crack * 0.6);
    return vec4(s * f + tint.rgb * crack * arg.x, 1.0);
}

// dark iron; arg.x: how much of the element runs through it
vec4 iron(vec2 seed) {
    vec3 n = normalize(normal), v = normalize(-at);
    float f = dot(n, SKY) * 0.4 + 0.6;
    float worn = fbm(uv * 4.0 + seed);
    float shine = pow(max(0.0, dot(n, normalize(SKY + v))), 18.0);
    float edge = smoothstep(0.80, 0.98, max(abs(uv.x), abs(uv.y)));
    vec3 c = mix(vec3(0.11, 0.11, 0.13), vec3(0.34, 0.35, 0.39), worn) * f + vec3(0.8, 0.85, 0.95) * shine * 0.55 + vec3(0.26) * edge * f;
    vec3 gold = mix(vec3(0.42, 0.25, 0.07), vec3(0.93, 0.69, 0.26), worn) * f + vec3(1.0, 0.9, 0.6) * shine * 0.7 + vec3(0.30, 0.22, 0.08) * edge * f;
    c = mix(c, gold, arg.y);
    return vec4(c + tint.rgb * (edge * 0.55 + pow(1.0 - abs(dot(n, v)), 3.0) * 0.5) * arg.x, 1.0);
}

// a soul on its way out: a trailing wisp with a face. uv.y 1 at its head
vec4 ghost(float t, vec2 seed) {
    float h = uv.y * 0.5 + 0.5;
    float sway = sin(h * 5.0 - t * 4.0 + seed.x) * 0.22 * (1.0 - h);
    vec2 p = vec2(uv.x + sway, uv.y);
    vec2 q = p - vec2(0.0, 0.42);
    float skull = length(q * vec2(1.0, 0.9)) - 0.36, jaw = length((q + vec2(0.0, 0.30)) * vec2(1.35, 1.0)) - 0.26;
    float head = smoothstep(0.05, -0.05, min(skull, jaw));
    float n = fbm(vec2(p.x * 3.0, uv.y * 2.0 + t * 1.8) + seed);
    float w = 0.34 * smoothstep(0.0, 0.7, h);
    float robe = smoothstep(w, w * 0.2, abs(p.x) + (n - 0.5) * 0.5) * smoothstep(0.75, 0.6, h) * smoothstep(0.0, 0.35, h);
    float eyes = smoothstep(0.115, 0.07, length((vec2(abs(q.x), q.y) - vec2(0.15, -0.02)) * vec2(1.0, 0.85)));
    float mouth = smoothstep(0.10, 0.05, length((q - vec2(0.0, -0.33)) * vec2(1.25, 0.62)));
    float holes = max(eyes, mouth);
    float i = max(head * (0.55 + 0.45 * n), robe * (0.35 + n * 0.8)) * (1.0 - holes);
    float halo = exp(-max(0.0, skull) * 7.0) * 0.22;
    return vec4(tint.rgb * (i * 1.05 + halo) + vec3(1.0) * i * i * 0.35, holes * head * 0.8 + i * 0.12);
}

// a whirl of air and steel around a middle: uv.x once around, uv.y up it
vec4 wind(float t, vec2 seed) {
    float h = uv.y * 0.5 + 0.5, a = uv.x * TAU;
    float s = a - t * 9.0 + h * 3.0;
    float n = fbm(vec2(cos(s), sin(s)) * 2.2 + vec2(seed.x, h * 7.0));
    float streak = pow(clamp(0.5 + 0.5 * sin(s * 2.0 + h * 9.0), 0.0, 1.0), 9.0);
    float bands = smoothstep(0.42, 0.85, n) + streak * 0.9;
    float i = bands * smoothstep(0.0, 0.22, h) * smoothstep(1.0, 0.7, h);
    return vec4(tint.rgb * i * 0.75 + vec3(1.0) * streak * i * 0.4, i * 0.10);
}

// the way to go, lying on the ground: uv.x along it in blocks, uv.y across
vec4 path(float t, vec2 seed) {
    float y = abs(uv.y);
    float n = fbm(vec2(uv.x * 0.9 - t * 0.9, uv.y * 1.5) + seed), n2 = fbm(vec2(uv.x * 2.6 - t * 2.1, uv.y * 2.2) - seed);
    float body = pow(max(0.0, 1.0 - y), 1.4) * (0.10 + 0.75 * smoothstep(0.35, 0.8, n) * n2);
    float thread = smoothstep(0.13, 0.0, abs(y - 0.70 - (n - 0.5) * 0.30)) * (0.25 + 0.5 * n2);
    float f = fract((uv.x + y * 0.62 - t * 2.3) / 2.6);                   // arrowheads that run ahead of you
    float arrow = smoothstep(0.78, 0.97, f) * smoothstep(1.0, 0.975, f) * smoothstep(0.86, 0.62, y);
    float wake = smoothstep(0.35, 0.97, f) * smoothstep(1.0, 0.975, f) * smoothstep(0.7, 0.1, y) * 0.22;
    return vec4(tint.rgb * (body + thread + arrow * 0.9 + wake) + mix(tint.rgb, vec3(1.0), 0.8) * arrow * 0.5, 0.0);
}

void main() {
    float t = GameTime * 1200.0 + float(kind.y) * 0.013;
    vec2 seed = vec2(float(kind.y % 97) * 1.31, float(kind.y / 97) * 2.17);
    vec4 c;
    switch (kind.x) {
        case 1: c = flare(); break;
        case 2: c = fire(t, seed); break;
        case 3: c = smoke(t, seed); break;
        case 4: c = ring(t, seed); break;
        case 5: c = sigil(t, seed); break;
        case 6: c = frost(t, seed); break;
        case 7: c = lava(t, seed); break;
        case 8: c = scorch(seed); break;
        case 9: c = shell(t, seed); break;
        case 10: c = beam(t, seed); break;
        case 11: c = rift(t, seed); break;
        case 12: c = flame(t, seed); break;
        case 13: c = ice(seed); break;
        case 14: c = rock(t, seed); break;
        case 15: c = slash(t, seed); break;
        case 16: c = quake(t, seed); break;
        case 17: c = blood(t, seed); break;
        case 18: c = bone(seed); break;
        case 19: c = slab(seed); break;
        case 20: c = ghost(t, seed); break;
        case 21: c = wind(t, seed); break;
        case 22: c = iron(seed); break;
        case 23: c = path(t, seed); break;
        default: c = glow(); break;
    }
    float strength = tint.a;
#ifdef NEAR_FADE
    // nothing hangs in front of your own eyes
    strength *= smoothstep(0.35, 1.7, length(at));
#endif
    c *= strength * (1.0 - total_fog_value(sphere, cylinder, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd));
    if (max(max(c.r, c.g), max(c.b, c.a)) < 0.003) {
        discard;
    }
    fragColor = c;
}
