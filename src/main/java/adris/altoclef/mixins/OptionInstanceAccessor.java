package adris.altoclef.mixins;

import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// 26.2: options are OptionInstances and OptionInstance#set rejects values outside the option's range
// (gamma is limited to 0..1). In 1.18.2 AltoClef assigned Options#gamma directly, so @gamma accepted any value.
@Mixin(OptionInstance.class)
public interface OptionInstanceAccessor {
    @Accessor("value")
    void altoclef$setValueUnchecked(Object value);
}
