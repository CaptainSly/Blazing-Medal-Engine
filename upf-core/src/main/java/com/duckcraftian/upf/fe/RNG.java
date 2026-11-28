package com.duckcraftian.upf.fe;

public class RNG {

    private final int[] rnSeeds;
    private int lcgRNValue;

    public RNG() {
        rnSeeds = new int[3];
    }

    public void setLcgRNValue(int seed) {
        this.lcgRNValue = seed;
    }

    public int advanceLcgRNValue() {
        int rn = (lcgRNValue * 4 + 2);
        rn *= (lcgRNValue * 4 + 3);
        lcgRNValue = rn >>> 2;

        return lcgRNValue;
    }

    public int nextRN() {
        int rn = ((rnSeeds[1] << 11) + (rnSeeds[0] >> 5) & 0xFFFF);

        rnSeeds[2] = (rnSeeds[2] * 2) & 0xFFFF;

        if ((rnSeeds[1] & 0x8000) != 0)
            rnSeeds[2]++;

        rn ^= rnSeeds[2];

        rnSeeds[2] = rnSeeds[1];
        rnSeeds[1] = rnSeeds[0];
        rnSeeds[0] = rn;

        return rn;
    }

    public void initRN(int seed) {

        int[] initTable = {
                0xA36E,
                0x924E,
                0xB784,
                0x4F67,
                0x8092,
                0x592D,
                0x8E70,
                0xA794
        };

        int mod = seed % 7;

        rnSeeds[0] = initTable[(mod++ & 7)];
        rnSeeds[1] = initTable[(mod++ & 7)];
        rnSeeds[2] = initTable[(mod & 7)];

        if ((seed % 23) > 0)
            for (mod = seed % 23; mod != 0; mod--)
                nextRN();
    }

    public void loadRNState(int[] seeds) {
        rnSeeds[0] = seeds[0];
        rnSeeds[1] = seeds[1];
        rnSeeds[2] = seeds[2];
    }

    public void storeRNState(int[] seeds) {
        seeds[0] = rnSeeds[0];
        seeds[1] = rnSeeds[1];
        seeds[2] = rnSeeds[2];
    }

    public int nextRN100() {
        return nextRN() * 100 / 0x10000;
    }

    public int nextRNRange(int max) {
        return nextRN() * max / 0x10000;
    }

    public boolean roll1RN(int threshold) {
        return (threshold > nextRN100());
    }

    public boolean roll2RN(int threshold) {
        int average = (nextRN100() + nextRN100()) / 2;
        return (threshold > average);
    }

}