package adris.altoclef.mixins;

import adris.altoclef.eventbus.EventBus;
import adris.altoclef.eventbus.events.ChatMessageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;
import net.minecraft.client.gui.chat.StandardChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;


@Mixin(StandardChatListener.class)
public final class ChatReadMixin {

    @Inject(
            method = "handle",
            at = @At("HEAD")
    )
    private void onChatMessage(ChatType messageType, Component message, UUID senderUuid, CallbackInfo ci) {
        ChatMessageEvent evt = new ChatMessageEvent(messageType, message);
        EventBus.publish(evt);
    }
}