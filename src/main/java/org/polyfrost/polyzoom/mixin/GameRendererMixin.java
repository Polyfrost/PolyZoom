package org.polyfrost.polyzoom.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import org.objectweb.asm.Opcodes;
import org.polyfrost.polyzoom.PolyZoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Shadow
    private Minecraft minecraft;

    @ModifyReturnValue(method = "getFov(FZ)F", at = @At("RETURN"))
    private float polyzoom$zoom(float fov, float tickDelta, boolean fovChanged) {
        return PolyZoom.instance().zoomFov(fov, tickDelta, fovChanged, this.minecraft.levelRenderer);
    }

    @ModifyExpressionValue(method = {"render(FJ)V", "tick"}, at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;smoothCamera:Z", opcode = Opcodes.GETFIELD))
    private boolean polyzoom$useSmoothCam(boolean og) {
        return og || PolyZoom.instance().useCinematicCamera();
    }

    @ModifyExpressionValue(method = {"render(FJ)V", "tick"}, at = @At(value = "CONSTANT", args = "floatValue=8.0F"))
    private float polyzoom$relativeSensitivity(float og) {
        return PolyZoom.instance().relativeSensitivity(og);
    }

    @ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/SmoothUtil;smooth(FF)F"), index = 1)
    private float polyzoom$cinematicSmoothness(float smoother) {
        return PolyZoom.instance().cinematicSmoothness(smoother);
    }

    @ModifyVariable(method = "applyViewBobbing", at = @At("STORE"), ordinal = 3)
    private float polyzoom$relativeViewBobbing(float bob) {
        return PolyZoom.instance().relativeViewBobbing(bob);
    }

    @ModifyExpressionValue(method = "render(FJ)V", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;hideGui:Z", opcode = Opcodes.GETFIELD))
    private boolean polyzoom$hideHud(boolean og) {
        return og || PolyZoom.instance().hideHud();
    }
}
