<div align="center">

# IrisRenderFix (fork [Solid Self](https://www.curseforge.com/minecraft/mc-mods/solid-self))

**Based on [Solid Self](https://github.com/Cloakyi/solid-self) by [Cloaki](https://cloaki.de), MIT License.**

**Fixed rendering for piglins, players and other stuff in 26.3+ (Iris Vulkan/OpenGL). \*Support for SEUS PTGI HRR 2.1 REFORGED**

</div>

<br>

## Issue

From 26.x some rendering stuff rendered with [Iris](https://modrinth.com/mod/iris) shaders turn partly see-through from some camera angles especially against a bright sky/PTGI. Shader effects that work on everything else like world outlines skips completely.

It happens with different shaders like sVision, SEUS PTGI HRR 2.1 REFORGED, Rethinking Voxels, etc. Upstream report: [Iris #3105](https://github.com/IrisShaders/Iris/issues/3105).

> [!NOTE]
> Partly transparent pixels in skins are shown either fully visible or fully invisible. Most skins don't have any and most shaders already show them wrong ([Iris #3135](https://github.com/IrisShaders/Iris/issues/3135)).

## Installation

1. Download [Fabric Loader](https://fabricmc.net/use/) for Minecraft 26.3+
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and this mod into your `mods` folder
3. Launch the game

## How it works

Vanilla draws some rendering stuff with the translucent render type. Iris draws translucent geometry after the shader's deferred passes so effects in those passes never see the entity or other rendering stuff.

IrisRenderFix swaps that render type for cutout the one most mobs use. This rendering stuffs are then drawn together with every other solid entity.

| File | Purpose |
|---|---|
| [`LivingEntityRendererMixin.java`](src/main/java/com/shrikerchesttree/irisrenderfix/mixin/LivingEntityRendererMixin.java) | Fix for entities |
| [`PlayerSkinRenderInfoMixin.java`](src/main/java/com/shrikerchesttree/irisrenderfix/mixin/PlayerSkinRenderInfoMixin.java) | Fix for custom player heads |
| [`RenderTypesMixin.java`](src/main/java/com/shrikerchesttree/irisrenderfix/mixin/RenderTypesMixin.java) | Fix for banners |
| [`IrisTextShaderProgramMixin.java`](src/main/java/com/shrikerchesttree/irisrenderfix/mixin/IrisTextShaderProgramMixin.java) | Fix for signs (text on it) and some particles |
| [`CampfireSmokeParticleAlphaMixin.java`](src/main/java/com/shrikerchesttree/irisrenderfix/mixin/CampfireSmokeParticleAlphaMixin.java) | Fix for smoke particle |
| [`IrisEntityShaderDitherMixin.java`](src/main/java/com/shrikerchesttree/irisrenderfix/mixin/IrisEntityShaderDitherMixin.java) | Fix for smoke particle |
| [`IrisShaderCreatorParticleDitherMixin.java`](src/main/java/com/shrikerchesttree/irisrenderfix/mixin/IrisShaderCreatorParticleDitherMixin.java) | Fix for smoke particle |
| [`ParticleAgeAccessor.java`](src/main/java/com/shrikerchesttree/irisrenderfix/mixin/ParticleAgeAccessor.java) | Fix for smoke particle |
| [`SingleQuadParticleAlphaAccessor.java`](src/main/java/com/shrikerchesttree/irisrenderfix/mixin/SingleQuadParticleAlphaAccessor.java) | Fix for smoke particle |
| [`CampfireSmokeDitherState.java`](src/main/java/com/shrikerchesttree/irisrenderfix/util/CampfireSmokeDitherState.java) | Fix for smoke particle |

## Build

Use JDK 25

And send this command below in PowerShell:

```bash
./gradlew build
```

The jar will be (if build is successed) in `*/build/libs/*.jar` (no sources!)

<br>

## CREDITS

IrisRenderFix is a fork of **[Solid Self](https://github.com/Cloakyi/solid-self)** by **[Cloaki](https://cloaki.de)**.
The code taken from Solid Self is used under the MIT License, Copyright (c) 2026 Cloakiy (Cloaki). See [LICENSE](LICENSE) and [NOTICE](NOTICE.md).

IrisRenderFix **IS NOT** made endorsed or supported by Cloaki. Please send questions and bug issues about IrisRenderFix to **ShrikerChestTree** (not to Cloaki).

<br>


<div align="center">

<sub>

[MIT License](LICENSE)

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

</sub>

</div>
