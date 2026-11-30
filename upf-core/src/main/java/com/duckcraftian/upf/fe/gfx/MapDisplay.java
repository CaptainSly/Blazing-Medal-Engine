package com.duckcraftian.upf.fe.gfx;

import com.duckcraftian.upf.fe.game.MapCursor;

import static com.duckcraftian.upf.fe.FireEmblem.MAP_PAL_BANK;
import static com.duckcraftian.upf.system.DataTypeHelper.u16LE;
import static com.duckcraftian.upf.system.DataTypeHelper.u8;

public class MapDisplay {

    public static int[] baseTiles;
    public static byte[] config;
    public static int originX, originY;
    public static int previousCameraX, previousCameraY;

    public static void setMap(byte[] layout, byte[] configBytes) {
        int width = u8(layout, 0);
        int height = u8(layout, 1);

        baseTiles = new int[width * (height + 1) + 16];
        for (int i = 0; i < width * height; i++) baseTiles[i] = u16LE(layout, 2 + i * 2);

        config = configBytes;

        MapCursor.mapWidth = width;
        MapCursor.mapHeight = height;
        MapCursor.cameraMaxX = width * 16 - 240;
        MapCursor.cameraMaxY = height * 16 - 160;

        previousCameraX = 0;
        previousCameraY = 0;
    }

    public static void displayTile(int tileX, int tileY, int mapX, int mapY) {
        int cell = baseTiles[mapY * MapCursor.mapWidth + mapX];
        int base = MAP_PAL_BANK << 12;
        int at = tileY * 0x40 + tileX * 2;

        Backgrounds.bg3Map[at] = (short) ((base + u16LE(config, (cell + 0) * 2)) & 0xFFFF);
        Backgrounds.bg3Map[at + 1] = (short) ((base + u16LE(config, (cell + 1) * 2)) & 0xFFFF);
        Backgrounds.bg3Map[at + 0x20] = (short) ((base + u16LE(config, (cell + 2) * 2)) & 0xFFFF);
        Backgrounds.bg3Map[at + 0x21] = (short) ((base + u16LE(config, (cell + 3) * 2)) & 0xFFFF);
    }

    public static void renderBmMap() {
        originX = MapCursor.cameraX >> 4;
        originY = MapCursor.cameraY >> 4;

        for (int iy = 9; iy >= 0; iy--) {
            for (int ix = 14; ix >= 0; ix--) displayTile(ix, iy, originX + ix, originY + iy);
        }

        Backgrounds.enableSync(1 << 3);
        Backgrounds.setPosition(3, 0, 0);
    }

    public static void renderColumn(int xOffset) {
        int mapX = (MapCursor.cameraX >> 4) + xOffset;
        int mapY = MapCursor.cameraY >> 4;
        int tileX = ((MapCursor.cameraX >> 4) - originX + xOffset) & 0xF;
        int tileY = (MapCursor.cameraY >> 4) - originY;

        for (int iy = 10; iy >= 0; iy--) displayTile(tileX, (tileY + iy) & 0xF, mapX, mapY + iy);
        Backgrounds.enableSync(1 << 3);
    }

    public static void renderLine(int yOffset) {
        int mapX = MapCursor.cameraX >> 4;
        int mapY = (MapCursor.cameraY >> 4) + yOffset;
        int tileX = (MapCursor.cameraX >> 4) - originX;
        int tileY = ((MapCursor.cameraY >> 4) - originY + yOffset) & 0xF;

        for (int ix = 15; ix >= 0; ix--) displayTile((tileX + ix) & 0xF, tileY, mapX + ix, mapY);
        Backgrounds.enableSync(1 << 3);
    }

    public static void updateBmMapDisplay() {
        int camX = MapCursor.cameraX;
        int camY = MapCursor.cameraY;

        if (camX != previousCameraX) {
            if (camX > previousCameraX) {
                if ((((camX - 1) ^ (previousCameraX - 1)) & 0x10) != 0) renderColumn(15);
            } else {
                if (((camX ^ previousCameraX) & 0x10) != 0) renderColumn(0);
            }
        }

        if (camY != previousCameraY) {
            if (camY > previousCameraY) {
                if ((((camY - 1) ^ (previousCameraY - 1)) & 0x10) != 0) renderLine(10);
            } else {
                if (((camY ^ previousCameraY) & 0x10) != 0) renderLine(0);
            }
        }

        previousCameraX = camX;
        previousCameraY = camY;
        Backgrounds.setPosition(3, camX - originX * 16, camY - originY * 16);
    }

}