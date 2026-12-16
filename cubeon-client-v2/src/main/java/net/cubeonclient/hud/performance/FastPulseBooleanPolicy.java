package net.cubeonclient.hud.performance;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.Supplier;

public final class FastPulseBooleanPolicy {
   private final Supplier<Object> configuration;
   private final Field[] fields;
   private final Method[] methods;

   public FastPulseBooleanPolicy(Supplier<Object> configuration, Class<?> type, String[] names, boolean accessMethods) throws ReflectiveOperationException {
      if (names.length > 30) {
         throw new IllegalArgumentException("Too many policy bits");
      }

      this.configuration = configuration;
      this.fields = new Field[accessMethods ? 0 : names.length];
      this.methods = new Method[accessMethods ? names.length : 0];

      for (int i = 0; i < names.length; i++) {
         if (accessMethods) {
            this.methods[i] = type.getMethod(names[i]);
         } else {
            this.fields[i] = type.getField(names[i]);
         }
      }
   }

   public int snapshot() {
      try {
         Object value = this.configuration.get();
         if (value == null) {
            return -1;
         }

         int bits = 0;

         for (int i = 0; i < this.fields.length; i++) {
            if (this.fields[i].getBoolean(value)) {
               bits |= 1 << i;
            }
         }

         for (int i = 0; i < this.methods.length; i++) {
            if ((Boolean)this.methods[i].invoke(value)) {
               bits |= 1 << i;
            }
         }

         return bits;
      } catch (ReflectiveOperationException | RuntimeException exception) {
         return -1;
      }
   }
}
