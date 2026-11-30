package com.duckcraftian.upf.fe.gfx;

import com.duckcraftian.upf.gba.GBA;

import static com.duckcraftian.upf.fe.FireEmblem.BG0_SCREEN_VRAM;
import static com.duckcraftian.upf.fe.FireEmblem.MAP_SCREEN_VRAM;
import static com.duckcraftian.upf.gba.GBA.*;

public class Backgrounds {

    public static short[] bg0Map = new short[1024];
    public static short[] bg3Map = new short[1024];

    public static int[] offsetX = new int[4];
    public static int[] offsetY = new int[4];
    public static int modified;

    public static void setPosition(int bg, int x, int y) {
        offsetX[bg] = x & 0xFFFF;
        offsetY[bg] = y & 0xFFFF;
    }

    public static void enableSync(int mask) {
        modified |= mask;
    }

    public static void flushOffsets() {
        for (int bg = 0; bg < 4; bg++) {
            PPU.write(REG_BG0HOFS + bg * 4, offsetX[bg]);
            PPU.write(REG_BG0HOFS + bg * 4 + 2, offsetY[bg]);
        }
    }

    public static void flushBackgrounds() {
        if ((modified & (1 << 3)) != 0) {
            byte[] bytes = new byte[2048];

            for (int i = 0; i < 1024; i++) {
                bytes[i * 2] = (byte) bg3Map[i];
                bytes[i * 2 + 1] = (byte) (bg3Map[i] >> 8);
            }

            PPU.writeVram(MAP_SCREEN_VRAM, bytes);
        }

        if ((modified & (1 << 0)) != 0) {
            byte[] bytes = new byte[2048];

            for (int i = 0; i < 1024; i++) {
                bytes[i * 2] = (byte) bg0Map[i];
                bytes[i * 2 + 1] = (byte) (bg0Map[i] >> 8);
            }

            PPU.writeVram(BG0_SCREEN_VRAM, bytes);
        }

        modified = 0;
    }

}