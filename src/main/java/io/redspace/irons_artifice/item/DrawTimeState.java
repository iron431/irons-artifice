package io.redspace.irons_artifice.item;

import com.geckolib.animatable.GeoItem;
import io.redspace.irons_artifice.registry.DataAttachmentRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The gun each hand is drawing and the entity's tickCount when it was drawn. A hand with no gun holds null.
 */
public record DrawTimeState(@Nullable Draw mainHand, @Nullable Draw offHand) {

    public static final DrawTimeState NONE = new DrawTimeState(null, null);

    public record Draw(long gunId, long startTickCount) {
    }

    public static void tick(LivingEntity living) {
        DrawTimeState state = get(living);
        DrawTimeState next = new DrawTimeState(
                nextDraw(living, InteractionHand.MAIN_HAND, state.mainHand),
                nextDraw(living, InteractionHand.OFF_HAND, state.offHand));
        if (!next.equals(state)) {
            living.setData(DataAttachmentRegistry.DRAW_TIME.get(), next);
        }
    }

    public static int remaining(LivingEntity living, InteractionHand hand) {
        ItemStack stack = living.getItemInHand(hand);
        if (!(stack.getItem() instanceof GunItem gunItem)) {
            return 0;
        }
        int drawTimeTicks = GunplayManager.compose(living, gunItem.getGun(), stack).drawTimeTicks();
        Draw draw = get(living).draw(hand);
        if (draw == null || draw.gunId != FireDelayState.gunIdOf(stack)) {
            return drawTimeTicks;
        }
        return (int) Math.max(0, drawTimeTicks - (living.tickCount - draw.startTickCount));
    }

    public static boolean isDrawing(LivingEntity living, InteractionHand hand) {
        return remaining(living, hand) > 0;
    }

    private static DrawTimeState get(LivingEntity living) {
        return living.getExistingData(DataAttachmentRegistry.DRAW_TIME.get()).orElse(NONE);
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
        return new Draw(gunId, living.tickCount);
    }

    private static long assignId(LivingEntity living, ItemStack stack) {
        if (living.level() instanceof ServerLevel level) {
            GeoItem.getOrAssignId(stack, level);
        }
        return FireDelayState.gunIdOf(stack);
    }
}
