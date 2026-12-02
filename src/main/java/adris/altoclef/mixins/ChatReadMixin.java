package adris.altoclef.mixins;

import adris.altoclef.eventbus.EventBus;
import adris.altoclef.eventbus.events.ChatMessageEvent;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 26.2: StandardChatListener#handle is gone. Incoming chat is split across ChatListener's player, disguised and
// system message handlers. Publish the decorated text (e.g. "<name> whispers to you: hi") like 1.18.2 did.
@Mixin(ChatListener.class)
public final class ChatReadMixin {

    @Inject(
            method = "handlePlayerChatMessage",
            at = @At("HEAD")
    )
    private void onPlayerChatMessage(PlayerChatMessage message, GameProfile sender, ChatType.Bound boundChatType, CallbackInfo ci) {
        EventBus.publish(new ChatMessageEvent(boundChatType, boundChatType.decorate(message.decoratedContent())));
    }

    @Inject(
            method = "handleDisguisedChatMessage",
            at = @At("HEAD")
    )
    private void onDisguisedChatMessage(Component message, ChatType.Bound boundChatType, CallbackInfo ci) {
        EventBus.publish(new ChatMessageEvent(boundChatType, boundChatType.decorate(message)));
    }

    @Inject(
            method = "handleSystemMessage",
            at = @At("HEAD")
    )
    private void onSystemMessage(Component message, boolean remote, CallbackInfo ci) {
        EventBus.publish(new ChatMessageEvent(null, message));
    }
}
