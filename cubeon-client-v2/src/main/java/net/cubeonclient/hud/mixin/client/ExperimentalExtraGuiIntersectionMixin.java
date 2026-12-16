package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.ScreenArea;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GuiRenderState.class)
public abstract class ExperimentalExtraGuiIntersectionMixin {
   @WrapMethod(method = "hasIntersection")
   private boolean cubeonclient$intersections(ScreenRectangle rectangle, List<? extends ScreenArea> areas, Operation<Boolean> original) {
      if (areas == null) {
         return false;
      }

      if (areas.getClass() != ArrayList.class) {
         return (Boolean)original.call(new Object[]{rectangle, areas});
      }

      int size = areas.size();

      for (int index = 0; index < size; index++) {
         ScreenRectangle bounds = areas.get(index).bounds();
         if (bounds != null && bounds.intersects(rectangle)) {
            return true;
         }
      }

      return false;
   }
}
