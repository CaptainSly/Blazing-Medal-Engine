#version 460 core

uniform usampler2D palette;
uniform usampler2D vram;

uniform int tileBase;
uniform int mapBase;

uniform ivec2 scroll;

out vec4 color;

uint vramByte(int address) {
    return texelFetch(vram, ivec2(address & 255, address >> 8), 0).r;
}

void main() {
    ivec2 screen = ivec2(int(gl_FragCoord.x), 159 - int(gl_FragCoord.y));
    ivec2 bg = (screen + scroll) & 255;

    int entryAt = mapBase + ((bg.y >> 3) * 32 + (bg.x >> 3)) * 2;
    uint entry = vramByte(entryAt) | (vramByte(entryAt + 1) << 8);

    int tile = int(entry & 0x3FFu);
    ivec2 t = bg & 7;
    if ((entry & 0x400u) != 0u) t.x = 7 - t.x;
    if ((entry & 0x800u) != 0u) t.y = 7 - t.y;

    uint pair = vramByte(tileBase + tile * 32 + t.y * 4 + (t.x >> 1));
    uint index = (t.x & 1) == 0 ? (pair & 0xFu) : (pair >> 4);
    if (index == 0u) discard;

    uint bank = entry >> 12;
    uint word = texelFetch(palette, ivec2(int(bank * 16u + index), 0), 0).r;

    uvec3 c5 = uvec3(word & 31u, (word >> 5) & 31u, (word >> 10) & 31u);
    uvec3 c8 = (c5 << 3) | (c5 >> 2);

    color = vec4(vec3(c8) / 255.0, 1.0);
}