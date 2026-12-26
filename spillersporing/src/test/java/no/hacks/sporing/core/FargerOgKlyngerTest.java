package no.hacks.sporing.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FargerOgKlyngerTest {
	@Test
	void alleFårUlikFargeSåLengePalettenRekker() {
		Random r = new Random(4);
		for (int runde = 0; runde < 50; runde++) {
			Farger f = new Farger();
			Set<Integer> sett = new HashSet<>();
			for (int i = 0; i < Farger.PALETT.length; i++) {
				sett.add(f.farge(new UUID(r.nextLong(), r.nextLong())));
			}
			assertEquals(Farger.PALETT.length, sett.size());
		}
	}

	@Test
	void fargenEndresIkkeNårAndreKommerOgGår() {
		Farger f = new Farger();
		UUID a = new UUID(1, 1), b = new UUID(1, 2);
		int farge = f.farge(a);
		f.farge(b);
		f.behold(Set.of(a));
		assertEquals(farge, f.farge(a));
	}

	@Test
	void fargeTekst() {
		assertEquals(0xFF4AEDD9, Farger.les("#4AEDD9", 0));
		assertEquals("#4AEDD9", Farger.skriv(0xFF4AEDD9));
		assertEquals(7, Farger.les("blå", 7));
		assertEquals(7, Farger.les(null, 7));
		assertEquals(Farger.PALETT[Farger.PALETT.length - 1], Farger.neste(Farger.PALETT[0], -1));
	}

	@Test
	void åreBlirEttFunn() {
		List<int[]> k = Klynger.finn(List.of(Klynger.pakk(3, 60, 3), Klynger.pakk(4, 61, 4), Klynger.pakk(4, 62, 4), Klynger.pakk(9, 60, 3)));
		assertEquals(2, k.size());
		assertEquals(3, k.get(0).length);
	}

	@Test
	void motsattKantAvChunkenHengerIkkeSammen() {
		assertEquals(2, Klynger.finn(List.of(Klynger.pakk(15, 5, 2), Klynger.pakk(0, 5, 3))).size());
	}

	@Test
	void ingenBlokkerForsvinner() {
		Random r = new Random(1);
		Set<Integer> alle = new HashSet<>();
		while (alle.size() < 3000) {
			alle.add(Klynger.pakk(r.nextInt(16), r.nextInt(384), r.nextInt(16)));
		}
		Set<Integer> ut = new HashSet<>();
		int antall = 0;
		for (int[] k : Klynger.finn(new ArrayList<>(alle))) {
			for (int p : k) {
				ut.add(p);
				antall++;
			}
		}
		assertEquals(3000, antall);
		assertTrue(ut.equals(alle));
	}
}
