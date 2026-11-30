package com.duckcraftian.upf.fe.system;

import com.duckcraftian.upf.fe.gfx.FEText;
import com.duckcraftian.upf.gba.cart.CartFileSystem;
import com.duckcraftian.upf.impl.IDisposable;
import com.duckcraftian.upf.serialization.UPDHSerializer;
import org.tinylog.Logger;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.LinkedHashMap;

import static com.duckcraftian.upf.fe.FireEmblem.*;
import static com.duckcraftian.upf.gba.GBA.ROM_ADDRESS_MASK;
import static com.duckcraftian.upf.system.DataTypeHelper.u32LE;
import static com.duckcraftian.upf.system.DataTypeHelper.u8;

public class FERipper implements IDisposable {

    private final CartFileSystem cfs;

    public FERipper() throws IOException, URISyntaxException {
        cfs = new CartFileSystem("fe8");
    }

    public void rip(Path outFile) throws NoSuchAlgorithmException, IOException {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        String actual = cfs.hash(digest);
        if (!actual.equals(ROM_SHA1))
            throw new RuntimeException("Wrong ROM, SHA1 Hash was: " + actual + ", needs to be: " + ROM_SHA1);

        LinkedHashMap<String, byte[]> entries = new LinkedHashMap<>();
        byte[] rom = cfs.read(0, (int) cfs.getTotalLength());

        entries.put("text/messages", ripText(rom));

        ripMaps(rom, entries);
        ripSystemObjects(rom, entries);

        entries.put("obj/map_cursor", Arrays.copyOfRange(rom, MAP_CURSOR_BLOCK, MAP_CURSOR_BLOCK + MAP_CURSOR_BLOCK_SIZE));

        UPDHSerializer.write(outFile, entries);
    }

    private void ripMaps(byte[] rom, LinkedHashMap<String, byte[]> entries) throws IOException {
        byte[] table = Arrays.copyOfRange(rom, CHAPTER_TABLE, CHAPTER_TABLE + (CHAPTER_COUNT * CHAPTER_STRIDE));
        entries.put("map/chapters", table);

        int[] fields = new int[]{CHAPTER_OBJ1, CHAPTER_PALETTE, CHAPTER_CONFIG, CHAPTER_LAYOUT};

        for (int ch = 0; ch < CHAPTER_COUNT; ch++) {
            int base = ch * CHAPTER_STRIDE;
            for (int field : fields) {
                int id = u8(table, base + field);
                String key = "map/asset/" + id;
                if (!entries.containsKey(key)) {
                    long at = u32LE(rom, ASSET_TABLE + id * 4) & ROM_ADDRESS_MASK;
                    if (field == CHAPTER_PALETTE)
                        entries.put(key, Arrays.copyOfRange(rom, (int) at, (int) (at + MAP_PALETTE_SIZE)));
                    else entries.put(key, cfs.readLZ77(at));
                }

            }
        }
    }

    private void ripSystemObjects(byte[] rom, LinkedHashMap<String, byte[]> entries) throws IOException {
        entries.put("gfx/system_obj", cfs.readLZ77(SYSTEM_OBJ_GFX));
        entries.put("gfx/system_obj_pal", Arrays.copyOfRange(rom, SYSTEM_OBJ_PAL, SYSTEM_OBJ_PAL + SYSTEM_OBJ_PAL_SIZE));

        Logger.debug("Graphics Size: " + entries.get("gfx/system_obj").length);
        Logger.debug("Palette Size: " + entries.get("gfx/system_obj_pal").length);
    }

    private byte[] ripText(byte[] rom) throws IOException {
        FEText text = new FEText(rom);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        for (int id = 0; id < TEXT_MSG_COUNT; id++) {
            byte[] message = text.decodeMessage(id);
            out.write(message);
        }

        out.close();
        return out.toByteArray();
    }

    @Override
    public void onDispose() {
        cfs.onDispose();
    }
}