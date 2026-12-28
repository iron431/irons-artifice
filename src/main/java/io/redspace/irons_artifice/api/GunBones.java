package io.redspace.irons_artifice.api;

/**
 * Common bone names that the client helpers expect to find in gun models. Used by {@link io.redspace.irons_artifice.item.animation_adjuster.AnimationAdjuster}, {@link io.redspace.irons_artifice.client.gun.AttachmentRenderableRegistry}, and more
 * <br>
 * Use these naming conventions
 */
public final class GunBones {
    public static final String ROOT = "root";
    public static final String GUN = "gun";
    public static final String HAMMER = "hammer";
    public static final String HAMMER_LEFT = "hammer_left";
    public static final String HAMMER_RIGHT = "hammer_right";
    public static final String MAGAZINE = "magazine";
    public static final String RAMROD = "ramrod";
    public static final String RIGHT_ARM = "right_arm";
    public static final String LEFT_ARM = "left_arm";
    /**
     * Particles leave along this bone's local +X, the gun's right while the bone is unrotated.
     */
    public static final String EJECTION_PORT = "ejection_port";
    public static final String SOCKET_MUZZLE = "attachment_muzzle";
    public static final String SOCKET_OPTIC = "attachment_optic";
    public static final String SOCKET_BAYONET = "attachment_bayonet";
}
