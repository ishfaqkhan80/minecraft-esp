package no.hacks.sporing.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Lagres i config/spillersporing.json. Alt kan endres i menyen. */
public final class Innstillinger {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	@SerializedName(value = "enabled", alternate = "aktiv")
	public boolean aktiv = true;
	/** Silhuett gjennom vegger. Slå av hvis en shaderpakke gir svart skjerm. */
	@SerializedName(value = "outline", alternate = "glød")
	public boolean glød = true;
	@SerializedName(value = "playerList", alternate = "liste")
	public boolean liste = true;
	@SerializedName(value = "arrows", alternate = "piler")
	public boolean piler = true;
	@SerializedName("nameTags")
	public boolean navn = true;
	/** Lengste avstand det regnes med for spillere vi bare har retningen til (blokker). */
	@SerializedName(value = "maxDistance", alternate = "maksAvstand")
	public double maksAvstand = 30_000;
	/** Så lenge «sist sett» vises (sekunder). */
	@SerializedName(value = "rememberSeconds", alternate = "glemEtter")
	public double glemEtter = 300;

	/** Gjelder spillere det ikke er gjort et eget valg for. */
	@SerializedName("trackNewPlayers")
	public boolean følgNye = true;
	/** Spillernavn til om spilleren skal vises. */
	@SerializedName("trackedPlayers")
	public Map<String, Boolean> fulgte = new TreeMap<>();
	/** Spillernavn til «#RRGGBB». Andre får farge automatisk. */
	@SerializedName("playerColors")
	public Map<String, String> farger = new TreeMap<>();

	@SerializedName("xray")
	public boolean xray = false;
	@SerializedName("xrayRange")
	public int xrayRekkevidde = 256;
	@SerializedName("xrayBoxes")
	public boolean xrayBokser = true;
	@SerializedName("xrayLabels")
	public int xrayEtiketter = 24;
	/** Blokk- eller gjenstands-ID til «#RRGGBB». */
	@SerializedName("xrayTargets")
	public Map<String, String> xrayMål = new LinkedHashMap<>(Map.of("minecraft:diamond_ore", "#4AEDD9"));

	public boolean følger(String navn) {
		return fulgte.getOrDefault(navn, følgNye);
	}

	private static Path fil() {
		return FabricLoader.getInstance().getConfigDir().resolve("spillersporing.json");
	}

	public static Innstillinger les() {
		try {
			if (Files.exists(fil())) {
				Innstillinger i = GSON.fromJson(Files.readString(fil()), Innstillinger.class);
				if (i != null) {
					i.rett();
					return i;
				}
			}
		} catch (IOException | JsonParseException e) {
			// Ikke skriv over en fil brukeren kan ha redigert feil.
			LoggerFactory.getLogger("spillersporing").warn("Could not read {}. Using defaults.", fil(), e);
			return new Innstillinger();
		}
		Innstillinger i = new Innstillinger();
		i.lagre();
		return i;
	}

	/** Filen kan være redigert for hånd. */
	private void rett() {
		Innstillinger standard = new Innstillinger();
		fulgte = fulgte == null ? standard.fulgte : fulgte;
		farger = farger == null ? standard.farger : farger;
		xrayMål = xrayMål == null ? standard.xrayMål : xrayMål;
		fulgte.values().removeIf(v -> v == null);
		xrayRekkevidde = Math.clamp(xrayRekkevidde, 32, 512);
		xrayEtiketter = Math.clamp(xrayEtiketter, 0, 60);
	}

	public void lagre() {
		try {
			Files.createDirectories(fil().getParent());
			Files.writeString(fil(), GSON.toJson(this));
		} catch (IOException e) {
			LoggerFactory.getLogger("spillersporing").warn("Could not save {}", fil(), e);
		}
	}
}
