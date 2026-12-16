#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SaturationConfig {
    float Saturation;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// Colour Saturation: the finished world, its colours pulled toward grey or pushed away from it.
// Every pixel is split into how bright it is and how far from grey it sits, and the second is scaled:
// 1 hands the picture back untouched, 0 is black and white, 2 doubles the distance from grey. The
// brightness is the BT.709 luma of the values as stored, which is what a picture editor's saturation
// slider does. Clamped, because a doubled colour can leave the range.
const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

void main() {
    vec4 color = texture(InSampler, texCoord);
    float grey = dot(color.rgb, LUMA);
    fragColor = vec4(clamp(mix(vec3(grey), color.rgb, Saturation), 0.0, 1.0), 1.0);
}
