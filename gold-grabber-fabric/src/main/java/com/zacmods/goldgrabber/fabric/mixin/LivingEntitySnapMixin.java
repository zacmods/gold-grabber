package com.zacmods.goldgrabber.fabric.mixin;

import com.zacmods.goldgrabber.fabric.game.BoardInterpolation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mannequins (the board's characters) get a handler that can be moved by the board; see BoardInterpolation. */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySnapMixin {
	@Inject(method = "createInterpolationHandler", at = @At("RETURN"), cancellable = true)
	private void goldgrabber$snapOnBoard(CallbackInfoReturnable<InterpolationHandler> cir) {
		if ((Object) this instanceof Mannequin) {
			cir.setReturnValue(new BoardInterpolation((Entity) (Object) this, cir.getReturnValue()));
		}
	}
}
