#version 150

#moj_import <fog.glsl>

in vec4 InstancePosition;
in vec4 InstanceVelocity;
in vec2 InstanceProperties;
in vec4 InstanceColor;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
uniform vec3 Origin;
uniform vec2 Time;
uniform vec3 CameraRight;

out float vertexDistance;
out vec4 vertexColor;
out vec2 dropletPos;
out vec3 dropletShape; // x = headRadius, y = projectedTailLength, z = safePad
out float fade;

// 2 个三角形（6 顶点）构成沿飞行轴定向的面向相机水滴包围面片
const vec2 CORNERS[6] = vec2[6](
    vec2(-1.0, -1.0),
    vec2( 1.0, -1.0),
    vec2( 1.0,  1.0),
    vec2( 1.0,  1.0),
    vec2(-1.0,  1.0),
    vec2(-1.0, -1.0)
);

float travelSum(float steps, float friction) {
    if (steps <= 0.0) {
        return 0.0;
    }
    float change = friction - 1.0;
    if (abs(change) < 1e-5) {
        return steps + steps * (steps - 1.0) * change * 0.5;
    }
    return (1.0 - pow(max(friction, 1e-6), steps)) / (1.0 - friction);
}

void main() {
    float age = max(Time.x - InstancePosition.w, 0.0);
    float lifetime = max(InstanceProperties.y, 1.0);
    float progress = (age - 1.0 + Time.y) / max(1.0, lifetime - 1.0);
    float lifeLeft = clamp(1.0 - progress, 0.0, 1.0);
    float zoom = lifeLeft * lifeLeft;

    if (zoom <= 0.0005 || age > lifetime) {
        gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
        vertexDistance = 0.0;
        vertexColor = vec4(0.0);
        dropletPos = vec2(0.0);
        dropletShape = vec3(1.0, 0.0, 1.0);
        fade = 0.0;
        return;
    }

    float friction = InstanceVelocity.w;
    float prevAge = max(age - 1.0, 0.0);
    float headTravel = mix(travelSum(prevAge, friction), travelSum(age, friction), Time.y);
    float tailTravel = mix(travelSum(max(age - 7.0, 0.0), friction), travelSum(max(age - 6.0, 0.0), friction), Time.y);

    float speed = length(InstanceVelocity.xyz);
    vec3 axis = speed > 1e-6 ? InstanceVelocity.xyz / speed : vec3(0.0, 0.0, 1.0);

    float radius = InstanceProperties.x * 1.4 * zoom;
    float tailRadius = radius * 0.08;
    float sHead = speed * headTravel;
    float sTailRaw = speed * tailTravel;
    float tailLen = max(0.0, sHead - sTailRaw) * zoom;

    vec3 headPos = Origin + InstancePosition.xyz + axis * sHead;
    vec3 tailPos = headPos - axis * tailLen;
    vec3 midPos = 0.5 * (headPos + tailPos);

    float midDistSqr = dot(midPos, midPos);
    float midDist = sqrt(max(midDistSqr, 1e-8));
    vec3 viewDir = midDistSqr > 1e-8 ? midPos / midDist : vec3(0.0, 0.0, -1.0);

    vec3 seg = headPos - tailPos;
    vec3 perpSeg = seg - viewDir * dot(seg, viewDir);
    float projLen = length(perpSeg);

    vec3 along;
    if (projLen > 1e-5) {
        along = perpSeg / projLen;
    } else {
        vec3 fallback = CameraRight - viewDir * dot(CameraRight, viewDir);
        float fbLen = length(fallback);
        along = fbLen > 1e-5 ? fallback / fbLen : vec3(1.0, 0.0, 0.0);
    }
    vec3 side = normalize(cross(viewDir, along));

    // 给圆润轮廓、柔光与远距离抗锯齿留足四向安全边距，确保四条边上严格满足 sdDroplet >= pad
    float pad = max(radius * 2.8, midDist * 0.004);
    float halfWidth = radius + pad;
    float leftExtent = max(radius, projLen + tailRadius);
    vec2 corner = CORNERS[gl_VertexID];

    vec3 worldPos;
    float localX;
    if (corner.x > 0.0) {
        localX = radius + pad;
        worldPos = headPos + along * localX + side * (corner.y * halfWidth);
    } else {
        localX = -(leftExtent + pad);
        float tailExtra = leftExtent - projLen + pad;
        worldPos = tailPos - along * tailExtra + side * (corner.y * halfWidth);
    }

    dropletPos = vec2(localX, corner.y * halfWidth);
    dropletShape = vec3(radius, projLen, pad);
    fade = smoothstep(0.0, 0.16, lifeLeft);

    gl_Position = ProjMat * ModelViewMat * vec4(worldPos, 1.0);
    vertexDistance = fog_distance(ModelViewMat, worldPos, FogShape);
    vertexColor = InstanceColor;
}
