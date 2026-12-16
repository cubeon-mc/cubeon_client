package net.cubeonclient.hud.performance;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.resources.Identifier;

public final class FastPulseDebugRecording implements DebugScreenDisplayer {
   private final DebugScreenDisplayer destination;
   private final FastPulseDebugLines<Identifier> lines = new FastPulseDebugLines<>();

   public FastPulseDebugRecording(DebugScreenDisplayer destination) {
      this.destination = destination;
   }

   public List<FastPulseDebugLines.Line<Identifier>> snapshot() {
      return this.lines.snapshot();
   }

   public void addPriorityLine(String line) {
      this.destination.addPriorityLine(line);
      this.lines.add(0, null, Collections.singletonList(line));
   }

   public void addLine(String line) {
      this.destination.addLine(line);
      this.lines.add(1, null, Collections.singletonList(line));
   }

   public void addToGroup(Identifier group, Collection<String> text) {
      this.destination.addToGroup(group, text);
      this.lines.add(2, group, text);
   }

   public void addToGroup(Identifier group, String text) {
      this.destination.addToGroup(group, text);
      this.lines.add(2, group, Collections.singletonList(text));
   }
}
