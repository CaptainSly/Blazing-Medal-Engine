package com.duckcraftian.upf.engine;

import com.duckcraftian.upf.UPF;
import com.duckcraftian.upf.engine.system.EntryPoint;
import com.duckcraftian.upf.fe.FireEmblem;
import com.duckcraftian.upf.fe.KeyStatus;
import com.duckcraftian.upf.fe.game.MapCursor;
import com.duckcraftian.upf.fe.gfx.Backgrounds;
import com.duckcraftian.upf.fe.gfx.MapDisplay;
import com.duckcraftian.upf.fe.gfx.Sprites;
import com.duckcraftian.upf.fe.gfx.font.FEText;
import com.duckcraftian.upf.fe.gfx.font.Fonts;
import com.duckcraftian.upf.fe.gfx.font.Text;
import com.duckcraftian.upf.fe.script.ScriptVM;
import com.duckcraftian.upf.fe.system.ChapterLoader;
import com.duckcraftian.upf.fe.system.FERipper;
import com.duckcraftian.upf.fe.system.GameClock;
import com.duckcraftian.upf.gba.gfx.PPURenderer;
import org.tinylog.Logger;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

import static com.duckcraftian.upf.fe.FireEmblem.MAP_TASK_ADDRESS;
import static com.duckcraftian.upf.fe.FireEmblem.ROUTINE_UPDATE_MAP;
import static com.duckcraftian.upf.gba.GBA.PPU;
import static com.duckcraftian.upf.gba.GBA.REG_BG0CNT;
import static com.duckcraftian.upf.serialization.UPDHSerializer.getStreamedData;
import static com.duckcraftian.upf.system.Utils.toHex;

public class Game implements EntryPoint {

    public static final float SECONDS_PER_FRAME = 280896.0f / 16777216.0f;
    public static final int MAX_CATCH_UP = 4;

    private Path dataFile;
    private PPURenderer renderer;

    private int gameLock;

    private boolean mainLoopEnded = false;
    private double accumulator;
    private List<byte[]> messages;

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
            byte[] bank = getStreamedData(dataFile, "text/messages");
            messages = FEText.splitMessages(bank);
            MessageDigest digest = MessageDigest.getInstance("SHA-1");

            digest.update(bank);
            Logger.debug("Bank | Length: " + bank.length + ", " + toHex(digest.digest()));
            Logger.debug("Count: " + messages.size());
            Logger.debug("MSG 1: " + toHex(messages.get(1)));

        } catch (IOException | NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }

        KeyStatus.reset();
        KeyStatus.poll();
        renderer = new PPURenderer();
        try {
            ScriptVM.init();
            Sprites.init();
            MapCursor.load(getStreamedData(dataFile, "obj/map_cursor"), getStreamedData(dataFile, "cursor/directions"));
            startTestCursorProc();
            ChapterLoader.loadChapter(dataFile, 3);
            Fonts.load(
                    getStreamedData(dataFile, "font/color_luts"),
                    getStreamedData(dataFile, "font/palettes"),
                    getStreamedData(dataFile, "font/system"),
                    getStreamedData(dataFile, "font/talk")
            );

            PPU.write(REG_BG0CNT, 0x0C00);
            Text line = new Text();
            Fonts.initText(line, 8);
            Fonts.drawString(line, messages.get(0x212));
            Fonts.putText(line, Backgrounds.bg0Map, 2 * 32 + 2);
            Backgrounds.enableSync(1 << 0);


            startMapTask();
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private void startTestCursorProc() {
        int script = 0x02030000;
        int routine = 0x02031000;

        byte[] bytes = new byte[16];
        bytes[0] = 0x03;
        for (int i = 4; i <= 7; i++) {
            bytes[i] = (byte) (routine >> ((i - 4) * 8));
        }

        ScriptVM.addRoutine(routine, (proc, arg) -> {
            MapCursor.handlePlayerCursorMovements();
            MapCursor.put(MapCursor.displayX, MapCursor.displayY, 0);
            return 0;
        });

        ScriptVM.loadScript(script, bytes);
        ScriptVM.startRoot(script, 2);
    }

    private void startMapTask() throws IOException {
        byte[] bytes = getStreamedData(dataFile, "proc/map_task");

        ScriptVM.addRoutine(ROUTINE_UPDATE_MAP, (proc, arg) -> {
            MapDisplay.updateBmMapDisplay();
            return 0;
        });

        ScriptVM.loadScript(MAP_TASK_ADDRESS, bytes);
        ScriptVM.startRoot(MAP_TASK_ADDRESS, 4);
    }

    @Override
    public void update(float delta) {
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
    }

    private void onMain() {
        KeyStatus.poll();
        Sprites.clearSprites();

        ScriptVM.runTree(1);
        if (gameLock == 0) ScriptVM.runTree(2);

        ScriptVM.runTree(3);
        ScriptVM.runTree(5);
        Sprites.pushSpriteLayerObjects(0);

        ScriptVM.runTree(4);
        Sprites.pushSpriteLayerObjects(13);

        mainLoopEnded = true;
    }

    private void onVBlank() {
        GameClock.incrementGameClock();

        ScriptVM.runTree(0);

        if (mainLoopEnded) {
            mainLoopEnded = false;
            Backgrounds.flushOffsets();
            Backgrounds.flushBackgrounds();
            Sprites.syncHiOam();
        }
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