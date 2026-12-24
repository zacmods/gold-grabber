package com.zacmods.goldgrabber.fabric.mixin;

import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Reaches Display's private setters (same approach as Blockfall). */
@Mixin(Display.class)
public interface DisplayAccessor {
	@Invoker("setTransformation")
	void goldgrabber$setTransformation(Transformation transformation);

	@Invoker("setTransformationInterpolationDuration")
	void goldgrabber$setTransformationInterpolationDuration(int ticks);

	@Invoker("setTransformationInterpolationDelay")
	void goldgrabber$setTransformationInterpolationDelay(int ticks);

	@Invoker("setViewRange")
	void goldgrabber$setViewRange(float range);

	@Invoker("setBillboardConstraints")
	void goldgrabber$setBillboardConstraints(Display.BillboardConstraints constraints);

	@Invoker("setBrightnessOverride")
	void goldgrabber$setBrightnessOverride(net.minecraft.util.Brightness brightness);
}
