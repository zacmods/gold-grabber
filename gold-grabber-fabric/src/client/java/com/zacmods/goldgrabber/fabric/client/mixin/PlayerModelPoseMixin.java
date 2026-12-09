package com.zacmods.goldgrabber.fabric.client.mixin;

import com.zacmods.goldgrabber.fabric.client.ClientBoard;
import com.zacmods.goldgrabber.fabric.net.Net;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Board characters' arms: both up over the head while hanging from a bar (shuffling a little as
 * they go hand over hand), and reaching up one after the other while climbing a ladder. Only
 * affects mannequins the board says are hanging or climbing; everything else is drawn as normal.
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelPoseMixin {
	private static final float UP = (float) -Math.PI;

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void goldgrabber$boardPose(AvatarRenderState state, CallbackInfo ci) {
		if (!ClientBoard.active) return;
		Integer pose = ClientBoard.poses.get(state.id);
		if (pose == null) return;
		HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
		if (pose == Net.ActorPos.POSE_HANG) {
			float shuffle = (float) Math.cos(state.walkAnimationPos * 0.6662f) * 0.35f * Math.min(1f, state.walkAnimationSpeed * 2f);
			model.rightArm.xRot = UP + shuffle;
			model.leftArm.xRot = UP - shuffle;
			model.rightArm.yRot = 0f;
			model.leftArm.yRot = 0f;
			model.rightArm.zRot = -0.12f;
			model.leftArm.zRot = 0.12f;
		} else if (pose == Net.ActorPos.POSE_CLIMB) {
			// One rung per block: alternate hands as the character goes up or down.
			float reach = (float) Math.sin(state.y * Math.PI * 2) * 0.55f;
			model.rightArm.xRot = -2.3f + reach;
			model.leftArm.xRot = -2.3f - reach;
			model.rightArm.zRot = 0f;
			model.leftArm.zRot = 0f;
			model.rightLeg.xRot = -reach * 0.6f;
			model.leftLeg.xRot = reach * 0.6f;
		}
	}
}
