package io.redspace.irons_artifice.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class BoneWorldPose {
    private final Vec3 cameraPosition;
    private final Matrix4f poseToWorld;

    public BoneWorldPose(PoseStack poseStack) {
        // Model view times pose always lands in camera space, however a renderer splits the camera rotation between
        // the two. Undoing the camera rotation then gives the offset from the camera in world space.
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        this.cameraPosition = camera.position();
        this.poseToWorld = new Matrix4f()
                .rotation(camera.rotation())
                .mul(RenderSystem.getModelViewMatrix())
                .mul(poseStack.last().pose());
    }

    public Vec3 position() {
        Vector3f origin = poseToWorld.transformPosition(new Vector3f());
        return cameraPosition.add(origin.x, origin.y, origin.z);
    }

    public Vec3 direction(float x, float y, float z) {
        Vector3f direction = poseToWorld.transformDirection(new Vector3f(x, y, z));
        if (direction.lengthSquared() > 1.0e-6f) {
            direction.normalize();
        }
        return new Vec3(direction.x, direction.y, direction.z);
    }
}
