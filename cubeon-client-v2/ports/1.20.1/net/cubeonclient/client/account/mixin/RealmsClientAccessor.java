package net.cubeonclient.client.account.mixin;
import com.mojang.realmsclient.client.RealmsClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(RealmsClient.class)
public interface RealmsClientAccessor {
 @Invoker("<init>") static RealmsClient cubeonclient$create(String session,String name,Minecraft client){throw new AssertionError();}
}
