package net.cubeonclient.client.account.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface FriendUpdateAccessor {
   @Accessor("remoteFriendListUpdateHandler")
   RemoteFriendListUpdateHandler cubeonclient$getFriendUpdates();

   @Mutable
   @Accessor("remoteFriendListUpdateHandler")
   void cubeonclient$setFriendUpdates(RemoteFriendListUpdateHandler var1);
}
