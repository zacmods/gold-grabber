package com.zacmods.goldgrabber.fabric.mixin;

import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Reaches Mannequin's private setters (private in 26.4): the skin, and hiding the "NPC" label. */
@Mixin(Mannequin.class)
public interface MannequinAccessor {
	@Invoker("setProfile")
	void goldgrabber$setProfile(ResolvableProfile profile);

	@Invoker("setHideDescription")
	void goldgrabber$setHideDescription(boolean hide);
}
