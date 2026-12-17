package io.redspace.irons_artifice.gametest;

import io.redspace.irons_artifice.IronsArtifice;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.data.ValueModifier;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.DrawTimeState;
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

public final class DrawTimeTests {

    private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);

    static void gunDrawSpeedShortensDrawTime(GameTestHelper helper) {
        ShotProfile profile = TestFixtures.composedProfile(helper, musketShooter(helper));
        int normalTicks = profile.drawTimeTicks();
        profile.modifyValue(ShotComponents.DRAW_SPEED_MULTIPLIER, new ValueModifier(1, ValueModifier.Operation.MULTIPLY_TOTAL));
        helper.assertTrue(Math.abs(profile.drawTimeTicks() * 2 - normalTicks) <= 1,
                "double draw speed halves the draw: " + normalTicks + " ticks became " + profile.drawTimeTicks());
        helper.succeed();
    }

    static void drawSpeedAttributeShortensDrawTime(GameTestHelper helper) {
        LivingEntity shooter = musketShooter(helper);
        ShotProfile modified = TestFixtures.composedProfile(helper, shooter);
        modified.modifyValue(ShotComponents.DRAW_SPEED_MULTIPLIER, new ValueModifier(1, ValueModifier.Operation.ADD));
        addDrawSpeed(shooter);
        helper.assertValueEqual(TestFixtures.composedProfile(helper, shooter).drawTimeTicks(), modified.drawTimeTicks(),
                "draw with +1 draw speed attribute");
        helper.succeed();
    }

    static void equipAnimationFollowsDrawSpeed(GameTestHelper helper) {
        ShotProfile normal = TestFixtures.composedProfile(helper, musketShooter(helper));
        ShotProfile faster = normal.deepCopy();
        faster.modifyValue(ShotComponents.DRAW_SPEED_MULTIPLIER, new ValueModifier(1, ValueModifier.Operation.MULTIPLY_TOTAL));
        ShotProfile slower = normal.deepCopy();
        slower.modifyValue(ShotComponents.DRAW_SPEED_MULTIPLIER, new ValueModifier(-0.5, ValueModifier.Operation.MULTIPLY_TOTAL));
        helper.assertTrue(faster.equipAnimationSpeed() > normal.equipAnimationSpeed(), "faster draw plays the animation faster");
        helper.assertTrue(slower.equipAnimationSpeed() < normal.equipAnimationSpeed(), "slower draw plays the animation slower");
        helper.succeed();
    }

    static void unseenGunIsDrawing(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, ORIGIN,
                TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        shooter.setItemSlot(EquipmentSlot.MAINHAND, loadedMusket());
        assertFire(helper, shooter, FireOutcome.DRAW_TIME_ACTIVE, "a gun swapped in this tick is still drawing");
        helper.succeed();
    }

    static void drawEndsAfterDelay(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, ORIGIN,
                TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        shooter.setItemSlot(EquipmentSlot.MAINHAND, loadedMusket());
        int drawTicks = TestFixtures.composedProfile(helper, shooter).drawTimeTicks();
        helper.startSequence()
                .thenIdle(drawTicks - 2)
                .thenExecute(() -> assertFire(helper, shooter, FireOutcome.DRAW_TIME_ACTIVE, "still drawing partway through"))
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
                .thenExecute(() -> assertFire(helper, shooter, FireOutcome.DRAW_TIME_ACTIVE, "returning to the same gun draws it again"))
                .thenSucceed();
    }

    static void handsDrawIndependently(GameTestHelper helper) {
        LivingEntity shooter = musketShooter(helper);
        shooter.setItemSlot(EquipmentSlot.OFFHAND, TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        int offhandDrawTicks = DrawTimeState.remaining(shooter, InteractionHand.OFF_HAND);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertFalse(DrawTimeState.isDrawing(shooter, InteractionHand.MAIN_HAND), "mainhand stays drawn");
                    helper.assertTrue(DrawTimeState.isDrawing(shooter, InteractionHand.OFF_HAND), "offhand pistol is drawing");
                    assertFire(helper, shooter, FireOutcome.FIRED, "mainhand fires");
                })
                .thenIdle(offhandDrawTicks - 1)
                .thenExecute(() -> helper.assertFalse(DrawTimeState.isDrawing(shooter, InteractionHand.OFF_HAND), "offhand draw ended"))
                .thenSucceed();
    }

    static void zeroDrawTimeFiresAtOnce(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, ORIGIN,
                TestFixtures.gunWith(IronsArtificeItems.FLINTLOCK_PISTOL.get(), 1));
        GunConfigTests.withGunConfig(List.of(GunConfigTests.entry(IronsArtificeItems.MUSKET.get(), "irons_artifice:draw_time", 0)), () -> {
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
                .thenWaitUntil(() -> helper.assertValueEqual(DrawTimeState.remaining(shooter, InteractionHand.MAIN_HAND), 1, "draw remaining"))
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

    static void shotHeldAfterSwapFromCyclingGun(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, ORIGIN,
                TestFixtures.gunWith(IronsArtificeItems.ARQUEBUS.get(), 1));
        assertFire(helper, shooter, FireOutcome.FIRED, "arquebus fires");
        shooter.setItemSlot(EquipmentSlot.MAINHAND, loadedMusket());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(DrawTimeState.remaining(shooter, InteractionHand.MAIN_HAND), 1, "draw remaining"))
                .thenExecute(() -> {
                    GunplayManager.fireOrHold(shooter, TestFixtures.FORWARD);
                    helper.assertFalse(PendingShot.get(shooter).isEmpty(), "one tick from drawn is held while the arquebus cycles");
                })
                .thenIdle(2)
                .thenExecute(() -> helper.assertValueEqual(GunItem.getMagazine(shooter.getMainHandItem()).count(), 0, "musket rounds left"))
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

    private static void addDrawSpeed(LivingEntity shooter) {
        shooter.getAttribute(IronsArtificeAttributes.DRAW_SPEED_MULTIPLIER).addTransientModifier(
                new AttributeModifier(IronsArtifice.id("test"), 1, AttributeModifier.Operation.ADD_VALUE));
    }
}
