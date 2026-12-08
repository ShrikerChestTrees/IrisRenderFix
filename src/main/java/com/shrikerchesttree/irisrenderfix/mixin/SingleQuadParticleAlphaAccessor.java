package com.shrikerchesttree.irisrenderfix.mixin;

import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SingleQuadParticle.class)
public interface SingleQuadParticleAlphaAccessor {
    @Accessor("alpha")
    float irisrenderfix$getAlpha();

    @Accessor("alpha")
    void irisrenderfix$setAlpha(float alpha);
}