package no.hacks.sporing.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import no.hacks.sporing.client.mixin.AzimutTilgang;
import no.hacks.sporing.client.mixin.BlokkTilgang;
import no.hacks.sporing.client.mixin.ChunkTilgang;
import no.hacks.sporing.core.Farger;
import no.hacks.sporing.core.Sporer;
import no.hacks.sporing.core.Visning;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.waypoints.TrackedWaypoint;

/** Kobler spillet til {@link Sporer}. Bruker bare data serveren allerede har sendt. */
public final class SporingClient implements ClientModInitializer {
	private static final int LAG = 0xFFFFFF;
	private static final Farger FARGER = new Farger();

	private static Innstillinger valg = new Innstillinger();
	private static Sporer sporer = new Sporer(valg.maksAvstand, valg.glemEtter);
	private static ClientLevel verden;
	private static List<Visning> alle = List.of(), visninger = List.of();
	private static int steg;
	private static double glemEtter;
	private static boolean xrayKlar;

	@Override
	public void onInitializeClient() {
		valg = Innstillinger.les();
		sporer = new Sporer(valg.maksAvstand, valg.glemEtter);
		glemEtter = valg.glemEtter;
		ClientChunkEvents.CHUNK_LOAD.register(Xray::lastet);
		ClientChunkEvents.CHUNK_UNLOAD.register(Xray::borte);

		KeyMapping.Category kategori = KeyMapping.Category.register(id("taster"));
		KeyMapping meny = tast("meny", InputConstants.KEY_M, kategori);
		KeyMapping xray = tast("xray", InputConstants.KEY_N, kategori);
		KeyMapping avPå = tast("av_pa", InputConstants.KEY_K, kategori);
		KeyMapping glød = tast("glod", InputConstants.KEY_H, kategori);
		KeyMapping liste = tast("liste", InputConstants.KEY_J, kategori);

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (meny.consumeClick()) {
				mc.gui.setScreen(new Meny());
			}
			while (xray.consumeClick()) {
				valg.xray = !valg.xray;
				Xray.valgEndret();
				meld(mc, "xray", valg.xray);
			}
			while (avPå.consumeClick()) {
				valg.aktiv = !valg.aktiv;
				meld(mc, "av_pa", valg.aktiv);
			}
			while (glød.consumeClick()) {
				valg.glød = !valg.glød;
				meld(mc, "glod", valg.glød);
			}
			while (liste.consumeClick()) {
				valg.liste = !valg.liste;
				meld(mc, "liste", valg.liste);
			}
			steg(mc);
			if (!xrayKlar) {
				// Navnene på blokkene finnes først når spillet er ferdig lastet.
				xrayKlar = true;
				Xray.valgEndret();
			}
			Xray.steg(mc);
		});
		HudElementRegistry.addLast(id("spillere"), new SporingHud());
	}

	private static Identifier id(String navn) {
		return Identifier.fromNamespaceAndPath("spillersporing", navn);
	}

	private static KeyMapping tast(String navn, int kode, KeyMapping.Category kategori) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.spillersporing." + navn, kode, kategori));
	}

	private static void meld(Minecraft mc, String navn, boolean på) {
		valg.lagre();
		mc.gui.hud.setOverlayMessage(Component.translatable("key.spillersporing." + navn)
				.append(": ").append(Component.translatable(på ? "options.on" : "options.off")), false);
	}

	private static double nå() {
		return System.nanoTime() / 1e9;
	}

	private static void steg(Minecraft mc) {
		sjekkVerden(mc);
		if (mc.level == null || mc.player == null || mc.getConnection() == null) {
			alle = visninger = List.of();
			return;
		}
		double t = nå();
		UUID meg = mc.player.getUUID();
		PlayerInfo egen = mc.getConnection().getPlayerInfo(meg);
		sporer.egenPosisjon(t, mc.player.getX(), mc.player.getZ(), egen == null ? 0 : egen.getLatency() / 1000.0);
		if (steg++ % 10 == 0) {
			Map<UUID, String> navn = new HashMap<>();
			for (PlayerInfo p : mc.getConnection().getListedOnlinePlayers()) {
				if (!p.getProfile().id().equals(meg)) {
					navn.put(p.getProfile().id(), p.getProfile().name());
				}
			}
			sporer.pålogget(navn);
			FARGER.behold(navn.keySet());
		}
		for (AbstractClientPlayer p : mc.level.players()) {
			if (p != mc.player) {
				sporer.entitet(t, p.getUUID(), p.getGameProfile().name(), p.getX(), p.getY(), p.getZ(), p.getHealth());
			}
		}
		sporer.oppdater(t);
		alle = sporer.visninger(t);
		visninger = alle.stream().filter(v -> valg.følger(v.navn())).toList();
	}

	/** Ny verden, dimensjon eller server: glem alt, og ta med waypoints spillet allerede kjenner. */
	private static void sjekkVerden(Minecraft mc) {
		if (mc.level == verden) {
			return;
		}
		verden = mc.level;
		steg = 0;
		sporer.nullstill();
		if (mc.level != null && mc.player != null && mc.getConnection() != null) {
			sporer.egenPosisjon(nå(), mc.player.getX(), mc.player.getZ(), 0);
			mc.getConnection().getWaypointManager().forEachWaypoint(mc.player, SporingClient::waypoint);
		}
	}

	/** Kalles når serveren sender eller endrer et waypoint. */
	public static void waypoint(TrackedWaypoint w) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != verden) {
			// Blir hentet samlet i neste steg.
			return;
		}
		w.id().left().ifPresent(id -> {
			double t = nå();
			switch (w) {
				case AzimutTilgang a -> sporer.waypointRetning(t, id, a.spillersporing$vinkel());
				case ChunkTilgang c -> sporer.waypointChunk(t, id, c.spillersporing$chunk().x(), c.spillersporing$chunk().z());
				case BlokkTilgang b -> sporer.waypointBlokk(t, id, b.spillersporing$blokk().getX(),
						b.spillersporing$blokk().getY(), b.spillersporing$blokk().getZ());
				default -> { }
			}
		});
	}

	public static void waypointBorte(TrackedWaypoint w) {
		w.id().left().ifPresent(sporer::waypointBorte);
	}

	public static Innstillinger valg() {
		return valg;
	}

	/** Kalles når menyen lukkes. */
	static void valgEndret() {
		if (valg.glemEtter != glemEtter) {
			// Begynn på nytt med den nye tiden. Spillet kjenner fortsatt alle waypoints.
			glemEtter = valg.glemEtter;
			sporer = new Sporer(valg.maksAvstand, glemEtter);
			verden = null;
		}
	}

	/** Alle andre spillere, også dem som ikke følges. */
	public static List<Visning> alle() {
		return alle;
	}

	/** Spillerne som følges, slik de sist ble regnet ut. */
	public static List<Visning> visninger() {
		return visninger;
	}

	public static boolean skalGløde(Entity e) {
		return valg.aktiv && valg.glød && e instanceof Player p && e != Minecraft.getInstance().player
				&& valg.følger(p.getGameProfile().name());
	}

	public static int farge(Player p) {
		return farge(p.getUUID(), p.getGameProfile().name());
	}

	public static int farge(Visning v) {
		return farge(v.id(), v.navn());
	}

	/** Brukerens valg går først, så lagfargen, og ellers får hver spiller sin egen. */
	public static int farge(UUID id, String navn) {
		String egen = valg.farger.get(navn);
		if (egen != null) {
			return Farger.les(egen, FARGER.farge(id));
		}
		Player p = verden == null ? null : verden.getPlayerByUUID(id);
		int lag = p == null ? LAG : p.getTeamColor() & LAG;
		return lag == LAG ? FARGER.farge(id) : 0xFF000000 | lag;
	}
}
