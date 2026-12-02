package adris.altoclef.mixins;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// DISABLED for 26.2 (removed from altoclef.mixins.json): MultiPlayerGameMode#sendBlockAction no longer exists.
// Block actions are now built inline with a prediction sequence number (startPrediction), so there is no method to
// invoke. Nothing in AltoClef calls doSendPlayerAction, so disabling it changes no behaviour. See PORTING_NOTES.md.
@Mixin(MultiPlayerGameMode.class)
public interface ClientPlayerInteractionAccessor {
    @Invoker("sendBlockAction")
    void doSendPlayerAction(ServerboundPlayerActionPacket.Action action, BlockPos pos, Direction direction);

}
