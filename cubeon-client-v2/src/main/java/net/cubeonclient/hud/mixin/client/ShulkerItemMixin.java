package net.cubeonclient.hud.mixin.client;

import java.util.Optional;
import net.cubeonclient.hud.modules.impl.utility.ShulkerPreviewModule;
import net.cubeonclient.hud.shulker.ShulkerData;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public class ShulkerItemMixin {
   private static final int cubeonclient$SLOTS = 27;

   @Inject(method = "getTooltipImage", at = @At("HEAD"), cancellable = true, require = 0)
   private void cubeonclient$shulkerContents(ItemStack stack, CallbackInfoReturnable<Optional<TooltipComponent>> info) {
      if (ShulkerPreviewModule.showing()) {
         if (stack.getItem() instanceof BlockItem item) {
            if (item.getBlock() instanceof ShulkerBoxBlock box) {
               ItemContainerContents container = (ItemContainerContents)stack.get(DataComponents.CONTAINER);
               if (container == null) {
                  container = ItemContainerContents.EMPTY;
               }

               if (ShulkerPreviewModule.showsEmpty() || !container.nonEmptyItemCopyStream().findAny().isEmpty()) {
                  NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
                  container.copyInto(items);
                  info.setReturnValue(Optional.of(new ShulkerData(stack.getHoverName(), items, box.getColor(), stack)));
               }
            }
         }
      }
   }
}
