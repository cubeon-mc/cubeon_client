package net.cubeonclient.hud.performance;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class FastPulseLookup<T> {
   private volatile FastPulseLookup.State<T> state = new FastPulseLookup.State<>(List.of());

   public synchronized void register(T value) {
      List<T> next = new ArrayList<>(this.state.values);
      next.add(Objects.requireNonNull(value));
      this.state = new FastPulseLookup.State<>(List.copyOf(next));
   }

   public <S extends T> S find(Class<S> type) {
      Objects.requireNonNull(type);
      FastPulseLookup.State<T> current = this.state;
      Optional<T> match = current.matches.get(type);
      if (match == null) {
         match = current.matches.computeIfAbsent(type, key -> {
            for (T value : current.values) {
               if (key.isInstance(value)) {
                  return Optional.of(value);
               }
            }

            return Optional.empty();
         });
      }

      return type.cast(match.orElse(null));
   }

   private static final class State<T> {
      private final List<T> values;
      private final ConcurrentHashMap<Class<?>, Optional<T>> matches = new ConcurrentHashMap<>();

      private State(List<T> values) {
         this.values = values;
      }
   }
}
