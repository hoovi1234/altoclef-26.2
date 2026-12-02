package adris.altoclef.eventbus.events;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ClientRenderEvent {
    public GuiGraphicsExtractor graphics;
    public float tickDelta;

    public ClientRenderEvent(GuiGraphicsExtractor graphics, float tickDelta) {
        this.graphics = graphics;
        this.tickDelta = tickDelta;
    }
}
