package net.cubeonclient.client.account.mixin;

import net.minecraft.client.User;
import net.minecraft.client.resources.SplashManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SplashManager.class)
public interface SplashUserAccessor {
   @Mutable
   @Accessor("user")
   void cubeonclient$setUser(User var1);
}
