package net.cubeonclient.hud.modules.impl.render;

import net.cubeonclient.hud.gui.screens.ModuleConfigScreen;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.WorldPreview;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;

public class SmallItemsModule extends Module implements WorldPreview {
   private static SmallItemsModule instance;
   public static final float LIFT = 0.2F;
   private static final SmallItemsModule.Kind[] KINDS = SmallItemsModule.Kind.values();
   private static final long TICK_NANOS = 50000000L;
   private static final long POP_NANOS = 2000000000L;
   private static final long POP_EVERY_NANOS = 2300000000L;
   private static final float[] RIGHT_SIDE = new float[]{0.4F, 0.25F, 1.0F, 1.0F};
   private static final float[] LEFT_SIDE = new float[]{0.0F, 0.25F, 0.6F, 1.0F};
   private final NumberSetting totem = this.size("totem", "the totem in your hand");
   private final NumberSetting totemPop = this.size("totem_pop", "the totem that pops up on the screen when it saves you");
   private final NumberSetting tools = this.size("tools", "weapons and tools (swords, axes, spears, bows, pickaxes, shovels, hoes and the rest)");
   private final NumberSetting shield = this.size("shield", "the shield (down and up)");
   private final NumberSetting blocks = this.size("blocks", "any block");
   private final NumberSetting other = this.size("other_items", "everything else (food, potions, pearls and the rest)");
   private final NumberSetting[] sizes = new NumberSetting[]{this.totem, this.totemPop, this.tools, this.shield, this.blocks, this.other};
   private SmallItemsModule.Kind shown;
   private final float[] seen = new float[KINDS.length];
   private final ItemStack[] samples = new ItemStack[KINDS.length];
   private long lastPopNanos;
   private long popStepNanos;

   public SmallItemsModule() {
      super("SmallItems", "Small Items", "Makes the items in your hand smaller, each kind by its own size", Category.RENDER);
      instance = this;
   }

   private NumberSetting size(String key, String what) {
      return this.register(new NumberSetting(key, "Size of " + what + ", 100 is the game's own", 50.0, 25.0, 100.0, 1.0));
   }

   private float factor(SmallItemsModule.Kind kind) {
      return Math.max(0.25F, Math.min(1.0F, this.sizes[kind.ordinal()].getFloatValue() / 100.0F));
   }

   private boolean inUse() {
      return this.isEnabled() || ModuleConfigScreen.previewing(this);
   }

   private static SmallItemsModule.Kind kindOf(ItemStack stack) {
      if (stack == null || stack.isEmpty() || stack.has(DataComponents.MAP_ID)) {
         return null;
      } else if (stack.is(Items.TOTEM_OF_UNDYING)) {
         return SmallItemsModule.Kind.TOTEM;
      } else if (isTool(stack)) {
         return SmallItemsModule.Kind.TOOLS;
      } else if (stack.getItem() instanceof ShieldItem) {
         return SmallItemsModule.Kind.SHIELD;
      } else {
         return stack.getItem() instanceof BlockItem ? SmallItemsModule.Kind.BLOCKS : SmallItemsModule.Kind.OTHER;
      }
   }

   public static float scale(ItemStack stack) {
      SmallItemsModule module = instance;
      if (module != null && module.inUse()) {
         SmallItemsModule.Kind kind = kindOf(stack);
         return kind == null ? 1.0F : module.factor(kind);
      } else {
         return 1.0F;
      }
   }

   public static float popScale(ItemStack floating) {
      SmallItemsModule module = instance;
      return module != null && floating != null && floating.is(Items.TOTEM_OF_UNDYING) && module.inUse()
         ? module.factor(SmallItemsModule.Kind.TOTEM_POP)
         : 1.0F;
   }

   private static boolean isTool(ItemStack stack) {
      return stack.is(ItemTags.SWORDS)
         || stack.is(ItemTags.AXES)
         || stack.is(ItemTags.SPEARS)
         || stack.is(Items.MACE)
         || stack.is(Items.TRIDENT)
         || stack.is(Items.BOW)
         || stack.is(Items.CROSSBOW)
         || stack.is(ItemTags.PICKAXES)
         || stack.is(ItemTags.SHOVELS)
         || stack.is(ItemTags.HOES)
         || stack.is(Items.SHEARS)
         || stack.is(Items.FISHING_ROD)
         || stack.is(Items.BRUSH)
         || stack.is(Items.FLINT_AND_STEEL);
   }

   private SmallItemsModule.Kind shownKind() {
      for (int i = 0; i < this.sizes.length; i++) {
         float now = this.sizes[i].getFloatValue();
         if (now != this.seen[i]) {
            this.seen[i] = now;
            this.shown = KINDS[i];
         }
      }

      if (this.shown == null) {
         LocalPlayer player = mc.player;
         SmallItemsModule.Kind held = player == null ? null : kindOf(player.getMainHandItem());
         this.shown = held == null ? SmallItemsModule.Kind.TOOLS : held;
      }

      return this.shown;
   }

   private static Item sampleOf(SmallItemsModule.Kind kind) {
      return switch (kind) {
         case TOTEM, TOTEM_POP -> Items.TOTEM_OF_UNDYING;
         case TOOLS -> Items.DIAMOND_SWORD;
         case SHIELD -> Items.SHIELD;
         case BLOCKS -> Items.COBBLESTONE;
         case OTHER -> Items.WATER_BUCKET;
      };
   }

   public static ItemStack lentMainHand(ItemStack real) {
      SmallItemsModule module = instance;
      if (module != null && ModuleConfigScreen.previewing(module)) {
         SmallItemsModule.Kind kind = module.shownKind();
         if (kind != SmallItemsModule.Kind.SHIELD && kind != SmallItemsModule.Kind.TOTEM_POP && kindOf(real) != kind) {
            ItemStack sample = module.samples[kind.ordinal()];
            if (sample == null) {
               sample = new ItemStack(sampleOf(kind));
               module.samples[kind.ordinal()] = sample;
            }

            return sample;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static boolean previewingShield() {
      SmallItemsModule module = instance;
      return module != null && ModuleConfigScreen.previewing(module) && module.shownKind() == SmallItemsModule.Kind.SHIELD;
   }

   @Override
   public void previewOpened() {
      for (int i = 0; i < this.sizes.length; i++) {
         this.seen[i] = this.sizes[i].getFloatValue();
      }

      this.shown = null;
      this.lastPopNanos = 0L;
      this.popStepNanos = 0L;
      ShieldModule.raise(false);
   }

   @Override
   public void previewClosed() {
      LocalPlayer player = mc.player;
      if (player != null && this.lastPopNanos != 0L && System.nanoTime() - this.lastPopNanos < 2000000000L) {
         player.resetItemActivation();
      }

      this.lastPopNanos = 0L;
      this.popStepNanos = 0L;
   }

   @Override
   public boolean previewNeedsFirstPerson() {
      return this.shownKind() != SmallItemsModule.Kind.TOTEM_POP;
   }

   @Override
   public float[] previewFocus() {
      SmallItemsModule.Kind kind = this.shownKind();
      if (kind != SmallItemsModule.Kind.TOTEM_POP && kind != SmallItemsModule.Kind.SHIELD) {
         return mc.options.mainHand().get() == HumanoidArm.LEFT ? LEFT_SIDE : RIGHT_SIDE;
      } else {
         return WHOLE_VIEW;
      }
   }

   @Override
   public String previewNote() {
      SmallItemsModule.Kind kind = this.shownKind();
      if (kind == SmallItemsModule.Kind.TOTEM_POP) {
         this.replayPop();
         return "Showing the totem pop. It plays again every few seconds.";
      } else if (kind == SmallItemsModule.Kind.SHIELD) {
         return ShieldModule.raisedInPreview() ? "Raised. Let go to lower it." : "Hold right-click here to raise it.";
      } else {
         return "Showing " + kind.shown + ". Move a slider to change what is shown.";
      }
   }

   private void replayPop() {
      LocalPlayer player = mc.player;
      long now = System.nanoTime();
      if (player != null && (this.lastPopNanos == 0L || now - this.lastPopNanos >= 2300000000L)) {
         this.lastPopNanos = now;
         player.displayItemActivation(new ItemStack(Items.TOTEM_OF_UNDYING));
      }
   }

   public static void keepPopMoving() {
      SmallItemsModule module = instance;
      if (module != null && module.lastPopNanos != 0L) {
         Minecraft game = Minecraft.getInstance();
         LocalPlayer player = game.player;
         if (player != null && game.isPaused() && ModuleConfigScreen.previewing(module)) {
            long now = System.nanoTime();
            if (module.popStepNanos == 0L) {
               module.popStepNanos = now;
            } else {
               for (int steps = 0; now - module.popStepNanos >= 50000000L; steps++) {
                  if (steps >= 5) {
                     module.popStepNanos = now;
                     break;
                  }

                  module.popStepNanos += 50000000L;
                  player.itemActivation().tick();
               }
            }
         } else {
            module.popStepNanos = 0L;
         }
      }
   }

   public static float popPartial(float partialTick) {
      SmallItemsModule module = instance;
      if (module != null && module.popStepNanos != 0L) {
         float part = (float)(System.nanoTime() - module.popStepNanos) / 5.0E7F;
         return part < 0.0F ? 0.0F : Math.min(part, 1.0F);
      } else {
         return partialTick;
      }
   }

   @Override
   public boolean previewHolds() {
      return this.shownKind() == SmallItemsModule.Kind.SHIELD;
   }

   @Override
   public void previewHeld(boolean down) {
      ShieldModule.raise(down && this.shownKind() == SmallItemsModule.Kind.SHIELD);
   }

   private enum Kind {
      TOTEM("the totem"),
      TOTEM_POP("the totem pop"),
      TOOLS("tools"),
      SHIELD("the shield"),
      BLOCKS("blocks"),
      OTHER("other items");

      final String shown;

      Kind(String shown) {
         this.shown = shown;
      }
   }
}
