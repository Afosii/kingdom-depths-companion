#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 uv;
out vec4 light;
out float sphere;
out float cylinder;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    uv = UV0;
    light = Color;
    sphere = fog_spherical_distance(Position);
    cylinder = fog_cylindrical_distance(Position);
}
