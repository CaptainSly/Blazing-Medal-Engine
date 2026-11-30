package com.duckcraftian.upf.fe.game;

import com.duckcraftian.upf.fe.gfx.Sprites;
import com.duckcraftian.upf.fe.system.GameClock;

import static com.duckcraftian.upf.fe.FireEmblem.*;
import static com.duckcraftian.upf.gba.GBA.PALETTE_COLORS;
import static com.duckcraftian.upf.gba.GBA.ROM_ADDRESS_MASK;
import static com.duckcraftian.upf.system.DataTypeHelper.u32LE;

public class MapCursor {

    private static byte[] data;
    private static int lastX, lastY, lastTime;
    private static int cameraX, cameraY;

    public static void load(byte[] bytes) {
        data = bytes;
    }

    public static int frameOffset(int frame) {
        long pointer = u32LE(data, MAP_CURSOR_LUT + frame * 4);
        return (int) ((pointer & ROM_ADDRESS_MASK) - MAP_CURSOR_BLOCK);
    }

    public static void put(int x, int y, int kind) {
        int clock = GameClock.getGameClock();
        int frame = (clock / 2) % 16;
        int oam2 = 0;
        int offset = 0;

        switch (kind) {
            case 0, 1 -> {
                oam2 = 0x02;
                offset = frameOffset(frame);
            }
            case 2 -> {
                if (clock - 1 == lastTime) {
                    x = (x + lastX) >> 1;
                    y = (y + lastY) >> 1;
                }

                oam2 = 0x24;
                offset = frameOffset(frame);
                lastX = x;
                lastY = y;
                lastTime = clock;
            }
            case 3 -> {
                oam2 = 0x02;
                offset = MAP_CURSOR_STRETCHED;
            }
            case 4 -> {
                oam2 = 0x24;
                offset = frameOffset(0);
            }
        }

        Sprites.putSprite(4, x - cameraX, y - cameraY, data, offset, oam2);
    }


}