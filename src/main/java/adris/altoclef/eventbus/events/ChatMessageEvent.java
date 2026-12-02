package adris.altoclef.eventbus.events;

import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;

/**
 * Whenever chat appears
 */
public class ChatMessageEvent {
    /** The bound chat type of a player message, or null for a system message (26.2 has no ChatType.SYSTEM). */
    public ChatType.Bound messageType;
    public Component message;

    public ChatMessageEvent(ChatType.Bound messageType, Component message) {
        this.messageType = messageType;
        this.message = message;
    }
}
