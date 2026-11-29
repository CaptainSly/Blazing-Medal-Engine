package com.duckcraftian.upf.gba.gfx;

import static com.duckcraftian.upf.gba.GBA.*;

public class PPU {

    private final short[] palette;
    private final byte[] vram;
    private final short[] oam;
    private final short[] io;

    public PPU() {
        palette = new short[PALETTE_COLORS];
        io = new short[IO_SIZE / 2];
        oam = new short[OAM_ENTRIES * 4];
        vram = new byte[VRAM_SIZE];
    }

    public void writeOam(int index, int value) {
        oam[index] = (short) value;
    }

    public int readOam(int index) {
        return oam[index] & 0xFFFF;
    }

    public void writeVram(int offset, byte[] bytes) {
        System.arraycopy(bytes, 0, vram, offset, bytes.length);
    }

    public void writePalette(int index, int color) {
        palette[index] = (short) color;
    }

    public void write(int reg, int value) {
        io[reg >> 1] = (short) value;
    }

    public short getPalette(int index) {
        return palette[index];
    }

    public int read(int reg) {
        return io[reg >> 1] & 0xFFFF;
    }

    public short[] getPaletteTable() {
        return palette;
    }

    public short[] getIO() {
        return io;
    }

    public byte[] getVRAM() {
        return vram;
    }
}