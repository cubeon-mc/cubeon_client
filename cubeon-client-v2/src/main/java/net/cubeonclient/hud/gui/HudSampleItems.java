package net.cubeonclient.hud.gui;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentMap.Builder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class HudSampleItems {
   private HudSampleItems() {
   }

   public static ItemStack stack(Item item, int durability) {
      Builder components = DataComponentMap.builder()
         .addAll(DataComponents.COMMON_ITEM_COMPONENTS)
         .set(DataComponents.MAX_STACK_SIZE, 1)
         .set(DataComponents.ITEM_MODEL, BuiltInRegistries.ITEM.getKey(item));
      if (durability > 0) {
         components.set(DataComponents.MAX_DAMAGE, durability).set(DataComponents.DAMAGE, 0);
      }

      return new ItemStack(Holder.direct(item, components.build()));
   }
}
