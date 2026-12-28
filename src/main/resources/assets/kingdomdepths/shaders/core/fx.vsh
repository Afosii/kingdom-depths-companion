#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;

layout(location = 0) flat out ivec2 kind;
layout(location = 1) out vec2 uv;
layout(location = 2) out vec2 arg;
layout(location = 3) out vec4 tint;
layout(location = 4) out vec3 normal;
layout(location = 5) out vec3 at;
layout(location = 6) out float sphere;
layout(location = 7) out float cylinder;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    kind = UV1;
    uv = UV0;
    arg = vec2(UV2) / 1000.0;
    tint = Color;
    normal = Normal;
    at = Position;
    sphere = fog_spherical_distance(Position);
    cylinder = fog_cylindrical_distance(Position);
}
