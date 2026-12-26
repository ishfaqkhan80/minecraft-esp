package no.hacks.sporing.core;

import java.util.ArrayList;
import java.util.List;

/** Finner ledig plass på skjermen, så navnene ikke legger seg oppå hverandre. Lages på nytt for hvert bilde. */
public final class Etikettplass {
	/** Returneres når hele kolonnen er full. */
	public static final int INGEN = Integer.MIN_VALUE;

	private record Felt(int x1, int y1, int x2, int y2) { }

	private final int minY, maksY;
	private final List<Felt> opptatt = new ArrayList<>();

	public Etikettplass(int minY, int maksY) {
		this.minY = minY;
		this.maksY = maksY;
	}

	/** Hold dette området fritt. x2 og y2 er ikke med. */
	public void reserver(int x1, int y1, int x2, int y2) {
		opptatt.add(new Felt(x1, y1, x2, y2));
	}

	/** Nærmeste ledige topp for en etikett mellom x1 og x2, rett over eller under den ønskede. Plassen reserveres. */
	public int plasser(int x1, int x2, int høyde, int ønsket) {
		int start = Math.max(minY, Math.min(maksY - høyde, ønsket));
		int opp = let(x1, x2, høyde, start, true), ned = let(x1, x2, høyde, start, false);
		int y = opp == INGEN ? ned : ned == INGEN || start - opp <= ned - start ? opp : ned;
		if (y != INGEN) {
			reserver(x1, y, x2, y + høyde);
		}
		return y;
	}

	private int let(int x1, int x2, int høyde, int y, boolean opp) {
		while (y >= minY && y + høyde <= maksY) {
			Felt f = treff(x1, y, x2, y + høyde);
			if (f == null) {
				return y;
			}
			// Hopp rett forbi det som er i veien.
			y = opp ? f.y1 - høyde : f.y2;
		}
		return INGEN;
	}

	private Felt treff(int x1, int y1, int x2, int y2) {
		for (Felt f : opptatt) {
			if (x1 < f.x2 && f.x1 < x2 && y1 < f.y2 && f.y1 < y2) {
				return f;
			}
		}
		return null;
	}
}
