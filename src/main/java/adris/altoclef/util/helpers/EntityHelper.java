package adris.altoclef.util.helpers;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import adris.altoclef.AltoClef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Helper functions to interpret entity state
 */
public class EntityHelper {

    public static final double ENTITY_GRAVITY = 0.08; // per second

    public static boolean isAngryAtPlayer(AltoClef mod, Entity mob) {
        boolean hostile = isGenerallyHostileToPlayer(mod, mob);
        if (mob instanceof LivingEntity entity) {
            return hostile && entity.hasLineOfSight(mod.getPlayer());
        }
        return hostile;
    }

    public static boolean isGenerallyHostileToPlayer(AltoClef mod, Entity hostile) {
        // TODO: Ignore on Peaceful difficulty.
        LocalPlayer player = Minecraft.getInstance().player;
        // NOTE: These do not work.
        if (hostile instanceof EnderMan enderman) {
            // 26.2: isPreventingPlayerRest needs a ServerLevel. Monster's default (what EnderMan used in 1.18.2) was always true.
            return enderman.isCreepy();
        }
        if (hostile instanceof Piglin) {
            // Angry if we're not wearing gold
            return !StorageHelper.isArmorEquipped(mod, ItemHelper.GOLDEN_ARMORS);
        }
        if (hostile instanceof ZombifiedPiglin zombie) {
            // Will ALWAYS be false.
            // 26.2: isPreventingPlayerRest/isAngryAt need a ServerLevel and the client never knows the anger target,
            // so like in 1.18.2 this stays false.
            return false;
        }
        return !isTradingPiglin(hostile);
    }

    public static boolean isTradingPiglin(Entity entity) {
        if (entity instanceof Piglin pig) {
            for (ItemStack stack : new ItemStack[]{pig.getItemBySlot(EquipmentSlot.MAINHAND), pig.getItemBySlot(EquipmentSlot.OFFHAND)}) {
                if (stack.getItem().equals(Items.GOLD_INGOT)) {
                    // We're trading with this one, ignore it.
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Calculate the resulting damage dealt to a player as a result of some damage.
     * If this player were to receive this damage, the player's health will be subtracted by the resulting value.
     */
    public static double calculateResultingPlayerDamage(Player player, DamageSource source, double damageAmount) {
        // Copied logic from `PlayerEntity.applyDamage`

        // 26.2: the vanilla damage pipeline (isInvulnerableTo, enchantment protection) needs a ServerLevel, which the
        // client does not have. This reproduces the 1.18.2 client-side estimate with damage type tags instead.
        if (player.isRemoved() || (player.getAbilities().invulnerable && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)))
            return 0;

        // Armor Base
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            damageAmount = CombatRules.getDamageAfterAbsorb(player, (float) damageAmount, source, (float) player.getArmorValue(), (float) player.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        }

        // Enchantments & Potions
        if (!source.is(DamageTypeTags.BYPASSES_EFFECTS)) {
            int k;
            if (player.hasEffect(MobEffects.RESISTANCE) && !source.is(DamageTypeTags.BYPASSES_RESISTANCE)) {
                //noinspection ConstantConditions
                k = (player.getEffect(MobEffects.RESISTANCE).getAmplifier() + 1) * 5;
                int j = 25 - k;
                double f = damageAmount * (double)j;
                double g = damageAmount;
                damageAmount = Math.max(f / 25.0F, 0.0F);
            }

            if (damageAmount <= 0.0) {
                damageAmount = 0.0;
            } else if (!source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) {
                k = getArmorProtection(player, source);
                if (k > 0) {
                    damageAmount = CombatRules.getDamageAfterMagicAbsorb((float)damageAmount, (float)k);
                }
            }
        }

        // Absorption
        damageAmount = Math.max(damageAmount - player.getAbsorptionAmount(), 0.0F);
        return damageAmount;
    }

    /**
     * Client-side estimate of the armor enchantment protection value (1.18.2 ProtectionEnchantment rules):
     * protection 1 per level, fire/blast/projectile protection 2 per level against their damage, feather falling 3 per level.
     */
    private static int getArmorProtection(Player player, DamageSource source) {
        int total = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
            ItemStack armor = player.getItemBySlot(slot);
            total += getEnchantmentLevel(player, Enchantments.PROTECTION, armor);
            if (source.is(DamageTypeTags.IS_FIRE))
                total += 2 * getEnchantmentLevel(player, Enchantments.FIRE_PROTECTION, armor);
            if (source.is(DamageTypeTags.IS_EXPLOSION))
                total += 2 * getEnchantmentLevel(player, Enchantments.BLAST_PROTECTION, armor);
            if (source.is(DamageTypeTags.IS_PROJECTILE))
                total += 2 * getEnchantmentLevel(player, Enchantments.PROJECTILE_PROTECTION, armor);
            if (source.is(DamageTypeTags.IS_FALL))
                total += 3 * getEnchantmentLevel(player, Enchantments.FEATHER_FALLING, armor);
        }
        return total;
    }

    private static int getEnchantmentLevel(Player player, ResourceKey<Enchantment> key, ItemStack stack) {
        return player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key)
                .map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack))
                .orElse(0);
    }
}
