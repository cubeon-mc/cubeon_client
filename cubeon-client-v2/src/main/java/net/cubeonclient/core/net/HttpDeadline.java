package net.cubeonclient.core.net;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpResponse.BodyHandler;
import java.net.http.HttpResponse.BodySubscriber;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.Flow.Subscription;

public final class HttpDeadline {
   private HttpDeadline() {
   }

   public static <T> HttpResponse<T> send(HttpClient http, HttpRequest request, BodyHandler<T> handler, Duration limit) throws IOException, InterruptedException {
      return await(http.sendAsync(request, handler), limit);
   }

   public static <T> HttpResponse<T> await(CompletableFuture<HttpResponse<T>> pending, Duration limit) throws IOException, InterruptedException {
      try {
         return pending.get(limit.toMillis(), TimeUnit.MILLISECONDS);
      } catch (TimeoutException late) {
         pending.cancel(true);
         throw new HttpTimeoutException("no complete answer within " + limit.toMillis() + " ms");
      } catch (InterruptedException stopped) {
         pending.cancel(true);
         throw stopped;
      } catch (ExecutionException failed) {
         Throwable cause = failed.getCause();
         if (cause instanceof IOException io) {
            throw io;
         } else if (cause instanceof RuntimeException unchecked) {
            throw unchecked;
         } else if (cause instanceof Error error) {
            throw error;
         } else {
            throw new IOException(cause);
         }
      }
   }

   public static BodyHandler<byte[]> upTo(int maxBytes) {
      return info -> new HttpDeadline.Capped(maxBytes);
   }

   private static final class Capped implements BodySubscriber<byte[]> {
      private final int maxBytes;
      private final CompletableFuture<byte[]> body = new CompletableFuture<>();
      private final ByteArrayOutputStream kept = new ByteArrayOutputStream();
      private Subscription transfer;

      Capped(int maxBytes) {
         this.maxBytes = maxBytes;
      }

      @Override
      public CompletionStage<byte[]> getBody() {
         return this.body;
      }

      @Override
      public void onSubscribe(Subscription subscription) {
         if (this.transfer != null) {
            subscription.cancel();
         } else {
            this.transfer = subscription;
            subscription.request(Long.MAX_VALUE);
         }
      }

      public void onNext(List<ByteBuffer> buffers) {
         for (ByteBuffer buffer : buffers) {
            int room = this.maxBytes + 1 - this.kept.size();
            if (room <= 0) {
               break;
            }

            byte[] chunk = new byte[Math.min(room, buffer.remaining())];
            buffer.get(chunk);
            this.kept.write(chunk, 0, chunk.length);
         }

         if (this.kept.size() > this.maxBytes) {
            this.transfer.cancel();
            this.body.complete(this.kept.toByteArray());
         }
      }

      @Override
      public void onError(Throwable failure) {
         this.body.completeExceptionally(failure);
      }

      @Override
      public void onComplete() {
         this.body.complete(this.kept.toByteArray());
      }
   }
}
