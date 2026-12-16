package net.cubeonclient.hud.port;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.Tag;
import java.util.Optional;
/** Local Cubeon actions stay inside the existing chat click interceptor. */
public final class ClassicClick extends ClickEvent {
 private final ResourceLocation id;private final Optional<Tag> payload;
 public ClassicClick(ResourceLocation id,Optional<Tag> payload){super(Action.RUN_COMMAND,"cubeon-local:"+id);this.id=id;this.payload=payload;}
 public ResourceLocation id(){return id;}
 public Optional<Tag> payload(){return payload;}
}
