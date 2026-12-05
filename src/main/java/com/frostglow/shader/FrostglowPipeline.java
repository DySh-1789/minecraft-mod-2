package com.frostglow.shader;

import com.frostglow.atmosphere.AtmosphereMath;
import com.frostglow.atmosphere.AtmosphereStateCollector;
import com.frostglow.atmosphere.WarmLightScanner;
import com.frostglow.compat.IrisCompat;
import com.frostglow.config.FrostglowConfig;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public final class FrostglowPipeline {
    private static final Logger LOGGER = LoggerFactory.getLogger("FrostglowPipeline");
    private static final FrostglowPipeline INSTANCE = new FrostglowPipeline();

    private final Matrix4f invViewProj = new Matrix4f();
    private final FloatBuffer invViewProjBuf = BufferUtils.createFloatBuffer(16);
    private final FloatBuffer lightPosBuf = BufferUtils.createFloatBuffer(WarmLightScanner.MAX_LIGHTS * 4);
    private final FloatBuffer lightColorBuf = BufferUtils.createFloatBuffer(WarmLightScanner.MAX_LIGHTS * 4);

    private GlShaderProgram prefilterShader;
    private GlShaderProgram downShader;
    private GlShaderProgram upShader;
    private GlShaderProgram compositeShader;

    private int emptyVao;
    private int dummyBlackTex;

    private ColorFbo compositeFbo;
    private ColorFbo[] downFbos = new ColorFbo[0];
    private ColorFbo[] upFbos = new ColorFbo[0];

    private int cachedWidth;
    private int cachedHeight;
    private int cachedBloomLevels;
    private float cachedEffectScale = -1.0f;

    private boolean disabledDueToGlError;
    private String lastErrorMessage;

    private FrostglowPipeline() {
    }

    public static FrostglowPipeline getInstance() {
        return INSTANCE;
    }

    public boolean isDisabledDueToGlError() {
        return disabledDueToGlError;
    }

    public String getLastErrorMessage() {
        return lastErrorMessage;
    }

    public void render(WorldRenderContext ctx, AtmosphereStateCollector collector) {
        if (disabledDueToGlError || ctx == null || collector == null) {
            return;
        }
        FrostglowConfig config = FrostglowConfig.get();
        if (!config.isActive() || (config.yieldToIrisShaders && IrisCompat.isExternalShaderPackActive())) {
            reclaimFboMemoryIfAllocated();
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        RenderTarget mainTarget = mc.getMainRenderTarget();
        if (mainTarget == null || mainTarget.viewWidth <= 0 || mainTarget.viewHeight <= 0) {
            return;
        }
        if (mainTarget.getColorTextureId() <= 0 || mainTarget.getDepthTextureId() <= 0) {
            return;
        }
        if (GlStateManager.getBoundFramebuffer() != mainTarget.frameBufferId) {
            return;
        }

        boolean touchedGlState = false;
        try {
            collector.updateFrame(ctx, config);
            if (!hasAnyVisualWork(config, collector)) {
                return;
            }
            if (!AtmosphereMath.computeInvViewProj(ctx.projectionMatrix(), ctx.positionMatrix(), invViewProj)) {
                return;
            }

            touchedGlState = true;
            ensureInitialized();

            int sceneW = mainTarget.viewWidth;
            int sceneH = mainTarget.viewHeight;
            int allocatedBloomLevels = config.bloomEnabled ? config.preset.bloomLevels() : 0;
            ensureFramebuffers(sceneW, sceneH, allocatedBloomLevels, config.effectScale);

            invViewProjBuf.clear();
            invViewProj.get(invViewProjBuf);
            invViewProjBuf.limit(16);

            Vec3 camPos = ctx.camera().getPosition();

            GlStateManager._disableDepthTest();
            GlStateManager._depthMask(false);
            GlStateManager._disableBlend();
            GlStateManager._disableCull();
            GlStateManager._disableScissorTest();
            GlStateManager._colorMask(true, true, true, true);
            GlStateManager._glBindVertexArray(emptyVao);

            int bloomTexId = dummyBlackTex;
            boolean runBloom = allocatedBloomLevels > 0 && !collector.isSuppressedByEffect() && downFbos.length == allocatedBloomLevels;
            if (runBloom) {
                bloomTexId = renderBloomPyramid(mainTarget.getColorTextureId(), sceneW, sceneH, allocatedBloomLevels, config);
            }

            compositeFbo.bind();
            compositeShader.bind();

            bindTexture(0, mainTarget.getColorTextureId());
            bindTexture(1, mainTarget.getDepthTextureId());
            bindTexture(2, bloomTexId);

            compositeShader.setInt("uSceneColor", 0);
            compositeShader.setInt("uSceneDepth", 1);
            compositeShader.setInt("uBloomTex", 2);

            compositeShader.setMat4("uInvViewProj", invViewProjBuf);
            compositeShader.setVec3("uCameraPos", (float) camPos.x, (float) camPos.y, (float) camPos.z);
            compositeShader.setVec2("uResolution", (float) sceneW, (float) sceneH);
            compositeShader.setFloat("uTime", collector.getTimeSeconds());

            compositeShader.setFloat("uSunElevation", collector.getSunElevation());
            compositeShader.setFloat("uNightFactor", collector.getNightFactor());
            compositeShader.setFloat("uIsOverworld", collector.isOverworld() ? 1.0f : 0.0f);
            compositeShader.setFloat("uInFluid", collector.isInFluid() ? 1.0f : 0.0f);
            compositeShader.setFloat("uInPowderSnow", collector.isInPowderSnow() ? 1.0f : 0.0f);
            compositeShader.setFloat("uSuppressed", collector.isSuppressedByEffect() ? 1.0f : 0.0f);

            compositeShader.setFloat("uAuroraStrength", config.auroraEnabled ? collector.getAuroraFactor() * config.auroraIntensity : 0.0f);
            compositeShader.setFloat("uHighDetailAurora", config.preset.highDetailAurora() ? 1.0f : 0.0f);
            compositeShader.setFloat("uStormIntensity", collector.getStormIntensity());
            compositeShader.setFloat("uMistIntensity", config.volumetricMistEnabled ? config.mistIntensity : 0.0f);
            compositeShader.setFloat("uMistBaseY", collector.getMistBaseY());
            compositeShader.setVec2("uWindDir", collector.getWindX(), collector.getWindZ());
            compositeShader.setFloat("uShelterFactor", collector.getShelterFactor());
            compositeShader.setFloat("uBloomIntensity", runBloom ? config.bloomIntensity : 0.0f);
            compositeShader.setFloat("uGradingIntensity", config.colorGradingEnabled ? config.gradingIntensity : 0.0f);
            compositeShader.setFloat("uChill", collector.getChillFactor());
            compositeShader.setFloat("uCozy", collector.getCozyFactor());
            compositeShader.setFloat("uFrostIntensity", config.frostVignetteEnabled ? config.frostIntensity : 0.0f);

            float sparkleVal = (config.snowSparkleEnabled && config.preset.sparkleAllowed()) ? config.sparkleIntensity : 0.0f;
            compositeShader.setFloat("uSparkleIntensity", sparkleVal);

            int maxLights = config.dynamicWarmLightsEnabled ? config.preset.maxLights() : 0;
            int activeLights = maxLights > 0
                    ? collector.getLightScanner().packCameraRelative(camPos, maxLights, lightPosBuf, lightColorBuf)
                    : 0;
            compositeShader.setInt("uLightCount", activeLights);
            compositeShader.setFloat("uWarmLightIntensity", config.dynamicWarmLightsEnabled ? config.warmLightIntensity : 0.0f);
            if (activeLights > 0) {
                compositeShader.setVec4Array("uLightPosRadius", lightPosBuf);
                compositeShader.setVec4Array("uLightColor", lightColorBuf);
            }

            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);

            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, compositeFbo.getFboId());
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, mainTarget.frameBufferId);
            GlStateManager._glBlitFrameBuffer(
                    0, 0, compositeFbo.getWidth(), compositeFbo.getHeight(),
                    0, 0, sceneW, sceneH,
                    GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST
            );
        } catch (Throwable ex) {
            disabledDueToGlError = true;
            lastErrorMessage = ex.getMessage();
            LOGGER.error("Disabling Frostglow pipeline after OpenGL failure: {}", ex.toString(), ex);
            destroyResourcesOnRenderThread();
        } finally {
            if (touchedGlState) {
                restoreRenderState(mainTarget);
            }
        }
    }

    private static boolean hasAnyVisualWork(FrostglowConfig config, AtmosphereStateCollector collector) {
        if (collector.isSuppressedByEffect()) {
            return false;
        }
        boolean overworldDry = collector.isOverworld() && !collector.isInFluid();
        boolean aurora = overworldDry && config.auroraEnabled && config.auroraIntensity > 0.001f && collector.getAuroraFactor() > 0.005f;
        boolean bloom = config.bloomEnabled && config.bloomIntensity > 0.001f && config.preset.bloomLevels() > 0;
        boolean mist = overworldDry && config.volumetricMistEnabled && config.mistIntensity > 0.001f;
        boolean lights = config.dynamicWarmLightsEnabled && config.warmLightIntensity > 0.001f
                && config.preset.maxLights() > 0 && collector.getLightScanner().getLightCount() > 0;
        boolean grading = config.colorGradingEnabled && config.gradingIntensity > 0.001f;
        boolean frost = config.frostVignetteEnabled && config.frostIntensity > 0.001f
                && (collector.getChillFactor() > 0.04f || collector.isInPowderSnow());
        boolean sparkle = !collector.isInFluid() && config.snowSparkleEnabled
                && config.sparkleIntensity > 0.001f && config.preset.sparkleAllowed();
        return aurora || bloom || mist || lights || grading || frost || sparkle;
    }

    private void reclaimFboMemoryIfAllocated() {
        if (compositeFbo != null || downFbos.length > 0 || upFbos.length > 0) {
            if (RenderSystem.isOnRenderThread()) {
                destroyFramebuffers();
            }
        }
    }

    private int renderBloomPyramid(int sceneColorTexId, int sceneW, int sceneH, int levels, FrostglowConfig config) {
        ColorFbo down0 = downFbos[0];
        down0.bind();
        prefilterShader.bind();
        bindTexture(0, sceneColorTexId);
        prefilterShader.setInt("uSceneColor", 0);
        prefilterShader.setVec2("uTexelSize", 1.0f / sceneW, 1.0f / sceneH);
        prefilterShader.setFloat("uThreshold", config.bloomThreshold);
        prefilterShader.setFloat("uKnee", 0.25f);
        prefilterShader.setFloat("uWarmBias", 0.45f);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);

        downShader.bind();
        downShader.setInt("uSourceTex", 0);
        for (int i = 1; i < levels; i++) {
            ColorFbo prev = downFbos[i - 1];
            ColorFbo dst = downFbos[i];
            dst.bind();
            bindTexture(0, prev.getColorTexId());
            downShader.setVec2("uTexelSize", 1.0f / prev.getWidth(), 1.0f / prev.getHeight());
            downShader.setFloat("uOffset", 1.0f);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        }

        if (levels == 1 || upFbos.length < levels - 1) {
            return down0.getColorTexId();
        }

        upShader.bind();
        upShader.setInt("uPrevMip", 0);
        upShader.setInt("uHigherMip", 1);
        for (int i = levels - 2; i >= 0; i--) {
            ColorFbo prev = (i == levels - 2) ? downFbos[levels - 1] : upFbos[i + 1];
            ColorFbo higher = downFbos[i];
            ColorFbo dst = upFbos[i];
            dst.bind();
            bindTexture(0, prev.getColorTexId());
            bindTexture(1, higher.getColorTexId());
            upShader.setVec2("uTexelSize", 1.0f / prev.getWidth(), 1.0f / prev.getHeight());
            upShader.setFloat("uOffset", 1.0f);
            upShader.setFloat("uBlendWeight", 0.55f);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        }

        return upFbos[0].getColorTexId();
    }

    private void ensureInitialized() {
        if (emptyVao == 0) {
            emptyVao = GlStateManager._glGenVertexArrays();
        }
        if (dummyBlackTex == 0) {
            dummyBlackTex = TextureUtil.generateTextureId();
            GlStateManager._activeTexture(GL13.GL_TEXTURE0);
            GlStateManager._bindTexture(dummyBlackTex);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GlStateManager._texImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, 1, 1, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (IntBuffer) null);
            try (MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer blackPixel = stack.malloc(4);
                blackPixel.put((byte) 0).put((byte) 0).put((byte) 0).put((byte) 255).flip();
                GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, blackPixel);
            }
            GlStateManager._bindTexture(0);
        }
        if (prefilterShader == null) {
            try {
                prefilterShader = GlShaderProgram.compile("frostglow:bloom_prefilter", ProgrammaticShaders.FULLSCREEN_VERT, ProgrammaticShaders.BLOOM_PREFILTER_FRAG);
                downShader = GlShaderProgram.compile("frostglow:kawase_down", ProgrammaticShaders.FULLSCREEN_VERT, ProgrammaticShaders.KAWASE_DOWN_FRAG);
                upShader = GlShaderProgram.compile("frostglow:kawase_up", ProgrammaticShaders.FULLSCREEN_VERT, ProgrammaticShaders.KAWASE_UP_FRAG);
                compositeShader = GlShaderProgram.compile("frostglow:composite", ProgrammaticShaders.FULLSCREEN_VERT, ProgrammaticShaders.COMPOSITE_FRAG);
            } catch (RuntimeException ex) {
                destroyShaders();
                throw ex;
            }
        }
    }

    private void ensureFramebuffers(int sceneW, int sceneH, int bloomLevels, float effectScale) {
        if (compositeFbo != null
                && cachedWidth == sceneW
                && cachedHeight == sceneH
                && cachedBloomLevels == bloomLevels
                && Math.abs(cachedEffectScale - effectScale) < 0.001f) {
            return;
        }

        destroyFramebuffers();

        compositeFbo = new ColorFbo(sceneW, sceneH, false);

        if (bloomLevels > 0) {
            downFbos = new ColorFbo[bloomLevels];
            int w = Math.max(1, Math.round(sceneW * effectScale * 0.5f));
            int h = Math.max(1, Math.round(sceneH * effectScale * 0.5f));
            for (int i = 0; i < bloomLevels; i++) {
                downFbos[i] = new ColorFbo(w, h, true);
                w = Math.max(1, w >> 1);
                h = Math.max(1, h >> 1);
            }
            if (bloomLevels >= 2) {
                upFbos = new ColorFbo[bloomLevels - 1];
                for (int i = 0; i < bloomLevels - 1; i++) {
                    upFbos[i] = new ColorFbo(downFbos[i].getWidth(), downFbos[i].getHeight(), true);
                }
            }
        }

        cachedWidth = sceneW;
        cachedHeight = sceneH;
        cachedBloomLevels = bloomLevels;
        cachedEffectScale = effectScale;
    }

    private static void bindTexture(int unit, int texId) {
        GlStateManager._activeTexture(GL13.GL_TEXTURE0 + unit);
        GlStateManager._bindTexture(texId);
    }

    private static void restoreRenderState(RenderTarget mainTarget) {
        GlShaderProgram.unbind();
        for (int unit = 2; unit >= 0; unit--) {
            GlStateManager._activeTexture(GL13.GL_TEXTURE0 + unit);
            GlStateManager._bindTexture(0);
        }
        GlStateManager._glBindVertexArray(0);
        BufferUploader.reset();
        if (mainTarget != null) {
            mainTarget.bindWrite(true);
        }
        GlStateManager._colorMask(true, true, true, true);
        GlStateManager._depthMask(true);
        GlStateManager._enableDepthTest();
        GlStateManager._enableCull();
        GlStateManager._disableBlend();
    }

    public boolean reloadShaders() {
        if (!RenderSystem.isOnRenderThread()) {
            RenderSystem.recordRenderCall(this::reloadShadersOnRenderThread);
            return true;
        }
        return reloadShadersOnRenderThread();
    }

    private boolean reloadShadersOnRenderThread() {
        disabledDueToGlError = false;
        lastErrorMessage = null;
        destroyFramebuffers();
        destroyShaders();
        try {
            ensureInitialized();
            return true;
        } catch (Throwable ex) {
            disabledDueToGlError = true;
            lastErrorMessage = ex.getMessage();
            LOGGER.error("Frostglow shader reload failed: {}", ex.toString(), ex);
            destroyShaders();
            return false;
        }
    }

    public void invalidate() {
        if (!RenderSystem.isOnRenderThread()) {
            RenderSystem.recordRenderCall(this::destroyFramebuffers);
            return;
        }
        destroyFramebuffers();
    }

    public void destroy() {
        if (!RenderSystem.isOnRenderThread()) {
            RenderSystem.recordRenderCall(this::destroyResourcesOnRenderThread);
            return;
        }
        destroyResourcesOnRenderThread();
    }

    private void destroyResourcesOnRenderThread() {
        destroyFramebuffers();
        destroyShaders();
        if (emptyVao != 0) {
            GlStateManager._glDeleteVertexArrays(emptyVao);
            emptyVao = 0;
        }
        if (dummyBlackTex != 0) {
            GlStateManager._deleteTexture(dummyBlackTex);
            dummyBlackTex = 0;
        }
    }

    private void destroyShaders() {
        if (prefilterShader != null) {
            prefilterShader.close();
            prefilterShader = null;
        }
        if (downShader != null) {
            downShader.close();
            downShader = null;
        }
        if (upShader != null) {
            upShader.close();
            upShader = null;
        }
        if (compositeShader != null) {
            compositeShader.close();
            compositeShader = null;
        }
    }

    private void destroyFramebuffers() {
        if (compositeFbo != null) {
            compositeFbo.close();
            compositeFbo = null;
        }
        for (ColorFbo fbo : downFbos) {
            if (fbo != null) {
                fbo.close();
            }
        }
        downFbos = new ColorFbo[0];
        for (ColorFbo fbo : upFbos) {
            if (fbo != null) {
                fbo.close();
            }
        }
        upFbos = new ColorFbo[0];
        cachedWidth = 0;
        cachedHeight = 0;
        cachedBloomLevels = 0;
        cachedEffectScale = -1.0f;
    }
}
