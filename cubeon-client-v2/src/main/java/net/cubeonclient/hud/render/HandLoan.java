package net.cubeonclient.hud.render;

import net.cubeonclient.hud.modules.impl.render.ShieldModule;
import net.cubeonclient.hud.modules.impl.render.SmallItemsModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState.HandRenderSelection;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;

public final class HandLoan {
   private final FirstPersonHandsAndItemsRenderState hands;
   private ItemStack realMain;
   private ItemStack realOff;
   private boolean mainLent;
   private boolean offLent;
   private AvatarRenderState raisedAvatar;
   private boolean wasUsing;
   private InteractionHand wasUseHand;
   private boolean raised;
   private boolean raisedMain;
   private int wasRemaining;
   private int wasDuration;
   private HandRenderSelection wasSelection;

   private HandLoan(FirstPersonHandsAndItemsRenderState hands) {
      this.hands = hands;
   }

   public static HandLoan give(PlayerRenderState player, FirstPersonHandsAndItemsRenderState hands) {
      if (player != null && hands != null) {
         boolean shield = ShieldModule.previewing();
         ItemStack sample = SmallItemsModule.lentMainHand(hands.mainHandItem);
         if (!shield && sample == null) {
            return null;
         }

         LocalPlayer me = Minecraft.getInstance().player;
         if (me == null) {
            return null;
         }

         HandLoan loan = new HandLoan(hands);

         try {
            boolean offChanged = false;
            boolean mainChanged = false;
            if (shield) {
               boolean ownOff = isShield(hands.offHandItem);
               boolean ownMain = !ownOff && isShield(hands.mainHandItem);
               InteractionHand shieldHand = ownMain ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
               if (!ownOff && !ownMain) {
                  loan.realOff = hands.offHandItem;
                  loan.offLent = true;
                  hands.offHandItem = ShieldModule.lentShield();
                  offChanged = true;
               }

               HandRenderSelection selection = hands.handRenderSelection;
               if (selection != null && (ownMain ? !selection.renderMainHand : !selection.renderOffHand)) {
                  loan.wasSelection = selection;
                  hands.handRenderSelection = HandRenderSelection.RENDER_BOTH_HANDS;
               }

               if (ShieldModule.raisedInPreview()) {
                  ItemStack held = ownMain ? hands.mainHandItem : hands.offHandItem;
                  ShieldModule.pose(me, shieldHand, held);
                  AvatarRenderState avatar = player.avatarRenderState;
                  if (avatar != null) {
                     loan.raisedAvatar = avatar;
                     loan.wasUsing = avatar.isUsingItem;
                     loan.wasUseHand = avatar.useItemHand;
                     avatar.isUsingItem = true;
                     avatar.useItemHand = shieldHand;
                  }

                  loan.raised = true;
                  loan.raisedMain = ownMain;
                  loan.wasRemaining = hands.useItemRemainingTicks;
                  loan.wasDuration = ownMain ? hands.mainHandUseDuration : hands.offHandUseDuration;
                  int duration = Math.max(1, held.getUseDuration(me));
                  if (ownMain) {
                     hands.mainHandUseDuration = duration;
                  } else {
                     hands.offHandUseDuration = duration;
                  }

                  hands.useItemRemainingTicks = duration;
                  if (ownMain) {
                     mainChanged = true;
                  } else {
                     offChanged = true;
                  }
               }
            }

            if (sample != null) {
               loan.realMain = hands.mainHandItem;
               loan.mainLent = true;
               hands.mainHandItem = sample;
               mainChanged = true;
            }

            boolean rightHanded = me.getMainArm() == HumanoidArm.RIGHT;
            if (mainChanged) {
               resolve(
                  me,
                  hands.mainHandRenderState,
                  hands.mainHandItem,
                  rightHanded ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND
               );
            }

            if (offChanged) {
               resolve(
                  me,
                  hands.offHandRenderState,
                  hands.offHandItem,
                  rightHanded ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
               );
            }

            return loan;
         } catch (RuntimeException | LinkageError failure) {
            loan.takeBack();
            return null;
         }
      } else {
         return null;
      }
   }

   private static boolean isShield(ItemStack stack) {
      return stack != null && stack.getItem() instanceof ShieldItem;
   }

   private static void resolve(LocalPlayer me, ItemStackRenderState state, ItemStack stack, ItemDisplayContext context) {
      state.clear();
      Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, context, me.level(), me, me.getId() + context.ordinal());
   }

   public void takeBack() {
      ShieldModule.unpose();
      if (this.offLent) {
         this.hands.offHandItem = this.realOff;
         this.offLent = false;
      }

      if (this.mainLent) {
         this.hands.mainHandItem = this.realMain;
         this.mainLent = false;
      }

      if (this.raisedAvatar != null) {
         this.raisedAvatar.isUsingItem = this.wasUsing;
         this.raisedAvatar.useItemHand = this.wasUseHand;
         this.raisedAvatar = null;
      }

      if (this.raised) {
         this.hands.useItemRemainingTicks = this.wasRemaining;
         if (this.raisedMain) {
            this.hands.mainHandUseDuration = this.wasDuration;
         } else {
            this.hands.offHandUseDuration = this.wasDuration;
         }

         this.raised = false;
      }

      if (this.wasSelection != null) {
         this.hands.handRenderSelection = this.wasSelection;
         this.wasSelection = null;
      }
   }
}
