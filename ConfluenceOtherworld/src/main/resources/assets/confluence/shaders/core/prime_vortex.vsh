#version 150

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

in vec3 Position;
in vec2 UV0;
in vec4 Color;
flat out vec3 diskNormal;
flat out float effectWeight;

out vec2 texCoord0;
out vec3 viewPosition;

void main() {
    viewPosition = (ModelViewMat * vec4(Position, 1.0)).xyz;
    gl_Position = ProjMat * vec4(viewPosition, 1.0);
    diskNormal = normalize(Color.rgb * 2.0 - 1.0);
    // 顶点透明度传递成形进度、切缝宽度、坍缩进度或冲击波强度。
    effectWeight = Color.a;
    texCoord0 = UV0;
}
