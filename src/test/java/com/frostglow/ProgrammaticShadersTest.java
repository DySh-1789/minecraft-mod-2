package com.frostglow;

import com.frostglow.shader.ProgrammaticShaders;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgrammaticShadersTest {
    private static final List<String> LEGACY_TOKENS = List.of(
            "texture2D", "gl_FragColor", "varying", "attribute"
    );

    private static final List<String> REQUIRED_COMPOSITE_UNIFORMS = List.of(
            "uSceneColor", "uSceneDepth", "uBloomTex",
            "uInvViewProj", "uCameraPos", "uResolution", "uTime",
            "uSunElevation", "uNightFactor", "uIsOverworld", "uInFluid", "uInPowderSnow", "uSuppressed",
            "uAuroraStrength", "uHighDetailAurora", "uStormIntensity", "uMistIntensity", "uMistBaseY",
            "uWindDir", "uShelterFactor", "uBloomIntensity", "uGradingIntensity",
            "uChill", "uCozy", "uFrostIntensity", "uSparkleIntensity",
            "uLightCount", "uWarmLightIntensity", "uLightPosRadius", "uLightColor"
    );

    @Test
    void allShaderPairsMeetGlsl150CoreInvariants() {
        List<ProgrammaticShaders.ShaderPair> pairs = ProgrammaticShaders.allPairs();
        assertEquals(4, pairs.size());

        for (ProgrammaticShaders.ShaderPair pair : pairs) {
            validateShader(pair.name() + ".vert", pair.vertexSource());
            validateShader(pair.name() + ".frag", pair.fragmentSource());
        }
    }

    @Test
    void compositeAndBloomUniformsMatchPipelineContract() {
        assertUniformDeclared(ProgrammaticShaders.BLOOM_PREFILTER_FRAG, "uSceneColor");
        assertUniformDeclared(ProgrammaticShaders.BLOOM_PREFILTER_FRAG, "uTexelSize");
        assertUniformDeclared(ProgrammaticShaders.BLOOM_PREFILTER_FRAG, "uThreshold");
        assertUniformDeclared(ProgrammaticShaders.BLOOM_PREFILTER_FRAG, "uKnee");
        assertUniformDeclared(ProgrammaticShaders.BLOOM_PREFILTER_FRAG, "uWarmBias");

        assertUniformDeclared(ProgrammaticShaders.KAWASE_DOWN_FRAG, "uSourceTex");
        assertUniformDeclared(ProgrammaticShaders.KAWASE_DOWN_FRAG, "uTexelSize");
        assertUniformDeclared(ProgrammaticShaders.KAWASE_DOWN_FRAG, "uOffset");

        assertUniformDeclared(ProgrammaticShaders.KAWASE_UP_FRAG, "uPrevMip");
        assertUniformDeclared(ProgrammaticShaders.KAWASE_UP_FRAG, "uHigherMip");
        assertUniformDeclared(ProgrammaticShaders.KAWASE_UP_FRAG, "uTexelSize");
        assertUniformDeclared(ProgrammaticShaders.KAWASE_UP_FRAG, "uOffset");
        assertUniformDeclared(ProgrammaticShaders.KAWASE_UP_FRAG, "uBlendWeight");

        for (String uniform : REQUIRED_COMPOSITE_UNIFORMS) {
            assertUniformDeclared(ProgrammaticShaders.COMPOSITE_FRAG, uniform);
        }
    }

    @Test
    void compositeShaderIncludesGpuEarlyOutGuards() {
        assertTrue(ProgrammaticShaders.COMPOSITE_FRAG.contains("if (borderMask > 0.001)"),
                "Frost Voronoi must be gated on borderMask > 0.001");
        assertTrue(ProgrammaticShaders.COMPOSITE_FRAG.contains("if (uStormIntensity > 0.01)"),
                "Mist noise must be gated on uStormIntensity > 0.01");
        assertTrue(ProgrammaticShaders.COMPOSITE_FRAG.contains("dSurfSq < lightRad * lightRad"),
                "Point light bounce must early-out on squared distance");
    }

    private static void assertUniformDeclared(String source, String uniformName) {
        Pattern p = Pattern.compile("uniform\\s+\\w+\\s+" + Pattern.quote(uniformName) + "(\\[\\d+])?\\s*;");
        Matcher m = p.matcher(source);
        assertTrue(m.find(), "Expected uniform '" + uniformName + "' to be declared in shader");
    }

    private static void validateShader(String label, String source) {
        assertTrue(source.stripLeading().startsWith("#version 150 core"), label + " must declare #version 150 core");
        assertTrue(source.contains("void main()"), label + " must declare void main()");

        String codeOnly = stripComments(source);
        for (String legacy : LEGACY_TOKENS) {
            assertFalse(Pattern.compile("\\b" + Pattern.quote(legacy) + "\\b").matcher(codeOnly).find(),
                    label + " must not contain legacy GLSL token '" + legacy + "'");
        }

        int braces = 0;
        int parens = 0;
        for (int i = 0; i < codeOnly.length(); i++) {
            char c = codeOnly.charAt(i);
            if (c == '{') braces++;
            else if (c == '}') braces--;
            else if (c == '(') parens++;
            else if (c == ')') parens--;
            assertTrue(braces >= 0, label + " has unmatched '}'");
            assertTrue(parens >= 0, label + " has unmatched ')'");
        }
        assertEquals(0, braces, label + " has unclosed '{'");
        assertEquals(0, parens, label + " has unclosed '('");
    }

    private static String stripComments(String src) {
        String noLineComments = src.replaceAll("//.*", "");
        return noLineComments.replaceAll("/\\*[\\s\\S]*?\\*/", "");
    }
}
