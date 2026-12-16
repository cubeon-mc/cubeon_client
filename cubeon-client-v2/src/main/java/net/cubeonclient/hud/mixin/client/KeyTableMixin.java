package net.cubeonclient.hud.mixin.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.ByteBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(InputConstants.class)
public class KeyTableMixin {
   @Redirect(method = "isKeyDown(I)Z", at = @At(value = "INVOKE", target = "Ljava/nio/ByteBuffer;get(I)B"), require = 0)
   private static byte cubeonclient$insideTable(ByteBuffer keys, int key) {
      return key >= 0 && key < keys.limit() ? keys.get(key) : 0;
   }
}
