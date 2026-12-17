package io.redspace.irons_artifice.item;

import com.geckolib.animatable.GeoItem;
import io.redspace.irons_artifice.registry.DataAttachmentRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The gun each hand is drawing and the game tick its draw started. A hand with no gun holds null.
 */
public record EquipDelayState(@Nullable Draw mainHand, @Nullable Draw offHand) {

    public static final EquipDelayState NONE = new EquipDelayState(null, null);

    /** Far enough back that no equip delay outlasts it. */
    private static final long LONG_AGO = Long.MIN_VALUE / 2;

    public record Draw(long gunId, long startTick) {
    }

    public static void tick(LivingEntity living) {
        EquipDelayState state = get(living);
        EquipDelayState next = new EquipDelayState(
                nextDraw(living, InteractionHand.MAIN_HAND, state.mainHand),
                nextDraw(living, InteractionHand.OFF_HAND, state.offHand));
        if (!next.equals(state)) {
            living.setData(DataAttachmentRegistry.EQUIP_DELAY.get(), next);
        }
    }

    public static int remaining(LivingEntity living, InteractionHand hand) {
        ItemStack stack = living.getItemInHand(hand);
        if (!(stack.getItem() instanceof GunItem gunItem)) {
            return 0;
        }
        int equipDelayTicks = GunplayManager.compose(living, gunItem.getGun(), stack).equipDelayTicks();
        Draw draw = get(living).draw(hand);
        if (draw == null || draw.gunId != FireDelayState.gunIdOf(stack)) {
            return equipDelayTicks;
        }
        long elapsed = living.level().getGameTime() - draw.startTick;
        return (int) Math.max(0, equipDelayTicks - elapsed);
    }

    public static boolean isDrawing(LivingEntity living, InteractionHand hand) {
        return remaining(living, hand) > 0;
    }

    public static void markDrawn(LivingEntity living, InteractionHand hand) {
        ItemStack stack = living.getItemInHand(hand);
        if (!(stack.getItem() instanceof GunItem)) {
            return;
        }
        Draw drawn = new Draw(assignId(living, stack), LONG_AGO);
        EquipDelayState state = get(living);
        living.setData(DataAttachmentRegistry.EQUIP_DELAY.get(), hand == InteractionHand.MAIN_HAND
                ? new EquipDelayState(drawn, state.offHand)
                : new EquipDelayState(state.mainHand, drawn));
    }

    private static EquipDelayState get(LivingEntity living) {
        return living.getData(DataAttachmentRegistry.EQUIP_DELAY.get());
    }

    private @Nullable Draw draw(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? mainHand : offHand;
    }

    private static @Nullable Draw nextDraw(LivingEntity living, InteractionHand hand, @Nullable Draw current) {
        ItemStack stack = living.getItemInHand(hand);
        if (!(stack.getItem() instanceof GunItem)) {
            return null;
        }
        long gunId = assignId(living, stack);
        if (current != null && current.gunId == gunId) {
            return current;
        }
        return new Draw(gunId, living.level().getGameTime());
    }

    private static long assignId(LivingEntity living, ItemStack stack) {
        if (living.level() instanceof ServerLevel level) {
            GeoItem.getOrAssignId(stack, level);
        }
        return FireDelayState.gunIdOf(stack);
    }
}
