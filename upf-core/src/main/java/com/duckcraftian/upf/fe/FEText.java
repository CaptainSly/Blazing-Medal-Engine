package com.duckcraftian.upf.fe;

import com.duckcraftian.upf.system.Utils;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.duckcraftian.upf.fe.FireEmblem.*;
import static com.duckcraftian.upf.gba.GBA.ROM_ADDRESS_MASK;
import static com.duckcraftian.upf.system.DataTypeHelper.u32LE;
import static com.duckcraftian.upf.system.DataTypeHelper.u8;

public class FEText {

    private byte[] rom;
    private int root;

    public FEText(byte[] romBytes) {
        this.rom = romBytes;
        root = (int) (u32LE(rom, TEXT_HUFFMAN_ROOT_PTR) & ROM_ADDRESS_MASK);
    }

    public byte[] decodeMessage(int id) {
        int pos = (int) (u32LE(rom, TEXT_MSG_TABLE + id * 4) & ROM_ADDRESS_MASK);
        int bit = 0;
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        while (true) {
            int node = root;
            long word = u32LE(rom, node);

            while ((word & 0x80000000) == 0) {
                int b = (u8(rom, pos) >> bit) & 1;
                bit += 1;
                if (bit == 8) {
                    bit = 0;
                    pos += 1;
                }

                int index = (int) (word & 0xFFFF);
                if (b == 1) index = (int) ((word >> 16) & 0xFFFF);

                node = TEXT_HUFFMAN_TABLE + index * 4;
                word = u32LE(rom, node);
            }

            int payload = (int) (word & 0xFFFF);
            out.write((byte) (payload & 0xFF));
            if ((payload & 0xFF00) != 0) {
                out.write((byte) (payload >> 8));
            } else if (payload == 0) return out.toByteArray();
        }

    }

    public static List<byte[]> splitMessages(byte[] bank) {
        List<byte[]> messages = new ArrayList<>();
        int start = 0;

        for (int i = 0; i < bank.length; i++) {
            if (bank[i] == 0) {
                messages.add(Arrays.copyOfRange(bank, start, i + 1));
                start = i + 1;
            }
        }

        return messages;
    }

}