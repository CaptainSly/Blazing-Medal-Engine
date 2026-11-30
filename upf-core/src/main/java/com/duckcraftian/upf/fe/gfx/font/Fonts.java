package com.duckcraftian.upf.fe.gfx.font;

import static com.duckcraftian.upf.fe.FireEmblem.GLYPH_RECORD;
import static com.duckcraftian.upf.gba.GBA.PPU;
import static com.duckcraftian.upf.system.DataTypeHelper.*;

public class Fonts {

    public static final int FONT_VRAM = 0x1000;
    public static final int FONT_FIRST_TILE = 0x80;
    public static final int CHAR_NEWLINE = 0x01;
    public static final int CHAR_MISSING = 0x3F;
    public static final int COLOR_LUT_SIZE = 512;
    public static final int PALETTE_SYSTEM = 0;
    public static final int PALETTE_TALK = 32;

    private static byte[] colorLuts, palettes, systemGlyphs, talkGlyphs, glyphs;
    private static int vramDest, tileRef, chrCounter, palId;

    public static void load(byte[] luts, byte[] pals, byte[] system, byte[] talk) {
        colorLuts = luts;
        palettes = pals;
        systemGlyphs = system;
        talkGlyphs = talk;
        resetText();
    }

    public static void resetText() {
        vramDest = FONT_VRAM;
        palId = 0;
        tileRef = FONT_FIRST_TILE + (palId << 12);
        chrCounter = 0;
        initSystemTextFont();
    }

    public static void applyPalette(int source) {
        for (int i = 0; i < 16; i++) PPU.writePalette(palId * 16 + i, u16LE(palettes, source + i * 2));
        PPU.writePalette(palId * 16, 0);
    }

    public static void initSystemTextFont() {
        applyPalette(PALETTE_SYSTEM);
        glyphs = systemGlyphs;
    }

    public static void initTalkTextFont() {
        applyPalette(PALETTE_TALK);
        glyphs = talkGlyphs;
    }

    public static void initText(Text text, int tileWidth) {
        text.chrPosition = chrCounter;
        text.tileWidth = tileWidth;
        chrCounter += tileWidth;
        clearText(text);
    }

    public static int drawDest(Text text) {
        int column = text.chrPosition + text.x / 8;
        return vramDest + column * 64;
    }

    public static void clearText(Text text) {
        text.x = 0;
        text.colorId = 0;

        byte[] vram = PPU.getVRAM();
        int start = drawDest(text);

        for (int i = 0; i < text.tileWidth * 64; i++) vram[start + i] = 0;
    }

    public static void drawGlyph(Text text, int code) {
        int record = code * GLYPH_RECORD;

        if (u8(glyphs, record) == 0) record = CHAR_MISSING * GLYPH_RECORD;

        byte[] vram = PPU.getVRAM();
        int dest = drawDest(text);
        int shift = (text.x & 7) * 2;
        int lutBase = text.colorId * COLOR_LUT_SIZE;

        for (int row = 0; row < 16; row++) {
            long bits = u32LE(glyphs, record + 2 + row * 4);
            long moved = bits << shift;

            for (int col = 0; col < 3; col++) {
                int first = (int) ((moved >> (col * 16)) & 0xFF);
                int second = (int) ((moved >> (col * 16 + 8)) & 0xFF);
                int low = u16LE(colorLuts, lutBase + first * 2);
                int high = u16LE(colorLuts, lutBase + second * 2);
                int at = dest + col * 64 + row * 4;

                vram[at] |= (low & 0xFF);
                vram[at + 1] |= (low >> 8);
                vram[at + 2] |= (high & 0xFF);
                vram[at + 3] |= (high >> 8);
            }
        }

        text.x = text.x + u8(glyphs, record + 1);
    }

    public static void drawString(Text text, byte[] message) {
        for (int i = 0; i < message.length; i++) {
            int code = u8(message, i);

            if (code == 0 || code == CHAR_NEWLINE) return;

            drawGlyph(text, code);
        }
    }

    public static void putText(Text text, short[] map, int at) {
        int tile = tileRef + text.chrPosition * 2;
        for (int i = 0; i < text.tileWidth; i++) {
            map[at + i] = (short) tile;
            tile += 1;
            map[at + 0x20 + i] = (short) tile;
            tile += 1;
        }
    }

}