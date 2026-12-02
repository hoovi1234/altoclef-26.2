package adris.altoclef.mixins;

import adris.altoclef.eventbus.EventBus;
import adris.altoclef.eventbus.events.ClientRenderEvent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 26.2: the HUD moved out of Gui into Hud, and drawing is done through GuiGraphicsExtractor.
@Mixin(Hud.class)
public final class ClientUIMixin {
    @Inject(
            method = "extractRenderState",
            at = @At("TAIL")
    )
    private void clientRender(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        EventBus.publish(new ClientRenderEvent(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));
    }
}
