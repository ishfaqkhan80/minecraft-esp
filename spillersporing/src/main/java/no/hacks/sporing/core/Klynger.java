package no.hacks.sporing.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Slår sammen blokker som ligger inntil hverandre, så en malmåre blir ett funn. Plassene er lokale i én chunk. */
public final class Klynger {
	private Klynger() { }

	/** x og z er 0–15, y er høyden over bunnen av verden. */
	public static int pakk(int x, int y, int z) {
		return y << 8 | z << 4 | x;
	}

	public static int x(int p) {
		return p & 15;
	}

	public static int y(int p) {
		return p >> 8;
	}

	public static int z(int p) {
		return p >> 4 & 15;
	}

	/** Blokker som deler flate, kant eller hjørne, hører sammen. */
	public static List<int[]> finn(List<Integer> plasser) {
		Set<Integer> igjen = new HashSet<>(plasser);
		List<int[]> svar = new ArrayList<>();
		ArrayDeque<Integer> kø = new ArrayDeque<>();
		for (int start : plasser) {
			if (!igjen.remove(start)) {
				continue;
			}
			List<Integer> klynge = new ArrayList<>();
			kø.add(start);
			while (!kø.isEmpty()) {
				int p = kø.poll();
				klynge.add(p);
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						for (int dx = -1; dx <= 1; dx++) {
							int x = x(p) + dx, y = y(p) + dy, z = z(p) + dz;
							if (x >= 0 && x < 16 && z >= 0 && z < 16 && y >= 0 && igjen.remove(pakk(x, y, z))) {
								kø.add(pakk(x, y, z));
							}
						}
					}
				}
			}
			svar.add(klynge.stream().mapToInt(Integer::intValue).toArray());
		}
		return svar;
	}
}
