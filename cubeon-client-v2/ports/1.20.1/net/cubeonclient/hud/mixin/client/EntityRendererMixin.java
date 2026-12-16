package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.cubeonclient.hud.modules.impl.render.NametagIconModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
 @ModifyVariable(method="renderNameTag",at=@At("HEAD"),argsOnly=true)
 private Component cubeonclient$tag(Component tag,Entity entity){return entity instanceof Player player?NametagIconModule.headTag(tag,player):tag;}
}
