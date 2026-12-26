package no.hacks.sporing.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Etterligner serveren (26.4.1): ny vinkel først når den har endret seg mer enn 0,5 grader. 20 steg per sekund. */
final class Simulering {
	enum Mål { RO, GÅR, SVINGER, STOPP_OG_GÅ }

	/** Median og 95-persentil av feilen, andel innenfor oppgitt radius, og median for tolinjemetoden. */
	record Resultat(double median, double p95, double innenfor, double radius, double toLinjer) {
	}

	/** @param sekunder varighet, @param fart egen fart (blokker/s) */
	static Resultat kjør(Mål mål, double avstand, double sekunder, double fart, int antall, long seed) {
		double[] feil = new double[antall], radius = new double[antall], enkel = new double[antall];
		int innenfor = 0;
		for (int k = 0; k < antall; k++) {
			Random r = new Random(seed + 1000L * k + mål.ordinal());
			double retning = r.nextDouble() * 2 * Math.PI;
			double tx = -Math.sin(retning) * avstand, tz = Math.cos(retning) * avstand;
			double kurs = r.nextDouble() * 2 * Math.PI, målfart = mål == Mål.RO ? 0 : 4.3;
			double ox = 0, oz = 0, sx = 0, sz = 0;
			double sist = Double.NaN;
			boolean går = true;
			PosisjonsFilter f = new PosisjonsFilter(30_000, k);
			List<double[]> linjer = new ArrayList<>();
			int steg = (int) (sekunder * 20);
			for (int i = 0; i < steg; i++) {
				double t = i / 20.0;
				// Observatøren går på tvers av retningen og snur etter 60 % av tiden, litt skrått.
				double side = i < steg * 0.6 ? 1 : -0.6;
				double egen = retning + Math.PI / 2 * side;
				ox += -Math.sin(egen) * fart / 20;
				oz += Math.cos(egen) * fart / 20;
				if (mål == Mål.SVINGER) {
					kurs += r.nextGaussian() * 0.06;
				}
				if (mål == Mål.STOPP_OG_GÅ && r.nextDouble() < 1 / 400.0) {
					går = !går;
					kurs = r.nextDouble() * 2 * Math.PI;
				}
				if (går) {
					tx += Math.cos(kurs) * målfart / 20;
					tz += Math.sin(kurs) * målfart / 20;
				}
				if (Math.hypot(tx - ox, tz - oz) < 335) {
					// Herfra ville serveren sendt chunk eller blokk i stedet.
					break;
				}
				// Serverens kopi av vår posisjon er litt unøyaktig.
				sx = ox + r.nextGaussian() * 0.25;
				sz = oz + r.nextGaussian() * 0.25;
				double v = Math.atan2(-(tx - sx), tz - sz);
				if (Double.isNaN(sist) || Math.abs(Math.IEEEremainder(v - sist, 2 * Math.PI)) > PosisjonsFilter.VINKELTERSKEL) {
					sist = v;
					f.vinkel(t, (float) v, ox, oz, 0.4);
					linjer.add(new double[] {ox, oz, v});
				} else if (i % 4 == 0) {
					f.stillhet(t, ox, oz, 0.4);
				}
			}
			Estimat e = f.estimat();
			feil[k] = Math.hypot(e.x() - tx, e.z() - tz);
			radius[k] = e.radius();
			if (feil[k] <= e.radius()) {
				innenfor++;
			}
			enkel[k] = toLinjer(linjer, tx, tz);
		}
		Arrays.sort(feil);
		Arrays.sort(radius);
		Arrays.sort(enkel);
		return new Resultat(feil[antall / 2], feil[(int) (antall * 0.95)], innenfor / (double) antall,
				radius[antall / 2], enkel[antall / 2]);
	}

	/** Metoden de eksisterende modsene bruker: skjæringspunktet mellom de to linjene med størst vinkelforskjell. */
	private static double toLinjer(List<double[]> linjer, double tx, double tz) {
		double[] b = linjer.getLast(), a = b;
		double størst = 0;
		for (double[] l : linjer) {
			double d = Math.abs(Math.sin(l[2] - b[2]));
			if (d > størst) {
				størst = d;
				a = l;
			}
		}
		if (størst == 0) {
			return Double.POSITIVE_INFINITY;
		}
		double ax = -Math.sin(a[2]), az = Math.cos(a[2]), bx = -Math.sin(b[2]), bz = Math.cos(b[2]);
		double s = ((a[0] - b[0]) * az - (a[1] - b[1]) * ax) / (bx * az - bz * ax);
		return Math.hypot(b[0] + bx * s - tx, b[1] + bz * s - tz);
	}

	public static void main(String[] args) {
		System.out.printf("%-12s %7s %5s %5s | %8s %8s %9s %8s | %9s%n", "mål", "avstand", "sek", "fart", "median", "p95", "innenfor", "radius", "2 linjer");
		Object[][] rader = {
				{Mål.RO, 1000., 60., 5.6}, {Mål.RO, 3000., 60., 5.6}, {Mål.RO, 5000., 120., 5.6}, {Mål.RO, 5000., 60., 30.},
				{Mål.GÅR, 1000., 60., 5.6}, {Mål.GÅR, 1000., 120., 5.6}, {Mål.GÅR, 3000., 120., 5.6}, {Mål.GÅR, 3000., 60., 30.},
				{Mål.SVINGER, 1000., 60., 5.6}, {Mål.SVINGER, 3000., 60., 30.},
				{Mål.STOPP_OG_GÅ, 1000., 60., 5.6}, {Mål.STOPP_OG_GÅ, 3000., 60., 30.}};
		Arrays.stream(rader).parallel().map(r -> {
			Resultat x = kjør((Mål) r[0], (double) r[1], (double) r[2], (double) r[3], 200, 900_000_000L);
			return String.format("%-12s %7.0f %5.0f %5.1f | %8.1f %8.1f %8.0f%% %8.1f | %9.1f", r[0], r[1], r[2], r[3], x.median(), x.p95(), 100 * x.innenfor(), x.radius(), x.toLinjer());
		}).forEachOrdered(System.out::println);
	}
}
