package no.hacks.sporing.core;

import static org.junit.jupiter.api.Assertions.*;

import no.hacks.sporing.core.Simulering.Mål;
import no.hacks.sporing.core.Simulering.Resultat;
import org.junit.jupiter.api.Test;

class PosisjonsFilterTest {
	private static final long SEED = 5_000_000L;

	@Test
	void finnerSpillerSomStårStille() {
		Resultat r = Simulering.kjør(Mål.RO, 1000, 60, 5.6, 60, SEED);
		assertTrue(r.median() < 4, r.toString());
		assertTrue(r.p95() < 10, r.toString());
	}

	@Test
	void finnerSpillerSomGårRettFram() {
		Resultat r = Simulering.kjør(Mål.GÅR, 1000, 60, 5.6, 60, SEED);
		assertTrue(r.median() < 15, r.toString());
		assertTrue(r.median() < 0.1 * r.toLinjer(), r.toString());
		assertTrue(r.innenfor() > 0.85, r.toString());
	}

	@Test
	void sierFraOmUsikkerhetNårViStårStille() {
		PosisjonsFilter f = new PosisjonsFilter(30_000, 1);
		f.vinkel(0, 0.3, 0, 0, 0.4);
		for (int i = 1; i < 100; i++) {
			f.stillhet(i / 5.0, 0, 0, 0.4);
		}
		Estimat e = f.estimat();
		assertTrue(e.radius() > 1000, e.toString());
	}

	@Test
	void retningenFølgerMinecraftsFortegn() {
		// Yaw 0 er sør (+z), yaw 90 grader er vest (-x).
		PosisjonsFilter f = new PosisjonsFilter(30_000, 1);
		f.vinkel(0, Math.PI / 2, 0, 0, 0.4);
		assertTrue(f.estimat().x() < -300);
		assertEquals(0, f.estimat().z(), 20);
	}

	@Test
	void usikkerhetenVokserEtterMistetKontakt() {
		PosisjonsFilter f = new PosisjonsFilter(30_000, 1);
		f.kjentPosisjon(0, 100, 200, 0.1);
		assertTrue(f.estimat().radius() < 1);
		f.frem(5);
		double kort = f.estimat().radius();
		f.frem(60);
		double lang = f.estimat().radius();
		assertTrue(kort < lang && lang < 1000, kort + " " + lang);
	}

	@Test
	void beholderAvstandenFraNærkontaktNårBareRetningGjenstår() {
		// Sett på nøyaktig 400 blokker, deretter bare retning: én vinkel skal ikke gjøre avstanden ukjent.
		PosisjonsFilter f = new PosisjonsFilter(30_000, 1);
		f.kjentPosisjon(0, 0, 400, 0.5);
		f.vinkel(1, 0, 0, 0, 0.4);
		assertEquals(400, f.estimat().z(), 15);
		assertTrue(f.estimat().radius() < 25);
	}

	@Test
	void tålerTeleportering() {
		PosisjonsFilter f = new PosisjonsFilter(30_000, 1);
		f.kjentPosisjon(0, 0, 400, 0.5);
		for (int i = 0; i < 20; i++) {
			f.vinkel(1 + i, Math.PI + i * 0.01, 0, 0, 0.4);
		}
		assertTrue(f.estimat().z() < -300, f.estimat().toString());
	}

	@Test
	void girAldriUgyldigeTall() {
		java.util.Random r = new java.util.Random(4);
		PosisjonsFilter f = new PosisjonsFilter(30_000, 1);
		for (int i = 0; i < 3000; i++) {
			switch (r.nextInt(5)) {
				case 0 -> f.kjentPosisjon(i, r.nextGaussian() * 1e4, r.nextGaussian() * 1e4, r.nextInt(6));
				case 1, 2 -> f.vinkel(i, r.nextDouble() * 6.3 - 3.15, r.nextGaussian() * 1e3, r.nextGaussian() * 1e3, 0.4);
				case 3 -> f.stillhet(i, r.nextGaussian() * 1e3, r.nextGaussian() * 1e3, 0.4);
				default -> f.mistetVinkel();
			}
			if (f.startet()) {
				Estimat e = f.estimat();
				assertTrue(Double.isFinite(e.x()) && Double.isFinite(e.z()) && Double.isFinite(e.radius()) && e.radius() >= 0,
						i + " " + e);
			}
		}
	}
}
