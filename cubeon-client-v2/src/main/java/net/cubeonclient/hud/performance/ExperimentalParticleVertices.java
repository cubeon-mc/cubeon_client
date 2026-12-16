package net.cubeonclient.hud.performance;

import java.nio.ByteBuffer;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ExperimentalParticleVertices {
   public static final int CHUNK = 256;
   public static final int STRIDE = 28;
   public static final int QUAD_BYTES = 112;
   private final Quaternionf rotation = new Quaternionf();
   private final Vector3f corner = new Vector3f();
   private final float[] corners = new float[12];
   private boolean rotated;
   private int qx;
   private int qy;
   private int qz;
   private int qw;

   public void encode(ByteBuffer output, float[] floats, int[] ints, int start, int count) {
      if (start >= 0
         && count >= 0
         && count <= 256
         && ((long)start + count) * 12L <= floats.length
         && ((long)start + count) * 2L <= ints.length
         && output.capacity() >= count * 112) {
         output.clear();

         for (int p = start; p < start + count; p++) {
            int f = p * 12;
            int x = Float.floatToRawIntBits(floats[f + 3]);
            int y = Float.floatToRawIntBits(floats[f + 4]);
            int z = Float.floatToRawIntBits(floats[f + 5]);
            int w = Float.floatToRawIntBits(floats[f + 6]);
            if (!this.rotated || this.qx != x || this.qy != y || this.qz != z || this.qw != w) {
               this.rotation.set(floats[f + 3], floats[f + 4], floats[f + 5], floats[f + 6]);

               for (int v = 0; v < 4; v++) {
                  this.corner.set(v < 2 ? 1.0F : -1.0F, v != 0 && v != 3 ? 1.0F : -1.0F, 0.0F).rotate(this.rotation);
                  this.corners[v * 3] = this.corner.x;
                  this.corners[v * 3 + 1] = this.corner.y;
                  this.corners[v * 3 + 2] = this.corner.z;
               }

               this.qx = x;
               this.qy = y;
               this.qz = z;
               this.qw = w;
               this.rotated = true;
            }

            int argb = ints[p * 2];
            int abgr = argb & -16711936 | argb >>> 16 & 0xFF | (argb & 0xFF) << 16;

            for (int v = 0; v < 4; v++) {
               this.corner
                  .set(this.corners[v * 3], this.corners[v * 3 + 1], this.corners[v * 3 + 2])
                  .mul(floats[f + 7])
                  .add(floats[f], floats[f + 1], floats[f + 2]);
               output.putFloat(this.corner.x)
                  .putFloat(this.corner.y)
                  .putFloat(this.corner.z)
                  .putFloat(floats[f + (v < 2 ? 9 : 8)])
                  .putFloat(floats[f + (v != 0 && v != 3 ? 10 : 11)])
                  .putInt(abgr)
                  .putInt(ints[p * 2 + 1]);
            }
         }

         output.flip();
      } else {
         throw new IllegalArgumentException("Particle chunk bounds");
      }
   }
}
