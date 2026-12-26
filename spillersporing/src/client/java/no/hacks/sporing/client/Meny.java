package no.hacks.sporing.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.stream.Stream;
import no.hacks.sporing.core.Farger;
import no.hacks.sporing.core.Visning;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Menyen i spillet: hvem som følges, X-ray og innstillinger. Endringer gjelder med en gang og lagres når den lukkes. */
public final class Meny extends Screen {
	public enum Fane {
		SPILLERE("Players"), XRAY("X-ray"), VALG("Settings");

		private final String tittel;

		Fane(String tittel) {
			this.tittel = tittel;
		}
	}

	private static final int HVIT = 0xFFFFFFFF, GRÅ = 0xFFAAAAAA, MAKS_TREFF = 100;
	/** Vises før brukeren har søkt etter noe. */
	private static final List<String> FORSLAG = Stream.of("diamond_ore", "ancient_debris", "emerald_ore", "gold_ore", "iron_ore",
			"redstone_ore", "lapis_ore", "copper_ore", "coal_ore", "nether_quartz_ore", "nether_gold_ore", "spawner", "chest",
			"trapped_chest", "ender_chest", "barrel", "end_portal_frame", "diamond", "netherite_ingot", "elytra")
			.map(s -> "minecraft:" + s).toList();
	private static final java.util.Map<String, String> MALMFARGER = java.util.Map.ofEntries(
			java.util.Map.entry("minecraft:diamond_ore", "#4AEDD9"), java.util.Map.entry("minecraft:diamond", "#4AEDD9"),
			java.util.Map.entry("minecraft:emerald_ore", "#17DD62"), java.util.Map.entry("minecraft:gold_ore", "#FCEE4B"),
			java.util.Map.entry("minecraft:nether_gold_ore", "#FCEE4B"), java.util.Map.entry("minecraft:iron_ore", "#E0B094"),
			java.util.Map.entry("minecraft:redstone_ore", "#FF3B30"), java.util.Map.entry("minecraft:lapis_ore", "#5A7DFF"),
			java.util.Map.entry("minecraft:copper_ore", "#E77C56"), java.util.Map.entry("minecraft:coal_ore", "#9A9A9A"),
			java.util.Map.entry("minecraft:nether_quartz_ore", "#E3DBC4"), java.util.Map.entry("minecraft:ancient_debris", "#D08A63"),
			java.util.Map.entry("minecraft:chest", "#FFA733"), java.util.Map.entry("minecraft:spawner", "#B983FF"));

	private static Fane fane = Fane.SPILLERE;
	private String søk = "";
	private Liste liste;
	private Set<String> viste = Set.of();

	public Meny() {
		super(Component.literal("Spillersporing"));
	}

	public Meny(Fane åpne) {
		this();
		fane = åpne;
	}

	private static Innstillinger valg() {
		return SporingClient.valg();
	}

	@Override
	protected void init() {
		int bredde = Math.min(340, width - 20), x = (width - bredde) / 2, del = (bredde - 8) / 3;
		for (Fane f : Fane.values()) {
			Button b = Button.builder(Component.literal(f.tittel), k -> {
				fane = f;
				rebuildWidgets();
			}).bounds(x + f.ordinal() * (del + 4), 22, del, 20).build();
			b.active = f != fane;
			addRenderableWidget(b);
		}
		switch (fane) {
			case SPILLERE -> {
				knapp(x, 46, del, "Track all", () -> følgAlle(true));
				knapp(x + del + 4, 46, del, "Track none", () -> følgAlle(false));
				knapp(x + 2 * (del + 4), 46, del, "Reset colors", () -> {
					valg().farger.clear();
					rebuildWidgets();
				});
			}
			case XRAY -> {
				addRenderableWidget(new Bryter(x, 46, del, "X-ray: ", () -> valg().xray, v -> {
					valg().xray = v;
					Xray.valgEndret();
				}));
				EditBox felt = new EditBox(font, x + del + 4, 46, bredde - del - 4, 20, Component.literal("Search"));
				felt.setHint(Component.literal("Search any block or item..."));
				felt.setValue(søk);
				felt.setResponder(s -> {
					søk = s;
					fyll(false);
				});
				addRenderableWidget(felt);
			}
			case VALG -> { }
		}
		int topp = fane == Fane.VALG ? 48 : 70;
		liste = addRenderableWidget(new Liste(minecraft, width, height - topp - 32, topp, bredde));
		fyll(true);
		addRenderableWidget(Button.builder(Component.literal("Done"), k -> onClose()).bounds(width / 2 - 75, height - 26, 150, 20).build());
	}

	private void knapp(int x, int y, int bredde, String tekst, Runnable gjør) {
		addRenderableWidget(Button.builder(Component.literal(tekst), k -> gjør.run()).bounds(x, y, bredde, 20).build());
	}

	private void følgAlle(boolean ja) {
		valg().fulgte.clear();
		valg().følgNye = ja;
		rebuildWidgets();
	}

	private void fyll(boolean beholdPlass) {
		double plass = liste.scrollAmount();
		liste.replaceEntries(switch (fane) {
			case SPILLERE -> spillerrader();
			case XRAY -> xrayrader();
			case VALG -> valgrader();
		});
		liste.setScrollAmount(beholdPlass ? plass : 0);
	}

	private static List<PlayerInfo> andre() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getConnection() == null || mc.player == null) {
			return List.of();
		}
		return mc.getConnection().getListedOnlinePlayers().stream().filter(p -> !p.getProfile().id().equals(mc.player.getUUID()))
				.sorted((a, b) -> a.getProfile().name().compareToIgnoreCase(b.getProfile().name())).toList();
	}

	private List<Rad> spillerrader() {
		List<Rad> rader = new ArrayList<>();
		Set<String> navnene = new LinkedHashSet<>();
		for (PlayerInfo p : andre()) {
			String navn = p.getProfile().name();
			navnene.add(navn);
			IntSupplier farge = () -> SporingClient.farge(p.getProfile().id(), navn);
			rader.add(new Rad((g, x, y) -> {
				boolean følges = valg().følger(navn);
				PlayerFaceExtractor.extractRenderState(g, p.getSkin(), x, y + 1, 16);
				g.text(font, navn, x + 22, y, følges ? farge.getAsInt() : GRÅ);
				g.text(font, følges ? status(p) : "Hidden", x + 22, y + 10, GRÅ);
			}, new Bryter(0, 0, 76, "Track: ", () -> valg().følger(navn), v -> valg().fulgte.put(navn, v)),
					new Fargeknapp(farge, f -> valg().farger.put(navn, Farger.skriv(f)))));
		}
		viste = navnene;
		if (rader.isEmpty()) {
			rader.add(new Rad((g, x, y) -> g.text(font, "No other players online", x, y + 5, GRÅ)));
		}
		return rader;
	}

	private String status(PlayerInfo p) {
		for (Visning v : SporingClient.alle()) {
			if (v.id().equals(p.getProfile().id())) {
				return SporingHud.sted(v, minecraft.player.getX(), minecraft.player.getZ());
			}
		}
		return "Unknown location";
	}

	private List<Rad> xrayrader() {
		Set<String> ider = new LinkedHashSet<>();
		String ord = søk.strip().toLowerCase(Locale.ROOT);
		if (ord.isEmpty()) {
			ider.addAll(valg().xrayMål.keySet());
			ider.addAll(FORSLAG);
		} else {
			// Navn som begynner med søkeordet, kommer først.
			List<String> begynner = new ArrayList<>(), inneholder = new ArrayList<>();
			Stream.concat(BuiltInRegistries.BLOCK.keySet().stream(), BuiltInRegistries.ITEM.keySet().stream()).distinct()
					.filter(id -> !id.getPath().endsWith("air") && !(id.getPath().startsWith("deepslate_") && id.getPath().endsWith("_ore")))
					.forEach(id -> {
						String navn = Xray.navn(id).toLowerCase(Locale.ROOT);
						if (navn.startsWith(ord)) {
							begynner.add(id.toString());
						} else if (navn.contains(ord) || id.toString().contains(ord)) {
							inneholder.add(id.toString());
						}
					});
			Collections.sort(begynner);
			Collections.sort(inneholder);
			ider.addAll(begynner);
			ider.addAll(inneholder);
		}
		List<Rad> rader = new ArrayList<>();
		for (String tekst : ider) {
			Identifier id = Identifier.tryParse(tekst);
			if (id == null || !BuiltInRegistries.BLOCK.containsKey(id) && !BuiltInRegistries.ITEM.containsKey(id)) {
				continue;
			}
			if (rader.size() == MAKS_TREFF) {
				rader.add(new Rad((g, x, y) -> g.text(font, "More matches - type a longer name", x, y + 5, GRÅ)));
				break;
			}
			ItemStack bilde = BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.getValue(id).getDefaultInstance()
					: new ItemStack(BuiltInRegistries.BLOCK.getValue(id).asItem() == Items.AIR ? Items.BARRIER : BuiltInRegistries.BLOCK.getValue(id).asItem());
			String navn = Xray.navn(id);
			IntSupplier farge = () -> Farger.les(valg().xrayMål.getOrDefault(tekst, MALMFARGER.get(tekst)),
					Farger.PALETT[Math.floorMod(tekst.hashCode(), Farger.PALETT.length)]);
			rader.add(new Rad((g, x, y) -> {
				g.fakeItem(bilde, x, y + 1);
				g.text(font, font.plainSubstrByWidth(navn, 200), x + 22, y + 5, valg().xrayMål.containsKey(tekst) ? farge.getAsInt() : GRÅ);
			}, new Bryter(0, 0, 76, "Show: ", () -> valg().xrayMål.containsKey(tekst), v -> {
				if (v) {
					valg().xrayMål.put(tekst, Farger.skriv(farge.getAsInt()));
				} else {
					valg().xrayMål.remove(tekst);
				}
				Xray.valgEndret();
			}), new Fargeknapp(farge, f -> {
				valg().xrayMål.put(tekst, Farger.skriv(f));
				Xray.valgEndret();
			})));
		}
		if (rader.isEmpty()) {
			rader.add(new Rad((g, x, y) -> g.text(font, "No matches", x, y + 5, GRÅ)));
		}
		return rader;
	}

	private List<Rad> valgrader() {
		return List.of(
				bryter("Spillersporing", "Everything on or off", () -> valg().aktiv, v -> valg().aktiv = v),
				bryter("Outline through walls", "Turn off if shaders give a black screen", () -> valg().glød, v -> valg().glød = v),
				bryter("Name tags", "Name, distance and health", () -> valg().navn, v -> valg().navn = v),
				bryter("Player list", "The list in the top left corner", () -> valg().liste, v -> valg().liste = v),
				bryter("Off-screen arrows", "Point to players outside the view", () -> valg().piler, v -> valg().piler = v),
				bryter("Track new players", "Used until you choose for a player", () -> valg().følgNye, v -> valg().følgNye = v),
				skyver("Remember last seen", "How long lost players are shown", 30, 900, 30, () -> (int) valg().glemEtter,
						v -> valg().glemEtter = v, v -> v < 120 ? v + " s" : v / 60 + (v % 60 == 0 ? "" : ".5") + " min"),
				skyver("X-ray range", "Limited by your render distance", 32, 512, 16, () -> valg().xrayRekkevidde,
						v -> valg().xrayRekkevidde = v, v -> v + " blocks"),
				bryter("X-ray boxes", "Outline each block", () -> valg().xrayBokser, v -> valg().xrayBokser = v),
				skyver("X-ray labels", "The nearest finds get a name", 0, 60, 4, () -> valg().xrayEtiketter,
						v -> valg().xrayEtiketter = v, v -> v == 0 ? "Off" : String.valueOf(v)));
	}

	private Rad bryter(String navn, String hjelp, BooleanSupplier les, Consumer<Boolean> skriv) {
		return new Rad(tekst(navn, hjelp), new Bryter(0, 0, 100, "", les, skriv));
	}

	private Rad skyver(String navn, String hjelp, int fra, int til, int steg, IntSupplier les, IntConsumer skriv, IntFunction<String> vis) {
		return new Rad(tekst(navn, hjelp), new Skyver(fra, til, steg, les.getAsInt(), skriv, vis));
	}

	private Tegner tekst(String navn, String hjelp) {
		return (g, x, y) -> {
			g.text(font, navn, x, y, HVIT);
			g.text(font, hjelp, x, y + 10, GRÅ);
		};
	}

	@Override
	public void tick() {
		if (fane == Fane.SPILLERE) {
			Set<String> nå = new LinkedHashSet<>();
			andre().forEach(p -> nå.add(p.getProfile().name()));
			if (!nå.equals(viste)) {
				fyll(true);
			}
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		g.centeredText(font, title, width / 2, 8, HVIT);
	}

	/** Verden går videre, så du ser endringene bak menyen. */
	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		SporingClient.valgEndret();
		valg().lagre();
	}

	private interface Tegner {
		void tegn(GuiGraphicsExtractor g, int x, int y);
	}

	private static final class Liste extends ContainerObjectSelectionList<Rad> {
		private final int bredde;

		Liste(Minecraft mc, int skjerm, int høyde, int topp, int bredde) {
			super(mc, skjerm, høyde, topp, 24);
			this.bredde = bredde;
		}

		@Override
		public int getRowWidth() {
			return bredde - 12;
		}

		@Override
		protected int scrollBarX() {
			return getRowRight() + 4;
		}
	}

	/** Tekst til venstre, knapper til høyre. */
	private static final class Rad extends ContainerObjectSelectionList.Entry<Rad> {
		private final Tegner innhold;
		private final List<AbstractWidget> knapper;

		Rad(Tegner innhold, AbstractWidget... knapper) {
			this.innhold = innhold;
			this.knapper = List.of(knapper);
		}

		@Override
		public void extractContent(GuiGraphicsExtractor g, boolean hovered) {
			innhold.tegn(g, getContentX(), getContentY());
			int x = getContentRight();
			for (AbstractWidget w : knapper.reversed()) {
				x -= w.getWidth();
				w.setX(x);
				w.setY(getContentY());
				w.extractRenderState(g);
				x -= 4;
			}
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return knapper;
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return knapper;
		}
	}

	private static final class Bryter extends Button {
		private final String foran;
		private final BooleanSupplier les;
		private final Consumer<Boolean> skriv;

		Bryter(int x, int y, int bredde, String foran, BooleanSupplier les, Consumer<Boolean> skriv) {
			super(x, y, bredde, 20, Component.empty(), k -> { }, DEFAULT_NARRATION);
			this.foran = foran;
			this.les = les;
			this.skriv = skriv;
			oppdater();
		}

		private void oppdater() {
			setMessage(Component.literal(foran + (les.getAsBoolean() ? "§aON" : "§cOFF")));
		}

		@Override
		public void onPress(InputWithModifiers input) {
			skriv.accept(!les.getAsBoolean());
			oppdater();
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g) {
			// Verdien kan også endres med en tast eller fra en annen rad.
			oppdater();
			extractDefaultSprite(g);
			extractDefaultLabel(g.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
		}
	}

	private static final class Fargeknapp extends Button {
		private final IntSupplier les;
		private final IntConsumer skriv;

		Fargeknapp(IntSupplier les, IntConsumer skriv) {
			super(0, 0, 20, 20, Component.literal("Color"), k -> { }, DEFAULT_NARRATION);
			this.les = les;
			this.skriv = skriv;
			setTooltip(Tooltip.create(Component.literal("Click for the next color. Shift-click for the previous.")));
		}

		@Override
		public void onPress(InputWithModifiers input) {
			skriv.accept(Farger.neste(les.getAsInt(), input.hasShiftDown() ? -1 : 1));
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g) {
			extractDefaultSprite(g);
			g.fill(getX() + 4, getY() + 4, getX() + 16, getY() + 16, les.getAsInt());
		}
	}

	private static final class Skyver extends AbstractSliderButton {
		private final int fra, til, steg;
		private final IntConsumer skriv;
		private final IntFunction<String> vis;

		Skyver(int fra, int til, int steg, int nå, IntConsumer skriv, IntFunction<String> vis) {
			super(0, 0, 100, 20, Component.empty(), (nå - fra) / (double) (til - fra));
			this.fra = fra;
			this.til = til;
			this.steg = steg;
			this.skriv = skriv;
			this.vis = vis;
			updateMessage();
		}

		private int verdi() {
			return Math.min(til, fra + (int) Math.round(value * (til - fra) / steg) * steg);
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.literal(vis.apply(verdi())));
		}

		@Override
		protected void applyValue() {
			skriv.accept(verdi());
		}
	}
}
