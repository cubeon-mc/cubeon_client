package net.cubeonclient.hud.performance;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.entity.state.SheepRenderState;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.world.entity.Entity;

public final class ExperimentalEntityStates {
   private static int depth;
   private static final Map<Class<?>, Class<?>> TYPES = Map.of(
      SlimeRenderer.class,
      SlimeRenderState.class,
      SheepRenderer.class,
      SheepRenderState.class,
      VillagerRenderer.class,
      VillagerRenderState.class,
      ItemEntityRenderer.class,
      ItemEntityRenderState.class,
      ArmorStandRenderer.class,
      ArmorStandRenderState.class
   );

   public static boolean enter() {
      if (!RenderSystem.isOnRenderThread()) {
         return false;
      }

      depth++;
      return true;
   }

   public static void leave() {
      depth--;
   }

   public static EntityRenderState create(Object renderer, Entity entity, Supplier<EntityRenderState> original) {
      if (RenderSystem.isOnRenderThread() && depth == 1 && TYPES.containsKey(renderer.getClass())) {
         ExperimentalEntityStates.Slot slot = ((ExperimentalEntityStates.Owner)entity).cubeonclient$stateSlot();
         long frame = FastPulseSceneClock.frame();
         if (slot.frame == frame) {
            return original.get();
         } else {
            slot.frame = frame;
            if (slot.renderer == renderer && slot.state != null) {
               EntityRenderState state = slot.state;
               state.clearExtraData();
               state.distanceToCameraSq = 0.0;
               state.nameTag = null;
               state.nameTagAttachment = null;
               state.scoreText = null;
               state.passengerOffset = null;
               state.leashStates = null;
               state.shadowRadius = 0.0F;
               state.shadowPieces.clear();
               return state;
            } else {
               EntityRenderState fresh = original.get();
               slot.renderer = renderer;
               slot.state = fresh.getClass() == TYPES.get(renderer.getClass()) ? fresh : null;
               return fresh;
            }
         }
      } else {
         return original.get();
      }
   }

   public interface Owner {
      ExperimentalEntityStates.Slot cubeonclient$stateSlot();
   }

   public static final class Slot {
      private EntityRenderState state;
      private Object renderer;
      private long frame = Long.MIN_VALUE;
   }
}
