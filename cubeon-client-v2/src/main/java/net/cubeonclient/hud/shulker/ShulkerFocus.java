package net.cubeonclient.hud.shulker;

import java.util.List;
import net.minecraft.world.item.ItemStack;

public final class ShulkerFocus {
   private static ItemStack box;
   private static List<ItemStack> items = List.of();
   private static int slot = -1;
   private static boolean drawn;
   private static boolean up;

   private ShulkerFocus() {
   }

   public static void drawing(ItemStack source, List<ItemStack> contents) {
      if (source != box) {
         slot = -1;
      }

      box = source;
      items = contents;
      drawn = true;
   }

   public static void frame() {
      up = drawn;
      drawn = false;
      if (!up) {
         box = null;
         items = List.of();
         slot = -1;
      }
   }

   public static int slot() {
      return slot;
   }

   public static boolean scroll(double amount) {
      if (up && amount != 0.0) {
         int count = items.size();
         int step = amount > 0.0 ? -1 : 1;
         int at = slot;

         for (int i = 0; i < count; i++) {
            at = at < 0 ? (step > 0 ? 0 : count - 1) : Math.floorMod(at + step, count);
            if (!items.get(at).isEmpty()) {
               slot = at;
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
