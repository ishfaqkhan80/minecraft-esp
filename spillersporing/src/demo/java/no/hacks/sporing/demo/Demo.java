package no.hacks.sporing.demo;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import io.netty.channel.ChannelHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import no.hacks.sporing.client.Innstillinger;
import no.hacks.sporing.client.Meny;
import no.hacks.sporing.client.SporingClient;
import no.hacks.sporing.client.Xray;
import no.hacks.sporing.core.Visning;

/** Åpner en egen verden med kunstige medspillere, viser modden fram og gir deg så styringen. */
public final class Demo implements ClientModInitializer {
	private static final int BAKKE = -60;
	/** Når hvert avsnitt av omvisningen slutter, i tikk (20 per sekund). */
	private static final int UTEN = 100, VEGG = 240, NÆR = 380, FJERN = 500, UT = 860, TILBAKE = 1040, PILER = 1160, SKJULT = 1300,
			MENY = 1420, RØNTGEN = 1640, XMENY = 1780;
	private static final boolean BILDER = System.getenv("DEMO_BILDER") != null;

	private final Map<String, ServerPlayer> spillere = new LinkedHashMap<>();
	private MinecraftServer server;
	private long servertikk;
	private boolean laget;
	private int ventet;
	private double x, y, yaw, pitch;
	/** Leses også av servertråden. -1 = ikke startet. */
	private volatile int tikk = -1;

	@Override
	public void onInitializeClient() {
		KeyMapping igjen = KeyMappingHelper.registerKeyMapping(new KeyMapping("Show the demo again", InputConstants.KEY_R,
				KeyMapping.Category.MISC));
		ServerTickEvents.END_SERVER_TICK.register(this::servertikk);
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (igjen.consumeClick()) {
				if (tikk >= XMENY) {
					start();
				}
			}
			klienttikk(mc);
		});
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spillersporing-demo", "tekst"), this::tegn);
	}

	// Serveren: verden og medspillerne

	private void servertikk(MinecraftServer s) {
		if (s.getPlayerList().getPlayers().isEmpty()) {
			return;
		}
		if (server != s) {
			server = s;
			servertikk = 0;
			spillere.clear();
			for (String k : new String[] {"gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
					"time set 6000", "fill -9 -60 7 9 -54 7 minecraft:stone_bricks", "fill 14 -60 24 40 -55 24 minecraft:oak_planks",
					"tp @a 0.5 -60 0.5 0 0"}) {
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), k);
			}
			for (String navn : new String[] {"Alex", "Steve", "Nils", "Kari", "Ola"}) {
				spillere.put(navn, nySpiller(s, navn));
			}
		}
		double t = servertikk++ / 20.0;
		if (tikk == PILER || tikk == XMENY - 1) {
			// Nå er alt rundt deg lastet: en steinhaug med malm og kiste i, og årer langt unna under gresset.
			for (String k : new String[] {"fill -120 -60 55 -90 -48 85 minecraft:stone", "fill -112 -56 62 -111 -55 63 minecraft:diamond_ore",
					"setblock -110 -54 63 minecraft:diamond_ore", "fill -100 -53 70 -99 -53 71 minecraft:gold_ore", "setblock -95 -57 66 minecraft:emerald_ore",
					"setblock -104 -58 78 minecraft:chest", "fill -150 -62 190 -149 -62 191 minecraft:diamond_ore",
					"fill -60 -62 200 -59 -62 200 minecraft:gold_ore", "fill -95 -62 225 -94 -62 226 minecraft:diamond_ore", "setblock -20 -62 170 minecraft:chest"}) {
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), k);
			}
		}
		// Alex går fram og tilbake bak veggen.
		double fase = t * 2.5 % 20;
		boolean høyre = fase < 10;
		flytt("Alex", (høyre ? fase : 20 - fase) - 4.5, 20.5, høyre ? -90 : 90);
		// Steve løper i ring bak plankeveggen.
		double v = t * 0.6;
		flytt("Steve", 27 + 9 * Math.cos(v), 38 + 9 * Math.sin(v), (float) Math.toDegrees(v));
		spillere.get("Steve").setHealth(13);
		// Nils står 250 blokker unna og gjemmer seg mot slutten, og deretter hvert 20. sekund.
		int d = tikk;
		spillere.get("Nils").setShiftKeyDown(d >= PILER && (d < SKJULT || d > XMENY && (d - XMENY) / 400 % 2 == 1));
		flytt("Nils", 60.5, 250.5, 180);
		flytt("Kari", 300.5, 954.5, 180);
		// Ola går rett fram i vanlig gangfart, og snur etter syv minutter.
		double gått = t * 4.317 % 3600;
		flytt("Ola", -900 + (gått < 1800 ? gått : 3600 - gått), 1200.5, gått < 1800 ? -90 : 90);
		// Uten klient må vi drive spillerne selv, ellers melder de seg ikke på locator bar.
		spillere.values().forEach(ServerPlayer::doTick);
	}

	private void flytt(String navn, double px, double pz, float retning) {
		ServerPlayer p = spillere.get(navn);
		p.setPos(px, BAKKE, pz);
		p.setYRot(retning);
		p.setYHeadRot(retning);
	}

	private static ServerPlayer nySpiller(MinecraftServer s, String navn) {
		UUID id = UUID.nameUUIDFromBytes(("demo:" + navn).getBytes());
		CommonListenerCookie info = CommonListenerCookie.createInitial(new GameProfile(id, navn), false);
		ServerPlayer p = new ServerPlayer(s, s.overworld(), info.gameProfile(), info.clientInformation());
		Connection k = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(new ChannelHandler[] {k});
		s.getPlayerList().placeNewPlayer(k, p, info);
		return p;
	}

	// Klienten: omvisningen

	private void klienttikk(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			if (!laget && mc.gui.screen() instanceof Screen skjerm && mc.gui.overlay() == null) {
				laget = true;
				// Omvisningen skal gå selv om vinduet ikke er fremst.
				mc.options.pauseOnLostFocus = false;
				String navn = "Demo " + System.currentTimeMillis();
				mc.createWorldOpenFlows().createFreshLevel(navn,
						new LevelSettings(navn, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(1, false, false),
						r -> r.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), skjerm);
			}
			tikk = -1;
			ventet = 0;
			return;
		}
		if (mc.isPaused()) {
			return;
		}
		if (tikk < 0) {
			// La verden bli ferdig tegnet først.
			if (++ventet < 80) {
				return;
			}
			start();
		}
		int t = tikk++;
		if (t < XMENY) {
			SporingClient.valg().aktiv = t >= UTEN;
			før(mc, t);
		}
		if (t == SKJULT || t == RØNTGEN) {
			mc.gui.setScreen(new Meny(t == SKJULT ? Meny.Fane.SPILLERE : Meny.Fane.XRAY));
		} else if (t == MENY || t == XMENY) {
			mc.gui.setScreen(null);
		}
		if (t == MENY) {
			SporingClient.valg().xray = true;
			Xray.valgEndret();
		}
		if (t % 100 == 0 && t <= SKJULT) {
			logg(t);
		}
		if (BILDER && (t == 60 || t == 200 || t == 340 || t == 480 || t == 850 || t == 1030 || t == 1130 || t == 1280 || t == 1400 || t == 1600 || t == 1760 || t == 1840)) {
			Screenshot.grab(mc.gameDirectory, "demo-" + t + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> { });
		}
		if (BILDER && t == 1880) {
			// Kjørt for bildenes skyld: lukk spillet selv.
			mc.stop();
		}
	}

	private void start() {
		Innstillinger valg = SporingClient.valg();
		valg.xray = false;
		valg.xrayMål.clear();
		valg.xrayMål.putAll(Map.of("minecraft:diamond_ore", "#4AEDD9", "minecraft:gold_ore", "#FCEE4B",
				"minecraft:emerald_ore", "#17DD62", "minecraft:chest", "#FFA733"));
		x = 0.5;
		y = BAKKE;
		yaw = 0;
		pitch = 0;
		tikk = 0;
		// Glem det modden vet, så omvisningen begynner likt hver gang.
		try {
			var f = SporingClient.class.getDeclaredField("verden");
			f.setAccessible(true);
			f.set(null, null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Flytter og snur deg jevnt gjennom omvisningen. */
	private void før(Minecraft mc, int t) {
		double målYaw = 0, målPitch = 0, målY = BAKKE;
		if (t >= VEGG && t < NÆR) {
			målYaw = mot(27, 38);
		} else if (t >= NÆR) {
			målY = BAKKE + 25;
			målYaw = 8;
			if (t >= FJERN && t < UT) {
				x -= 0.5;
			} else if (t >= UT && t < TILBAKE) {
				x += 0.5;
			} else if (t >= TILBAKE && t < PILER) {
				målYaw = 180;
			} else if (t >= MENY) {
				målYaw = mot(-105, 70);
				målPitch = 8;
			} else if (t >= PILER) {
				målYaw = mot(60.5, 250.5);
				målPitch = 4;
			}
		}
		yaw += Mth.wrapDegrees(målYaw - yaw) * 0.08;
		pitch += (målPitch - pitch) * 0.08;
		y += (målY - y) * 0.06;
		mc.player.getAbilities().flying = t >= NÆR;
		mc.player.setDeltaMovement(0, 0, 0);
		mc.player.setPos(x, y, 0.5);
		mc.player.setYRot((float) yaw);
		mc.player.setXRot((float) pitch);
	}

	private double mot(double tx, double tz) {
		return Math.toDegrees(Math.atan2(-(tx - x), tz - 0.5));
	}

	private void logg(int t) {
		for (Visning v : SporingClient.visninger()) {
			ServerPlayer p = spillere.get(v.navn());
			System.out.printf("DEMO t=%d %s %s feil=%.1f radius=%.1f%n", t, v.navn(), v.kilde(),
					Math.hypot(v.x() - p.getX(), v.z() - p.getZ()), v.radius());
		}
	}

	private String[] tekst() {
		int t = tikk;
		if (t < 0) {
			return new String[] {"The demo is about to start", "Sit back, the tour runs by itself"};
		} else if (t < UTEN) {
			return new String[] {"WITHOUT the mod", "Alex walks behind the wall, but you only see stone"};
		} else if (t < VEGG) {
			return new String[] {"WITH the mod", "You see Alex through the wall, with distance and health"};
		} else if (t < NÆR) {
			return new String[] {"Steve runs behind another wall", "Every player gets a different color"};
		} else if (t < FJERN) {
			return new String[] {"Kari and Ola are over 900 meters away", "The server only sends the direction, not the distance"};
		} else if (t < UT) {
			return new String[] {"You move sideways", "Now the mod works out the distance. Watch the numbers!"};
		} else if (t < TILBAKE) {
			return new String[] {"You turn and go back", "This helps most for Ola, who is walking"};
		} else if (t < PILER) {
			return new String[] {"You turn your back", "The arrows show where they are"};
		} else if (t < SKJULT) {
			return new String[] {"Nils sneaks and disappears", "The mod remembers the last known place"};
		} else if (t < MENY) {
			return new String[] {"Press M for the menu", "Choose who to track, and their colors"};
		} else if (t < RØNTGEN) {
			return new String[] {"X-ray: press N", "Ores and chests show through stone, hundreds of blocks away"};
		} else if (t < XMENY) {
			return new String[] {"Choose what to look for", "Search for any block or item"};
		} else if (t < XMENY + 600) {
			return new String[] {"Now you are in control!  W A S D, mouse, Space and Shift", "M = menu   N = X-ray   K = on/off   R = show the tour again"};
		}
		return null;
	}

	private void tegn(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		String[] linjer = tekst();
		if (mc.level == null || mc.player == null || linjer == null) {
			return;
		}
		int midt = g.guiWidth() / 2, topp = g.guiHeight() - 78;
		int halv = Math.max(mc.font.width(linjer[0]), mc.font.width(linjer[1])) / 2 + 8;
		g.fill(midt - halv, topp, midt + halv, topp + 30, 0xC0101820);
		g.text(mc.font, linjer[0], midt - mc.font.width(linjer[0]) / 2, topp + 5, 0xFFFFD75E);
		g.text(mc.font, linjer[1], midt - mc.font.width(linjer[1]) / 2, topp + 17, 0xFFFFFFFF);
	}
}
