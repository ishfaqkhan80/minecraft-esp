package no.hacks.sporing.client.mixin;

import no.hacks.sporing.client.Xray;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sier fra når en blokk hos klienten endres, så X-ray er oppdatert når noe graves ut. */
@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {
	@Inject(method = "setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("RETURN"))
	private void spillersporing$endret(BlockPos pos, BlockState ny, int flagg, CallbackInfoReturnable<BlockState> cir) {
		LevelChunk denne = (LevelChunk) (Object) this;
		// Returnerer null når blokken var lik fra før. Serveren i enspiller bruker samme klasse, men en annen verden.
		if (cir.getReturnValue() != null && denne.getLevel().isClientSide()) {
			Xray.endret(denne, cir.getReturnValue(), ny);
		}
	}
}
