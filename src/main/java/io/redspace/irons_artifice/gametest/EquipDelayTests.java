package io.redspace.irons_artifice.gametest;

import io.redspace.irons_artifice.IronsArtifice;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.data.Value;
import io.redspace.irons_artifice.gun.Guns;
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

    static void gunEquipSpeedShortensDelay(GameTestHelper helper) {
        LivingEntity shooter = musketShooter(helper);
        helper.assertValueEqual(TestFixtures.composedProfile(helper, shooter).equipDelayTicks(), musketDrawTicks(0), "musket equip delay");
        helper.succeed();
    }

    static void equipSpeedAttributeShortensDelay(GameTestHelper helper) {
        LivingEntity shooter = musketShooter(helper);
        addEquipSpeed(shooter);
        helper.assertValueEqual(TestFixtures.composedProfile(helper, shooter).equipDelayTicks(), musketDrawTicks(1), "sped-up musket equip delay");
        helper.succeed();
    }

    static void equipAnimationSpansDelay(GameTestHelper helper) {
        LivingEntity shooter = musketShooter(helper);
        double animationTicks = musketBase(ShotComponents.EQUIP_DELAY);
        double configuredTicks = Math.round(54 / musketBase(ShotComponents.EQUIP_SPEED_MULTIPLIER));
        GunConfigTests.withGunConfig(List.of(GunConfigTests.entry(IronsArtificeItems.MUSKET.get(), "irons_artifice:equip_delay", 54)),
                () -> TestFixtures.assertClose(helper, TestFixtures.composedProfile(helper, shooter).equipAnimationSpeed(),
                        animationTicks / configuredTicks, "animation stretches over a configured draw"));
        addEquipSpeed(shooter);
        TestFixtures.assertClose(helper, TestFixtures.composedProfile(helper, shooter).equipAnimationSpeed(),
                animationTicks / musketDrawTicks(1), "animation fits the shortened draw");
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
        int drawTicks = musketDrawTicks(0);
        helper.startSequence()
                .thenIdle(drawTicks - 2)
                .thenExecute(() -> assertFire(helper, shooter, FireOutcome.EQUIP_DELAY_ACTIVE, "still drawing partway through"))
                .thenIdle(3)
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

    static void midDrawShotNotHeld(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, ORIGIN,
                TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        shooter.setItemSlot(EquipmentSlot.MAINHAND, loadedMusket());
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    GunplayManager.fireOrHold(shooter, TestFixtures.FORWARD);
                    helper.assertTrue(PendingShot.get(shooter).isEmpty(), "mid-draw shot is not held");
                })
                .thenSucceed();
    }

    static void shotHeldUntilDrawn(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, ORIGIN,
                TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        shooter.setItemSlot(EquipmentSlot.MAINHAND, loadedMusket());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(EquipDelayState.remaining(shooter, InteractionHand.MAIN_HAND), 1, "draw remaining"))
                .thenExecute(() -> {
                    GunplayManager.fireOrHold(shooter, TestFixtures.FORWARD);
                    helper.assertFalse(PendingShot.get(shooter).isEmpty(), "one tick from drawn is held");
                })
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

    private static double musketBase(ComponentType<Value> type) {
        return Guns.MUSKET.baseProfile().getOrDefault(type).compute();
    }

    private static int musketDrawTicks(double addedEquipSpeed) {
        return (int) Math.round(musketBase(ShotComponents.EQUIP_DELAY) / (musketBase(ShotComponents.EQUIP_SPEED_MULTIPLIER) + addedEquipSpeed));
    }

    private static void addEquipSpeed(LivingEntity shooter) {
        shooter.getAttribute(IronsArtificeAttributes.EQUIP_SPEED_MULTIPLIER).addTransientModifier(
                new AttributeModifier(IronsArtifice.id("test"), 1, AttributeModifier.Operation.ADD_VALUE));
    }

    private EquipDelayTests() {
    }
}
