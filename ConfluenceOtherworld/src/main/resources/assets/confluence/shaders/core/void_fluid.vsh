#version 150
#moj_import <fog.glsl>
in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 SectionOrigin;
uniform vec3 CameraPosition;
uniform int FogShape;
out vec4 vertexColor;
out vec2 texCoord0;
out vec3 worldPosition;
out float vertexDistance;
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    worldPosition = Position + SectionOrigin;
    vertexDistance = fog_distance(worldPosition - CameraPosition, FogShape);
    vertexColor = Color * texelFetch(Sampler2, UV2 / 16, 0);
    texCoord0 = UV0;
}
