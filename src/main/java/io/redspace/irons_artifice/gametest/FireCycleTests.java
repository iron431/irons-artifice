package io.redspace.irons_artifice.gametest;

import com.geckolib.animatable.GeoItem;
import io.redspace.irons_artifice.data.FireCycleCue;
import io.redspace.irons_artifice.data.FireCycleCueStack;
import io.redspace.irons_artifice.data.FireCycleEffect;
import io.redspace.irons_artifice.item.FireDelayState;
import io.redspace.irons_artifice.registry.IronsArtificeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class FireCycleTests {

    static void drawnGunIgnoresAnotherGunsCycle(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, new BlockPos(1, 1, 1),
                TestFixtures.gunWith(IronsArtificeItems.ARQUEBUS.get(), 1));
        ItemStack musket = TestFixtures.gunWith(IronsArtificeItems.MUSKET.get(), 1);
        GeoItem.getOrAssignId(musket, helper.getLevel());
        FireDelayState.start(shooter, musket, 2, 1f);
        FireDelayState.tick(shooter, IronsArtificeItems.ARQUEBUS.get(), helper.getLevel());
        helper.assertValueEqual(FireDelayState.get(shooter).cueIndex(), 0, "drawn gun's cues played");
        helper.succeed();
    }

    static void cueAtStartPlaysOncePerCycle(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, new BlockPos(1, 1, 1),
                TestFixtures.gunWith(IronsArtificeItems.ARQUEBUS.get(), 1));
        for (int duration : new int[]{1, 2, 20}) {
            int[] played = {0};
            FireCycleCueStack cues = FireCycleCueStack.of(new FireCycleCue(0f, recorder(played)));
            int next = 0;
            for (int tick = 1; tick <= duration; tick++) {
                next = cues.playDueCues(shooter, (float) tick / duration, next, 1f);
            }
            helper.assertValueEqual(played[0], 1, "cues played over " + duration + " ticks");
        }
        helper.succeed();
    }

    private static FireCycleEffect recorder(int[] played) {
        return (level, shooter, pitchMultiplier) -> played[0]++;
    }
}
