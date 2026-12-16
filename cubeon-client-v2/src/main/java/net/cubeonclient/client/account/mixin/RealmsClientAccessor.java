package net.cubeonclient.client.account.mixin;

import com.mojang.realmsclient.client.RealmsClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RealmsClient.class)
public interface RealmsClientAccessor {
   @Invoker("<init>")
   static RealmsClient cubeonclient$create(String session, String name, Minecraft client) {
      throw new AssertionError("Account mixin not registered");
   }

   @Accessor("realmsClientInstance")
   static void cubeonclient$setInstance(RealmsClient client) {
      throw new AssertionError("Account mixin not registered");
   }
}
