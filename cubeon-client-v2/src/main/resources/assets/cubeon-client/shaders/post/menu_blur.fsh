#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform BlurConfig {
    vec2 BlurDir;
    float Radius;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// The game's menu blur, but for any strength in between: Radius is the share (0..1) of the player's
// "Menu Background Blur" setting. The outermost pair of samples counts for the leftover fraction, so the
// blur grows without steps.
//
// Every pixel within the radius counts once (the centre, then 1, 2, ... on each side), as before 25 Nov. Two
// neighbouring pixels are read together: one read halfway between them, which the bilinear sampler (on in
// menu_blur.json) averages, counted twice. That is the game's own box_blur trick and takes about half the
// reads for the same result.
void main() {
    vec2 sampleStep = BlurDir / InSize;
    float radius = clamp(float(MenuBlurRadius) * Radius, 0.0, 12.0);
    vec4 sum = texture(InSampler, texCoord);
    if (radius < 0.02) {
        fragColor = sum;
        return;
    }
    float whole = floor(radius);
    float part = radius - whole;
    float weight = 1.0;
    // Pixels 1 and 2, 3 and 4, ... on each side, as far as they come in pairs.
    float paired = 2.0 * floor(whole * 0.5);
    for (float a = 1.5; a < paired; a += 2.0) {
        sum += 2.0 * (texture(InSampler, texCoord + sampleStep * a) + texture(InSampler, texCoord - sampleStep * a));
        weight += 4.0;
    }
    if (whole > paired) {
        // One whole pixel left on each side, and the leftover fraction of the one after it: a single read
        // between the two, placed where their weights (1 and part) put it.
        float w = 1.0 + part;
        float a = whole + part / w;
        sum += (texture(InSampler, texCoord + sampleStep * a) + texture(InSampler, texCoord - sampleStep * a)) * w;
        weight += 2.0 * w;
    } else if (part > 0.0) {
        float a = whole + 1.0;
        sum += (texture(InSampler, texCoord + sampleStep * a) + texture(InSampler, texCoord - sampleStep * a)) * part;
        weight += 2.0 * part;
    }
    fragColor = sum / weight;
}
