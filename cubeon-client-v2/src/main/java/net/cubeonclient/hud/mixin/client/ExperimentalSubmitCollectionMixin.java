package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.ints.Int2ObjectAVLTreeMap;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import java.util.function.Predicate;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SubmitNodeStorage.class)
public abstract class ExperimentalSubmitCollectionMixin {
   @Unique
   private static final boolean cubeonclient$enabled = Boolean.getBoolean("cubeonclient.experimental.keepDefaultOrder");

   @Shadow
   public abstract Int2ObjectAVLTreeMap<SubmitNodeCollection> getSubmitsPerOrder();

   @WrapOperation(
      method = "drainPhases",
      at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/ObjectCollection;removeIf(Ljava/util/function/Predicate;)Z"),
      require = 1
   )
   private boolean cubeonclient$keepDefaultOrder(
      ObjectCollection<SubmitNodeCollection> collections, Predicate<SubmitNodeCollection> drain, Operation<Boolean> original
   ) {
      if (cubeonclient$enabled && RenderSystem.isOnRenderThread()) {
         SubmitNodeCollection primary = (SubmitNodeCollection)this.getSubmitsPerOrder().get(0);
         return primary == null
            ? (Boolean)original.call(new Object[]{collections, drain})
            : (Boolean)original.call(new Object[]{collections, (Predicate<SubmitNodeCollection>)collection -> {
               boolean empty = drain.test(collection);
               return empty && collection != primary;
            }});
      } else {
         return (Boolean)original.call(new Object[]{collections, drain});
      }
   }
}
