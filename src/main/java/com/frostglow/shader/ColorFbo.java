package com.frostglow.shader;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import java.nio.IntBuffer;

public final class ColorFbo implements AutoCloseable {
    private int fboId;
    private int colorTexId;
    private int width;
    private int height;
    private boolean hdrActive;

    public ColorFbo(int width, int height, boolean preferHdr) {
        allocate(Math.max(1, width), Math.max(1, height), preferHdr);
    }

    private void allocate(int targetWidth, int targetHeight, boolean preferHdr) {
        this.width = targetWidth;
        this.height = targetHeight;

        if (preferHdr && tryCreate(targetWidth, targetHeight, GL30.GL_RGBA16F, GL30.GL_HALF_FLOAT)) {
            hdrActive = true;
            return;
        }
        if (!tryCreate(targetWidth, targetHeight, GL11.GL_RGBA8, GL11.GL_UNSIGNED_BYTE)) {
            throw new IllegalStateException("Unable to create color framebuffer (" + targetWidth + "x" + targetHeight + ")");
        }
        hdrActive = false;
    }

    private boolean tryCreate(int w, int h, int internalFormat, int type) {
        int tex = TextureUtil.generateTextureId();
        int fbo = GlStateManager.glGenFramebuffers();

        for (int i = 0; i < 8 && GL11.glGetError() != GL11.GL_NO_ERROR; i++) {
            // Drain pre-existing GL error flags before probing HDR format support
        }

        GlStateManager._activeTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0);
        GlStateManager._bindTexture(tex);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GlStateManager._texImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, w, h, 0, GL11.GL_RGBA, type, (IntBuffer) null);

        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);

        boolean glOk = GL11.glGetError() == GL11.GL_NO_ERROR;
        int status = GlStateManager.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        GlStateManager._bindTexture(0);

        if (!glOk || status != GL30.GL_FRAMEBUFFER_COMPLETE) {
            GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            GlStateManager._glDeleteFramebuffers(fbo);
            GlStateManager._deleteTexture(tex);
            return false;
        }

        this.fboId = fbo;
        this.colorTexId = tex;
        return true;
    }

    public void bind() {
        if (fboId != 0) {
            GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, fboId);
            GlStateManager._viewport(0, 0, width, height);
        }
    }

    public int getFboId() {
        return fboId;
    }

    public int getColorTexId() {
        return colorTexId;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean isHdrActive() {
        return hdrActive;
    }

    @Override
    public void close() {
        if (fboId != 0) {
            GlStateManager._glDeleteFramebuffers(fboId);
            fboId = 0;
        }
        if (colorTexId != 0) {
            GlStateManager._deleteTexture(colorTexId);
            colorTexId = 0;
        }
    }
}
