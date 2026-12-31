package io.redspace.irons_artifice.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import io.redspace.irons_artifice.mixin.GameRendererAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class BoneWorldPose {
    private final Vec3 cameraPosition;
    private final Matrix4f poseToWorld;

    public BoneWorldPose(PoseStack poseStack, boolean firstPerson) {
        // Model view times pose always lands in camera space, however a renderer splits the camera rotation between
        // the two. Undoing the camera rotation then gives the offset from the camera in world space.
        GameRenderer gameRenderer = Minecraft.getInstance().gameRenderer;
        Camera camera = gameRenderer.getMainCamera();
        this.cameraPosition = camera.position();
        this.poseToWorld = new Matrix4f().rotation(camera.rotation());
        if (firstPerson) {
            poseToWorld.mul(handViewToLevelView(gameRenderer));
        }
        poseToWorld.mul(RenderSystem.getModelViewMatrix()).mul(poseStack.last().pose());
    }

    public Vec3 position(float x, float y, float z) {
        Vector3f offset = poseToWorld.transformPosition(new Vector3f(x, y, z));
        return cameraPosition.add(offset.x, offset.y, offset.z);
    }

    public Vec3 direction(float x, float y, float z) {
        Vector3f direction = poseToWorld.transformDirection(new Vector3f(x, y, z));
        if (direction.lengthSquared() > 1.0e-6f) {
            direction.normalize();
        }
        return new Vec3(direction.x, direction.y, direction.z);
    }

    // The hand has its own field of view and carries view bobbing in its pose, where the level carries it in the
    // projection. A particle only lines up with the hand on screen once both are accounted for.
    private static Matrix4f handViewToLevelView(GameRenderer gameRenderer) {
        GameRenderState renderState = gameRenderer.getGameRenderState();
        CameraRenderState cameraState = renderState.levelRenderState.cameraRenderState;
        GameRendererAccessor bobbing = (GameRendererAccessor) gameRenderer;
        PoseStack bob = new PoseStack();
        bobbing.irons_artifice$bobHurt(cameraState, bob);
        if (renderState.optionsRenderState.bobView) {
            bobbing.irons_artifice$bobView(cameraState, bob);
        }
        float fovScale = halfFovTangent(gameRenderer.getMainCamera().getFov()) / halfFovTangent(cameraState.hudFov);
        return bob.last().pose().invert(new Matrix4f()).scale(fovScale, fovScale, 1f);
    }

    private static float halfFovTangent(float fovDegrees) {
        return (float) Math.tan(fovDegrees * Mth.DEG_TO_RAD / 2f);
    }
}
