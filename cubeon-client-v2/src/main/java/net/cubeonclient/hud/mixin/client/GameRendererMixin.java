package net.cubeonclient.hud.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Set;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.MenuShell;
import net.cubeonclient.hud.modules.impl.render.NoHurtCam;
import net.cubeonclient.hud.render.MenuBlur;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
   @Redirect(
      method = "processBlurEffect",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/ShaderManager;getPostChain(Lnet/minecraft/resources/Identifier;Ljava/util/Set;)Lnet/minecraft/client/renderer/PostChain;"
      ),
      require = 0
   )
   private PostChain cubeonclient$menuBlur(ShaderManager shaders, Identifier id, Set<Identifier> targets) {
      Identifier own = MenuShell.blurRecipe();
      if (own != null) {
         try {
            PostChain chain = shaders.getPostChain(own, targets);
            if (chain != null && (!own.equals(MenuBlur.RECIPE) || MenuBlur.tune(chain, MenuShell.blurShare()))) {
               return chain;
            }
         } catch (RuntimeException var6) {
         }

         MenuShell.blurRecipeFailed();
      }

      return shaders.getPostChain(id, targets);
   }

   @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
   private void onBobHurt(CameraRenderState cameraRenderState, PoseStack poseStack, CallbackInfo ci) {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null) {
         NoHurtCam noHurtCam = mm.getModule(NoHurtCam.class);
         if (noHurtCam != null && noHurtCam.isEnabled()) {
            ci.cancel();
         }
      }
   }
}
