package no.hacks.sporing.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.waypoints.TrackedWaypoint$AzimuthWaypoint")
public interface AzimutTilgang {
	@Accessor("angle")
	float spillersporing$vinkel();
}
