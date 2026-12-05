package com.frostglow.shader;

import java.util.List;

public final class ProgrammaticShaders {
    public static final String FULLSCREEN_VERT = """
            #version 150 core

            out vec2 vUv;

            void main() {
                vec2 pos = vec2((gl_VertexID == 1) ? 3.0 : -1.0, (gl_VertexID == 2) ? 3.0 : -1.0);
                vUv = pos * 0.5 + 0.5;
                gl_Position = vec4(pos, 0.0, 1.0);
            }
            """;

    public static final String BLOOM_PREFILTER_FRAG = """
            #version 150 core

            in vec2 vUv;
            out vec4 fragColor;

            uniform sampler2D uSceneColor;
            uniform vec2 uTexelSize;
            uniform float uThreshold;
            uniform float uKnee;
            uniform float uWarmBias;

            vec3 toLinear(vec3 srgb) {
                return pow(max(srgb, vec3(0.0)), vec3(2.2));
            }

            float computeWeight(vec3 linCol) {
                float lum = dot(linCol, vec3(0.2126, 0.7152, 0.0722));
                return 1.0 / (1.0 + lum);
            }

            vec3 extractHighlight(vec3 linCol) {
                float lum = dot(linCol, vec3(0.2126, 0.7152, 0.0722));
                float warmScore = max(0.0, (linCol.r * 1.15 + linCol.g * 0.65) - linCol.b * 0.70);
                float neutralSuppression = max(0.0, 1.0 - max(0.0, lum - warmScore) * 0.45);
                float energy = lum * (0.48 + 0.52 * neutralSuppression) + warmScore * uWarmBias;

                float knee = max(uKnee, 0.001);
                float soft = energy - uThreshold + knee;
                soft = clamp(soft, 0.0, 2.0 * knee);
                soft = (soft * soft) / (4.0 * knee + 0.00001);

                float contrib = max(soft, energy - uThreshold) / max(energy, 0.0001);
                return linCol * clamp(contrib, 0.0, 2.5);
            }

            void main() {
                vec2 halfTex = uTexelSize * 0.5;
                vec3 c0 = toLinear(texture(uSceneColor, clamp(vUv, halfTex, 1.0 - halfTex)).rgb);
                vec3 c1 = toLinear(texture(uSceneColor, clamp(vUv + vec2(-uTexelSize.x, -uTexelSize.y), halfTex, 1.0 - halfTex)).rgb);
                vec3 c2 = toLinear(texture(uSceneColor, clamp(vUv + vec2( uTexelSize.x, -uTexelSize.y), halfTex, 1.0 - halfTex)).rgb);
                vec3 c3 = toLinear(texture(uSceneColor, clamp(vUv + vec2(-uTexelSize.x,  uTexelSize.y), halfTex, 1.0 - halfTex)).rgb);
                vec3 c4 = toLinear(texture(uSceneColor, clamp(vUv + vec2( uTexelSize.x,  uTexelSize.y), halfTex, 1.0 - halfTex)).rgb);

                float w0 = computeWeight(c0) * 4.0;
                float w1 = computeWeight(c1);
                float w2 = computeWeight(c2);
                float w3 = computeWeight(c3);
                float w4 = computeWeight(c4);

                vec3 e0 = extractHighlight(c0) * w0;
                vec3 e1 = extractHighlight(c1) * w1;
                vec3 e2 = extractHighlight(c2) * w2;
                vec3 e3 = extractHighlight(c3) * w3;
                vec3 e4 = extractHighlight(c4) * w4;

                vec3 result = (e0 + e1 + e2 + e3 + e4) / max(w0 + w1 + w2 + w3 + w4, 0.0001);
                fragColor = vec4(result, 1.0);
            }
            """;

    public static final String KAWASE_DOWN_FRAG = """
            #version 150 core

            in vec2 vUv;
            out vec4 fragColor;

            uniform sampler2D uSourceTex;
            uniform vec2 uTexelSize;
            uniform float uOffset;

            vec3 sampleClamped(vec2 offset) {
                vec2 halfTex = uTexelSize * 0.5;
                vec2 uv = clamp(vUv + offset, halfTex, 1.0 - halfTex);
                return texture(uSourceTex, uv).rgb;
            }

            void main() {
                vec2 delta = uTexelSize * (0.5 + uOffset);
                vec3 sum = sampleClamped(vec2(0.0, 0.0)) * 4.0;
                sum += sampleClamped(vec2(-delta.x, -delta.y));
                sum += sampleClamped(vec2( delta.x, -delta.y));
                sum += sampleClamped(vec2(-delta.x,  delta.y));
                sum += sampleClamped(vec2( delta.x,  delta.y));
                fragColor = vec4(sum * 0.125, 1.0);
            }
            """;

    public static final String KAWASE_UP_FRAG = """
            #version 150 core

            in vec2 vUv;
            out vec4 fragColor;

            uniform sampler2D uPrevMip;
            uniform sampler2D uHigherMip;
            uniform vec2 uTexelSize;
            uniform float uOffset;
            uniform float uBlendWeight;

            vec3 samplePrev(vec2 offset) {
                vec2 halfTex = uTexelSize * 0.5;
                vec2 uv = clamp(vUv + offset, halfTex, 1.0 - halfTex);
                return texture(uPrevMip, uv).rgb;
            }

            void main() {
                vec2 d = uTexelSize * uOffset;
                vec3 sum = vec3(0.0);
                sum += samplePrev(vec2(-d.x * 2.0,  0.0));
                sum += samplePrev(vec2( d.x * 2.0,  0.0));
                sum += samplePrev(vec2( 0.0, -d.y * 2.0));
                sum += samplePrev(vec2( 0.0,  d.y * 2.0));
                sum += samplePrev(vec2(-d.x, -d.y)) * 2.0;
                sum += samplePrev(vec2( d.x, -d.y)) * 2.0;
                sum += samplePrev(vec2(-d.x,  d.y)) * 2.0;
                sum += samplePrev(vec2( d.x,  d.y)) * 2.0;

                vec3 blurred = sum / 12.0;
                vec3 higher = texture(uHigherMip, vUv).rgb;
                fragColor = vec4(blurred + higher * uBlendWeight, 1.0);
            }
            """;

    public static final String COMPOSITE_FRAG = """
            #version 150 core

            in vec2 vUv;
            out vec4 fragColor;

            uniform sampler2D uSceneColor;
            uniform sampler2D uSceneDepth;
            uniform sampler2D uBloomTex;

            uniform mat4 uInvViewProj;
            uniform vec3 uCameraPos;
            uniform vec2 uResolution;
            uniform float uTime;

            uniform float uSunElevation;
            uniform float uNightFactor;
            uniform float uIsOverworld;
            uniform float uInFluid;
            uniform float uInPowderSnow;
            uniform float uSuppressed;

            uniform float uAuroraStrength;
            uniform float uHighDetailAurora;
            uniform float uStormIntensity;
            uniform float uMistIntensity;
            uniform float uMistBaseY;
            uniform vec2 uWindDir;
            uniform float uShelterFactor;
            uniform float uBloomIntensity;
            uniform float uGradingIntensity;
            uniform float uChill;
            uniform float uCozy;
            uniform float uFrostIntensity;
            uniform float uSparkleIntensity;

            uniform int uLightCount;
            uniform float uWarmLightIntensity;
            uniform vec4 uLightPosRadius[12];
            uniform vec4 uLightColor[12];

            float hash12(vec2 p) {
                vec3 p3 = fract(vec3(p.xyx) * 0.1031);
                p3 += dot(p3, p3.yzx + 33.33);
                return fract((p3.x + p3.y) * p3.z);
            }

            vec2 hash22(vec2 p) {
                vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
                p3 += dot(p3, p3.yzx + 33.33);
                return fract((p3.xx + p3.yz) * p3.zy);
            }

            float hash13(vec3 p3) {
                p3 = fract(p3 * 0.1031);
                p3 += dot(p3, p3.zyx + 31.32);
                return fract((p3.x + p3.y) * p3.z);
            }

            float valueNoise(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                vec2 u = f * f * (3.0 - 2.0 * f);
                float a = hash12(i);
                float b = hash12(i + vec2(1.0, 0.0));
                float c = hash12(i + vec2(0.0, 1.0));
                float d = hash12(i + vec2(1.0, 1.0));
                return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
            }

            float fbm2(vec2 p) {
                float sum = 0.0;
                float amp = 0.5;
                for (int i = 0; i < 3; i++) {
                    sum += amp * valueNoise(p);
                    p = p * 2.03 + vec2(17.1, 31.7);
                    amp *= 0.5;
                }
                return sum;
            }

            float voronoiEdge(vec2 p) {
                vec2 n = floor(p);
                vec2 f = fract(p);
                float minDist1 = 8.0;
                float minDist2 = 8.0;
                for (int j = -1; j <= 1; j++) {
                    for (int i = -1; i <= 1; i++) {
                        vec2 g = vec2(float(i), float(j));
                        vec2 o = hash22(n + g);
                        vec2 r = g + o - f;
                        float d = dot(r, r);
                        if (d < minDist1) {
                            minDist2 = minDist1;
                            minDist1 = d;
                        } else if (d < minDist2) {
                            minDist2 = d;
                        }
                    }
                }
                return clamp(sqrt(minDist2) - sqrt(minDist1), 0.0, 1.0);
            }

            vec3 computeAurora(vec3 rayDir, float sceneLum) {
                if (uAuroraStrength <= 0.005 || rayDir.y <= 0.02) {
                    return vec3(0.0);
                }
                float horizonFade = smoothstep(0.03, 0.24, rayDir.y);
                float zenithFade = smoothstep(0.98, 0.52, rayDir.y);
                float planeT = 1.0 / max(rayDir.y + 0.08, 0.09);
                vec2 skyP = rayDir.xz * planeT;

                float t = uTime * 0.14;
                vec2 drift = uWindDir * (uTime * 0.035);

                float warp1 = fbm2(skyP * 0.75 + drift + vec2(t * 0.45, -t * 0.25));
                float bandCoord1 = skyP.x * 1.45 + skyP.y * 0.65 + warp1 * 2.4 + sin(skyP.y * 1.3 + t) * 0.45;
                float curtain1 = exp(-pow(sin(bandCoord1) * 2.4, 2.0));

                float rays1 = 0.78 + 0.22 * sin(skyP.x * 11.0 + skyP.y * 5.0 + warp1 * 6.0 + uTime * 0.55);
                float arcHeight = smoothstep(0.04, 0.28, rayDir.y) * smoothstep(0.86, 0.24, rayDir.y);
                float intensity1 = curtain1 * rays1 * arcHeight;

                vec3 colEmerald = vec3(0.11, 0.92, 0.56);
                vec3 colCyan = vec3(0.10, 0.68, 0.90);
                vec3 colViolet = vec3(0.46, 0.20, 0.82);

                float upperBlend = smoothstep(0.16, 0.55, rayDir.y);
                vec3 ribbonColor = mix(colEmerald, mix(colCyan, colViolet, upperBlend), upperBlend * 0.85);
                vec3 aurora = ribbonColor * intensity1;

                if (uHighDetailAurora > 0.5) {
                    float warp2 = valueNoise(skyP * 1.4 - drift * 1.2 + vec2(-t * 0.35, t * 0.4));
                    float bandCoord2 = skyP.y * 1.65 - skyP.x * 0.85 + warp2 * 2.1 + 1.1;
                    float curtain2 = exp(-pow(sin(bandCoord2) * 2.6, 2.0));
                    vec3 secondColor = mix(vec3(0.16, 0.86, 0.78), colViolet, smoothstep(0.14, 0.50, rayDir.y));
                    aurora += secondColor * curtain2 * arcHeight * 0.55;
                }

                float cloudOcclusion = 1.0 - smoothstep(0.20, 0.68, sceneLum) * 0.78;
                return aurora * (horizonFade * zenithFade * uAuroraStrength * cloudOcclusion * 0.62);
            }

            vec3 acesSoft(vec3 x) {
                const float a = 2.51;
                const float b = 0.03;
                const float c = 2.43;
                const float d = 0.59;
                const float e = 0.14;
                return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
            }

            void main() {
                float depth = texture(uSceneDepth, vUv).r;
                bool isSky = depth >= 0.99985;

                vec4 ndc = vec4(vUv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
                vec4 relClip = uInvViewProj * ndc;
                float invW = (abs(relClip.w) > 0.00001) ? (1.0 / relClip.w) : 1.0;
                vec3 relWorld = relClip.xyz * invW;
                float dist = length(relWorld);
                vec3 rayDir = relWorld / max(dist, 0.0001);
                float worldY = uCameraPos.y + relWorld.y;

                // Procedural crystalline frost edge calculation + tiny border UV refraction
                float frostMask = 0.0;
                vec2 sampleUv = vUv;
                float effectiveChill = max(uChill, uInPowderSnow * 0.92);
                if (uFrostIntensity > 0.005 && effectiveChill > 0.04 && uSuppressed < 0.5) {
                    float cozyMelt = 1.0 - uCozy * 0.68;
                    float frostDrive = clamp((effectiveChill - 0.04) * 1.08, 0.0, 1.0) * cozyMelt * uFrostIntensity;
                    float aspect = max(uResolution.x / max(uResolution.y, 1.0), 0.5);
                    vec2 centered = (vUv - 0.5) * vec2(aspect, 1.0);
                    float edgeDist = length(centered / vec2(aspect * 0.5, 0.5));
                    float borderMask = smoothstep(0.60 - frostDrive * 0.24, 1.08, edgeDist);
                    if (borderMask > 0.001) {
                        vec2 iceUv = vUv * vec2(aspect * 10.5, 10.5);
                        float crystalEdge = 1.0 - smoothstep(0.02, 0.22, voronoiEdge(iceUv));
                        float iceDetail = valueNoise(iceUv * 2.4 + 4.2);
                        frostMask = clamp(borderMask * frostDrive * (0.45 + 0.55 * max(crystalEdge, iceDetail * 0.65)), 0.0, 0.92);

                        vec2 radialDir = normalize(vUv - 0.5 + vec2(0.0001));
                        vec2 crystalJitter = vec2(iceDetail - 0.5, crystalEdge - 0.5);
                        vec2 refractDelta = (radialDir * 0.0022 + crystalJitter * 0.0018) * frostMask;
                        sampleUv = clamp(vUv + refractDelta, vec2(0.001), vec2(0.999));
                    }
                }

                vec3 sceneSrgb = texture(uSceneColor, sampleUv).rgb;
                vec3 color = pow(max(sceneSrgb, vec3(0.0)), vec3(2.2));
                float baseLum = dot(color, vec3(0.2126, 0.7152, 0.0722));

                // 1. Sky Aurora Borealis (depth >= 0.99985)
                if (isSky && uIsOverworld > 0.5 && uInFluid < 0.5 && uSuppressed < 0.5) {
                    color += computeAurora(rayDir, baseLum);
                }

                // 2. Depth-Aware 3D Dynamic Warm Lights + Ray-Occluded Atmospheric Halo
                if (uWarmLightIntensity > 0.005 && uLightCount > 0 && uSuppressed < 0.5) {
                    vec3 surfaceBounce = vec3(0.0);
                    vec3 airHalo = vec3(0.0);
                    for (int i = 0; i < 12; i++) {
                        if (i >= uLightCount) {
                            break;
                        }
                        vec3 lightPos = uLightPosRadius[i].xyz;
                        float lightRad = max(uLightPosRadius[i].w, 1.0);
                        vec3 lightCol = uLightColor[i].rgb;
                        float lightStr = uLightColor[i].a * uWarmLightIntensity;

                        vec3 dVec = relWorld - lightPos;
                        float dSurfSq = dot(dVec, dVec);
                        if (!isSky && dSurfSq < lightRad * lightRad) {
                            float dSurf = sqrt(dSurfSq);
                            float att = pow(clamp(1.0 - dSurf / lightRad, 0.0, 1.0), 1.9);
                            float warmSpread = att * lightStr * mix(0.24, 0.34, clamp(uNightFactor + uShelterFactor * 0.35, 0.0, 1.0));
                            surfaceBounce += lightCol * warmSpread * (0.28 + color * 0.95);
                        }

                        float lightRayProj = dot(lightPos, rayDir);
                        float maxHaloRad = lightRad * 1.35;
                        float lightDistSq = dot(lightPos, lightPos);
                        if (lightRayProj > 0.0 && lightDistSq < maxHaloRad * maxHaloRad && (isSky || lightRayProj <= dist + 0.35)) {
                            float lightDist = sqrt(lightDistSq);
                            float tClamped = min(lightRayProj, isSky ? (lightDist + 1.0) : dist);
                            float rayDist = length(rayDir * tClamped - lightPos);
                            float halo = exp(-rayDist * 1.45) * clamp(1.0 - lightDist / maxHaloRad, 0.0, 1.0);
                            airHalo += lightCol * (halo * lightStr * (0.08 + 0.06 * uMistIntensity));
                        }
                    }
                    color += surfaceBounce + airHalo;
                }

                // 3. World-Locked Micro Snow Sparkle
                if (!isSky && uSparkleIntensity > 0.005 && uInFluid < 0.5 && uSuppressed < 0.5 && dist < 28.0) {
                    float maxCh = max(color.r, max(color.g, color.b));
                    float minCh = min(color.r, min(color.g, color.b));
                    float chroma = maxCh - minCh;
                    float snowLikeness = smoothstep(0.32, 0.72, baseLum) * (1.0 - smoothstep(0.04, 0.22, chroma));
                    if (snowLikeness > 0.02) {
                        vec3 sparkleCoord = (relWorld + mod(uCameraPos, 64.0)) * 7.5;
                        vec3 cell = floor(sparkleCoord);
                        float h = hash13(cell);
                        if (h > 0.968) {
                            vec3 glintDir = normalize(vec3(
                                    hash13(cell + vec3(1.7, 0.0, 0.0)) - 0.5,
                                    0.45 + hash13(cell + vec3(0.0, 2.3, 0.0)) * 0.55,
                                    hash13(cell + vec3(0.0, 0.0, 3.1)) - 0.5));
                            float viewAlign = pow(max(0.0, abs(dot(rayDir, glintDir))), 12.0);
                            float pulse = 0.55 + 0.45 * sin(uTime * 3.8 + h * 120.0);
                            float distFade = smoothstep(28.0, 4.0, dist);
                            color += vec3(0.86, 0.95, 1.0) * (viewAlign * pulse * snowLikeness * distFade * uSparkleIntensity * 0.90);
                        }
                    }
                }

                // 4. Depth-Aware Volumetric Winter Mist & Wind Snow Veil
                if (uMistIntensity > 0.005 && uIsOverworld > 0.5 && uInFluid < 0.5 && uSuppressed < 0.5) {
                    float effectiveDist = isSky ? 120.0 : dist;
                    float outdoorVis = 1.0 - uShelterFactor * 0.80;
                    float valleyWeight = mix(1.0, smoothstep(uMistBaseY + 24.0, uMistBaseY - 12.0, worldY), isSky ? 0.25 : 0.85);
                    float distFog = 1.0 - exp(-effectiveDist * (0.0042 + uStormIntensity * 0.0155));

                    float stormMod = 0.88;
                    if (uStormIntensity > 0.01) {
                        vec2 windScroll = uWindDir * (uTime * (0.45 + uStormIntensity * 1.4));
                        float veilNoise = fbm2(rayDir.xz * 4.2 + vec2(rayDir.y * 2.5, 0.0) + windScroll);
                        stormMod = mix(0.88, 0.65 + veilNoise * 0.70, uStormIntensity);
                    }

                    float skyClamp = isSky ? (0.38 * smoothstep(0.45, -0.05, rayDir.y)) : 1.0;
                    float mistAlpha = clamp(distFog * (0.28 + 0.72 * valleyWeight) * stormMod * outdoorVis * uMistIntensity * skyClamp, 0.0, 0.72);

                    vec3 dayMist = vec3(0.70, 0.82, 0.94);
                    vec3 duskMist = vec3(0.56, 0.50, 0.66);
                    vec3 nightMist = vec3(0.08, 0.14, 0.24);
                    float duskFactor = smoothstep(0.32, 0.0, abs(uSunElevation)) * (1.0 - uNightFactor * 0.5);
                    vec3 mistCol = mix(dayMist, nightMist, uNightFactor);
                    mistCol = mix(mistCol, duskMist, duskFactor * 0.65);
                    mistCol = mix(mistCol, vec3(0.84, 0.90, 0.96), uStormIntensity * (1.0 - uNightFactor * 0.75) * 0.65);

                    color = mix(color, mistCol, mistAlpha);
                }

                // 5. Kawase Bloom Addition
                if (uBloomIntensity > 0.001 && uSuppressed < 0.5) {
                    vec3 bloom = texture(uBloomTex, sampleUv).rgb;
                    color += bloom * (uBloomIntensity * (0.85 + 0.35 * uCozy));
                }

                // 6. Cold <-> Cozy Color Grading & Soft Filmic Tonemap
                if (uGradingIntensity > 0.001 && uSuppressed < 0.5) {
                    float coldAmt = clamp(max(uChill, uStormIntensity * 0.75) * 0.65 + uNightFactor * 0.25, 0.0, 1.0);
                    float cozyAmt = clamp(uCozy, 0.0, 1.0);

                    vec3 coldTint = mix(vec3(1.0), vec3(0.89, 0.96, 1.07), coldAmt * uGradingIntensity);
                    vec3 cozyTint = mix(vec3(1.0), vec3(1.13, 1.01, 0.83), cozyAmt * uGradingIntensity);
                    vec3 shadowLift = vec3(0.006, 0.011, 0.022) * (coldAmt * 0.6 + 0.4 * (1.0 - uNightFactor)) * uGradingIntensity;

                    vec3 graded = color * coldTint * cozyTint + shadowLift * (1.0 - smoothstep(0.0, 0.35, baseLum));
                    vec3 filmic = acesSoft(graded);
                    color = mix(graded, filmic, 0.36 * uGradingIntensity);
                }

                // 7. Procedural Crystalline Frost Border Overlay
                if (frostMask > 0.001) {
                    vec3 frostTint = mix(vec3(0.62, 0.84, 0.98), vec3(0.82, 0.94, 1.00), clamp(1.0 - uNightFactor * 0.5, 0.0, 1.0));
                    color = mix(color, frostTint, frostMask * 0.42);
                }

                vec3 outSrgb = pow(max(color, vec3(0.0)), vec3(1.0 / 2.2));
                fragColor = vec4(clamp(outSrgb, 0.0, 1.0), 1.0);
            }
            """;

    public record ShaderPair(String name, String vertexSource, String fragmentSource) {
    }

    private ProgrammaticShaders() {
    }

    public static List<ShaderPair> allPairs() {
        return List.of(
                new ShaderPair("bloom_prefilter", FULLSCREEN_VERT, BLOOM_PREFILTER_FRAG),
                new ShaderPair("kawase_down", FULLSCREEN_VERT, KAWASE_DOWN_FRAG),
                new ShaderPair("kawase_up", FULLSCREEN_VERT, KAWASE_UP_FRAG),
                new ShaderPair("composite", FULLSCREEN_VERT, COMPOSITE_FRAG)
        );
    }
}
