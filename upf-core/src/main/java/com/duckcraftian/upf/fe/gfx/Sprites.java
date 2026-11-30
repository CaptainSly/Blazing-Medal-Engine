package com.duckcraftian.upf.fe.gfx;

import com.duckcraftian.upf.gba.GBA;

import static com.duckcraftian.upf.gba.GBA.PPU;
import static com.duckcraftian.upf.system.DataTypeHelper.u16LE;

public class Sprites {

    public static final int OAM_COUNT = 128;
    public static final int SPRITE_POOL = 128;
    public static final int LAYER_COUNT = 16;
    public static final int OAM_CLEARED_Y = 0x00A0;

    private static short[] oamBuffer = new short[OAM_COUNT * 4];
    private static SpriteEntry[] pool = new SpriteEntry[SPRITE_POOL];
    private static SpriteEntry[] layers = new SpriteEntry[LAYER_COUNT];

    private static int putIndex;
    private static int poolIndex;

    public static void init() {
        for (int i = 0; i < SPRITE_POOL; i++) pool[i] = new SpriteEntry();
        for (int i = 0; i < LAYER_COUNT; i++) layers[i] = new SpriteEntry();

        clearOamBuffer();
        syncHiOam();
        clearSprites();
    }

    public static void clearSprites() {
        for (int i = 0; i < LAYER_COUNT; i++) layers[i].data = null;
        for (int i = 0; i < LAYER_COUNT - 1; i++) layers[i].next = layers[i + 1];

        layers[15].next = null;
        layers[12].next = null;

        poolIndex = 0;
    }

    public static void putSprite(int layer, int x, int y, byte[] data, int offset, int oam2) {
        SpriteEntry entry = pool[poolIndex];

        entry.data = data;
        entry.next = layers[layer].next;
        entry.oam1 = x & 0x1FF;
        entry.oam0 = y & 0xFF;
        entry.oam2 = oam2;
        entry.offset = offset;

        layers[layer].next = entry;
        poolIndex += 1;
    }

    public static void pushSpriteLayerObjects(int layer) {
        SpriteEntry it = layers[layer];

        while (it != null) {
            if (it.data != null) pushToOam(it.oam1, it.oam0, it.data, it.offset, it.oam2);
            it = it.next;
        }

    }

    public static void pushToOam(int oam1, int oam0, byte[] data, int offset, int oam2) {
        int count = u16LE(data, offset);

        int x = oam1 & 0xFFFF;
        int y = oam0 & 0xFFFF;

        for (int part = 0; part < count; part++) {
            int at = offset + 2 + part * 6;
            int a0 = u16LE(data, at);
            int a1 = u16LE(data, at + 2);
            int a2 = u16LE(data, at + 4);
            int out = putIndex * 4;

            oamBuffer[out] = (short) (((a0 | y) & 0xFF00) | ((a0 + y) & 0xFF));
            oamBuffer[out + 1] = (short) (((a1 | x) & 0xFE00) | ((a1 + x) & 0x1FF));
            oamBuffer[out + 2] = (short) ((a2 + oam2) & 0xFFFF);

            putIndex += 1;
        }
    }

    private static void clearOamBuffer() {
        for (int i = 0; i < OAM_COUNT; i++) {
            oamBuffer[i * 4] = OAM_CLEARED_Y;
            oamBuffer[i * 4 + 1] = 0;
        }
    }

    public static void syncHiOam() {
        for (int i = 0; i < OAM_COUNT * 4; i++) {
            PPU.writeOam(i, oamBuffer[i] & 0xFFFF);
        }

        clearOamBuffer();
        putIndex = 0;
    }

}