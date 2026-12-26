package no.hacks.sporing.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class EtikettplassTest {
	@Test
	void ledigPlassGirØnsketSted() {
		Etikettplass p = new Etikettplass(0, 200);
		assertEquals(100, p.plasser(0, 50, 10, 100));
		assertEquals(100, p.plasser(50, 90, 10, 100), "ved siden av hverandre er greit");
	}

	@Test
	void sammeStedStablesTettInntil() {
		Etikettplass p = new Etikettplass(0, 200);
		assertEquals(100, p.plasser(0, 50, 10, 100));
		assertEquals(90, p.plasser(10, 60, 10, 100));
		assertEquals(110, p.plasser(20, 70, 10, 100));
	}

	@Test
	void flyttesNedNårDetErFulltØverst() {
		Etikettplass p = new Etikettplass(0, 200);
		p.reserver(0, 0, 100, 40);
		assertEquals(40, p.plasser(0, 50, 10, -5));
	}

	@Test
	void sierFraNårDetErFullt() {
		Etikettplass p = new Etikettplass(0, 30);
		for (int i = 0; i < 3; i++) {
			assertTrue(p.plasser(0, 50, 10, 10) >= 0);
		}
		assertEquals(Etikettplass.INGEN, p.plasser(0, 50, 10, 10));
	}

	@Test
	void ingenOverlapperNårMangeStårTett() {
		Random r = new Random(1);
		for (int runde = 0; runde < 200; runde++) {
			Etikettplass p = new Etikettplass(2, 238);
			List<int[]> lagt = new ArrayList<>();
			for (int i = 0; i < 100; i++) {
				int x = r.nextInt(300), b = 40 + r.nextInt(100), y = p.plasser(x, x + b, 10, 80 + r.nextInt(80));
				if (y == Etikettplass.INGEN) {
					continue;
				}
				assertTrue(y >= 2 && y + 10 <= 238);
				for (int[] a : lagt) {
					assertFalse(x < a[1] && a[0] < x + b && y < a[2] + 10 && a[2] < y + 10);
				}
				lagt.add(new int[] {x, x + b, y});
			}
			assertTrue(lagt.size() > 20);
		}
	}
}
