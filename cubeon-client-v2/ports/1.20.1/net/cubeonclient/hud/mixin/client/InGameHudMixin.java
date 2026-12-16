package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.cubeonclient.hud.CubeOnClientMod;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.hud.FPSModule;
import net.cubeonclient.hud.modules.impl.hud.PotionHUD;
import net.cubeonclient.hud.modules.impl.render.Crosshair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Gui.class)
public class InGameHudMixin {
 @Shadow @Final private Minecraft minecraft;
 @Inject(method="render",at=@At("HEAD")) private void cubeonclient$frame(CallbackInfo ci){FPSModule.onFrame();}
 @Inject(method="render",at=@At("TAIL")) private void cubeonclient$hud(GuiGraphics graphics,float tick,CallbackInfo ci){
  var instance=CubeOnClientMod.getInstance();if(!minecraft.options.hideGui&&instance!=null&&instance.getRenderManager()!=null)instance.getRenderManager().onRenderHudDirect(graphics,tick);
 }
 @Inject(method="renderCrosshair",at=@At("HEAD"),cancellable=true) private void cubeonclient$crosshair(GuiGraphics graphics,CallbackInfo ci){
  var manager=ModuleManager.getInstance();var module=manager==null?null:manager.getModule(Crosshair.class);
  if(module!=null&&module.isEnabled()){module.drawInPlace(graphics,minecraft.getWindow().getGuiScaledWidth()/2,minecraft.getWindow().getGuiScaledHeight()/2);ci.cancel();}
 }
 @Inject(method="renderEffects",at=@At("HEAD"),cancellable=true) private void cubeonclient$effects(GuiGraphics graphics,CallbackInfo ci){
  var manager=ModuleManager.getInstance();var module=manager==null?null:manager.getModule(PotionHUD.class);if(module!=null&&module.replacesVanillaIcons())ci.cancel();
 }
}
