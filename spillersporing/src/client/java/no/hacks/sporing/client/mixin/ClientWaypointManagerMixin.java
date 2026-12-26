package no.hacks.sporing.client.mixin;

import no.hacks.sporing.client.SporingClient;
import net.minecraft.client.waypoints.ClientWaypointManager;
import net.minecraft.world.waypoints.TrackedWaypoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientWaypointManager.class)
abstract class ClientWaypointManagerMixin {
	@Inject(method = {"trackWaypoint(Lnet/minecraft/world/waypoints/TrackedWaypoint;)V",
			"updateWaypoint(Lnet/minecraft/world/waypoints/TrackedWaypoint;)V"}, at = @At("RETURN"))
	private void spillersporing$oppdatert(TrackedWaypoint waypoint, CallbackInfo ci) {
		SporingClient.waypoint(waypoint);
	}

	@Inject(method = "untrackWaypoint(Lnet/minecraft/world/waypoints/TrackedWaypoint;)V", at = @At("RETURN"))
	private void spillersporing$fjernet(TrackedWaypoint waypoint, CallbackInfo ci) {
		SporingClient.waypointBorte(waypoint);
	}
}
