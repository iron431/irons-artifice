package io.redspace.irons_artifice.gametest;

import io.redspace.irons_artifice.IronsArtifice;
import io.redspace.irons_artifice.item.EquipDelayState;
import io.redspace.irons_artifice.item.FireOutcome;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.item.GunplayManager;
import io.redspace.irons_artifice.item.PendingShot;
import io.redspace.irons_artifice.registry.IronsArtificeAttributes;
import io.redspace.irons_artifice.registry.IronsArtificeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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

    static void unseenGunIsDrawing(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, ORIGIN,
                TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        shooter.setItemSlot(EquipmentSlot.MAINHAND, loadedMusket());
        assertFire(helper, shooter, FireOutcome.EQUIP_DELAY_ACTIVE, "a gun swapped in this tick is still drawing");
        helper.succeed();
    }

    static void drawEndsAfterDelay(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, ORIGIN,
                TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        shooter.setItemSlot(EquipmentSlot.MAINHAND, loadedMusket());
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> assertFire(helper, shooter, FireOutcome.EQUIP_DELAY_ACTIVE, "still drawing partway through"))
                .thenIdle(10)
                .thenExecute(() -> assertFire(helper, shooter, FireOutcome.FIRED, "fires once the draw ends"))
                .thenSucceed();
    }

    static void returnToSameGunRestarts(GameTestHelper helper) {
        LivingEntity shooter = musketShooter(helper);
        ItemStack musket = shooter.getMainHandItem();
        shooter.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> shooter.setItemSlot(EquipmentSlot.MAINHAND, musket))
                .thenIdle(2)
                .thenExecute(() -> assertFire(helper, shooter, FireOutcome.EQUIP_DELAY_ACTIVE, "returning to the same gun draws it again"))
                .thenSucceed();
    }

    static void handsDrawIndependently(GameTestHelper helper) {
        LivingEntity shooter = musketShooter(helper);
        shooter.setItemSlot(EquipmentSlot.OFFHAND, TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertFalse(EquipDelayState.isDrawing(shooter, InteractionHand.MAIN_HAND), "mainhand stays drawn");
                    helper.assertTrue(EquipDelayState.isDrawing(shooter, InteractionHand.OFF_HAND), "offhand pistol is drawing");
                    assertFire(helper, shooter, FireOutcome.FIRED, "mainhand fires");
                })
                .thenIdle(18)
                .thenExecute(() -> helper.assertFalse(EquipDelayState.isDrawing(shooter, InteractionHand.OFF_HAND), "offhand draw ended"))
                .thenSucceed();
    }

    static void zeroEquipDelayFiresAtOnce(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, ORIGIN,
                TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        GunConfigTests.withGunConfig(List.of(GunConfigTests.entry(IronsArtificeItems.MUSKET.get(), "irons_artifice:equip_delay", 0)), () -> {
            shooter.setItemSlot(EquipmentSlot.MAINHAND, loadedMusket());
            assertFire(helper, shooter, FireOutcome.FIRED, "no delay, no wait");
        });
        helper.succeed();
    }

    static void equipEarlyShotQueues(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, ORIGIN,
                TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        shooter.setItemSlot(EquipmentSlot.MAINHAND, loadedMusket());
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> helper.assertFalse(GunplayManager.queueEarlyShot(shooter, TestFixtures.FORWARD), "mid-draw shot is refused"))
                .thenWaitUntil(() -> helper.assertValueEqual(EquipDelayState.remaining(shooter, InteractionHand.MAIN_HAND), 1, "draw remaining"))
                .thenExecute(() -> helper.assertTrue(GunplayManager.queueEarlyShot(shooter, TestFixtures.FORWARD), "one tick from drawn is held"))
                .thenSucceed();
    }

    static void equipEarlyShotFlushes(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, ORIGIN,
                TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        shooter.setItemSlot(EquipmentSlot.MAINHAND, loadedMusket());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(EquipDelayState.remaining(shooter, InteractionHand.MAIN_HAND), 1, "draw remaining"))
                .thenExecute(() -> GunplayManager.queueEarlyShot(shooter, TestFixtures.FORWARD))
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertValueEqual(GunItem.getMagazine(shooter.getMainHandItem()).count(), 0, "rounds left after the held shot");
                    helper.assertTrue(PendingShot.get(shooter).isEmpty(), "held shot fired when the draw ended");
                })
                .thenSucceed();
    }

    private static void assertFire(GameTestHelper helper, LivingEntity shooter, FireOutcome expected, String what) {
        helper.assertValueEqual(GunplayManager.tryFire(shooter, TestFixtures.FORWARD), expected, what);
    }

    private static ItemStack loadedMusket() {
        return TestFixtures.gunWith(IronsArtificeItems.MUSKET.get(), 1);
    }

    private static LivingEntity musketShooter(GameTestHelper helper) {
        return TestFixtures.firingShooter(helper, ORIGIN, loadedMusket());
    }

    private static void doubleEquipSpeed(LivingEntity shooter) {
        shooter.getAttribute(IronsArtificeAttributes.EQUIP_SPEED_MULTIPLIER).addTransientModifier(
                new AttributeModifier(IronsArtifice.id("test"), 1, AttributeModifier.Operation.ADD_VALUE));
    }

    private EquipDelayTests() {
    }
}
