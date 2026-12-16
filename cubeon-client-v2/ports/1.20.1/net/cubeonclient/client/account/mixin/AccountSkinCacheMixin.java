package net.cubeonclient.client.account.mixin;

import com.google.common.cache.LoadingCache;
import net.cubeonclient.client.account.SkinCacheReset;
import net.minecraft.client.resources.SkinManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(SkinManager.class)
public abstract class AccountSkinCacheMixin implements SkinCacheReset {
   @Shadow
   @Final
   private LoadingCache<?, ?> insecureSkinCache;

   @Override
   public void cubeonclient$clearAccountSkins() {
      this.insecureSkinCache.invalidateAll();
   }
}
