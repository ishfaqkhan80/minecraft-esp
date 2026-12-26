package no.hacks.sporing.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Gir hver spiller sin egen farge, og beholder den så lenge spilleren er pålogget. */
public final class Farger {
	/** Lyse farger som skiller seg fra hverandre og fra bakgrunnen. */
	public static final int[] PALETT = {0xFFFF5555, 0xFF55E6FF, 0xFFFFE14D, 0xFFF472F6, 0xFF3DDC84, 0xFFFF9F43,
			0xFF5AA2FF, 0xFFB6F05A, 0xFFA78BFA, 0xFFFFFFFF, 0xFF2DD4BF, 0xFFFF9EC4};

	private final Map<UUID, Integer> valgt = new HashMap<>();

	/** Samme spiller får helst samme farge hver gang. Er den i bruk, velges den som er minst brukt. */
	public int farge(UUID id) {
		return PALETT[valgt.computeIfAbsent(id, this::ledig)];
	}

	private int ledig(UUID id) {
		int[] brukt = new int[PALETT.length];
		valgt.values().forEach(i -> brukt[i]++);
		int start = Math.floorMod(id.hashCode(), PALETT.length), best = start;
		for (int i = 1; i < PALETT.length; i++) {
			int k = (start + i) % PALETT.length;
			if (brukt[k] < brukt[best]) {
				best = k;
			}
		}
		return best;
	}

	/** Frigjør fargene til dem som har logget av. */
	public void behold(Set<UUID> pålogget) {
		valgt.keySet().retainAll(pålogget);
	}

	/** Neste (eller forrige) farge i paletten. En egendefinert farge fører til den første. */
	public static int neste(int farge, int steg) {
		for (int i = 0; i < PALETT.length; i++) {
			if (PALETT[i] == farge) {
				return PALETT[Math.floorMod(i + steg, PALETT.length)];
			}
		}
		return PALETT[0];
	}

	/** «#RRGGBB» til farge, eller reserven når teksten ikke er gyldig. */
	public static int les(String tekst, int reserve) {
		return tekst != null && tekst.matches("#[0-9a-fA-F]{6}") ? 0xFF000000 | Integer.parseInt(tekst.substring(1), 16) : reserve;
	}

	public static String skriv(int farge) {
		return String.format("#%06X", farge & 0xFFFFFF);
	}
}
