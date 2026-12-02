package adris.altoclef.mixins;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// 26.2: the AbstractArrow#inGround field became the protected AbstractArrow#isInGround() method.
@Mixin(AbstractArrow.class)
public interface PersistentProjectileEntityAccessor {
    @Invoker("isInGround")
    boolean altoclef$isInGround();
}
