package net.cubeonclient.hud.performance;

import com.google.common.collect.ImmutableMap;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import java.util.Map;

public final class ExperimentalRendererLookup {
   private Map<?, ?> source;
   private final Object[] keys = new Object[128];
   private final Object[] renderers = new Object[128];

   public Object get(Map<?, ?> map, Object key, Operation<Object> original) {
      if (RenderSystem.isOnRenderThread() && map instanceof ImmutableMap) {
         if (this.source != map) {
            Arrays.fill(this.keys, null);
            Arrays.fill(this.renderers, null);
            this.source = map;
         }

         int slot = System.identityHashCode(key) >>> 2 & 127;
         if (key != null && this.keys[slot] == key) {
            return this.renderers[slot];
         }

         Object result = original.call(new Object[]{map, key});
         if (result != null) {
            this.keys[slot] = key;
            this.renderers[slot] = result;
         }

         return result;
      } else {
         return original.call(new Object[]{map, key});
      }
   }
}
