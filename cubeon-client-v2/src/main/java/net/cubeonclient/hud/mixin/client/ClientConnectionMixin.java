package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.layout.WaypointWorldSeed;
import net.cubeonclient.hud.modules.impl.hud.ComboCounter;
import net.cubeonclient.hud.modules.impl.render.WaypointsModule;
import net.cubeonclient.hud.network.PingProbe;
import net.cubeonclient.hud.network.TpsTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import net.minecraft.world.damagesource.DamageTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientConnectionMixin {
   @Inject(method = "handlePlayerCombatKill", at = @At("TAIL"))
   private void cubeonclient$realmDeath(ClientboundPlayerCombatKillPacket packet, CallbackInfo ci) {
      ModuleManager manager = ModuleManager.getInstance();
      if (manager != null) {
         WaypointsModule waypoints = manager.getModule(WaypointsModule.class);
         if (waypoints != null) {
            waypoints.onServerDeath(packet.playerId());
         }
      }
   }

   @Inject(method = "handleAddObjective", at = @At("TAIL"))
   private void cubeonclient$realmObjective(ClientboundSetObjectivePacket packet, CallbackInfo ci) {
      WaypointWorldSeed.sidebarUpdated(Minecraft.getInstance().level);
   }

   @Inject(method = "handleSetDisplayObjective", at = @At("TAIL"))
   private void cubeonclient$realmDisplay(ClientboundSetDisplayObjectivePacket packet, CallbackInfo ci) {
      WaypointWorldSeed.sidebarUpdated(Minecraft.getInstance().level);
   }

   @Inject(method = "handleLogin", at = @At("TAIL"))
   private void cubeonclient$realmLogin(ClientboundLoginPacket packet, CallbackInfo ci) {
      WaypointWorldSeed.received(
         Minecraft.getInstance().level, packet.commonPlayerSpawnInfo().seed(), packet.commonPlayerSpawnInfo().dimension().toString(), true
      );
   }

   @Inject(method = "handleRespawn", at = @At("TAIL"))
   private void cubeonclient$realmRespawn(ClientboundRespawnPacket packet, CallbackInfo ci) {
      WaypointWorldSeed.received(
         Minecraft.getInstance().level, packet.commonPlayerSpawnInfo().seed(), packet.commonPlayerSpawnInfo().dimension().toString(), false
      );
   }

   @Inject(method = "handlePongResponse", at = @At("HEAD"), cancellable = true)
   private void cubeonclient$ping(ClientboundPongResponsePacket packet, CallbackInfo ci) {
      PingProbe.CLIENT.receive(this, packet.time(), System.nanoTime());
      if (PingProbe.CLIENT.owns(packet.time())) {
         ci.cancel();
      }
   }

   @Inject(method = "handleSetTime", at = @At("TAIL"))
   private void cubeonclient$sampleTime(ClientboundSetTimePacket packet, CallbackInfo ci) {
      TpsTracker.SERVER.sample(this, packet.gameTime(), System.nanoTime());
   }

   @Inject(method = "handleDamageEvent", at = @At("TAIL"))
   private void cubeonclient$damageEvent(ClientboundDamageEventPacket packet, CallbackInfo ci) {
      ComboCounter combo = ComboCounter.getInstance();
      if (combo != null && combo.isEnabled()) {
         combo.onDamageEvent(packet.entityId(), packet.sourceCauseId(), packet.sourceType().is(DamageTypes.GENERIC));
      }
   }

   @Inject(method = "handlePlayerInfoUpdate", at = @At("TAIL"), require = 0)
   private void onPlayerInfoUpdate(ClientboundPlayerInfoUpdatePacket packet, CallbackInfo ci) {
      if (packet.actions().contains(Action.ADD_PLAYER)) {
         ;
      }
   }
}
