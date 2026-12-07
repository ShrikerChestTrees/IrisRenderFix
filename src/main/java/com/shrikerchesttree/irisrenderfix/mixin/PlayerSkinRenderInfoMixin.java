// SPDX-License-Identifier: MIT
// Based on Solid Self (https://github.com/Cloakyi/solid-self), Copyright (c) 2026 Cloaki. See LICENSE and NOTICE.md.
// Modifications Copyright (c) 2026 ShrikerChestTree

package com.shrikerchesttree.irisrenderfix.mixin;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.renderer.PlayerSkinRenderCache$RenderInfo")
public abstract class PlayerSkinRenderInfoMixin {
    @Shadow @Final private PlayerSkin playerSkin;

    @Inject(method = "renderType", at = @At("RETURN"), cancellable = true)
    private void irisrenderfix$useCutout(CallbackInfoReturnable<RenderType> cir) {
        Identifier texture = this.playerSkin.body().texturePath();
        if (cir.getReturnValue() == RenderTypes.entityTranslucent(texture)) {
            cir.setReturnValue(RenderTypes.entityCutoutZOffset(texture));
        }
    }
}
