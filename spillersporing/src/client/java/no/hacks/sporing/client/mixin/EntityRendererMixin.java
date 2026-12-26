package no.hacks.sporing.client.mixin;

import no.hacks.sporing.client.SporingClient;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void spillersporing$farge(T entity, S state, float partialTicks, CallbackInfo ci) {
		if (entity instanceof Player p && SporingClient.skalGløde(p)) {
			state.outlineColor = SporingClient.farge(p);
		}
	}
}
