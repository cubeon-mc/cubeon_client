package net.cubeonclient.hud.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class LiveViewPipeline {
    public static final RenderPipeline OPAQUE = create();

    private static RenderPipeline create() {
        RenderPipeline source = RenderPipelines.GUI_OPAQUE_TEXTURED_BACKGROUND;
        var builder = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("cubeon-client", "pipeline/live_view"))
                .withVertexShader(source.getVertexShader())
                .withFragmentShader(Identifier.fromNamespaceAndPath("cubeon-client", "core/live_view"))
                .withCull(source.isCull()).withPolygonMode(source.getPolygonMode())
                .withDepthTestFunction(source.getDepthTestFunction())
                .withDepthWrite(source.isWriteDepth())
                .withVertexFormat(source.getVertexFormat(), source.getVertexFormatMode());
        source.getSamplers().forEach(builder::withSampler);
        source.getUniforms().forEach(uniform -> builder.withUniform(uniform.name(), uniform.type()));
        source.getBlendFunction().ifPresent(builder::withBlend);
        return builder.build();
    }
}
