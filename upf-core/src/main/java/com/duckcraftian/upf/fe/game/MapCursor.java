package com.duckcraftian.upf.fe.game;

import com.duckcraftian.upf.fe.KeyStatus;
import com.duckcraftian.upf.fe.gfx.Sprites;
import com.duckcraftian.upf.fe.system.GameClock;

import static com.duckcraftian.upf.fe.FireEmblem.*;
import static com.duckcraftian.upf.gba.GBA.ROM_ADDRESS_MASK;
import static com.duckcraftian.upf.gba.GBAPad.BUTTON_B;
import static com.duckcraftian.upf.system.DataTypeHelper.u32LE;

public class MapCursor {

    public static final int TILE_PIXELS = 16;
    public static final int ACTION_KEYS = 0x30B;

    public static final int MARGIN_LEFT = 48;
    public static final int MARGIN_RIGHT = 176;
    public static final int MARGIN_TOP = 32;
    public static final int MARGIN_BOTTOM = 112;

    public static int mapWidth, mapHeight;
    public static int cameraX, cameraY;
    public static int cameraMaxX, cameraMaxY;
    public static int remainderX, remainderY, stepX, stepY;
    public static int x, y, previousX, previousY, targetX, targetY, displayX, displayY;

    private static byte[] data;
    private static byte[] directions;

    private static int lastX, lastY, lastTime;

    public static void load(byte[] bytes, byte[] dir) {
        data = bytes;
        directions = dir;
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

    public static void followCamera(int step) {
        boolean updated = false;

        if (cameraX + MARGIN_LEFT > displayX) {
            if (displayX - MARGIN_LEFT < 0) cameraX = 0;
            else {
                updated = true;
                cameraX -= step;
                stepX = -step;
                remainderX = cameraX & 0xF;
            }
        }

        if (cameraX + MARGIN_RIGHT < displayX) {
            if (displayX - MARGIN_RIGHT > cameraMaxX) cameraX = cameraMaxX;
            else {
                updated = true;
                cameraX += step;
                stepX = step;
                remainderX = cameraX & 0xF;
            }
        }

        if (cameraY + MARGIN_TOP > displayY) {
            if (displayY - MARGIN_TOP < 0) cameraY = 0;
            else {
                updated = true;
                cameraY -= step;
                stepY = -step;
                remainderY = cameraY & 0xF;
            }
        }

        if (cameraY + MARGIN_BOTTOM< displayY) {
            if (displayY - MARGIN_BOTTOM > cameraMaxY) cameraY = cameraMaxY;
            else {
                updated = true;
                cameraY += step;
                stepY = step;
                remainderY = cameraY & 0xF;
            }
        }

        if (!updated) {
            if (remainderX != 0) {
                remainderX = (remainderX + stepX) & 0xF;
                cameraX += stepX;
            }

            if (remainderY != 0) {
                remainderY = (remainderY + stepY) & 0xF;
                cameraY += stepY;
            }
        }

    }


    public static void setPosition(int tileX, int tileY) {
        x = tileX;
        y = tileY;
        targetX = tileX * TILE_PIXELS;
        targetY = tileY * TILE_PIXELS;
        displayX = tileX * TILE_PIXELS;
        displayY = tileY * TILE_PIXELS;
    }

    private static void handleInput(int keys) {
        int dir = (keys >> 4) & 0xF;
        int stepX = directions[dir * 2];
        int stepY = directions[dir * 2 + 1];
        int newX = x + stepX;
        int newY = y + stepY;

        if (newX >= 0 && newX < mapWidth) {
            targetX += stepX * TILE_PIXELS;
            previousX = x;
            x = newX;
        }

        if (newY >= 0 && newY < mapHeight) {
            targetY += stepY * TILE_PIXELS;
            previousY = y;
            y = newY;
        }
    }

    private static void moveDisplay(int step) {
        if (displayX < targetX) displayX += step;
        if (displayX > targetX) displayX -= step;
        if (displayY < targetY) displayY += step;
        if (displayY > targetY) displayY -= step;
    }

    public static void handlePlayerCursorMovements() {
        boolean holdingB = (KeyStatus.held & BUTTON_B) != 0;
        boolean aligned = (displayX & 7) == 0 && (displayY & 7) == 0;

        if (holdingB && aligned) {
            handleInput(KeyStatus.heldPulse);
            moveDisplay(8);
            followCamera(8);
        } else {
            handleInput(KeyStatus.repeated);
            moveDisplay(4);
            followCamera(4);
        }

        if (((displayX | displayY ) & 0xF) != 0) KeyStatus.pressed &= ~ACTION_KEYS;
    }

    private static int frameOffset(int frame) {
        long pointer = u32LE(data, MAP_CURSOR_LUT + frame * 4);
        return (int) ((pointer & ROM_ADDRESS_MASK) - MAP_CURSOR_BLOCK);
    }

}