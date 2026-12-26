package no.hacks.sporing.client;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import no.hacks.sporing.core.Farger;
import no.hacks.sporing.core.Klynger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;

/**
 * Finner valgte blokker og gjenstander i de chunkene serveren allerede har sendt. Søket går litt hvert tikk, nærmest
 * først, så spillet ikke hakker.
 */
public final class Xray {
	/** Så lenge søket får holde på per tikk. */
	private static final long TID_NS = 2_000_000;
	private static final int MAKS_PER_CHUNK = 2048, MAKS_FUNN = 400, MAKS_BOKSER = 800;

	/** Det brukeren leter etter. */
	record Mål(String navn, int farge) { }

	/** En åre, en enkelt blokk eller en gjenstand på bakken. Midtpunktet er i verdenskoordinater, blokkene regnes fra hjørnet. */
	public record Funn(Mål mål, int antall, double x, double y, double z, BlockPos hjørne, int[] blokker, Entity gjenstand) {
		public String navn() {
			return mål.navn;
		}

		public int farge() {
			return mål.farge;
		}

		double avstand2(double ox, double oy, double oz) {
			double dx = x - ox, dy = y - oy, dz = z - oz;
			return dx * dx + dy * dy + dz * dz;
		}
	}

	private static final LongOpenHashSet lastet = new LongOpenHashSet(), venter = new LongOpenHashSet();
	private static final Long2ObjectOpenHashMap<List<Funn>> iChunk = new Long2ObjectOpenHashMap<>();
	private static Map<Block, Mål> blokker = new IdentityHashMap<>();
	private static Map<Item, Mål> ting = new IdentityHashMap<>();
	private static long[] kø = new long[0];
	private static int nesteIKø, steg;
	private static boolean nyKø;
	private static ClientLevel verden;
	private static List<Funn> nære = List.of();

	private Xray() { }

	/** De nærmeste funnene innenfor rekkevidde, nærmest først. */
	public static List<Funn> funn() {
		return nære;
	}

	/** Dypskifer-varianten hører til den vanlige malmen, så brukeren slipper å velge begge. */
	static Identifier dypskifer(Identifier id) {
		return id.getPath().endsWith("_ore") ? Identifier.fromNamespaceAndPath(id.getNamespace(), "deepslate_" + id.getPath()) : id;
	}

	static String navn(Identifier id) {
		return BuiltInRegistries.BLOCK.containsKey(id) ? BuiltInRegistries.BLOCK.getValue(id).getName().getString()
				: BuiltInRegistries.ITEM.getValue(id).getDefaultInstance().getHoverName().getString();
	}

	/** Kalles når valgene er endret. Alt søkes gjennom på nytt. */
	public static void valgEndret() {
		blokker = new IdentityHashMap<>();
		ting = new IdentityHashMap<>();
		SporingClient.valg().xrayMål.forEach((tekst, farge) -> {
			Identifier id = Identifier.tryParse(tekst);
			if (id == null || !BuiltInRegistries.BLOCK.containsKey(id) && !BuiltInRegistries.ITEM.containsKey(id)) {
				return;
			}
			Mål m = new Mål(navn(id), Farger.les(farge, Farger.PALETT[0]));
			for (Identifier i : List.of(id, dypskifer(id))) {
				if (BuiltInRegistries.BLOCK.containsKey(i)) {
					blokker.put(BuiltInRegistries.BLOCK.getValue(i), m);
				}
				if (BuiltInRegistries.ITEM.containsKey(i) && BuiltInRegistries.ITEM.getValue(i) != Items.AIR) {
					ting.put(BuiltInRegistries.ITEM.getValue(i), m);
				}
			}
		});
		iChunk.clear();
		nære = List.of();
		venter.clear();
		venter.addAll(lastet);
		nyKø = true;
	}

	static void lastet(ClientLevel v, LevelChunk c) {
		if (v != verden) {
			verden = v;
			lastet.clear();
			venter.clear();
			iChunk.clear();
			nære = List.of();
		}
		long p = c.getPos().pack();
		lastet.add(p);
		venter.add(p);
		nyKø = true;
	}

	static void borte(ClientLevel v, LevelChunk c) {
		if (v == verden) {
			long p = c.getPos().pack();
			lastet.remove(p);
			venter.remove(p);
			iChunk.remove(p);
		}
	}

	/** Kalles når en blokk hos klienten endres. */
	public static void endret(LevelChunk c, BlockState før, BlockState etter) {
		if (c.getLevel() == verden && (blokker.containsKey(før.getBlock()) || blokker.containsKey(etter.getBlock()))) {
			venter.add(c.getPos().pack());
			nyKø = true;
		}
	}

	public static void steg(Minecraft mc) {
		Innstillinger valg = SporingClient.valg();
		if (!valg.aktiv || !valg.xray || mc.level == null || mc.player == null || mc.level != verden) {
			nære = List.of();
			return;
		}
		søk(mc, valg.xrayRekkevidde);
		if (steg++ % 5 == 0) {
			samle(mc, valg.xrayRekkevidde);
		}
		if (valg.xrayBokser) {
			tegnBokser(mc);
		}
	}

	private static void søk(Minecraft mc, int rekkevidde) {
		if (venter.isEmpty()) {
			return;
		}
		int cx = mc.player.chunkPosition().x(), cz = mc.player.chunkPosition().z();
		if (nyKø || nesteIKø >= kø.length && steg % 20 == 0) {
			double maks = Math.pow(rekkevidde / 16.0 + 1, 2);
			kø = venter.longStream().filter(p -> avstand2(p, cx, cz) <= maks).boxed()
					.sorted(Comparator.comparingDouble(p -> avstand2(p, cx, cz))).mapToLong(Long::longValue).toArray();
			nesteIKø = 0;
			nyKø = false;
		}
		long slutt = System.nanoTime() + TID_NS;
		while (nesteIKø < kø.length && System.nanoTime() < slutt) {
			long p = kø[nesteIKø++];
			if (!venter.remove(p)) {
				continue;
			}
			LevelChunk c = verden.getChunkSource().getChunk(ChunkPos.getX(p), ChunkPos.getZ(p), ChunkStatus.FULL, false);
			List<Funn> f = c == null ? List.of() : iChunk(c);
			if (f.isEmpty()) {
				iChunk.remove(p);
			} else {
				iChunk.put(p, f);
			}
		}
	}

	private static double avstand2(long p, int cx, int cz) {
		double dx = ChunkPos.getX(p) - cx, dz = ChunkPos.getZ(p) - cz;
		return dx * dx + dz * dz;
	}

	private static List<Funn> iChunk(LevelChunk c) {
		Map<Mål, List<Integer>> plasser = new HashMap<>();
		int antall = 0;
		LevelChunkSection[] deler = c.getSections();
		for (int i = 0; i < deler.length && antall < MAKS_PER_CHUNK; i++) {
			// Paletten sier straks om delen kan inneholde noe vi leter etter.
			if (deler[i].hasOnlyAir() || !deler[i].maybeHas(s -> blokker.containsKey(s.getBlock()))) {
				continue;
			}
			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						Mål m = blokker.get(deler[i].getBlockState(x, y, z).getBlock());
						if (m != null && antall < MAKS_PER_CHUNK) {
							plasser.computeIfAbsent(m, k -> new ArrayList<>()).add(Klynger.pakk(x, i * 16 + y, z));
							antall++;
						}
					}
				}
			}
		}
		List<Funn> svar = new ArrayList<>();
		BlockPos hjørne = new BlockPos(c.getPos().getMinBlockX(), c.getMinY(), c.getPos().getMinBlockZ());
		plasser.forEach((m, liste) -> {
			for (int[] k : Klynger.finn(liste)) {
				double sx = 0, sy = 0, sz = 0;
				for (int p : k) {
					sx += Klynger.x(p);
					sy += Klynger.y(p);
					sz += Klynger.z(p);
				}
				svar.add(new Funn(m, k.length, hjørne.getX() + 0.5 + sx / k.length, hjørne.getY() + 0.5 + sy / k.length,
						hjørne.getZ() + 0.5 + sz / k.length, hjørne, k, null));
			}
		});
		return svar;
	}

	private static void samle(Minecraft mc, int rekkevidde) {
		double x = mc.player.getX(), y = mc.player.getEyeY(), z = mc.player.getZ(), maks = (double) rekkevidde * rekkevidde;
		List<Funn> alle = new ArrayList<>();
		for (List<Funn> f : iChunk.values()) {
			for (Funn g : f) {
				if (g.avstand2(x, y, z) <= maks) {
					alle.add(g);
				}
			}
		}
		if (!ting.isEmpty()) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof ItemEntity i && ting.get(i.getItem().getItem()) instanceof Mål m && e.distanceToSqr(x, y, z) <= maks) {
					alle.add(new Funn(m, i.getItem().getCount(), e.getX(), e.getY() + 0.25, e.getZ(), BlockPos.ZERO, new int[0], e));
				}
			}
		}
		alle.sort(Comparator.comparingDouble(f -> f.avstand2(x, y, z)));
		nære = List.copyOf(alle.subList(0, Math.min(MAKS_FUNN, alle.size())));
	}

	/** Bokser som synes gjennom alt. Spillet tegner dem til neste tikk. */
	private static void tegnBokser(Minecraft mc) {
		int igjen = MAKS_BOKSER;
		try (Gizmos.TemporaryCollection samler = mc.collectPerTickGizmos()) {
			for (Funn f : nære) {
				GizmoStyle stil = GizmoStyle.strokeAndFill(f.farge(), 2, 0x40FFFFFF & f.farge());
				if (f.gjenstand != null) {
					Gizmos.cuboid(f.gjenstand.getBoundingBox().inflate(0.1), stil).setAlwaysOnTop();
					igjen--;
				}
				for (int p : f.blokker) {
					if (igjen-- <= 0) {
						return;
					}
					Gizmos.cuboid(new AABB(f.hjørne.offset(Klynger.x(p), Klynger.y(p), Klynger.z(p))), stil).setAlwaysOnTop();
				}
			}
		}
	}
}
