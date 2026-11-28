package com.duckcraftian.upf.gba;

import com.duckcraftian.upf.gba.gfx.PPU;

public class GBA {

    public static final long ROM_ADDRESS_MASK = 0x01FFFFFFL;

    public static final int SCREEN_WIDTH = 240;
    public static final int SCREEN_HEIGHT = 160;
    public static final int PALETTE_COLORS = 512;

    public static final int VRAM_SIZE = 0x18000;
    public static final int IO_SIZE = 0x60;
    public static final int REG_DISPCNT = 0x00;
    public static final int REG_BG0CNT = 0x08;
    public static final int REG_BG0HOFS = 0x10;
    public static final int DISPCNT_BG0_ON = 0x0100;

    public static final PPU PPU = new PPU();

}