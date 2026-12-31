package io.redspace.irons_artifice.utils;

import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.ValueModifier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.scores.Team;
import org.jspecify.annotations.Nullable;

import java.text.DecimalFormat;

public class Utils {
    public static final DecimalFormat DECIMAL_FORMAT = ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT;

    public static Vec3 reflect(Vec3 direction, Vec3 normal) {
        return direction.subtract(normal.scale(2 * normal.dot(direction)));
    }

    public static Component formatValueModifierDescription(ValueModifier valueModifier, ComponentType<?> componentType) {
        return formatValueModifierDescription(valueModifier, getComponentTranslate(componentType), componentType.sentiment());
    }

    public static Component getComponentTranslate(ComponentType<?> componentType) {
        return Component.translatable(String.format("%s.component_type.%s", componentType.getName().getNamespace(), componentType.getName().getPath()));
    }

    /**
     * @deprecated renders as {@link ComponentType.Sentiment#NEUTRAL}; pass the component or its sentiment
     */
    @Deprecated
    public static Component formatValueModifierDescription(ValueModifier valueModifier, Component valueName) {
        return formatValueModifierDescription(valueModifier, valueName, ComponentType.Sentiment.NEUTRAL);
    }

    public static Component formatValueModifierDescription(ValueModifier valueModifier, Component valueName, ComponentType.Sentiment sentiment) {
        double value = valueModifier.amount();
        String identifier = value < 0 ? "minus" : "plus";
        if (valueModifier.operation() != ValueModifier.Operation.ADD) {
            identifier += "_percent";
            value = (1 + value) * 100;
        } else {
            value = Math.abs(value);
        }
        boolean decrease = valueModifier.amount() < 0;
        ChatFormatting color = switch (sentiment) {
            case POSITIVE -> decrease ? ChatFormatting.RED : ChatFormatting.GREEN;
            case NEGATIVE -> decrease ? ChatFormatting.GREEN : ChatFormatting.RED;
            case NEUTRAL -> ChatFormatting.YELLOW;
        };
        return Component.translatable(String.format("irons_artifice.value_modifier.%s", identifier), ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(value), valueName).withStyle(color);
    }

    /**
     * @return Uniformly distributed unit vector pointing within a cone of full range: 2 * degreeRadius
     */
    public static Vec3 directionWithinCone(Vec3 axis, float degreeRadius, RandomSource random) {
        // get orthonormal basis
        Vec3 n = axis.normalize();
        Vec3 vec3 = Math.abs(n.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = n.cross(vec3).normalize();
        Vec3 v = n.cross(u).normalize();

        // use dot product manipulation to limit range via cosine of the half angle
        float cosHalf = Mth.cos(degreeRadius * Mth.DEG_TO_RAD);
        // uniformly distribute distance from axis (1 == perfectly aligned, as per dot product)
        float z = Mth.lerp(random.nextFloat(), cosHalf, 1f);
        // trig identity to get sine from sin^2
        float r = Mth.sqrt(1f - z * z);
        float phi = random.nextFloat() * Mth.TWO_PI;
        float cosPhi = Mth.cos(phi);
        float sinPhi = Mth.sin(phi);
        // apply random directionality
        return n.scale(z).add(u.scale(r * cosPhi)).add(v.scale(r * sinPhi)).normalize();
    }

    public static void spawnParticles(Level level, ParticleOptions particle, double x, double y, double z, int count, double deltaX, double deltaY, double deltaZ, double speed, boolean force) {
        level.getServer().getPlayerList().getPlayers().forEach(player -> ((ServerLevel) level).sendParticles(player, particle, force, force, x, y, z, count, deltaX, deltaY, deltaZ, speed));
    }

    public static Vec3 randomVec3(double scale) {
        return new Vec3(
                (Math.random() - 0.5) * 2 * scale,
                (Math.random() - 0.5) * 2 * scale,
                (Math.random() - 0.5) * 2 * scale
        );
    }

    public static float triangleInterpolate(float x, float start, float peak, float end) {
        if (x <= start || x >= end) {
            return 0.0f;
        }
        if (x <= peak) {
            return (x - start) / (peak - start);
        } else {
            return (end - x) / (end - peak);
        }
    }

    public static double mapClamped(
            double value,
            double inputMin,
            double inputMax,
            double outputMin,
            double outputMax
    ) {
        return Mth.lerp(
                Mth.clamp((value - inputMin) / (inputMax - inputMin), 0, 1),
                outputMin,
                outputMax
        );
    }

    public static boolean canHarm(@Nullable Entity attacker, @Nullable Entity target) {
        if (attacker == null || target == null) {
            return true;
        }
        if (!target.isAlive()) {
            return false;
        }
        if (!canHarmDirect(attacker, target)) {
            return false;
        }
        Entity current = target;
        for (int depth = 0; depth < 8 && current instanceof OwnableEntity ownableEntity; depth++) {
            Entity owner = ownableEntity.getOwner();
            if (owner == null || owner == current) {
                break;
            }
            if (!canHarmDirect(attacker, owner)) {
                return false;
            }
            current = owner;
        }
        return true;
    }

    private static boolean canHarmDirect(Entity attacker, Entity target) {
        if (attacker == target) {
            return false;
        }
        if (target instanceof Player targetPlayer && attacker instanceof Player attackerPlayer) {
            if (!attackerPlayer.canHarmPlayer(targetPlayer) || !targetPlayer.canHarmPlayer(attackerPlayer)) {
                return false;
            }
        }
        Team attackerTeam = attacker.getTeam();
        Team targetTeam = target.getTeam();
        if (attackerTeam != null && attackerTeam.isAlliedTo(targetTeam)) {
            return attackerTeam.isAllowFriendlyFire();
        }
        return !target.isAlliedTo(attacker) && !attacker.isAlliedTo(target);
    }

    public static boolean hasLineOfSight(Entity a, Entity b) {
        return a.level().clip(new ClipContext(a.getBoundingBox().getCenter(), b.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }
}
