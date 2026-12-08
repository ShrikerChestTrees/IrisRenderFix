package com.shrikerchesttree.irisrenderfix.mixin;

import com.shrikerchesttree.irisrenderfix.util.CampfireSmokeDitherState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.ShaderCreator", remap = false)
public abstract class IrisShaderCreatorParticleDitherMixin {
    private static final String COVERAGE_VARYING = "irisrenderfixSmoke";
    private static final String NOISE_FUNCTION = "irisrenderfixDitherNoise";

    private static final Pattern VERSION = Pattern.compile(
            "(?m)^\\s*#version\\s+(\\d+)(?:\\s+(core|compatibility))?"
    );
    private static final Pattern MAIN_DECLARATION = Pattern.compile(
            "(?s)\\bvoid\\s+main\\s*\\([^)]*\\)\\s*\\{"
    );
    private static final Pattern OUT_VEC4 = Pattern.compile(
            "(?m)(?:layout\\s*\\([^\\n)]*\\)\\s*)?out\\s+(?:(?:lowp|mediump|highp)\\s+)?vec4\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*(?:\\[\\s*\\d+\\s*\\])?\\s*;"
    );

    @ModifyArgs(
            method = {"create", "createShadow"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/irisshaders/iris/pipeline/transform/TransformPatcher;patchVanilla(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Lnet/irisshaders/iris/gl/blending/AlphaTest;ZZZLnet/irisshaders/iris/gl/state/ShaderAttributeInputs;Lit/unimi/dsi/fastutil/objects/Object2ObjectMap;Ljava/util/Set;)Ljava/util/Map;"
            ),
            remap = false,
            require = 1
    )
    private static void irisrenderfix$patchParticleInputsBeforeIrisAst(Args args) {
        String programName = args.get(0);
        if (!"particles".equals(programName)) {
            return;
        }

        try {
            for (int stageIndex = 2; stageIndex <= 4; stageIndex++) {
                String stage = args.get(stageIndex);
                if (stage != null && !stage.isBlank()) {
                    CampfireSmokeDitherState.setFragmentPatchReady(false);
                    return;
                }
            }

            String vertexSource = args.get(1);
            String fragmentSource = args.get(5);
            if (vertexSource == null || fragmentSource == null) {
                CampfireSmokeDitherState.setFragmentPatchReady(false);
                return;
            }

            if (fragmentSource.contains(NOISE_FUNCTION) && vertexSource.contains(COVERAGE_VARYING)) {
                CampfireSmokeDitherState.setFragmentPatchReady(true);
                return;
            }

            boolean vertexCore = isCoreProfile(vertexSource);
            int vertexVersion = getGlslVersion(vertexSource);
            boolean modernVertexInterface = vertexCore || vertexVersion >= 130;
            String vertexQualifier = modernVertexInterface ? "out" : "varying";

            String vertexAlphaExpression;
            if (containsIdentifier(vertexSource, "iris_Color")) {
                vertexAlphaExpression = "iris_Color.a";
            } else if (containsIdentifier(vertexSource, "vaColor")) {
                vertexAlphaExpression = "vaColor.a";
            } else if (containsIdentifier(vertexSource, "gl_Color")) {
                vertexAlphaExpression = "gl_Color.a";
            } else {
                CampfireSmokeDitherState.setFragmentPatchReady(false);
                return;
            }

            String patchedVertex = patchVertexSource(vertexSource, vertexQualifier, vertexAlphaExpression);
            if (patchedVertex == null) {
                CampfireSmokeDitherState.setFragmentPatchReady(false);
                return;
            }

            boolean fragmentCore = isCoreProfile(fragmentSource);
            int fragmentVersion = getGlslVersion(fragmentSource);
            boolean modernFragmentInterface = fragmentCore || fragmentVersion >= 130;
            String fragmentQualifier = modernFragmentInterface ? "in" : "varying";
            String patchedFragment = patchFragmentSource(fragmentSource, fragmentQualifier);
            if (patchedFragment == null) {
                CampfireSmokeDitherState.setFragmentPatchReady(false);
                return;
            }

            args.set(1, patchedVertex);
            args.set(5, patchedFragment);
            CampfireSmokeDitherState.setFragmentPatchReady(true);
        } catch (RuntimeException | LinkageError ignored) {
            CampfireSmokeDitherState.setFragmentPatchReady(false);
        }
    }

    private static String patchVertexSource(String source, String qualifier, String alphaExpression) {
        if (source.contains(COVERAGE_VARYING)) {
            return source;
        }

        String declaration = "\n// IrisRenderFix - Particle Varying\n"
                + qualifier + " float " + COVERAGE_VARYING + ";\n";
        String withDeclaration = insertBeforeMain(source, declaration);
        if (withDeclaration == null) {
            return null;
        }

        String assignment = "\n    " + COVERAGE_VARYING + " = " + alphaExpression + ";\n";
        return insertAfterMainOpening(withDeclaration, assignment);
    }

    private static String patchFragmentSource(String source, String qualifier) {
        if (source.contains(NOISE_FUNCTION)) {
            return source;
        }

        String declaration = "\n// IrisRenderFix - Particle Varying\n"
                + qualifier + " float " + COVERAGE_VARYING + ";\n";
        String patched = insertBeforeMain(source, declaration);
        if (patched == null) {
            return null;
        }

        String outputAlpha;
        if (patched.contains("gl_FragColor")) {
            outputAlpha = "gl_FragColor.a";
        } else if (patched.contains("gl_FragData[0]")) {
            outputAlpha = "gl_FragData[0].a";
        } else {
            Matcher outputMatcher = OUT_VEC4.matcher(patched);
            if (!outputMatcher.find()) {
                return null;
            }
            outputAlpha = outputMatcher.group(1) + ".a";
        }

        patched = insertNoiseFunction(patched);
        if (patched == null) {
            return null;
        }

        String coverageBlock = "\n    // IrisRenderFix - Dither Hold\n"
                + "    if (" + COVERAGE_VARYING + " <= 0.02001) {\n"
                + "        bool irfSmokeHold = " + COVERAGE_VARYING + " > 0.015;\n"
                + "        float irfSmokeCoverage = irfSmokeHold ? 1.0 : clamp(" + COVERAGE_VARYING + " / 0.01, 0.0, 1.0);\n"
                + "        float irfSmokeOutputAlpha = " + outputAlpha + ";\n"
                + "        float irfSmokeTextureAlpha = clamp(irfSmokeOutputAlpha / max(" + COVERAGE_VARYING + ", 0.000001), 0.0, 1.0);\n"
                + "        if (irfSmokeTextureAlpha <= 0.0001) discard;\n"
                + "        if (!irfSmokeHold && irfSmokeCoverage < irisrenderfixDitherNoise(gl_FragCoord.xy)) discard;\n"
                + "        " + outputAlpha + " = 1.0;\n"
                + "    }\n";
        return insertBeforeMainClosingBrace(patched, coverageBlock);
    }

    private static boolean containsIdentifier(String source, String identifier) {
        return Pattern.compile("\\b" + Pattern.quote(identifier) + "\\b").matcher(source).find();
    }

    private static boolean isCoreProfile(String source) {
        Matcher matcher = VERSION.matcher(source);
        if (!matcher.find()) {
            return false;
        }
        String profile = matcher.group(2);
        int version = Integer.parseInt(matcher.group(1));
        return "core".equalsIgnoreCase(profile)
                || (profile == null && version >= 150);
    }

    private static int getGlslVersion(String source) {
        Matcher matcher = VERSION.matcher(source);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 120;
    }

    private static String insertBeforeMain(String source, String insertion) {
        Matcher matcher = MAIN_DECLARATION.matcher(source);
        if (!matcher.find()) {
            return null;
        }
        return source.substring(0, matcher.start()) + insertion + source.substring(matcher.start());
    }

    private static String insertAfterMainOpening(String source, String insertion) {
        Matcher matcher = MAIN_DECLARATION.matcher(source);
        if (!matcher.find()) {
            return null;
        }
        int openingBrace = source.indexOf('{', matcher.start());
        if (openingBrace < 0) {
            return null;
        }
        return source.substring(0, openingBrace + 1) + insertion + source.substring(openingBrace + 1);
    }

    private static String insertBeforeMainClosingBrace(String source, String insertion) {
        Matcher mainMatcher = MAIN_DECLARATION.matcher(source);
        if (!mainMatcher.find()) {
            return null;
        }
        int openingBrace = source.indexOf('{', mainMatcher.start());
        if (openingBrace < 0) {
            return null;
        }

        int depth = 0;
        boolean lineComment = false;
        boolean blockComment = false;
        for (int i = openingBrace; i < source.length(); i++) {
            char current = source.charAt(i);
            char next = i + 1 < source.length() ? source.charAt(i + 1) : '\0';

            if (lineComment) {
                if (current == '\n') lineComment = false;
                continue;
            }
            if (blockComment) {
                if (current == '*' && next == '/') {
                    blockComment = false;
                    i++;
                }
                continue;
            }
            if (current == '/' && next == '/') {
                lineComment = true;
                i++;
                continue;
            }
            if (current == '/' && next == '*') {
                blockComment = true;
                i++;
                continue;
            }
            if (current == '{') {
                depth++;
            } else if (current == '}') {
                depth--;
                if (depth == 0) {
                    return source.substring(0, i) + insertion + source.substring(i);
                }
            }
        }
        return null;
    }

    private static String insertNoiseFunction(String source) {
        Matcher mainMatcher = MAIN_DECLARATION.matcher(source);
        if (!mainMatcher.find()) {
            return null;
        }

        Pattern frameCounterDeclaration = Pattern.compile(
                "(?m)\\buniform\\s+(?:(?:lowp|mediump|highp)\\s+)?int\\s+frameCounter\\s*;"
        );
        String frameUniform = frameCounterDeclaration.matcher(source).find()
                ? ""
                : "\nuniform int frameCounter;\n";

        String helper = frameUniform
                + "\n// IrisRenderFix - Dither Noise\n"
                + "float irisrenderfix_noiseHash(vec2 p, float frameSeed) {\n"
                + "    vec2 q = fract(p * vec2(0.1031, 0.1030) + frameSeed * vec2(0.01771, 0.01369));\n"
                + "    q += dot(q, q.yx + 33.33);\n"
                + "    return fract((q.x + q.y) * q.x);\n"
                + "}\n"
                + "float irisrenderfixDitherNoise(vec2 pixel) {\n"
                + "    float frameValue = mod(float(frameCounter), 36.0);\n"
                + "    float pixelPhaseOffset = floor(irisrenderfix_noiseHash(floor(pixel), 91.7) * 36.0);\n"
                + "    float phase = mod(frameValue * 13.0 + pixelPhaseOffset, 36.0);\n"
                + "    vec2 subpixelOffset = vec2(mod(phase, 6.0), floor(phase / 6.0));\n"
                + "    vec2 p = floor(pixel) * 6.0 + subpixelOffset;\n"
                + "    float frameSeed = 0.0;\n"
                + "    float center = irisrenderfix_noiseHash(p, frameSeed);\n"
                + "    float rank = 0.0;\n"
                + "    for (int y = -1; y <= 1; ++y) {\n"
                + "        for (int x = -1; x <= 1; ++x) {\n"
                + "            if (x != 0 || y != 0) {\n"
                + "                vec2 offset = vec2(float(x), float(y));\n"
                + "                rank += step(center, irisrenderfix_noiseHash(p + offset, frameSeed));\n"
                + "            }\n"
                + "        }\n"
                + "    }\n"
                + "    float localRank = rank * (1.0 / 8.0);\n"
                + "    float fineDetail = irisrenderfix_noiseHash(p + vec2(17.0, 43.0), frameSeed);\n"
                + "    return clamp(mix(localRank, fineDetail, 1.0 / 9.0), 0.0, 1.0);\n"
                + "}\n\n";

        return source.substring(0, mainMatcher.start()) + helper + source.substring(mainMatcher.start());
    }
}