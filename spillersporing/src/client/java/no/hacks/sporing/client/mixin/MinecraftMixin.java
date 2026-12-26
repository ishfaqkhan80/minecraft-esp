package no.hacks.sporing.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import no.hacks.sporing.client.SporingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
	private boolean spillersporing$glød(boolean original, Entity entity) {
		return original || SporingClient.skalGløde(entity);
	}
}
