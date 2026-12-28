#version 330

// Every spell effect is drawn here. A quad says what it is (kind.x), and the colour, noise and movement come from this file:
// there are no pictures. The output is premultiplied, so one quad can both glow (alpha 0) and cover (alpha 1).

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>

flat in ivec2 kind;     // what it is, a random seed
in vec2 uv;             // -1..1 across it
in vec2 arg;            // two numbers whose meaning depends on the kind
in vec4 tint;           // the element's colour, how strong
in vec3 normal;
in vec3 at;             // from the camera
in float sphere;
in float cylinder;

out vec4 fragColor;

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
