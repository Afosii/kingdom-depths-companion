#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

flat out ivec2 kind;
out vec2 uv;
out vec2 arg;
out vec4 tint;
out vec3 normal;
out vec3 at;
out float sphere;
out float cylinder;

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
