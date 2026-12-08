package com.shrikerchesttree.irisrenderfix.mixin;

import com.shrikerchesttree.irisrenderfix.util.CampfireSmokeDitherState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.programs.ProgramSource", remap = false)
public abstract class IrisEntityShaderDitherMixin {
    @Shadow(remap = false)
    @Final
    private String name;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void irisrenderfix$resetDitherReadyOnEntitySource(CallbackInfo ci) {
        if ("particles".equals(this.name)) {
            CampfireSmokeDitherState.setFragmentPatchReady(false);
        }
    }
}