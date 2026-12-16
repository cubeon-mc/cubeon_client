package net.cubeonclient.core.emote;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class EmoteClip {
   private static final Logger LOGGER = LoggerFactory.getLogger("cubeoncore");
   private static final float MAX_DURATION_TICKS = 6000.0F;
   private final float duration;
   private final Map<String, List<EmoteClip.Keyframe>> parts;

   private EmoteClip(float duration, Map<String, List<EmoteClip.Keyframe>> parts) {
      this.duration = duration;
      this.parts = parts;
   }

   private static float[] sample(List<EmoteClip.Keyframe> frames, float tick) {
      EmoteClip.Keyframe prev = frames.get(0);
      if (tick <= prev.tick) {
         return new float[]{prev.xDeg, prev.yDeg, prev.zDeg};
      }

      int low = 1;
      int high = frames.size();

      while (low < high) {
         int middle = low + high >>> 1;
         if (tick <= frames.get(middle).tick) {
            high = middle;
         } else {
            low = middle + 1;
         }
      }

      if (low == frames.size()) {
         prev = frames.get(frames.size() - 1);
         return new float[]{prev.xDeg, prev.yDeg, prev.zDeg};
      } else {
         prev = frames.get(low - 1);
         EmoteClip.Keyframe next = frames.get(low);
         float span = next.tick - prev.tick;
         float a = span <= 0.0F ? 1.0F : (tick - prev.tick) / span;
         return new float[]{prev.xDeg + (next.xDeg - prev.xDeg) * a, prev.yDeg + (next.yDeg - prev.yDeg) * a, prev.zDeg + (next.zDeg - prev.zDeg) * a};
      }
   }

   public static EmoteClip parse(String json) {
      try {
         JsonObject root = JsonParser.parseString(json).getAsJsonObject();
         float duration = root.get("duration").getAsFloat();
         if (Float.isNaN(duration) || duration < 0.0F) {
            duration = 0.0F;
         } else if (duration > 6000.0F) {
            duration = 6000.0F;
         }

         Map<String, List<EmoteClip.Keyframe>> parts = new HashMap<>();
         JsonObject partsObj = root.getAsJsonObject("parts");

         for (Entry<String, JsonElement> part : partsObj.entrySet()) {
            List<EmoteClip.Keyframe> frames = new ArrayList<>();

            for (JsonElement frameEl : part.getValue().getAsJsonArray()) {
               JsonObject frame = frameEl.getAsJsonObject();
               JsonArray rot = frame.getAsJsonArray("rot");
               frames.add(new EmoteClip.Keyframe(frame.get("t").getAsFloat(), rot.get(0).getAsFloat(), rot.get(1).getAsFloat(), rot.get(2).getAsFloat()));
            }

            frames.sort((a, b) -> Float.compare(a.tick, b.tick));
            if (!frames.isEmpty()) {
               parts.put(part.getKey(), frames);
            }
         }

         return new EmoteClip(duration, parts);
      } catch (Exception e) {
         LOGGER.error("Failed to parse emote clip", e);
         return null;
      }
   }

   public float duration() {
      return this.duration;
   }

   public Map<String, float[]> pose(float tick) {
      Map<String, float[]> result = new HashMap<>();

      for (Entry<String, List<EmoteClip.Keyframe>> entry : this.parts.entrySet()) {
         result.put(entry.getKey(), sample(entry.getValue(), tick));
      }

      return result;
   }

   public record Keyframe(float tick, float xDeg, float yDeg, float zDeg) {
   }
}
