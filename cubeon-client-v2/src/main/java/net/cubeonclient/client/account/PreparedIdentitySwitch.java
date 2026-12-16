package net.cubeonclient.client.account;

public final class PreparedIdentitySwitch implements AccountIdentity.Prepared {
   private final Runnable install;
   private final Runnable discard;
   private boolean installed;
   private boolean closed;

   public PreparedIdentitySwitch(Runnable install, Runnable discard) {
      this.install = install;
      this.discard = discard;
   }

   @Override
   public void commit() {
      if (!this.closed && !this.installed) {
         this.install.run();
         this.installed = true;
      } else {
         throw new IllegalStateException("Account preparation was already consumed");
      }
   }

   @Override
   public void close() {
      if (!this.closed && !this.installed) {
         this.discard.run();
      }

      this.closed = true;
   }
}
