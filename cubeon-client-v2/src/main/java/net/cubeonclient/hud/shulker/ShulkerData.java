package net.cubeonclient.hud.shulker;

import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

public record ShulkerData(Component title, NonNullList<ItemStack> items, DyeColor colour, ItemStack source) implements TooltipComponent {
}
