#version 330
#extension GL_ARB_separate_shader_objects : require

// A block's own face again: either with only the light a spell throws on it, added to what is there, or as a flying chunk.

#include <minecraft:fog.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 light;
layout(location = 2) in float sphere;
layout(location = 3) in float cylinder;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 c = texture(Sampler0, uv);
    if (c.a < 0.1) {
        discard;
    }
    float clear = 1.0 - total_fog_value(sphere, cylinder, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
#ifdef ADDED
    // the stone's own colour, and a little of the light itself so that very dark stone still shows it
    fragColor = vec4((c.rgb * 1.9 + 0.06) * light.rgb * light.a * clear, 0.0);
#else
    fragColor = vec4(c.rgb * light.rgb * clear, 1.0);
#endif
}
