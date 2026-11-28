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

    private ShaderProgram backdropShader, blitShader, bgShader;
    private FramebufferQuad screen;

    private int emptyVao, paletteTexture, vramTexture;
    private ByteBuffer vramUpload;

    private boolean printed = false;

    private boolean warnedBg = false;

    public PPURenderer() {
        backdropShader = new ShaderProgram("shaders/gba/gba_backdrop");
        blitShader = new ShaderProgram("shaders/gba/gba_blit");

        Framebuffer frame = new Framebuffer(SCREEN_WIDTH, SCREEN_HEIGHT, GL_NEAREST, GL_NEAREST, GL_RGBA8, false);
        screen = new FramebufferQuad(frame);

        emptyVao = glGenVertexArrays();

        bgShader = new ShaderProgram("shaders/gba/gba_bg");
        bgShader.createUniform("palette");
        bgShader.createUniform("vram");
        bgShader.createUniform("tileBase");
        bgShader.createUniform("mapBase");
        bgShader.createUniform("scroll");
        bgShader.begin();
        {
            bgShader.set("palette", 0);
            bgShader.set("vram", 1);
        }
        bgShader.end();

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

        screen.begin();
        {
            backdropShader.begin();
            {
                glBindVertexArray(emptyVao);
                glDrawArrays(GL_TRIANGLES, 0, 3);
                glBindVertexArray(0);
            }
            backdropShader.end();
        }

        drawBackground(3);

        if (!printed) {
            ByteBuffer px = MemoryUtil.memAlloc(4);

            glReadPixels(0, 0, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, px);
            Logger.debug("px[0]: " + (px.get(0) & 0xFF) + ", px[1]: " + (px.get(1) & 0xFF) + ", px[2]: " + (px.get(2) & 0xFF));

            printed = true;

            MemoryUtil.memFree(px);
        }

        screen.end();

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

    private void drawBackground(int idx) {
        if ((PPU.read(REG_DISPCNT) & (DISPCNT_BG0_ON << idx)) == 0) return;

        int cnt = PPU.read(REG_BG0CNT + idx * 2);
        boolean is8bpp = (cnt & 0x80) != 0;
        int size = cnt >> 14;

        if ((is8bpp || size != 0) && !warnedBg) {
            Logger.error("Unimplemented BG Type, BGCNT: " + cnt);
            warnedBg = true;
        }

        int tileBase = ((cnt >> 2) & 3) * 0x4000;
        int mapBase = ((cnt >> 8) & 31) * 0x800;
        int hofs = PPU.read(REG_BG0HOFS + idx * 4) & 0x1FF;
        int vofs = PPU.read(REG_BG0HOFS + idx * 4 + 2) & 0x1FF;

        bgShader.begin();
        bgShader.set("tileBase", tileBase);
        bgShader.set("mapBase", mapBase);
        bgShader.set("scroll", new Vector2i(hofs, vofs));
        glBindVertexArray(emptyVao);
        glDrawArrays(GL_TRIANGLES, 0, 3);
        glBindVertexArray(0);
        bgShader.end();
    }

    @Override
    public void onDispose() {
        backdropShader.onDispose();
        blitShader.onDispose();
        bgShader.onDispose();

        glDeleteVertexArrays(emptyVao);
        glDeleteTextures(paletteTexture);
        glDeleteTextures(vramTexture);

        if (vramUpload != null)
            MemoryUtil.memFree(vramUpload);


        screen.onDispose();
    }
}