uniform int dispcnt;
uniform int bgcnt[4];
uniform ivec2 bgScroll[4];

ivec4 bgPixel(int n, ivec2 screen) {
    if ((dispcnt & (0x100 << n)) == 0) return ivec4(0);

    int cnt = bgcnt[n];
    int tileBase = ((cnt >> 2) & 3) * 0x4000;
    int mapBase = ((cnt >> 8) & 31) * 0x800;
    ivec2 bg = (screen + (bgScroll[n] & 511)) & 255;

    int entryAt = mapBase + ((bg.y >> 3) * 32 + (bg.x >> 3)) * 2;
    int entry = int(vramByte(entryAt) | (vramByte(entryAt + 1) << 8));

    int tile = entry & 0x3FF;
    ivec2 t = bg & 7;
    if ((entry & 0x400) != 0) t.x = 7 - t.x;
    if ((entry & 0x800) != 0) t.y = 7 - t.y;

    int pair = int(vramByte(tileBase + tile * 32 + t.y * 4 + (t.x >> 1)));
    int index = (t.x & 1) == 0 ? (pair & 0xF) : (pair >> 4);
    if (index == 0) return ivec4(0);

    return ivec4(paletteColor((entry >> 12) * 16 + index), 8 | (cnt & 3));
}