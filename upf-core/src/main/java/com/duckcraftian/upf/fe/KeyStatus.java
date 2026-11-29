package com.duckcraftian.upf.fe;

import com.duckcraftian.upf.gba.GBAPad;

import static com.duckcraftian.upf.gba.GBAPad.KEYS_MASK;

public class KeyStatus {

    public static final int REPEAT_DELAY = 12;
    public static final int REPEAT_INTERVAL = 4;
    public static final int SOFT_RESET_MASK = 0x00F;
    public static final int RELEASE_COMBO_MASK = 0x303;
    public static final int OTHER_KEYS_MASK = 0x3F3;

    public static int repeatDelay, repeatInterval, repeatTimer;
    public static int held, previous;
    public static int pressed;
    public static int repeated;
    public static int lastPressSet;
    public static int releasedCombo;
    public static int heldPulse;
    public static int framesSinceOtherKey;
    public static int ignoreMask;

    public static void reset() {
        repeatDelay = REPEAT_DELAY;
        repeatInterval = REPEAT_INTERVAL;
        previous = 0;
        held = 0;
        pressed = 0;
        repeatTimer = 0;
        framesSinceOtherKey = 0;
        ignoreMask = 0;
    }

    public static void poll() {
        int keys = ~GBAPad.readKeyInput() & KEYS_MASK;

        if ((keys & SOFT_RESET_MASK) != SOFT_RESET_MASK)
            keys &= ~ignoreMask;

        update(keys);
    }

    public static void update(int keys) {
        previous = held;
        held = keys;
        pressed = held & ~previous;
        repeated = pressed;

        if (pressed != 0) lastPressSet = keys;

        releasedCombo = 0;
        if (held == 0) {
            if (lastPressSet != 0 && lastPressSet == (previous & RELEASE_COMBO_MASK))
                releasedCombo = previous;
        }

        if (held != 0 && held == previous) {
            repeatTimer = (repeatTimer - 1) & 0xFF;

            if (repeatTimer == 0) {
                repeated = held;
                repeatTimer = repeatInterval;
            }
        } else repeatTimer = repeatDelay;

        heldPulse = (heldPulse ^ held) & held;

        if ((keys & OTHER_KEYS_MASK) != 0) framesSinceOtherKey = 0;
        else if (framesSinceOtherKey < 0xFFFF) framesSinceOtherKey += 1;
    }

}