package no.hacks.sporing.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SporerTest {
	private static final UUID A = new UUID(1, 2);
	private final Sporer s = new Sporer(30_000, 300);

	@BeforeEach
	void start() {
		s.egenPosisjon(0, 0, 0, 0.05);
		s.pålogget(Map.of(A, "Alex"));
	}

	private Visning vis(double t) {
		s.oppdater(t);
		return s.visninger(t).getFirst();
	}

	@Test
	void påloggetUtenPosisjon() {
		assertEquals(Kilde.UKJENT, vis(1).kilde());
		assertFalse(vis(1).harPosisjon());
		assertEquals("Alex", vis(1).navn());
	}

	@Test
	void entitetVinnerOverWaypoint() {
		s.entitet(1, A, "Alex", 10, 64, 20, 18);
		s.waypointBlokk(1, A, 500, 70, 500);
		Visning v = vis(1);
		assertEquals(Kilde.ENTITET, v.kilde());
		assertEquals(10, v.x());
		assertEquals(18, v.helse());
	}

	@Test
	void blirSistSettMedVoksendeOmråde() {
		s.entitet(1, A, "Alex", 10, 64, 20, 18);
		vis(1);
		Visning v = vis(4);
		assertEquals(Kilde.SIST_SETT, v.kilde());
		assertEquals(64, v.y());
		assertEquals(3, v.alder(), 1e-9);
		for (int i = 0; i < 4; i++) {
			vis(30);
		}
		assertTrue(vis(30).radius() > v.radius());
	}

	@Test
	void glemmesEtterEnStund() {
		s.entitet(1, A, "Alex", 10, 64, 20, 18);
		vis(1);
		assertEquals(Kilde.UKJENT, vis(400).kilde());
	}

	@Test
	void chunkGirMidtenOgÅtteBlokkersRadius() {
		s.waypointChunk(1, A, -2, 3);
		Visning v = vis(1);
		assertEquals(Kilde.CHUNK, v.kilde());
		assertEquals(-24, v.x());
		assertEquals(56, v.z());
		assertEquals(8, v.radius());
	}

	@Test
	void retningAleneErIkkePresis() {
		s.waypointRetning(1, A, 0.5);
		Visning v = vis(1);
		assertEquals(Kilde.RETNING, v.kilde());
		assertEquals(0.5, v.retning());
		assertFalse(v.presis(0, 0));
	}

	@Test
	void waypointSomForsvinnerBlirSistSett() {
		s.waypointBlokk(1, A, 300, 70, 0);
		vis(1);
		s.waypointBorte(A);
		Visning v = vis(2);
		assertEquals(Kilde.SIST_SETT, v.kilde());
		assertEquals(300.5, v.x(), 5);
	}

	@Test
	void lengeIRoGirIkkeGammeltAnslag() {
		s.waypointBlokk(1, A, 300, 70, 0);
		for (int t = 1; t < 600; t++) {
			vis(t);
		}
		s.waypointBorte(A);
		assertTrue(vis(600).radius() < 10, vis(600).toString());
	}

	@Test
	void waypointUtenSpillerVisesIkke() {
		s.waypointBlokk(1, new UUID(7, 7), 300, 70, 0);
		s.oppdater(1);
		assertEquals(1, s.visninger(1).size());
	}

	@Test
	void utloggetSpillerFjernes() {
		s.pålogget(Map.of());
		assertTrue(s.visninger(1).isEmpty());
	}

	@Test
	void historikkenFinnerPosisjonenForForsinkelsen() {
		EgenHistorikk h = new EgenHistorikk();
		for (int i = 0; i < 500; i++) {
			h.legg(i * 0.05, i, -i);
		}
		assertEquals(490.5, h.ved(490.5 * 0.05)[0], 1e-6);
		assertEquals(499, h.ved(1e9)[0]);
		assertEquals(500 - 128, h.ved(0)[0]);
	}

	@Test
	void hundreSpillereErRaskt() {
		for (int i = 0; i < 100; i++) {
			s.waypointRetning(1, new UUID(9, i), i * 0.06);
		}
		// CPU-tid, ikke klokketid: andre programmer på maskinen skal ikke avgjøre om testen består.
		var cpu = java.lang.management.ManagementFactory.getThreadMXBean();
		double sum = 0;
		for (int i = 0; i < 400; i++) {
			double t = 1 + i * 0.05;
			s.egenPosisjon(t, i * 0.28, 0, 0.05);
			long start = cpu.getCurrentThreadCpuTime();
			s.oppdater(t);
			// To nye vinkler per steg svarer til rask bevegelse på tvers av mange spillere.
			s.waypointRetning(t, new UUID(9, i % 100), (i % 100) * 0.06);
			s.waypointRetning(t, new UUID(9, (i + 50) % 100), ((i + 50) % 100) * 0.06);
			double ms = (cpu.getCurrentThreadCpuTime() - start) / 1e6;
			if (i >= 200) {
				sum += ms;
			}
		}
		System.out.printf("YTELSE 100 spillere: %.2f ms CPU per steg%n", sum / 200);
		assertTrue(sum / 200 < 10, "snitt ms per steg: " + sum / 200);
	}
}
