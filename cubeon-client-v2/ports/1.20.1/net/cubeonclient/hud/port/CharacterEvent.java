package net.cubeonclient.hud.port;
public record CharacterEvent(int codepoint, int modifiers) {
    public String codepointAsString() { return new String(Character.toChars(codepoint)); }
    public boolean isAllowedChatCharacter() { return net.minecraft.SharedConstants.isAllowedChatCharacter((char)codepoint); }
}
