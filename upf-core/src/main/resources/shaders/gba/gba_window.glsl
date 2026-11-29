uniform int win0h, win1h, win0v, win1v;
uniform int winin, winout;

bool insideWindow(int h, int v, ivec2 p) {
    int x1 = h >> 8;
    int x2 = h & 255;
    if (x2 > 240 || x1 > x2) x2 = 240;

    int y1 = v >> 8;
    int y2 = v & 255;
    if (y2 > 160 || y1 > y2) y2 = 160;

    return p.x >= x1 && p.x < x2 && p.y >= y1 && p.y < y2;
}

int windowMask(ivec2 p) {
    if ((dispcnt & 0xE000) == 0) return 0x3F;
    if ((dispcnt & 0x2000) != 0 && insideWindow(win0h, win0v, p)) return winin & 0x3F;
    if ((dispcnt & 0x4000) != 0 && insideWindow(win1h, win1v, p)) return (winin >> 8) & 0x3F;
    return winout & 0x3F; 
}