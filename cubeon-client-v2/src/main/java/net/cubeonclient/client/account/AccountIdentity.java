package net.cubeonclient.client.account;

import net.cubeonclient.core.account.LauncherAccounts;

public interface AccountIdentity {
   boolean cubeonclient$isDisconnected();

   AccountIdentity.Prepared cubeonclient$prepareIdentity(LauncherAccounts.Grant var1) throws Exception;

   interface Prepared extends AutoCloseable {
      void commit();

      @Override
      void close();
   }
}
