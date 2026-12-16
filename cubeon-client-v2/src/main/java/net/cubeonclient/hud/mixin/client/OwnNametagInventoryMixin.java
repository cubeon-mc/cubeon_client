package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.layout.OwnNametagLayout;
import net.cubeonclient.hud.modules.impl.render.NametagIconModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public class OwnNametagInventoryMixin {
   @Inject(method = "extractEntityInInventoryFollowsMouse", at = @At("HEAD"))
   private static void cubeonclient$beginInventory(
      GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int size, float offset, float mouseX, float mouseY, LivingEntity entity, CallbackInfo ci
   ) {
      NametagIconModule.inventoryPreview = true;
   }

   @Inject(method = "extractEntityInInventoryFollowsMouse", at = @At("TAIL"))
   private static void cubeonclient$inventoryName(
      GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int size, float offset, float mouseX, float mouseY, LivingEntity entity, CallbackInfo ci
   ) {
      NametagIconModule.inventoryPreview = false;
      Minecraft mc = Minecraft.getInstance();
      if (entity == mc.player
         && NametagIconModule.showInInventory()
         && (mc.gui.screen() instanceof InventoryScreen || mc.gui.screen() instanceof CreativeModeInventoryScreen)) {
         Component name = NametagIconModule.headTag(entity.getDisplayName(), mc.player);
         int width = mc.font.width(name);
         float scale = OwnNametagLayout.scale(width, x2 - x1);
         graphics.enableScissor(x1, y1, x2, y2);
         graphics.pose().pushMatrix();

         try {
            graphics.pose().translate((x1 + x2) / 2.0F, y1 + 1.0F);
            graphics.pose().scale(scale, scale);
            int background = (int)(mc.options.getBackgroundOpacity(0.25F) * 255.0F) << 24;
            graphics.fill(-width / 2 - 2, -1, (width + 1) / 2 + 2, 9, background);
            graphics.text(mc.font, name, -width / 2, 0, -1, true);
         } finally {
            graphics.pose().popMatrix();
            graphics.disableScissor();
         }
      }
   }
}
