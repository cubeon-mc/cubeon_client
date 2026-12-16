package net.cubeonclient.hud.modules.impl.render;

import net.cubeonclient.hud.gui.screens.ModuleConfigScreen;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.WorldPreview;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;

public class ShieldModule extends Module implements WorldPreview {
   private static ShieldModule instance;
   private static final float HAND_SLOPE = 0.7002075F;
   private static ItemStack lent;
   private static boolean raised;
   private static LivingEntity posing;
   private static InteractionHand poseHand;
   private static ItemStack poseStack;
   private final NumberSetting height = this.register(
      new NumberSetting("shield_height", "How much of the shield stays on screen: 100 is the game's own, 0 takes it off the screen", 55.0, 0.0, 100.0, 1.0)
   );

   public ShieldModule() {
      super("Shield", "Shield", "Lowers the shield so it covers less of the view", Category.RENDER);
      instance = this;
   }

   private static boolean inUse() {
      ShieldModule module = instance;
      return module != null && (module.isEnabled() || ModuleConfigScreen.previewing(module));
   }

   public static boolean governs(ItemStack stack) {
      return stack != null && stack.getItem() instanceof ShieldItem && inUse();
   }

   public static float kept() {
      ShieldModule module = instance;
      return module != null && inUse() ? Math.max(0.0F, Math.min(1.0F, module.height.getFloatValue() / 100.0F)) : 1.0F;
   }

   public static boolean hidden() {
      ShieldModule module = instance;
      return module != null && inUse() && module.height.getValue() <= 0.0;
   }

   public static float travel(LivingEntity player, InteractionHand hand) {
      boolean up = player.isUsingItem() && player.getUsedItemHand() == hand;
      HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
      boolean right = arm == HumanoidArm.RIGHT;
      float top = up ? (right ? 0.131F : 0.014F) : (right ? -0.176F : -0.192F);
      float depth = up ? 0.939F : 0.876F;
      return top + depth * 0.7002075F;
   }

   public static boolean previewing() {
      ShieldModule module = instance;
      return module != null && ModuleConfigScreen.previewing(module) || SmallItemsModule.previewingShield();
   }

   public static ItemStack lentShield() {
      if (lent == null) {
         lent = new ItemStack(Items.SHIELD);
      }

      return lent;
   }

   public static boolean raisedInPreview() {
      return raised && previewing();
   }

   public static void raise(boolean on) {
      raised = on;
   }

   public static void pose(LivingEntity who, InteractionHand hand, ItemStack stack) {
      posing = who;
      poseHand = hand;
      poseStack = stack;
   }

   public static void unpose() {
      posing = null;
      poseHand = null;
      poseStack = null;
   }

   public static boolean posed(LivingEntity who) {
      LivingEntity now = posing;
      return now != null && now == who;
   }

   public static InteractionHand posedHand() {
      InteractionHand hand = poseHand;
      return hand == null ? InteractionHand.OFF_HAND : hand;
   }

   public static ItemStack posedStack() {
      ItemStack stack = poseStack;
      return stack == null ? ItemStack.EMPTY : stack;
   }

   @Override
   public void previewOpened() {
      raised = false;
   }

   @Override
   public String previewNote() {
      return raised ? "Raised. Let go to lower it." : "Hold right-click here to raise it.";
   }

   @Override
   public boolean previewHolds() {
      return true;
   }

   @Override
   public void previewHeld(boolean down) {
      raise(down);
   }
}
