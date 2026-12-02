package adris.altoclef.mixins;

import adris.altoclef.eventbus.EventBus;
import adris.altoclef.eventbus.events.SendChatEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 26.2: LocalPlayer#chat(String) no longer exists. Plain chat messages (anything that is not a "/" command)
// from the chat screen and from AltoClef's MessageSender now go through ClientPacketListener#sendChat.
@Mixin(ClientPacketListener.class)
public final class ChatInputMixin {
    @Inject(
            method = "sendChat",
            at = @At("HEAD"),
            cancellable = true
    )
    private void sendChatMessage(String msg, CallbackInfo ci) {
        SendChatEvent event = new SendChatEvent(msg);
        EventBus.publish(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
