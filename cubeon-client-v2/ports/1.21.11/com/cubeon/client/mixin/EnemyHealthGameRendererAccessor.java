package com.cubeon.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.state.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface EnemyHealthGameRendererAccessor {
    @Accessor("levelRenderState") LevelRenderState cubeon$healthRenderState();
    @Accessor("screenEffectRenderer") ScreenEffectRenderer cubeon$screenEffects();
    @Invoker("bobHurt") void cubeon$healthHurt(PoseStack matrices, float tick);
    @Invoker("bobView") void cubeon$healthBob(PoseStack matrices, float tick);
}
