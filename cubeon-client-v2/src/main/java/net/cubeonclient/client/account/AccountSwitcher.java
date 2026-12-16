package net.cubeonclient.client.account;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import net.cubeonclient.client.CubeOnCoreClient;
import net.cubeonclient.core.account.AccountOperations;
import net.cubeonclient.core.account.AccountSwitchGuard;
import net.cubeonclient.core.account.LauncherAccounts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AccountSwitcher extends AccountScreenBase {
   private final Screen parent;
   private LauncherAccounts broker;
   private List<LauncherAccounts.Account> accounts = List.of();
   private String status = "Minecraft accounts — loading";
   private boolean busy = true;
   private boolean identityInstalled;
   private int page;
   private final AccountOperations operations;

   protected AccountSwitcher(Screen parent) {
      super(Component.literal("Minecraft accounts"));
      this.parent = parent;
      this.operations = new AccountOperations(LauncherAccounts.accountWorker(), task -> Minecraft.getInstance().execute(task), this::operationFailed);
   }

   public static void open(Screen parent) {
      Minecraft client = Minecraft.getInstance();
      AccountSwitcher screen = create(parent);
      VersionAccountServices.showScreen(client, screen);
      screen.load();
   }

   private static AccountSwitcher create(Screen parent) {
      try {
         return Class.forName("net.cubeonclient.client.account.AccountDropdown")
            .asSubclass(AccountSwitcher.class)
            .getConstructor(Screen.class)
            .newInstance(parent);
      } catch (ReflectiveOperationException | LinkageError absent) {
         return new AccountSwitcher(parent);
      }
   }

   protected Screen parentScreen() {
      return this.parent;
   }

   protected List<LauncherAccounts.Account> accountList() {
      return this.accounts;
   }

   protected String statusText() {
      return this.status;
   }

   protected boolean isBusy() {
      return this.busy;
   }

   protected boolean isSwitched() {
      return this.identityInstalled;
   }

   private void load() {
      if (this.minecraft instanceof AccountIdentity identity && identity.cubeonclient$isDisconnected()) {
         this.operations.submit(() -> {
            try {
               LauncherAccounts connection = LauncherAccounts.fromEnvironment();
               List<LauncherAccounts.Account> available = connection.list();
               this.minecraft.execute(() -> {
                  if (!this.operations.isClosed()) {
                     this.broker = connection;
                     this.accounts = available;
                     this.busy = false;
                     this.status = "Choose a saved launcher account";
                     this.rebuildWidgets();
                  }
               });
            } catch (Exception rejected) {
               this.minecraft.execute(() -> this.fail("Account bridge unavailable — check the launcher"));
            }
         }, false);
      } else {
         this.busy = false;
         this.status = "Disconnect from the world or server before switching";
         this.rebuildWidgets();
      }
   }

   protected void init() {
      int rows = this.accountRows();
      int buttonWidth = this.panelWidth() - 24;
      int x = (this.width - buttonWidth) / 2;
      int y = this.panelTop() + 42;
      this.closeButton();
      this.page = Math.min(this.page, Math.max(0, (this.accounts.size() - 1) / rows));
      Button heading = this.accountButton(Component.literal(this.status), buttonx -> {}, x, y, buttonWidth, 24);
      heading.active = false;

      for (int index = this.page * rows; index < Math.min(this.accounts.size(), this.page * rows + rows); index++) {
         LauncherAccounts.Account account = this.accounts.get(index);
         Button button = this.accountButton(
            Component.literal(account.username + ("OFFLINE".equals(account.accountType) ? " (Local)" : "")),
            ignored -> this.select(account),
            x,
            y + 30 + index % rows * 25,
            buttonWidth,
            22
         );
         button.active = !this.busy;
      }

      if (this.accounts.size() > rows) {
         Button next = this.accountButton(Component.literal("Next accounts"), buttonx -> {
            this.page = (this.page + 1) % ((this.accounts.size() + rows - 1) / rows);
            this.rebuildWidgets();
         }, x, y + 30 + rows * 25, (buttonWidth - 8) / 2, 20);
         next.active = !this.busy;
      }
   }

   protected void select(LauncherAccounts.Account account) {
      if (!this.busy && this.minecraft instanceof AccountIdentity identity && identity.cubeonclient$isDisconnected()) {
         this.busy = true;
         this.identityInstalled = false;
         this.status = "Authorizing selected account…";
         this.rebuildWidgets();
         this.operations
            .submit(
               () -> {
                  AccountIdentity.Prepared pending = null;
                  LauncherAccounts.Grant selected = null;

                  try {
                     selected = this.broker.select(account);
                     LauncherAccounts.Grant grant = selected;
                     if (this.operations.isClosed()) {
                        this.broker.cancel(grant);
                        return;
                     }

                     pending = identity.cubeonclient$prepareIdentity(grant);
                     AccountIdentity.Prepared commit = pending;
                     this.minecraft
                        .execute(
                           () -> {
                              if (!this.operations.isClosed()
                                 && VersionAccountServices.currentScreen(this.minecraft) == this
                                 && identity.cubeonclient$isDisconnected()
                                 && grant.expiresAt > Instant.now().getEpochSecond()) {
                                 try {
                                    AccountSwitchGuard.commit(
                                       identity.cubeonclient$isDisconnected(),
                                       VersionAccountServices.currentScreen(this.minecraft) == this,
                                       grant.expiresAt,
                                       () -> this.broker.installLocalIdentity(grant, commit::commit)
                                    );
                                    this.status = "Switched to " + grant.username;
                                    this.identityInstalled = true;
                                    this.rebuildWidgets();
                                    this.finishSwitch(grant);
                                 } catch (RuntimeException failed) {
                                    this.cancel(grant);
                                    this.fail("Account installation failed — remain disconnected");
                                 } finally {
                                    commit.close();
                                 }
                              } else {
                                 commit.close();
                                 this.cancel(grant);
                                 this.fail("Switch cancelled — stay disconnected and try again");
                              }
                           }
                        );
                  } catch (Exception | LinkageError rejected) {
                     if (selected != null) {
                        this.cancel(selected);
                     }

                     if (pending != null) {
                        pending.close();
                     }

                     this.minecraft.execute(() -> this.fail(LauncherAccounts.switchFailureMessage(rejected)));
                  }
               },
               false
            );
      }
   }

   private void cancel(LauncherAccounts.Grant grant) {
      this.operations.submit(() -> {
         try {
            this.broker.cancel(grant);
         } catch (Exception unavailable) {
            throw new IllegalStateException("Cancellation failed; the unacknowledged ticket will expire", unavailable);
         }
      }, true);
   }

   private void finishSwitch(LauncherAccounts.Grant grant) {
      this.operations.submit(() -> {
         String outcome = "Switched to " + grant.username;
         try {
            this.broker.commit(grant);
         } catch (Exception unavailable) {
            outcome += " · Launcher acknowledgement unavailable";
         }
         String message = outcome;
         this.minecraft.execute(() -> this.fail(message));
      }, true);
   }

   private void fail(String message) {
      if (!this.operations.isClosed()) {
         this.busy = false;
         this.status = message;
         this.rebuildWidgets();
      }
   }

   public boolean shouldCloseOnEsc() {
      return true;
   }

   public void onClose() {
      this.operations.close();
      VersionAccountServices.showScreen(this.minecraft, this.parent);
   }

   public void removed() {
      this.operations.close();
      super.removed();
   }

   private void operationFailed(Throwable failure) {
      CubeOnCoreClient.LOGGER.warn("Account operation failed ({})", failure.getClass().getSimpleName());
      if (!this.operations.isClosed() && Minecraft.getInstance().isSameThread()) {
         this.fail("Account operation failed — check the launcher");
      }
   }
}
