package net.cubeonclient.hud.performance;

import java.util.HashMap;
import java.util.Map;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkBufferViewCreateInfo;
import org.lwjgl.vulkan.VkDevice;

public interface ExperimentalVulkanViews {
   ExperimentalVulkanViews.Cache cubeonclient$views();

   final class Cache {
      private final Map<ExperimentalVulkanViews.Key, Long> handles = new HashMap<>();

      public long find(ExperimentalVulkanViews.Key key) {
         return this.handles.getOrDefault(key, 0L);
      }

      public boolean retain(ExperimentalVulkanViews.Key key, long handle) {
         if (handle != 0L && this.handles.size() < 64 && !this.handles.containsKey(key)) {
            this.handles.put(key, handle);
            return true;
         } else {
            return false;
         }
      }

      public void destroy(VkDevice device) {
         for (long handle : this.handles.values()) {
            VK12.vkDestroyBufferView(device, handle, null);
         }

         this.handles.clear();
      }
   }

   record Key(long buffer, long offset, long range, int format, int flags) {
      public static ExperimentalVulkanViews.Key of(VkBufferViewCreateInfo info) {
         return new ExperimentalVulkanViews.Key(info.buffer(), info.offset(), info.range(), info.format(), info.flags());
      }
   }
}
