package io.redspace.irons_artifice.gametest;

import io.redspace.irons_artifice.IronsArtifice;
import io.redspace.irons_artifice.registry.IronsArtificeAttributes;
import io.redspace.irons_artifice.registry.IronsArtificeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.List;

public final class EquipDelayTests {

    private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);

    static void musketBaseEquipDelay(GameTestHelper helper) {
        LivingEntity shooter = musketShooter(helper);
        helper.assertValueEqual(TestFixtures.composedProfile(helper, shooter).equipDelayTicks(), 27, "musket equip delay");
        helper.succeed();
    }

    static void equipSpeedAttributeShortensDelay(GameTestHelper helper) {
        LivingEntity shooter = musketShooter(helper);
        doubleEquipSpeed(shooter);
        helper.assertValueEqual(TestFixtures.composedProfile(helper, shooter).equipDelayTicks(), 14,
                "27 ticks at double speed rounds to 14");
        helper.succeed();
    }

    static void configSetsEquipDelay(GameTestHelper helper) {
        LivingEntity shooter = musketShooter(helper);
        GunConfigTests.withGunConfig(List.of(GunConfigTests.entry(IronsArtificeItems.MUSKET.get(), "irons_artifice:equip_delay", 10)),
                () -> helper.assertValueEqual(TestFixtures.composedProfile(helper, shooter).equipDelayTicks(), 10,
                        "configured musket equip delay"));
        helper.succeed();
    }

    static void equipAnimationSpansDelay(GameTestHelper helper) {
        LivingEntity shooter = musketShooter(helper);
        GunConfigTests.withGunConfig(List.of(GunConfigTests.entry(IronsArtificeItems.MUSKET.get(), "irons_artifice:equip_delay", 54)),
                () -> TestFixtures.assertClose(helper, TestFixtures.composedProfile(helper, shooter).equipAnimationSpeed(), 0.5,
                        "animation stretches over a configured draw"));
        doubleEquipSpeed(shooter);
        TestFixtures.assertClose(helper, TestFixtures.composedProfile(helper, shooter).equipAnimationSpeed(), 27.0 / 14,
                "animation fits the shortened draw");
        helper.succeed();
    }

    private static LivingEntity musketShooter(GameTestHelper helper) {
        return TestFixtures.firingShooter(helper, ORIGIN, TestFixtures.gunWith(IronsArtificeItems.MUSKET.get(), 1));
    }

    private static void doubleEquipSpeed(LivingEntity shooter) {
        shooter.getAttribute(IronsArtificeAttributes.EQUIP_SPEED_MULTIPLIER).addTransientModifier(
                new AttributeModifier(IronsArtifice.id("test"), 1, AttributeModifier.Operation.ADD_VALUE));
    }

    private EquipDelayTests() {
    }
}
