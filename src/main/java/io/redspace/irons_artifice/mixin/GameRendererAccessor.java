package io.redspace.irons_artifice.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
    @Invoker("bobHurt")
    void irons_artifice$bobHurt(CameraRenderState cameraState, PoseStack poseStack);

    @Invoker("bobView")
    void irons_artifice$bobView(CameraRenderState cameraState, PoseStack poseStack);
}
