package no.hacks.sporing.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import io.netty.channel.ChannelHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import no.hacks.sporing.client.Innstillinger;
import no.hacks.sporing.client.Meny;
import no.hacks.sporing.client.SporingClient;
import no.hacks.sporing.client.Xray;
import no.hacks.sporing.core.Kilde;
import no.hacks.sporing.core.Visning;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

/** Kjører i ekte Minecraft: en kunstig medspiller flyttes rundt på serveren, og vi ser hva klienten viser. */
public final class SporingGameTest implements FabricClientGameTest {
	private static final UUID ID = UUID.fromString("00000000-0000-4000-8000-0000000000aa");

	@Override
	public void runTest(ClientGameTestContext c) {
		try (TestSingleplayerContext spill = c.worldBuilder().create()) {
			c.waitTicks(60);
			spill.getServer().runCommand("gamemode creative @a");
			spill.getServer().runCommand("tp @a 0.5 -60 0.5 0 0");
			spill.getServer().runCommand("fill -6 -60 6 6 -54 6 minecraft:stone");
			ServerPlayer alex = spill.getServer().computeOnServer(server -> {
				CommonListenerCookie info = CommonListenerCookie.createInitial(new GameProfile(ID, "Alex"), false);
				ServerPlayer p = new ServerPlayer(server, server.overworld(), info.gameProfile(), info.clientInformation());
				Connection k = new Connection(PacketFlow.SERVERBOUND);
				new EmbeddedChannel(new ChannelHandler[] {k});
				server.getPlayerList().placeNewPlayer(k, p, info);
				p.teleportTo(0.5, -60, 20.5);
				return p;
			});
			// En kunstig spiller har ingen klient som driver den. Uten dette melder den seg ikke på locator bar.
			ServerTickEvents.END_SERVER_TICK.register(s -> {
				if (s.getPlayerList().getPlayer(ID) == alex) {
					alex.doTick();
				}
			});

			// 1. Bak en vegg, 20 blokker unna.
			c.waitTicks(40);
			Visning v = vis(c);
			krev(v.kilde() == Kilde.ENTITET, "nær: " + v);
			krev(Math.hypot(v.x() - 0.5, v.z() - 20.5) < 0.5, "nær, posisjon: " + v);
			krev(c.computeOnClient(mc -> mc.shouldEntityAppearGlowing(mc.level.getPlayerByUUID(ID))), "skal ha silhuett");
			c.takeScreenshot("1-bak-vegg");

			prøvValgene(c);
			prøvXray(c, spill);

			// 2. 1000 blokker unna: bare retning.
			spill.getServer().runOnServer(s -> alex.teleportTo(300.5, -60, 954.5));
			c.waitTicks(40);
			v = vis(c);
			krev(v.kilde() == Kilde.RETNING, "fjern: " + v);
			double fasit = Math.atan2(-300, 954);
			krev(Math.abs(v.retning() - fasit) < 0.01, "retning " + v.retning() + ", fasit " + fasit);
			krev(!v.presis(0, 0), "skal ikke påstå kjent avstand: " + v);
			c.takeScreenshot("2-bare-retning");

			// 3. Gå 150 blokker på tvers, med samme fart som sprint i lufta.
			for (int i = 0; i < 300; i++) {
				c.runOnClient(mc -> mc.player.setPos(mc.player.getX() - 0.5, -50, mc.player.getZ()));
				c.waitTick();
			}
			c.waitTicks(10);
			v = vis(c);
			double feil = Math.hypot(v.x() - 300.5, v.z() - 954.5);
			System.out.printf("RESULTAT feil etter 150 blokker på tvers: %.1f blokker, oppgitt radius %.1f%n", feil, v.radius());
			krev(v.presis(-150, 0), "skal være presis: " + v);
			krev(feil < 30, "feil " + feil + ": " + v);
			c.takeScreenshot("3-beregnet-posisjon");

			// 4. Bak ryggen: pil i kanten.
			c.runOnClient(mc -> mc.player.setYRot(180));
			c.waitTicks(5);
			c.takeScreenshot("4-pil");

			// 5. Sniker: locator bar slutter å sende, og vi viser sist kjente område.
			spill.getServer().runOnServer(s -> alex.setShiftKeyDown(true));
			c.waitTicks(60);
			v = vis(c);
			krev(v.kilde() == Kilde.SIST_SETT, "skjult: " + v);
			c.takeScreenshot("5-sist-sett");

			// 6. Logget ut.
			spill.getServer().runOnServer(s -> s.getPlayerList().remove(alex));
			c.waitTicks(30);
			krev(c.computeOnClient(mc -> SporingClient.visninger().isEmpty()), "skal være borte etter utlogging");
			System.out.println("RESULTAT alle steg i spillet er bestått");
		}
	}

	/** Menyen åpnes med M, og en spiller som ikke følges, forsvinner fra skjermen. */
	private static void prøvValgene(ClientGameTestContext c) {
		c.getInput().pressKey(InputConstants.KEY_M);
		c.waitTicks(5);
		krev(c.computeOnClient(mc -> mc.gui.screen() instanceof Meny), "M skal åpne menyen");
		c.takeScreenshot("6-meny-spillere");
		klikkRad(c, 0, 0);
		krev(c.computeOnClient(mc -> !SporingClient.valg().følger("Alex")), "Track-knappen skal slå av Alex");
		c.waitTicks(2);
		krev(c.computeOnClient(mc -> SporingClient.visninger().isEmpty()), "Alex skal være skjult");
		krev(c.computeOnClient(mc -> !mc.shouldEntityAppearGlowing(mc.level.getPlayerByUUID(ID))), "skjult spiller skal ikke ha silhuett");
		klikkRad(c, 0, 0);
		int før = c.computeOnClient(mc -> SporingClient.farge(ID, "Alex"));
		klikkRad(c, 0, 1);
		krev(c.computeOnClient(mc -> SporingClient.farge(ID, "Alex")) != før, "fargeknappen skal bytte farge");
		c.setScreen(() -> new Meny(Meny.Fane.VALG));
		c.waitTicks(3);
		c.takeScreenshot("7-meny-valg");
		c.setScreen(() -> null);
		c.waitTicks(2);
		krev(SporingClient.valg().følger("Alex"), "Alex skal følges igjen");
		krev(Innstillinger.les().farger.containsKey("Alex"), "valgene skal lagres når menyen lukkes");
	}

	/** Trykker på en knapp i menyen med musen. */
	private static void klikkRad(ClientGameTestContext c, int rad, int knapp) {
		double[] sted = c.computeOnClient(mc -> {
			var liste = mc.gui.screen().children().stream().filter(w -> w instanceof ContainerObjectSelectionList<?>).findFirst().orElseThrow();
			var linje = (ContainerEventHandler) ((ContainerObjectSelectionList<?>) liste).children().get(rad);
			var w = (AbstractWidget) linje.children().get(knapp);
			double skala = mc.getWindow().getGuiScale();
			return new double[] {(w.getX() + w.getWidth() / 2.0) * skala, (w.getY() + w.getHeight() / 2.0) * skala};
		});
		c.getInput().setCursorPos(sted[0], sted[1]);
		c.waitTick();
		c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		c.waitTicks(2);
	}

	private static void prøvXray(ClientGameTestContext c, TestSingleplayerContext spill) {
		spill.getServer().runCommand("fill 60 -62 100 61 -62 101 minecraft:diamond_ore");
		spill.getServer().runCommand("setblock 62 -62 102 minecraft:deepslate_diamond_ore");
		spill.getServer().runCommand("setblock -9 -61 9 minecraft:gold_ore");
		spill.getServer().runCommand("summon item 4.5 -60 14.5 {Item:{id:\"minecraft:elytra\",count:1},NoGravity:1b,Age:-32768}");
		c.runOnClient(mc -> {
			Innstillinger valg = SporingClient.valg();
			valg.xray = true;
			valg.xrayMål.clear();
			valg.xrayMål.put("minecraft:diamond_ore", "#4AEDD9");
			valg.xrayMål.put("minecraft:gold_ore", "#FCEE4B");
			valg.xrayMål.put("minecraft:elytra", "#F472F6");
			Xray.valgEndret();
		});
		c.waitTicks(100);
		List<Xray.Funn> f = c.computeOnClient(mc -> Xray.funn());
		System.out.println("RESULTAT xray: " + f.stream().map(x -> x.navn() + " x" + x.antall()).toList());
		krev(f.stream().anyMatch(x -> x.navn().equals("Diamond Ore") && x.antall() == 5 && Math.hypot(x.x() - 61, x.z() - 101) < 1), "åren: " + f);
		krev(f.stream().anyMatch(x -> x.navn().equals("Gold Ore") && x.antall() == 1), "gull: " + f);
		krev(f.stream().anyMatch(x -> x.navn().equals("Elytra")), "gjenstand: " + f);
		c.takeScreenshot("8-xray");
		c.setScreen(() -> new Meny(Meny.Fane.XRAY));
		c.waitTicks(3);
		c.takeScreenshot("9-meny-xray");
		c.setScreen(() -> null);

		spill.getServer().runCommand("setblock -9 -61 9 minecraft:dirt");
		c.waitTicks(20);
		krev(c.computeOnClient(mc -> Xray.funn().stream().noneMatch(x -> x.navn().equals("Gold Ore"))), "utgravd malm skal forsvinne");

		// Verste tilfelle: en blokk som finnes overalt.
		int[] chunker = new int[1];
		long verst = 0, sum = 0;
		c.runOnClient(mc -> {
			SporingClient.valg().xrayMål.put("minecraft:grass_block", "#55FF55");
			Xray.valgEndret();
			chunker[0] = mc.level.getChunkSource().getLoadedChunksCount();
		});
		for (int i = 0; i < 100; i++) {
			long ns = c.computeOnClient(mc -> {
				long start = System.nanoTime();
				Xray.steg(mc);
				return System.nanoTime() - start;
			});
			verst = Math.max(verst, ns);
			sum += ns;
			c.waitTick();
		}
		System.out.printf("RESULTAT xray, gress i %d chunker: snitt %.2f ms, verst %.2f ms per tikk%n", chunker[0], sum / 1e8, verst / 1e6);
		c.runOnClient(mc -> {
			SporingClient.valg().xray = false;
			Xray.valgEndret();
		});
		spill.getServer().runCommand("kill @e[type=minecraft:item]");
	}

	private static Visning vis(ClientGameTestContext c) {
		return c.computeOnClient(mc -> SporingClient.visninger().stream().filter(v -> v.id().equals(ID)).findFirst()
				.orElseThrow(() -> new AssertionError("Alex mangler")));
	}

	private static void krev(boolean ok, String melding) {
		if (!ok) {
			throw new AssertionError(melding);
		}
	}
}
