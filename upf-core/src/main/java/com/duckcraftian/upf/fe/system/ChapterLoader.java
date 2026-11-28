package com.duckcraftian.upf.fe.system;

import com.duckcraftian.upf.gba.GBA;
import com.duckcraftian.upf.system.Utils;
import org.tinylog.Logger;

import java.io.IOException;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;

import static com.duckcraftian.upf.fe.FireEmblem.*;
import static com.duckcraftian.upf.gba.GBA.*;
import static com.duckcraftian.upf.serialization.UPDHSerializer.getStreamedData;
import static com.duckcraftian.upf.system.DataTypeHelper.u16LE;
import static com.duckcraftian.upf.system.DataTypeHelper.u8;
import static com.duckcraftian.upf.system.Utils.toHex;

public class ChapterLoader {

    public static void loadChapter(Path dataFile, int chapterIndex) throws IOException, NoSuchAlgorithmException {
        byte[] table = getStreamedData(dataFile, "map/chapters");
        int base = chapterIndex * CHAPTER_STRIDE;

        byte[] gfx = loadAsset(dataFile, u8(table, base + CHAPTER_OBJ1));
        byte[] pal = loadAsset(dataFile, u8(table, base + CHAPTER_PALETTE));
        byte[] config = loadAsset(dataFile, u8(table, base + CHAPTER_CONFIG));
        byte[] layout = loadAsset(dataFile, u8(table, base + CHAPTER_LAYOUT));

        boolean warnedObj2 = false;

        if ((u8(table, base + CHAPTER_OBJ2) != 0) && !warnedObj2) {
            Logger.error("Unimplemented Second Tile Sheet");
            warnedObj2 = true;
        }

        PPU.writeVram(MAP_TILES_VRAM, gfx);

        for (int i = 0; i < MAP_PALETTE_SIZE / 2; i++) PPU.writePalette(MAP_PAL_BANK * 16 + i, u16LE(pal, i * 2));

        int width = u8(layout, 0);
        int height = u8(layout, 1);
        byte[] tilemap = new byte[0x800];
        for (int i = 0; i < tilemap.length; i++) tilemap[i] = 0;

        for (int my = 0; my < Math.min(height, 10); my++) {
            for (int mx = 0; mx < Math.min(width, 15); mx++) {
                int cell = u16LE(layout, 2 + (my * width + mx) * 2);

                for (int k = 0; k < 4; k++) {
                    int tile = u16LE(config, (cell + k) * 2);
                    int col = mx * 2 + (k & 1);
                    int row = my * 2 + (k >> 1);
                    int entry = (tile + (MAP_PAL_BANK << 12)) & 0xFFFF;

                    int at = (row * 32 + col) * 2;

                    tilemap[at] = (byte) entry;
                    tilemap[at + 1] = (byte) (entry >> 8);
                }
            }
        }

        PPU.writeVram(MAP_SCREEN_VRAM, tilemap);

        PPU.write(REG_BG0CNT + 3 * 2, MAP_BG3CNT);
        PPU.write(REG_DISPCNT, MAP_DISPCNT);

        Logger.debug("Tilemap: " + Utils.hash(tilemap));
    }

    private static byte[] loadAsset(Path dataFile, int id) throws IOException {
        return getStreamedData(dataFile, "map/asset/" + id);
    }

}