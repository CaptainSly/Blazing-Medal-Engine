#version 460 core

uniform usampler2D palette;
out vec4 color;

void main() {
    uint word = texelFetch(palette, ivec2(0, 0), 0).r;

    uvec3 c5 = uvec3(word & 31u, (word >> 5) & 31u, (word >> 10) & 31u);
    uvec3 c8 = (c5 << 3) | (c5 >> 2);

    color = vec4(vec3(c8) / 255.0, 1.0);
}