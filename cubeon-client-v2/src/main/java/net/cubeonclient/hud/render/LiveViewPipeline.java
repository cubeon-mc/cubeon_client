package net.cubeonclient.hud.render;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Builder;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import java.util.Optional;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class LiveViewPipeline {
   public static final RenderPipeline OPAQUE = create();

   private LiveViewPipeline() {
   }

   private static RenderPipeline create() {
      RenderPipeline source = RenderPipelines.GUI_OPAQUE_TEXTURED_BACKGROUND;
      Builder builder = RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("cubeon-client", "pipeline/live_view"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("cubeon-client", "core/live_view"))
         .withCull(source.isCull())
         .withPolygonMode(source.getPolygonMode());
      builder.withVertexShader((Identifier)source.getShaders().get(ShaderType.VERTEX))
         .withDepthStencilState(Optional.ofNullable(source.getDepthStencilState()))
         .withColorTargetState((ColorTargetState)source.getColorTargetStates().getFirst())
         .withVertexBinding(0, source.getVertexFormatBinding(0))
         .withPrimitiveTopology(source.getPrimitiveTopology());
      source.getBindGroupLayouts().forEach(builder::withBindGroupLayout);
      return builder.build();
   }
}
