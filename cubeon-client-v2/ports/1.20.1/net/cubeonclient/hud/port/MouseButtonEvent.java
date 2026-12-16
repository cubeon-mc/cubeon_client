package net.cubeonclient.hud.port;
public record MouseButtonEvent(double x, double y, MouseButtonInfo buttonInfo) {
    public int button() { return buttonInfo.button(); }
    public int modifiers() { return buttonInfo.modifiers(); }
}
