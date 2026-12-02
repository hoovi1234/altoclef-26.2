package adris.altoclef.mixins;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PortalProcessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// 26.2: Entity#isInsidePortal was replaced by a PortalProcessor that tracks which portal the entity is in.
// WorldHelper#isInNetherPortal checks that it is a nether portal and that the entity is inside it this tick.
@Mixin(Entity.class)
public interface EntityAccessor {
    @Accessor("portalProcess")
    PortalProcessor altoclef$getPortalProcess();
}
