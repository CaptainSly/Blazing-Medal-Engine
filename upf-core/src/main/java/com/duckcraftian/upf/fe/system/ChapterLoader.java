package com.duckcraftian.upf.fe.system;

import com.duckcraftian.upf.fe.game.MapCursor;
import com.duckcraftian.upf.fe.gfx.MapDisplay;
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

        PPU.write(REG_BG0CNT + 3 * 2, MAP_BG3CNT);
        PPU.write(REG_DISPCNT, MAP_DISPCNT);

        loadObjUiGfx(dataFile);

        MapCursor.cameraX = 0;
        MapCursor.cameraY = 0;
        MapDisplay.setMap(layout, config);
        MapDisplay.renderBmMap();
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

    private static byte[] loadAsset(Path dataFile, int id) throws IOException {
        return getStreamedData(dataFile, "map/asset/" + id);
    }

}