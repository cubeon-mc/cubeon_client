package net.cubeonclient.hud.mixin.client;

import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemInHandRenderer.class)
public interface FreelookHandsMixin {
    @Accessor("mainHandHeight") void cubeonclient$setMainHandHeight(float value);
    @Accessor("oMainHandHeight") void cubeonclient$setOldMainHandHeight(float value);
    @Accessor("offHandHeight") void cubeonclient$setOffHandHeight(float value);
    @Accessor("oOffHandHeight") void cubeonclient$setOldOffHandHeight(float value);
    @Accessor("mainHandItem") ItemStack cubeonclient$mainItem();
    @Accessor("offHandItem") ItemStack cubeonclient$offItem();
    @Accessor("mainHandItem") void cubeonclient$mainItem(ItemStack value);
    @Accessor("offHandItem") void cubeonclient$offItem(ItemStack value);
}
