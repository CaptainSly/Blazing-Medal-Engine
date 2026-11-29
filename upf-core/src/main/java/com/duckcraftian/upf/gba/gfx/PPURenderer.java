package com.duckcraftian.upf.gba.gfx;

import com.duckcraftian.upf.UPF;
import com.duckcraftian.upf.engine.gfx.Framebuffer;
import com.duckcraftian.upf.engine.gfx.FramebufferQuad;
import com.duckcraftian.upf.engine.gfx.ShaderProgram;
import com.duckcraftian.upf.impl.IDisposable;
import org.joml.Vector2i;
import org.lwjgl.system.MemoryUtil;
import org.tinylog.Logger;

import java.nio.ByteBuffer;

import static com.duckcraftian.upf.gba.GBA.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;

public class PPURenderer implements IDisposable {

    private ShaderProgram blitShader, objShader, composeShader;
    private FramebufferQuad screen;
    private Framebuffer objLayer;

    private int emptyVao, paletteTexture, vramTexture;
    private ByteBuffer vramUpload;

    private boolean printed = false;

    private boolean warnedObj = false;
    private boolean warnedBg = false;

    public PPURenderer() {
        blitShader = new ShaderProgram("shaders/gba/gba_blit");
        objShader = new ShaderProgram("shaders/gba/gba_obj");
        composeShader = new ShaderProgram("shaders/gba/gba_compose");

        Framebuffer frame = new Framebuffer(SCREEN_WIDTH, SCREEN_HEIGHT, GL_NEAREST, GL_NEAREST, GL_RGBA8, false);
        objLayer = new Framebuffer(SCREEN_WIDTH, SCREEN_HEIGHT, GL_NEAREST, GL_NEAREST, GL_RGBA8, false);
        screen = new FramebufferQuad(frame);

        emptyVao = glGenVertexArrays();

        objShader.createUniform("palette");
        objShader.createUniform("vram");
        objShader.createUniform("spritePos");
        objShader.createUniform("spriteSize");
        objShader.createUniform("firstTile");
        objShader.createUniform("paletteBank");
        objShader.createUniform("hflip");
        objShader.createUniform("vflip");
        objShader.createUniform("map1d");
        objShader.createUniform("flags");
        objShader.begin();
        {
            objShader.set("palette", 0);
            objShader.set("vram", 1);
        }
        objShader.end();

        String[] composeUniforms = {"palette", "vram", "objLayer", "dispcnt", "bgScroll",
                "bgcnt[0]", "bgcnt[1]", "bgcnt[2]", "bgcnt[3]",
                "win0h", "win1h", "win0v", "win1v", "winin", "winout",
                "bldcnt", "bldalpha", "bldy"};
        for (String uniform : composeUniforms) composeShader.createUniform(uniform);

        composeShader.begin();
        composeShader.set("palette", 0);
        composeShader.set("vram", 1);
        composeShader.set("objLayer", 2);
        composeShader.end();

        paletteTexture = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, paletteTexture);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_R16UI, PALETTE_COLORS, 1, 0, GL_RED_INTEGER, GL_UNSIGNED_SHORT, (ByteBuffer) null);
        glBindTexture(GL_TEXTURE_2D, 0);

        vramUpload = MemoryUtil.memAlloc(VRAM_SIZE);
        vramTexture = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, vramTexture);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_R8UI, 256, VRAM_SIZE / 256, 0, GL_RED_INTEGER, GL_UNSIGNED_BYTE, (ByteBuffer) null);
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    public void onRender() {
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, paletteTexture);
        glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, PALETTE_COLORS, 1, GL_RED_INTEGER, GL_UNSIGNED_SHORT, PPU.getPaletteTable());

        vramUpload.clear();
        vramUpload.put(PPU.getVRAM()).flip();
        glActiveTexture(GL_TEXTURE1);
        glBindTexture(GL_TEXTURE_2D, vramTexture);
        glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 256, VRAM_SIZE / 256, GL_RED_INTEGER, GL_UNSIGNED_BYTE, vramUpload);

        drawObjLayer();
        compose();

        int windowWidth = UPF.WINDOW.getWindowWidth();
        int windowHeight = UPF.WINDOW.getWindowHeight();
        int scale = Math.min(windowWidth / SCREEN_WIDTH, windowHeight / SCREEN_HEIGHT);

        float width = Math.round(SCREEN_WIDTH * scale);
        float height = Math.round(SCREEN_HEIGHT * scale);
        int x = (int) ((windowWidth - width) / 2);
        int y = (int) ((windowHeight - height) / 2);

        glViewport(x, y, (int) width, (int) height);
        blitShader.begin();
        screen.draw();
        blitShader.end();

    }

    private void drawObjLayer() {
        objLayer.begin();
        glClearColor(0, 0, 0, 0);
        glClear(GL_COLOR_BUFFER_BIT);

        for (int priority = 3; priority >= 0; priority--) drawSprites(priority);

        objLayer.end();
    }

    private void drawSprites(int priority) {
        int dispcnt = PPU.read(REG_DISPCNT);
        if ((dispcnt & DISPCNT_OBJ_ON) == 0) return;

        objShader.begin();
        {
            objShader.set("map1d", (dispcnt & DISPCNT_OBJ_1D) != 0);
            glBindVertexArray(emptyVao);

            for (int i = OAM_ENTRIES - 1; i >= 0; i--) {
                int a0 = PPU.readOam(i * 4);
                int a1 = PPU.readOam(i * 4 + 1);
                int a2 = PPU.readOam(i * 4 + 2);

                boolean hidden = ((a0 >> 8) & 3) == 2;
                boolean samePriority = ((a2 >> 10) & 3) == priority;

                if (!hidden && samePriority) {
                    int shape = a0 >> 14;
                    boolean unsupported = (a0 & 0x2900) != 0 || shape == 3;

                    if (unsupported) {
                        if (!warnedObj) {
                            Logger.error("Warning! a0: " + a0);
                            warnedObj = true;
                        }
                    } else {
                        int k = shape * 4 + (a1 >> 14);
                        int x = a1 & 0x1FF;
                        if (x >= 256) x -= 512;
                        int y = a0 & 0xFF;
                        if (y >= 160) y -= 256;

                        objShader.set("spritePos", new Vector2i(x, y));
                        objShader.set("spriteSize", new Vector2i(OBJ_WIDTHS[k], OBJ_HEIGHTS[k]));
                        objShader.set("firstTile", a2 & 0x3FF);
                        objShader.set("paletteBank", a2 >> 12);
                        objShader.set("hflip", (a1 & 0x1000) != 0);
                        objShader.set("vflip", (a1 & 0x2000) != 0);

                        int flags = 8 | priority;
                        if ((a0 & 0x0400) != 0) flags |= 4;
                        objShader.set("flags", flags);

                        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
                    }
                }
            }
        }
        glBindVertexArray(0);
        objShader.end();
    }

    private void compose() {
        screen.begin();
        composeShader.begin();
        {
            glActiveTexture(GL_TEXTURE2);
            glBindTexture(GL_TEXTURE_2D, objLayer.getFramebufferTexture());

            int dispcnt = PPU.read(REG_DISPCNT);
            composeShader.set("dispcnt", dispcnt);

            Vector2i[] scrolls = new Vector2i[4];

            for (int n = 0; n < 4; n++) {
                int cnt = PPU.read(REG_BG0CNT + n * 2);
                int hofs = PPU.read(REG_BG0HOFS + n * 4);
                int vofs = PPU.read(REG_BG0HOFS + n * 4 + 2);

                boolean enabled = ((dispcnt & (DISPCNT_BG0_ON << n)) != 0);
                if (enabled && (cnt & 0xC080) != 0 && !warnedBg) {
                    Logger.error("cnt: " + cnt);
                    warnedBg = true;
                }

                composeShader.set("bgcnt[" + n + "]", cnt);
                scrolls[n] = new Vector2i(hofs, vofs);
            }

            composeShader.set("bgScroll", scrolls);

            composeShader.set("win0h", PPU.read(REG_WIN0H));
            composeShader.set("win1h", PPU.read(REG_WIN1H));
            composeShader.set("win0v", PPU.read(REG_WIN0V));
            composeShader.set("win1v", PPU.read(REG_WIN1V));
            composeShader.set("winin", PPU.read(REG_WININ));
            composeShader.set("winout", PPU.read(REG_WINOUT));
            composeShader.set("bldcnt", PPU.read(REG_BLDCNT));
            composeShader.set("bldalpha", PPU.read(REG_BLDALPHA));
            composeShader.set("bldy", PPU.read(REG_BLDY));

            glBindVertexArray(emptyVao);
            glDrawArrays(GL_TRIANGLES, 0, 3);
            glBindVertexArray(0);

        }
        composeShader.end();
        screen.end();
        glActiveTexture(GL_TEXTURE0);
    }

    @Override
    public void onDispose() {
        blitShader.onDispose();
        objShader.onDispose();
        composeShader.onDispose();

        glDeleteVertexArrays(emptyVao);
        glDeleteTextures(paletteTexture);
        glDeleteTextures(vramTexture);

        if (vramUpload != null)
            MemoryUtil.memFree(vramUpload);


        objLayer.onDispose();
        screen.onDispose();
    }
}