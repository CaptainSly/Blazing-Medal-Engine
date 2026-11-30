package com.duckcraftian.upf.fe;

public class FireEmblem {

    public static final String NAMESPACE = "sacredstones";

    public static final String ROM_SHA1 = "c25b145e37456171ada4b0d440bf88a19f4d509f";

    public static final int ASSET_TABLE = 0x8B363C;

    public static final int CURSOR_DIRECTIONS = 0x59A438;

    public static final int CHAPTER_TABLE = 0x8B0890;
    public static final int CHAPTER_COUNT = 79;
    public static final int CHAPTER_STRIDE = 0x94;
    public static final int CHAPTER_OBJ1 = 4;
    public static final int CHAPTER_OBJ2 = 5;
    public static final int CHAPTER_PALETTE = 6;
    public static final int CHAPTER_CONFIG = 7;
    public static final int CHAPTER_LAYOUT = 8;

    public static final int TEXT_COLOR_LUTS = 0x58829C;
    public static final int TEXT_COLOR_LUTS_SIZE = 0x1A00;
    public static final int TEXT_PALETTES = 0x59EF00;
    public static final int TEXT_PALETTES_SIZE = 64;
    public static final int TEXT_HUFFMAN_TABLE = 0x15A72C;
    public static final int TEXT_HUFFMAN_ROOT_PTR = 0x15D488;
    public static final int TEXT_MSG_TABLE = 0x15D48C;
    public static final int TEXT_MSG_COUNT = 3404;

    public static final int BG0_SCREEN_VRAM = 0x6000;

    public static final int FONT_SYSTEM_TABLE = 0x58C7EC;
    public static final int FONT_TALK_TABLE = 0x58F6F4;

    public static final int GLYPH_COUNT = 256;
    public static final int GLYPH_RECORD = 66;

    public static final int MAP_TASK_FILE = 0x59D908;
    public static final int MAP_TASK_SIZE = 80;
    public static final int MAP_TASK_ADDRESS = 0x0859D908;
    public static final int MAP_CURSOR_BLOCK = 0x59A458;
    public static final int MAP_CURSOR_BLOCK_SIZE = 168;
    public static final int MAP_CURSOR_LUT = 0x68;
    public static final int MAP_CURSOR_STRETCHED = 0x4E;
    public static final int MAP_PALETTE_SIZE = 320;
    public static final int MAP_PAL_BANK = 6;
    public static final int MAP_TILES_VRAM = 0x8000;
    public static final int MAP_SCREEN_VRAM = 0x7800;
    public static final int MAP_BG3CNT = 0x0F0B;
    public static final int MAP_DISPCNT = 0x1F00;

    public static final int SYSTEM_OBJ_GFX = 0x59E8E0;
    public static final int SYSTEM_OBJ_PAL = 0x59ED70;
    public static final int SYSTEM_OBJ_PAL_SIZE = 64;
    public static final int SYSTEM_OBJ_WIDTH = 18;
    public static final int SYSTEM_OBJ_HEIGHT = 4;

    // Script VM Ops
    public static final int EndProc = 0x00;
    public static final int SetName = 0x01;
    public static final int Call = 0x02;
    public static final int Repeat = 0x03;
    public static final int SetEndCallback = 0x04;
    public static final int StartChild = 0x05;
    public static final int StartBlockingChild = 0x06;
    public static final int WaitWhileExists = 0x08;
    public static final int EndEach = 0x09;
    public static final int BreakEach = 0x0A;
    public static final int GotoLabel = 0x0C;
    public static final int Jump = 0x0D;
    public static final int Sleep = 0x0E;
    public static final int SetMark = 0x0F;
    public static final int Block = 0x10;
    public static final int EndSelfIfDuplicate = 0x11;
    public static final int SetUnreadFlag = 0x12;
    public static final int RepeatWhileTrue = 0x14;
    public static final int CallAndContinueIfTrue = 0x16;
    public static final int EndOtherDuplicate = 0x17;
    public static final int CallWithArgument = 0x18;

    // Routine Addresses
    public static final int ROUTINE_UPDATE_MAP = 0x08019D28;

}