package net.cubeonclient.core.account;

import java.time.Instant;

public final class AccountSwitchGuard {
   private AccountSwitchGuard() {
   }

   public static void commit(boolean disconnected, boolean currentScreen, long credentialExpiresAt, Runnable change) {
      if (disconnected && currentScreen && credentialExpiresAt > Instant.now().getEpochSecond()) {
         change.run();
      } else {
         throw new IllegalStateException("Account switch cancelled: stay disconnected and request a fresh grant");
      }
   }
}
