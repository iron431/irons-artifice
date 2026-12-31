package io.redspace.irons_artifice.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.entity.Gunslinger;
import io.redspace.irons_artifice.entity.Illificer;
import io.redspace.irons_artifice.gun.Guns;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.GunplayManager;
import io.redspace.irons_artifice.registry.IronsArtificeEntities;
import io.redspace.irons_artifice.registry.IronsArtificeItems;
import io.redspace.irons_artifice.utils.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class FriendlyFireTests {

    private static final BlockPos SHOOTER_POS = new BlockPos(1, 1, 1);
    private static final BlockPos TARGET_POS = new BlockPos(1, 1, 4);

    static void sameTeamFriendlyFireOnDamagesTeammate(GameTestHelper helper) {
        withScope(helper, scope -> {
            ServerPlayer shooter = scope.player(SHOOTER_POS, "ff_on_shooter");
            ServerPlayer target = scope.player(TARGET_POS, "ff_on_target");
            PlayerTeam team = scope.team("ff_on", true);
            scope.join(team, shooter, target);

            helper.assertTrue(Utils.canHarm(shooter, target),
                    "same-team players can harm each other when friendly fire is enabled");

            float healthBefore = target.getHealth();
            fireBulletAt(scope, shooter, target);
            helper.assertTrue(target.getHealth() < healthBefore,
                    "bullet dealt damage to same-team player with friendly fire enabled");
        });
        helper.succeed();
    }

    static void sameTeamFriendlyFireOffProtectsTeammate(GameTestHelper helper) {
        withScope(helper, scope -> {
            ServerPlayer shooter = scope.player(SHOOTER_POS, "ff_off_shooter");
            ServerPlayer target = scope.player(TARGET_POS, "ff_off_target");
            PlayerTeam team = scope.team("ff_off", false);
            scope.join(team, shooter, target);

            helper.assertFalse(Utils.canHarm(shooter, target),
                    "same-team players cannot harm each other when friendly fire is disabled");

            float healthBefore = target.getHealth();
            fireBulletAt(scope, shooter, target);
            helper.assertValueEqual(target.getHealth(), healthBefore,
                    "bullet dealt no damage to same-team player with friendly fire disabled");
        });
        helper.succeed();
    }

    static void sameTeamFriendlyFireOnRespectsPvpDisabled(GameTestHelper helper) {
        withScope(helper, scope -> {
            scope.setPvp(false);
            ServerPlayer shooter = scope.player(SHOOTER_POS, "ff_nopvp_shooter");
            ServerPlayer target = scope.player(TARGET_POS, "ff_nopvp_target");
            PlayerTeam team = scope.team("ff_nopvp", true);
            scope.join(team, shooter, target);

            helper.assertFalse(Utils.canHarm(shooter, target),
                    "same-team players cannot harm each other when pvp gamerule is disabled");

            float healthBefore = target.getHealth();
            fireBulletAt(scope, shooter, target);
            helper.assertValueEqual(target.getHealth(), healthBefore,
                    "bullet dealt no damage when pvp gamerule is disabled");
        });
        helper.succeed();
    }

    static void differentTeamsCanHarmAndDamage(GameTestHelper helper) {
        withScope(helper, scope -> {
            ServerPlayer shooter = scope.player(SHOOTER_POS, "ff_diff_shooter");
            ServerPlayer target = scope.player(TARGET_POS, "ff_diff_target");
            PlayerTeam teamA = scope.team("ff_diff_a", false);
            PlayerTeam teamB = scope.team("ff_diff_b", false);
            scope.join(teamA, shooter);
            scope.join(teamB, target);

            helper.assertTrue(Utils.canHarm(shooter, target),
                    "players on different teams can harm each other");

            float healthBefore = target.getHealth();
            fireBulletAt(scope, shooter, target);
            helper.assertTrue(target.getHealth() < healthBefore,
                    "bullet dealt damage to player on a different team");
        });
        helper.succeed();
    }

    static void noTeamCanHarmAndDamage(GameTestHelper helper) {
        withScope(helper, scope -> {
            ServerPlayer shooter = scope.player(SHOOTER_POS, "ff_none_shooter");
            ServerPlayer target = scope.player(TARGET_POS, "ff_none_target");

            helper.assertTrue(Utils.canHarm(shooter, target),
                    "players without teams can harm each other");

            float healthBefore = target.getHealth();
            fireBulletAt(scope, shooter, target);
            helper.assertTrue(target.getHealth() < healthBefore,
                    "bullet dealt damage to player with no team");
        });
        helper.succeed();
    }

    static void cannotHarmSelf(GameTestHelper helper) {
        withScope(helper, scope -> {
            ServerPlayer shooter = scope.player(TARGET_POS, "ff_self_shooter");

            helper.assertFalse(Utils.canHarm(shooter, shooter),
                    "player cannot harm themselves");

            float healthBefore = shooter.getHealth();
            fireBulletAt(scope, shooter, shooter);
            helper.assertValueEqual(shooter.getHealth(), healthBefore,
                    "bullet dealt no damage to its own shooter");
        });
        helper.succeed();
    }

    static void tamedPetRespectsOwnerAndTeamFriendlyFire(GameTestHelper helper) {
        withScope(helper, scope -> {
            ServerPlayer playerA = scope.player(SHOOTER_POS, "ff_pet_a");
            ServerPlayer playerB = scope.player(TARGET_POS, "ff_pet_b");
            Wolf wolfA = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(2, 1, 2));
            Wolf wolfB = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(3, 1, 2));
            wolfA.tame(playerA);
            wolfB.tame(playerB);

            PlayerTeam team = scope.team("ff_pet_team", true);
            scope.join(team, playerA, playerB);

            helper.assertFalse(Utils.canHarm(playerA, wolfA),
                    "player cannot harm their own tamed wolf even with team friendly fire enabled");
            helper.assertTrue(Utils.canHarm(playerA, wolfB),
                    "player can harm a teammate's tamed wolf when team friendly fire is enabled");

            team.setAllowFriendlyFire(false);
            helper.assertFalse(Utils.canHarm(playerA, wolfA),
                    "player cannot harm their own tamed wolf when team friendly fire is disabled");
            helper.assertFalse(Utils.canHarm(playerA, wolfB),
                    "player cannot harm a teammate's tamed wolf when team friendly fire is disabled");
        });
        helper.succeed();
    }

    static void nonPlayerAlliesRespectTeamAndFactionRules(GameTestHelper helper) {
        withScope(helper, scope -> {
            Mob zombieA = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, SHOOTER_POS);
            Mob zombieB = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, TARGET_POS);
            PlayerTeam team = scope.team("ff_mob_team", true);
            scope.join(team, zombieA, zombieB);

            helper.assertTrue(Utils.canHarm(zombieA, zombieB),
                    "same-team mobs can harm each other when team friendly fire is enabled");

            team.setAllowFriendlyFire(false);
            helper.assertFalse(Utils.canHarm(zombieA, zombieB),
                    "same-team mobs cannot harm each other when team friendly fire is disabled");

            Gunslinger gunslinger = helper.spawnWithNoFreeWill(IronsArtificeEntities.GUNSLINGER.get(), new BlockPos(3, 1, 1));
            Illificer illificer = helper.spawnWithNoFreeWill(IronsArtificeEntities.ILLIFICER.get(), new BlockPos(3, 1, 3));
            helper.assertFalse(Utils.canHarm(gunslinger, illificer),
                    "un-teamed illager allies cannot harm each other");
        });
        helper.succeed();
    }

    private static void fireBulletAt(Scope scope, ServerPlayer shooter, ServerPlayer target) {
        ServerLevel level = scope.level;
        ItemStack musket = TestFixtures.gunWith(IronsArtificeItems.MUSKET.get(), 1);
        ShotProfile profile = GunplayManager.compose(shooter, Guns.MUSKET, musket);

        Vec3 targetCenter = target.getBoundingBox().getCenter();
        Vec3 origin = targetCenter.subtract(0, 0, 1.5);
        Bullet bullet = new Bullet(IronsArtificeEntities.BULLET.get(), level);
        bullet.setOwner(shooter);
        bullet.applyProfile(profile);
        bullet.setPos(origin);
        bullet.shoot(0, 0, 1, 4.0f, 0.0f);
        level.addFreshEntity(bullet);
        scope.bullets.add(bullet);
        bullet.tick();
    }

    @FunctionalInterface
    private interface ScopeBody {
        void run(Scope scope);
    }

    private static void withScope(GameTestHelper helper, ScopeBody body) {
        Scope scope = new Scope(helper);
        try {
            body.run(scope);
        } finally {
            scope.cleanup();
        }
    }

    private static final class Scope {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final Scoreboard scoreboard;
        private final List<ServerPlayer> players = new ArrayList<>();
        private final List<Bullet> bullets = new ArrayList<>();
        private final List<PlayerTeam> teams = new ArrayList<>();
        private @Nullable Boolean previousPvp;

        private Scope(GameTestHelper helper) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.scoreboard = level.getScoreboard();
        }

        private void setPvp(boolean enabled) {
            if (previousPvp == null) {
                previousPvp = level.getGameRules().get(GameRules.PVP);
            }
            level.getGameRules().set(GameRules.PVP, enabled, level.getServer());
        }

        private ServerPlayer player(BlockPos relativePos, String name) {
            GameProfile profile = new GameProfile(UUID.randomUUID(), name);
            CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
            ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie) {
                @Override
                public boolean hasClientLoaded() {
                    return true;
                }

                @Override
                public void send(Packet<?> packet) {
                }

                @Override
                public void send(Packet<?> packet, @Nullable ChannelFutureListener listener) {
                }
            };
            player.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(relativePos)));
            player.setGameMode(GameType.SURVIVAL);
            level.addFreshEntity(player);
            players.add(player);
            return player;
        }

        private PlayerTeam team(String name, boolean allowFriendlyFire) {
            PlayerTeam existing = scoreboard.getPlayerTeam(name);
            if (existing != null) {
                scoreboard.removePlayerTeam(existing);
            }
            PlayerTeam team = scoreboard.addPlayerTeam(name);
            team.setAllowFriendlyFire(allowFriendlyFire);
            teams.add(team);
            return team;
        }

        private void join(PlayerTeam team, Entity... entities) {
            for (Entity entity : entities) {
                scoreboard.addPlayerToTeam(entity.getScoreboardName(), team);
            }
        }

        private void cleanup() {
            for (Bullet bullet : bullets) {
                if (!bullet.isRemoved()) {
                    bullet.discard();
                }
            }
            for (ServerPlayer player : players) {
                if (!player.isRemoved()) {
                    level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
                }
            }
            for (PlayerTeam team : teams) {
                if (scoreboard.getPlayerTeam(team.getName()) == team) {
                    scoreboard.removePlayerTeam(team);
                }
            }
            if (previousPvp != null) {
                level.getGameRules().set(GameRules.PVP, previousPvp, level.getServer());
            }
        }
    }
}
