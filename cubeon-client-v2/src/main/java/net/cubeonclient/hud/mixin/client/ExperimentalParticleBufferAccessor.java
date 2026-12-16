package net.cubeonclient.hud.mixin.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BufferBuilder.class)
public interface ExperimentalParticleBufferAccessor {
   @Accessor("format")
   VertexFormat cubeonclient$format();
}
