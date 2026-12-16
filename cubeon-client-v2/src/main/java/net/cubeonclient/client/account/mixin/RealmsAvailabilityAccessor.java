package net.cubeonclient.client.account.mixin;

import com.mojang.realmsclient.RealmsAvailability;
import com.mojang.realmsclient.RealmsAvailability.Result;
import java.util.concurrent.CompletableFuture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RealmsAvailability.class)
public interface RealmsAvailabilityAccessor {
   @Accessor("future")
   static void cubeonclient$setFuture(CompletableFuture<Result> value) {
      throw new AssertionError("Account mixin not registered");
   }
}
