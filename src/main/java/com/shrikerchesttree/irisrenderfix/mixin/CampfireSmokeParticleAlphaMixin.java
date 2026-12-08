package com.shrikerchesttree.irisrenderfix.mixin;

import com.shrikerchesttree.irisrenderfix.util.CampfireSmokeDitherState;
import net.minecraft.client.particle.CampfireSmokeParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CampfireSmokeParticle.class)
public abstract class CampfireSmokeParticleAlphaMixin {
    private static final int IRISRENDERFIX_FADE_TICKS = 40;
    private static final float IRISRENDERFIX_ALPHA_STEP = 0.015F;
    private static final int IRISRENDERFIX_HOLE_START_TICKS = 40;
    private static final float IRISRENDERFIX_HOLE_END_RATIO = 0.60F;
    private static final float IRISRENDERFIX_FADE = 0.01F;
    private static final float IRISRENDERFIX_HOLD = 0.02F;

    @Unique
    private float irisrenderfix$originalAlpha = Float.NaN;

    @Inject(method = "getLayer", at = @At("HEAD"), cancellable = true)
    private void irisrenderfix$useOpaqueShaderLayer(
            CallbackInfoReturnable<SingleQuadParticle.Layer> cir) {
        boolean shaderPackInUse = CampfireSmokeDitherState.isShaderPackInUse();
        if (!shaderPackInUse) {
            irisrenderfix$restoreOriginalAlpha();
            return;
        }

        if (!CampfireSmokeDitherState.isFragmentPatchReady()) {
            irisrenderfix$restoreOriginalAlpha();
            return;
        }

        irisrenderfix$updateDitherAlpha(true);
        cir.setReturnValue(SingleQuadParticle.Layer.OPAQUE);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void irisrenderfix$updateFadeAfterTick(CallbackInfo ci) {
        boolean shaderPackInUse = CampfireSmokeDitherState.isShaderPackInUse();
        int age = ((ParticleAgeAccessor) (Object) this).irisrenderfix$getAge();

        if (!shaderPackInUse || !CampfireSmokeDitherState.isFragmentPatchReady()) {
            irisrenderfix$restoreOriginalAlpha();
            return;
        }

        irisrenderfix$updateDitherAlpha(true);
    }

    private void irisrenderfix$updateDitherAlpha(boolean shaderPackInUse) {
        if (!shaderPackInUse || !CampfireSmokeDitherState.isFragmentPatchReady()) {
            irisrenderfix$restoreOriginalAlpha();
            return;
        }

        SingleQuadParticleAlphaAccessor alphaAccessor =
                (SingleQuadParticleAlphaAccessor) (Object) this;
        CampfireSmokeParticle particle = (CampfireSmokeParticle) (Object) this;
        int age = ((ParticleAgeAccessor) (Object) this).irisrenderfix$getAge();
        int lifetime = particle.getLifetime();
        int fadeStartAge = lifetime - IRISRENDERFIX_FADE_TICKS;
        int fadeTicksElapsed = Math.max(0, age - fadeStartAge + 1);

        if (Float.isNaN(irisrenderfix$originalAlpha)) {
            float currentVanillaAlpha = alphaAccessor.irisrenderfix$getAlpha();
            irisrenderfix$originalAlpha = Math.min(
                    1.0F,
                    currentVanillaAlpha + IRISRENDERFIX_ALPHA_STEP * fadeTicksElapsed
            );
        }

        float coverage = irisrenderfix$ditherCoverageAtAge(age, lifetime);

        float marker = age <= IRISRENDERFIX_HOLE_START_TICKS
                ? IRISRENDERFIX_HOLD
                : IRISRENDERFIX_FADE * coverage;
        ((SingleQuadParticleAlphaAccessor) (Object) this).irisrenderfix$setAlpha(marker);
    }

    private float irisrenderfix$ditherCoverageAtAge(int age, int lifetime) {
        if (age <= IRISRENDERFIX_HOLE_START_TICKS) {
            return 1.0F;
        }

        int transitionTicks = Math.max(1, lifetime - 1 - IRISRENDERFIX_HOLE_START_TICKS);
        float progress = (float) (age - IRISRENDERFIX_HOLE_START_TICKS) / transitionTicks;
        progress = Math.max(0.0F, Math.min(1.0F, progress));

        float eased = progress * progress * (3.0F - 2.0F * progress);
        float holeRatio = IRISRENDERFIX_HOLE_END_RATIO * eased;
        return 1.0F - holeRatio;
    }

    private float irisrenderfix$vanillaAlphaAtAge(int age, int lifetime) {
        int fadeStartAge = lifetime - IRISRENDERFIX_FADE_TICKS;
        int fadeTicksElapsed = Math.max(0, age - fadeStartAge + 1);
        return Math.max(
                0.0F,
                irisrenderfix$originalAlpha - IRISRENDERFIX_ALPHA_STEP * fadeTicksElapsed
        );
    }

    private void irisrenderfix$restoreOriginalAlpha() {
        if (!Float.isNaN(irisrenderfix$originalAlpha)) {
            CampfireSmokeParticle particle = (CampfireSmokeParticle) (Object) this;
            int age = ((ParticleAgeAccessor) (Object) this).irisrenderfix$getAge();
            ((SingleQuadParticleAlphaAccessor) (Object) this)
                    .irisrenderfix$setAlpha(irisrenderfix$vanillaAlphaAtAge(age, particle.getLifetime()));
        }
    }
}