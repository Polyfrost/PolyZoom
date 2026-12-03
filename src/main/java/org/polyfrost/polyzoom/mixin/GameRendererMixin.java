package org.polyfrost.polyzoom.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import org.objectweb.asm.Opcodes;
import org.polyfrost.polyzoom.PolyZoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.render.GameRenderer;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Shadow
	private Minecraft minecraft;

	@ModifyReturnValue(method = "getFov(FZ)F", at = @At("RETURN"))
	private float pz$zoom(float fov, float tickDelta, boolean fovChanged) {
		return PolyZoom.instance().zoomFov(fov, tickDelta, fovChanged, this.minecraft.worldRenderer);
	}

	@ModifyExpressionValue(method = {"render(FJ)V", "tick"}, at = @At(value = "FIELD", target = "Lnet/minecraft/client/options/GameOptions;smoothCamera:Z", opcode = Opcodes.GETFIELD))
	private boolean pz$useSmoothCam(boolean og) {
		return og || PolyZoom.instance().useCinematicCamera();
	}

	@ModifyExpressionValue(method = "tick", at = @At(value = "CONSTANT", args = "floatValue=8.0F"))
	private float pz$relativeSensitivity(float og) {
		return PolyZoom.instance().relativeSensitivity(og);
	}

	@ModifyExpressionValue(method = "render(FJ)V", at = @At(value = "CONSTANT", args = "floatValue=8.0F"))
	private float pz$relativeSmoothSensitivity(float og) {
		return this.minecraft.options.smoothCamera || PolyZoom.instance().useCinematicCamera() ? PolyZoom.instance().relativeSensitivity(og) : og;
	}

	@WrapOperation(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;updateLocalPlayerCamera(FF)V", ordinal = 1))
	private void pz$relativeRawSensitivity(LocalClientPlayerEntity player, float yaw, float pitch, Operation<Void> original) {
		original.call(player, PolyZoom.instance().relativeSensitivity(yaw), PolyZoom.instance().relativeSensitivity(pitch));
	}

	@ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/SmoothUtil;smooth(FF)F"), index = 1)
	private float pz$cinematicSmoothness(float smoother) {
		return PolyZoom.instance().cinematicSmoothness(smoother);
	}

	@ModifyVariable(method = "applyViewBobbing", at = @At("STORE"), ordinal = 3)
	private float pz$relativeViewBobbing(float bob) {
		return PolyZoom.instance().relativeViewBobbing(bob);
	}

	@ModifyExpressionValue(method = "render(FJ)V", at = @At(value = "FIELD", target = "Lnet/minecraft/client/options/GameOptions;hideGui:Z", opcode = Opcodes.GETFIELD))
	private boolean pz$hideHud(boolean og) {
		return og || PolyZoom.instance().hideHud();
	}
}
