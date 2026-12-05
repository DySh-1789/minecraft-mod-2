package com.frostglow.shader;

import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL20;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GlShaderProgram implements AutoCloseable {
    private final String name;
    private int programId;
    private final Map<String, Integer> uniformCache = new HashMap<>();

    private GlShaderProgram(String name, int programId) {
        this.name = name;
        this.programId = programId;
    }

    public static GlShaderProgram compile(String name, String vertexSource, String fragmentSource) {
        int vertId = 0;
        int fragId = 0;
        int progId = 0;
        try {
            vertId = compileShader(name + " [vertex]", GL20.GL_VERTEX_SHADER, vertexSource);
            fragId = compileShader(name + " [fragment]", GL20.GL_FRAGMENT_SHADER, fragmentSource);

            progId = GlStateManager.glCreateProgram();
            if (progId == 0) {
                throw new IllegalStateException("glCreateProgram returned 0 for " + name);
            }
            GlStateManager.glAttachShader(progId, vertId);
            GlStateManager.glAttachShader(progId, fragId);
            GlStateManager.glLinkProgram(progId);

            if (GlStateManager.glGetProgrami(progId, GL20.GL_LINK_STATUS) == 0) {
                String log = GlStateManager.glGetProgramInfoLog(progId, 8192);
                throw new IllegalStateException("Failed to link shader program '" + name + "': " + log);
            }
            return new GlShaderProgram(name, progId);
        } catch (RuntimeException ex) {
            if (progId != 0) {
                GlStateManager.glDeleteProgram(progId);
            }
            throw ex;
        } finally {
            if (vertId != 0) {
                GlStateManager.glDeleteShader(vertId);
            }
            if (fragId != 0) {
                GlStateManager.glDeleteShader(fragId);
            }
        }
    }

    private static int compileShader(String label, int type, String source) {
        int shaderId = GlStateManager.glCreateShader(type);
        if (shaderId == 0) {
            throw new IllegalStateException("glCreateShader returned 0 for " + label);
        }
        GlStateManager.glShaderSource(shaderId, List.of(source));
        GlStateManager.glCompileShader(shaderId);
        if (GlStateManager.glGetShaderi(shaderId, GL20.GL_COMPILE_STATUS) == 0) {
            String log = GlStateManager.glGetShaderInfoLog(shaderId, 8192);
            GlStateManager.glDeleteShader(shaderId);
            throw new IllegalStateException("Failed to compile " + label + ": " + log);
        }
        return shaderId;
    }

    public String getName() {
        return name;
    }

    public boolean isValid() {
        return programId != 0;
    }

    public void bind() {
        if (programId != 0) {
            GlStateManager._glUseProgram(programId);
        }
    }

    public static void unbind() {
        GlStateManager._glUseProgram(0);
    }

    private int uniformLocation(String uniformName) {
        if (programId == 0) {
            return -1;
        }
        return uniformCache.computeIfAbsent(uniformName, key -> {
            int loc = GlStateManager._glGetUniformLocation(programId, key);
            if (loc < 0 && !key.endsWith("[0]")) {
                loc = GlStateManager._glGetUniformLocation(programId, key + "[0]");
            }
            return loc;
        });
    }

    public void setInt(String uniformName, int value) {
        int loc = uniformLocation(uniformName);
        if (loc >= 0) {
            GlStateManager._glUniform1i(loc, value);
        }
    }

    public void setFloat(String uniformName, float value) {
        int loc = uniformLocation(uniformName);
        if (loc >= 0) {
            GL20.glUniform1f(loc, value);
        }
    }

    public void setVec2(String uniformName, float x, float y) {
        int loc = uniformLocation(uniformName);
        if (loc >= 0) {
            GL20.glUniform2f(loc, x, y);
        }
    }

    public void setVec3(String uniformName, float x, float y, float z) {
        int loc = uniformLocation(uniformName);
        if (loc >= 0) {
            GL20.glUniform3f(loc, x, y, z);
        }
    }

    public void setVec4Array(String uniformName, FloatBuffer buffer) {
        int loc = uniformLocation(uniformName);
        if (loc >= 0 && buffer != null) {
            GlStateManager._glUniform4(loc, buffer);
        }
    }

    public void setMat4(String uniformName, FloatBuffer buffer) {
        int loc = uniformLocation(uniformName);
        if (loc >= 0 && buffer != null) {
            GlStateManager._glUniformMatrix4(loc, false, buffer);
        }
    }

    @Override
    public void close() {
        if (programId != 0) {
            GlStateManager.glDeleteProgram(programId);
            programId = 0;
            uniformCache.clear();
        }
    }
}
