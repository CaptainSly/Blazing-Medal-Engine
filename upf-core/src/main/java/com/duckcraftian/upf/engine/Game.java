package com.duckcraftian.upf.engine;

import com.duckcraftian.upf.UPF;
import com.duckcraftian.upf.engine.system.EntryPoint;
import com.duckcraftian.upf.fe.FEText;
import com.duckcraftian.upf.fe.FireEmblem;
import com.duckcraftian.upf.fe.script.ScriptVM;
import com.duckcraftian.upf.fe.system.ChapterLoader;
import com.duckcraftian.upf.fe.system.FERipper;
import com.duckcraftian.upf.gba.gfx.PPURenderer;
import com.duckcraftian.upf.serialization.UPDHSerializer;
import org.tinylog.Logger;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

import static com.duckcraftian.upf.gba.GBA.PPU;
import static com.duckcraftian.upf.system.Utils.toHex;

public class Game implements EntryPoint {

    public static final float SECONDS_PER_FRAME = 280896.0f / 16777216.0f;
    public static final int MAX_CATCH_UP = 4;
    public static final int CLOCK_LIMIT = 215999999;
    public static final int CLOCK_WRAP = 213840000;

    private int tickCalls;

    private Path dataFile;
    private PPURenderer renderer;

    private int gameLock;
    private int gameClock;

    private boolean mainLoopEnded = false;
    private double accumulator;

    public Game() {
        UPF.REGISTRY_MANAGER.createNamespace(FireEmblem.NAMESPACE);
    }

    @Override
    public void init() {

        dataFile = UPF.getEngineFolder("data").resolve("sacred.udh");
        if (!Files.exists(dataFile)) {
            FERipper ripper = null;
            try {
                ripper = new FERipper();
                ripper.rip(dataFile);
            } catch (IOException | URISyntaxException | NoSuchAlgorithmException e) {
                throw new RuntimeException(e);
            } finally {
                if (ripper != null) ripper.onDispose();
            }
        }

        try {
            byte[] bank = UPDHSerializer.getStreamedData(dataFile, "text/messages");
            List<byte[]> messages = FEText.splitMessages(bank);
            MessageDigest digest = MessageDigest.getInstance("SHA-1");

            digest.update(bank);
            Logger.debug("Bank | Length: " + bank.length + ", " + toHex(digest.digest()));
            Logger.debug("Count: " + messages.size());
            Logger.debug("MSG 1: " + toHex(messages.get(1)));

        } catch (IOException | NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }

        renderer = new PPURenderer();
        try {
            ScriptVM.init();
            ChapterLoader.loadChapter(dataFile, 0);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void update(float delta) {
        tickCalls += 1;
        accumulator += delta;

        double limit = SECONDS_PER_FRAME * MAX_CATCH_UP;
        if (accumulator > limit) accumulator = limit;

        while (accumulator >= SECONDS_PER_FRAME) {
            tick();
            accumulator -= SECONDS_PER_FRAME;
        }


    }

    private void tick() {

        onMain();
        onVBlank();
        PPU.runFrame();

        if (gameClock % 600 == 0) Logger.debug("GameClock: " + gameClock + ", Tick Calls: " + tickCalls + ", System time: " + System.nanoTime());
    }

    private void onMain() {
        ScriptVM.runTree(1);

        if (gameLock == 0) {
            ScriptVM.runTree(2);
        }

        ScriptVM.runTree(3);
        ScriptVM.runTree(5);

        ScriptVM.runTree(4);

        mainLoopEnded = true;
    }

    private void onVBlank() {
        incrementGameClock();

        ScriptVM.runTree(0);

        if (mainLoopEnded) {
            mainLoopEnded = false;
        }
    }

    private void incrementGameClock() {
        gameClock += 1;

        if (gameClock > CLOCK_LIMIT) gameClock = CLOCK_WRAP;
    }

    @Override
    public void render() {
        renderer.onRender();
    }

    @Override
    public void resize(int width, int height) {
    }

    @Override
    public void onDispose() {
        renderer.onDispose();
    }

}