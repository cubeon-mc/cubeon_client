package com.cubeon.client.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(GameRenderer.class)
public interface EnemyHealthGameRendererAccessor {
 @Invoker("bobHurt") void cubeon$healthHurt(PoseStack pose,float tick);
 @Invoker("bobView") void cubeon$healthBob(PoseStack pose,float tick);
 @Accessor("itemActivationTicks") int cubeon$popTicks();
 @Accessor("itemActivationTicks") void cubeon$popTicks(int ticks);
}
