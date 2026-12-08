package com.shrikerchesttree.irisrenderfix.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Particle.class)
public interface ParticleAgeAccessor {
    @Accessor("age")
    int irisrenderfix$getAge();
}