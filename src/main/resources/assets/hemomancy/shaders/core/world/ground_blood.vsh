#version 150

#moj_import <fog.glsl>

// Spilled blood on a floor, wall or ceiling (BloodPoolRenderer). Positions arrive already in view space; UV0 is the
// fragment's place in the pool's plane, in blocks from its anchor, so one pool's pattern runs on across block edges.
// UV1 packs the pool: x holds its seed (low seven bits) and its drawn radius in 1/32 blocks (above them), y its age in
// thousandths (0 to 1 wet, 1 to 2 tacky, 2 to 3 dry). Colour is the blood's property tint, alpha how strongly it
// tints. UV2 is the world light in front of the surface.

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

out float vertexDistance;
out vec4 vertexColor;
out vec4 lightColor;
out vec2 plane;
out vec3 viewPos;
out vec3 viewNormal;
flat out vec3 poolData;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexDistance = fog_distance(Position, FogShape);
    vertexColor = Color;
    lightColor = texelFetch(Sampler2, UV2 / 16, 0);
    plane = UV0;
    viewPos = Position;
    viewNormal = Normal;
    poolData = vec3(float(UV1.x & 127), float(UV1.x >> 7) / 32.0, float(UV1.y) / 1000.0);
}
