package net.cubeonclient.hud.performance;

import java.util.Arrays;
import java.util.Objects;

public final class FastPulseListLayout {
   private String[] names = new String[16];
   private int[] widths = new int[16];
   private int count;
   private int maximumWidth;
   private int rows = 1;

   public void reset(int rows) {
      if (rows < 1) {
         throw new IllegalArgumentException("Row count must be positive");
      }

      Arrays.fill(this.names, 0, this.count, null);
      this.count = 0;
      this.maximumWidth = 0;
      this.rows = rows;
   }

   public void add(String name, int width) {
      Objects.requireNonNull(name);
      if (width < 0) {
         throw new IllegalArgumentException("Text width must not be negative");
      }

      if (this.count == this.names.length) {
         this.names = Arrays.copyOf(this.names, this.names.length * 2);
         this.widths = Arrays.copyOf(this.widths, this.widths.length * 2);
      }

      this.names[this.count] = name;
      this.widths[this.count++] = width;
      this.maximumWidth = Math.max(this.maximumWidth, width);
   }

   public void sort(boolean byWidth) {
      for (int i = 1; i < this.count; i++) {
         String name = this.names[i];
         int width = this.widths[i];

         int j;
         for (j = i; j > 0 && (byWidth ? this.widths[j - 1] < width : this.names[j - 1].compareTo(name) > 0); j--) {
            this.names[j] = this.names[j - 1];
            this.widths[j] = this.widths[j - 1];
         }

         this.names[j] = name;
         this.widths[j] = width;
      }
   }

   public String name(int index) {
      Objects.checkIndex(index, this.count);
      return this.names[index];
   }

   public int size() {
      return this.count;
   }

   public int rows() {
      return this.rows;
   }

   public int columnWidth() {
      return this.maximumWidth + 16;
   }

   public int width() {
      return this.columnWidth() * Math.max(1, (this.count + this.rows - 1) / this.rows);
   }

   public int height() {
      return Math.max(1, Math.min(this.rows, this.count)) * 17;
   }
}
