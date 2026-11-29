package com.duckcraftian.upf.fe.system;

import com.duckcraftian.upf.system.Utils;
import org.tinylog.Logger;

import java.io.IOException;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

import static com.duckcraftian.upf.fe.FireEmblem.*;
import static com.duckcraftian.upf.gba.GBA.*;
import static com.duckcraftian.upf.serialization.UPDHSerializer.getStreamedData;
import static com.duckcraftian.upf.system.DataTypeHelper.u16LE;
import static com.duckcraftian.upf.system.DataTypeHelper.u8;

public class ChapterLoader {

    private static boolean warnedObj2;

    public static void loadChapter(Path dataFile, int chapterIndex) throws IOException, NoSuchAlgorithmException {
        byte[] table = getStreamedData(dataFile, "map/chapters");
        int base = chapterIndex * CHAPTER_STRIDE;

        byte[] gfx = loadAsset(dataFile, u8(table, base + CHAPTER_OBJ1));
        byte[] pal = loadAsset(dataFile, u8(table, base + CHAPTER_PALETTE));
        byte[] config = loadAsset(dataFile, u8(table, base + CHAPTER_CONFIG));
        byte[] layout = loadAsset(dataFile, u8(table, base + CHAPTER_LAYOUT));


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
        loadObjUiGfx(dataFile);
        putTestCursor();
        putTestEffect();
    }

    private static void copy2dChr(byte[] src, int dst, int width, int height) {
        int lineSize = width * 32;

        for (int row = 0; row < height; row++) {
            byte[] line = Arrays.copyOfRange(src, row * lineSize, row * lineSize + lineSize);
            PPU.writeVram(dst + row * 32 * 32, line);
        }
    }

    private static void loadObjUiGfx(Path dataFile) throws IOException, NoSuchAlgorithmException {
        byte[] gfx = getStreamedData(dataFile, "gfx/system_obj");
        byte[] pal = getStreamedData(dataFile, "gfx/system_obj_pal");
        copy2dChr(gfx, OBJ_VRAM, SYSTEM_OBJ_WIDTH, SYSTEM_OBJ_HEIGHT);

        for (int i = 0; i < SYSTEM_OBJ_PAL_SIZE / 2; i++) PPU.writePalette(OBJ_PAL_BASE + i, u16LE(pal, i * 2));

        Logger.debug("GFX Hash: " + Utils.hash(gfx));
    }

    private static void putTestCursor() {
        for (int i = 0; i < OAM_ENTRIES; i++) PPU.writeOam(i * 4, OAM_HIDDEN);

        int[] corners = {
                0x0048, 0x008C, 0x0002,
                0x0048, 0x109C, 0x0002,
                0x005A, 0x208C, 0x0002,
                0x005A, 0x309C, 0x0002
        };

        for (int i = 0; i < 4; i++) {
            for (int a = 0; a < 3; a++) {
                PPU.writeOam(i * 4 + a, corners[i * 3 + a]);
            }
        }

    }

    private static void putTestEffect() {
        PPU.writeOam(16, 0x0410);
        PPU.writeOam(17, 0x4010);
        PPU.writeOam(18, 0x1000);

        PPU.write(REG_DISPCNT, MAP_DISPCNT | DISPCNT_WIN0_ON | DISPCNT_WIN1_ON);
        PPU.write(REG_WIN0H, 0x0860);
        PPU.write(REG_WIN0V, 0x0848);
        PPU.write(REG_WIN1H, 0x8896);
        PPU.write(REG_WIN1V, 0x3C64);
        PPU.write(REG_WININ, 0x0838);
        PPU.write(REG_WINOUT, 0x0018);
        PPU.write(REG_BLDCNT, 0x08C8);
        PPU.write(REG_BLDALPHA, 0x0808);
        PPU.write(REG_BLDY, 8);

    }

    private static byte[] loadAsset(Path dataFile, int id) throws IOException {
        return getStreamedData(dataFile, "map/asset/" + id);
    }

}