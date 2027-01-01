#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

// Turns the whole picture. PictureTurn.java does the same to the mouse position, so keep the two in step.

const int UPSIDE_DOWN = 0;
const int SIDEWAYS = 1;
const float SPIN_TICKS = 160.0;

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform TurnConfig {
    int Mode;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

void main() {
    vec2 source;
    if (Mode == UPSIDE_DOWN) {
        source = 1.0 - texCoord;
    } else if (Mode == SIDEWAYS) {
        source = vec2(texCoord.y, 1.0 - texCoord.x);
    } else {
        float angle = GameTime * 24000.0 / SPIN_TICKS * 6.28318530718;
        vec2 offset = (texCoord - 0.5) * InSize;
        source = mat2(cos(angle), sin(angle), -sin(angle), cos(angle)) * offset / InSize + 0.5;
    }
    bool outside = any(lessThan(source, vec2(0.0))) || any(greaterThan(source, vec2(1.0)));
    fragColor = outside ? vec4(0.0, 0.0, 0.0, 1.0) : vec4(texture(InSampler, source).rgb, 1.0);
}
