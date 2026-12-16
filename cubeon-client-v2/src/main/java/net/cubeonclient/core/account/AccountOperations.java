package net.cubeonclient.core.account;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;

public final class AccountOperations implements AutoCloseable {
   private final Executor worker;
   private final Executor callbacks;
   private final Consumer<Throwable> failureHandler;
   private final Set<CompletableFuture<Void>> pending = new HashSet<>();
   private volatile boolean closed;

   public AccountOperations(Executor worker, Executor callbacks, Consumer<Throwable> failureHandler) {
      this.worker = worker;
      this.callbacks = callbacks;
      this.failureHandler = failureHandler;
   }

   public void submit(Runnable work, boolean cleanup) {
      CompletableFuture<Void> result = new CompletableFuture<>();
      synchronized (this.pending) {
         if (this.closed && !cleanup) {
            return;
         }

         this.pending.add(result);
      }

      try {
         this.worker.execute(() -> {
            try {
               if (cleanup || !this.closed) {
                  work.run();
               }

               result.complete(null);
            } catch (Throwable failure) {
               result.completeExceptionally(failure);
            } finally {
               this.observeOnClient(result);
            }
         });
      } catch (RejectedExecutionException rejected) {
         result.completeExceptionally(rejected);
         this.observeOnClient(result);
      }
   }

   private void observeOnClient(CompletableFuture<Void> result) {
      try {
         this.callbacks.execute(() -> this.observe(result));
      } catch (RejectedExecutionException clientStopped) {
         this.observe(result);
      }
   }

   private void observe(CompletableFuture<Void> result) {
      try {
         result.join();
      } catch (CompletionException failed) {
         this.failureHandler.accept(failed.getCause());
      } finally {
         synchronized (this.pending) {
            this.pending.remove(result);
         }
      }
   }

   public boolean isClosed() {
      return this.closed;
   }

   public int pendingCount() {
      synchronized (this.pending) {
         return this.pending.size();
      }
   }

   @Override
   public void close() {
      this.closed = true;
   }
}
