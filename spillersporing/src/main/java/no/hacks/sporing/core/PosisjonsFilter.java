package no.hacks.sporing.core;

import java.util.Arrays;
import java.util.SplittableRandom;

/**
 * Anslår posisjonen til én spiller med en blanding av små Kalman-filtre (Rao-Blackwellisert partikkelfilter).
 *
 * <p>Hver hypotese har posisjon, fart og usikkerhet, og en bevegelsesmåte: i ro, jevn gange, gange med svinger
 * eller raskt. Hver bevegelsesmåte beholder alltid sitt eget sett hypoteser. Ellers fortrenger «i ro» de andre tidlig,
 * for en spiller som går rett fram kan lenge ligne på en som står stille et annet sted.
 *
 * <p>Serveren regner ut vinkelen eksakt. Feilen ligger i hvor vi selv sto da den ble regnet ut, og den måles i
 * blokker, uavhengig av avstanden. Da blir «spilleren er på denne linjen» en lineær måling, og vi unngår skjevheten
 * som vanlige retningsfiltre har. At det <em>ikke</em> kommer en ny vinkel er også informasjon: vinkelen er da
 * fortsatt innenfor 0,5 grader av den forrige.
 */
public final class PosisjonsFilter {
	/** Serveren sender bare vinkel når avstanden er over 332 blokker. */
	public static final double MIN_AVSTAND = 332;
	/** Serveren sender ny vinkel når den har endret seg mer enn dette (radianer). */
	public static final double VINKELTERSKEL = 0.008726646;

	private static final int RO = 0, MODUSER = 4, PER_MODUS = 80;
	private static final int ANTALL = MODUSER * PER_MODUS;
	/** Standardavvik for farten i hver retning (blokker/s), og hvor lenge farten holder seg (s). */
	private static final double[] FART = {0, 3.6, 3.6, 18};
	private static final double[] TREGHET = {1, 1e7, 20, 30};
	/** Bytter per sekund: fra rad til kolonne. */
	private static final double[][] BYTTE = {
			{0, 0.006, 0.004, 0.001}, {0.005, 0, 0.005, 0.001}, {0.015, 0.015, 0, 0.002}, {0.008, 0.012, 0.010, 0}};
	private static final double[] START = {0.45, 0.28, 0.20, 0.07};
	/** Hvor bredt avstandsområde hver starthypotese dekker, som andel av avstanden. */
	private static final double SPREDNING = 0.25;
	/** Under 1: hver måling teller litt mindre, fordi ekte spillere ikke følger bevegelsesmodellene helt. */
	private static final double TILLIT = 0.5;
	private static final double MAKS_STEG = 0.5;

	private final double maksAvstand;
	private final SplittableRandom tilfeldig;

	private Hypotese[] h = new Hypotese[ANTALL];
	private boolean startet;
	private double tid;
	private boolean harVinkel;
	private double sisteVinkel;
	private final double[] demping = new double[MODUSER], støt = new double[MODUSER];

	private static final class Hypotese {
		double x, z, vx, vz;
		// Kovarians, symmetrisk: rekkefølge x, z, vx, vz
		double xx, xz, zz, xvx, xvz, zvx, zvz, vxvx, vxvz, vzvz;
		int modus;
		double logVekt;
		/** Lavest sannsynlighet for stillhet som allerede er trukket fra siden siste vinkel. */
		double stillhet = 1;

		Hypotese kopi() {
			Hypotese k = new Hypotese();
			k.x = x; k.z = z; k.vx = vx; k.vz = vz;
			k.xx = xx; k.xz = xz; k.zz = zz;
			k.xvx = xvx; k.xvz = xvz; k.zvx = zvx; k.zvz = zvz;
			k.vxvx = vxvx; k.vxvz = vxvz; k.vzvz = vzvz;
			k.modus = modus; k.logVekt = logVekt; k.stillhet = stillhet;
			return k;
		}
	}

	public PosisjonsFilter(double maksAvstand, long seed) {
		this.maksAvstand = Math.max(maksAvstand, MIN_AVSTAND * 2);
		this.tilfeldig = new SplittableRandom(seed);
	}

	public boolean startet() {
		return startet;
	}

	public double tid() {
		return tid;
	}

	/** Kjent posisjon. {@code avvik} er standardavviket i blokker: nær 0 for entiteter, ca. 4,6 for en chunk. */
	public void kjentPosisjon(double t, double x, double z, double avvik) {
		for (int i = 0; i < ANTALL; i++) {
			Hypotese p = new Hypotese();
			p.x = x;
			p.z = z;
			p.xx = p.zz = avvik * avvik + 0.05;
			settModus(p, i % MODUSER);
			p.logVekt = Math.log(START[p.modus] / PER_MODUS);
			h[i] = p;
		}
		startet = true;
		harVinkel = false;
		tid = t;
	}

	/**
	 * Ny vinkel fra serveren.
	 *
	 * @param vinkel     radianer, slik serveren sender den: retningen er (-sin, cos) i x og z
	 * @param ox         egen x da serveren regnet ut vinkelen
	 * @param oz         egen z da serveren regnet ut vinkelen
	 * @param egetAvvik  usikkerhet i egen posisjon (blokker)
	 */
	public void vinkel(double t, double vinkel, double ox, double oz, double egetAvvik) {
		if (startet && t < tid) {
			return;
		}
		if (!startet) {
			startFraVinkel(t, vinkel, ox, oz);
			return;
		}
		frem(t);
		double dx = -Math.sin(vinkel), dz = Math.cos(vinkel);
		double beste = Double.NEGATIVE_INFINITY;
		// Samme vinkelstøy for alle hypoteser. Ellers ville filteret gjettet avstanden ut fra hvor støyete målingene er.
		double støy = egetAvvik / Math.max(MIN_AVSTAND, kortAvstand(ox, oz)) + 3e-5;
		for (Hypotese p : h) {
			double langs = (p.x - ox) * dx + (p.z - oz) * dz;
			double r = sq(støy * Math.max(langs, 50));
			// Vinkelen kommer idet grensen passeres, så stillheten før den er alt med i målingen. Ikke tell den to ganger.
			p.logVekt -= Math.log(p.stillhet);
			linjeEn(p, ox, oz, -dz, dx, r);
			langs = (p.x - ox) * dx + (p.z - oz) * dz;
			// Målingen er en vinkel, men regnes i blokker på tvers. Omregningen gir en faktor lik avstanden.
			p.logVekt += TILLIT * Math.log(Math.max(1, langs));
			p.logVekt += Math.log(Math.max(1e-300, sannsynligUtenfor(p, langs, dx, dz)));
			p.stillhet = 1;
			beste = Math.max(beste, p.logVekt);
		}
		sisteVinkel = vinkel;
		harVinkel = true;
		// Alt vi trodde på stemmer dårlig (for eksempel etter teleportering): begynn på nytt.
		if (!(beste > -50)) {
			startFraVinkel(t, vinkel, ox, oz);
			return;
		}
		normaliser();
	}

	/** Det har ikke kommet noen ny vinkel, selv om vi nå står i (ox, oz). */
	public void stillhet(double t, double ox, double oz, double egetAvvik) {
		if (!startet || !harVinkel || t < tid) {
			return;
		}
		frem(t);
		double dx = -Math.sin(sisteVinkel), dz = Math.cos(sisteVinkel);
		boolean endret = false;
		for (Hypotese p : h) {
			double rx = p.x - ox, rz = p.z - oz;
			double langs = rx * dx + rz * dz;
			double tvers = -rx * dz + rz * dx;
			double bredde = VINKELTERSKEL * Math.max(langs, 0) + 2 * egetAvvik;
			double s = Math.sqrt(Math.max(1e-6, variansLangs(p, -dz, dx)));
			double sann = fi((bredde - tvers) / s) - fi((-bredde - tvers) / s);
			sann = Math.max(1e-12, sann * sannsynligUtenfor(p, langs, dx, dz));
			if (sann < p.stillhet) {
				p.logVekt += Math.log(sann / p.stillhet);
				p.stillhet = sann;
				endret = true;
			}
		}
		if (endret) {
			normaliser();
		}
	}

	/** Waypointet er borte. Stillhet sier ikke lenger noe om vinkelen. */
	public void mistetVinkel() {
		harVinkel = false;
	}

	/** Lar tiden gå uten nye data. Usikkerheten vokser. */
	public void frem(double t) {
		while (startet && tid < t - 1e-9) {
			double dt = Math.min(MAKS_STEG, t - tid);
			for (int m = 0; m < MODUSER; m++) {
				demping[m] = Math.exp(-dt / TREGHET[m]);
				støt[m] = sq(FART[m]) * (1 - demping[m] * demping[m]);
			}
			for (Hypotese p : h) {
				steg(p, dt);
			}
			tid += dt;
		}
	}

	public Estimat estimat() {
		if (!startet) {
			return null;
		}
		double sum = 0, mx = 0, mz = 0, beveger = 0;
		double[] w = new double[ANTALL];
		for (int i = 0; i < ANTALL; i++) {
			w[i] = Math.exp(h[i].logVekt);
			sum += w[i];
			mx += w[i] * h[i].x;
			mz += w[i] * h[i].z;
			if (h[i].modus != RO) {
				beveger += w[i];
			}
		}
		mx /= sum;
		mz /= sum;
		// 80 %-radius: hver hypotese bidrar med fem punkter langs sin egen lengste akse.
		double[] a = new double[ANTALL * PUNKTER.length], v = new double[a.length];
		int n = 0;
		for (int i = 0; i < ANTALL; i++) {
			Hypotese p = h[i];
			double snitt = (p.xx + p.zz) / 2, diff = (p.xx - p.zz) / 2;
			double rot = Math.sqrt(diff * diff + p.xz * p.xz);
			double lang = Math.sqrt(Math.max(0, snitt + rot));
			double kort = Math.max(0, snitt - rot);
			// Enhetsvektor langs den lengste aksen, uten trigonometri.
			double cos2 = rot < 1e-12 ? 1 : diff / rot;
			double ax = Math.sqrt(Math.max(0, (1 + cos2) / 2)) * lang;
			double az = Math.copySign(Math.sqrt(Math.max(0, (1 - cos2) / 2)), p.xz) * lang;
			for (double k : PUNKTER) {
				a[n] = sq(p.x + k * ax - mx) + sq(p.z + k * az - mz) + kort;
				v[n++] = w[i];
			}
		}
		double radius = Math.sqrt(kvantil(a, v, 0.8));
		beveger /= sum;
		// Simuleringene viser at radiusen ellers blir for liten når spilleren går og svinger.
		return new Estimat(mx, mz, radius * (1 + beveger), beveger);
	}

	/** Midtpunktene i fem like sannsynlige deler av en normalfordeling. */
	private static final double[] PUNKTER = {-1.2816, -0.5244, 0, 0.5244, 1.2816};

	private void startFraVinkel(double t, double vinkel, double ox, double oz) {
		double dx = -Math.sin(vinkel), dz = Math.cos(vinkel);
		double steg = Math.log(maksAvstand / MIN_AVSTAND) / PER_MODUS;
		for (int i = 0; i < ANTALL; i++) {
			double avstand = MIN_AVSTAND * Math.exp((i / MODUSER + 0.5) * steg);
			double langs = sq(avstand * SPREDNING);
			Hypotese p = new Hypotese();
			p.x = ox + dx * avstand;
			p.z = oz + dz * avstand;
			p.xx = langs * dx * dx + dz * dz;
			p.zz = langs * dz * dz + dx * dx;
			p.xz = (langs - 1) * dx * dz;
			settModus(p, i % MODUSER);
			p.logVekt = Math.log(START[p.modus] / PER_MODUS);
			h[i] = p;
		}
		startet = true;
		harVinkel = true;
		sisteVinkel = vinkel;
		tid = t;
	}

	private static void settModus(Hypotese p, int modus) {
		p.modus = modus;
		p.vx = p.vz = 0;
		p.xvx = p.xvz = p.zvx = p.zvz = p.vxvz = 0;
		p.vxvx = p.vzvz = sq(FART[modus]);
	}

	private void steg(Hypotese p, double dt) {
		double[] rater = BYTTE[p.modus];
		double u = tilfeldig.nextDouble();
		for (int m = 0; m < rater.length; m++) {
			double sann = rater[m] * dt;
			if (u < sann) {
				settModus(p, m);
				break;
			}
			u -= sann;
		}
		if (p.modus == RO) {
			return;
		}
		double a = demping[p.modus], q = støt[p.modus];
		p.x += p.vx * dt;
		p.z += p.vz * dt;
		p.vx *= a;
		p.vz *= a;
		double dt2 = dt * dt;
		p.xx += 2 * dt * p.xvx + dt2 * p.vxvx + q * dt2 / 3;
		p.zz += 2 * dt * p.zvz + dt2 * p.vzvz + q * dt2 / 3;
		p.xz += dt * (p.xvz + p.zvx) + dt2 * p.vxvz;
		p.xvx = a * (p.xvx + dt * p.vxvx) + q * dt / 2;
		p.zvz = a * (p.zvz + dt * p.vzvz) + q * dt / 2;
		p.xvz = a * (p.xvz + dt * p.vxvz);
		p.zvx = a * (p.zvx + dt * p.vxvz);
		p.vxvx = a * a * p.vxvx + q;
		p.vzvz = a * a * p.vzvz + q;
		p.vxvz = a * a * p.vxvz;
	}

	/** Kalman-oppdatering: posisjonen ligger på linjen gjennom (ox, oz) med normalvektor (nx, nz). */
	private static void linjeEn(Hypotese p, double ox, double oz, double nx, double nz, double varians) {
		double kx = p.xx * nx + p.xz * nz;
		double kz = p.xz * nx + p.zz * nz;
		double kvx = p.xvx * nx + p.zvx * nz;
		double kvz = p.xvz * nx + p.zvz * nz;
		double s = kx * nx + kz * nz + varians;
		double avvik = (ox - p.x) * nx + (oz - p.z) * nz;
		p.logVekt += TILLIT * -0.5 * (avvik * avvik / s + Math.log(s));
		double g = avvik / s;
		p.x += kx * g;
		p.z += kz * g;
		p.vx += kvx * g;
		p.vz += kvz * g;
		p.xx = Math.max(1e-6, p.xx - kx * kx / s);
		p.zz = Math.max(1e-6, p.zz - kz * kz / s);
		p.xz -= kx * kz / s;
		p.xvx -= kx * kvx / s;
		p.xvz -= kx * kvz / s;
		p.zvx -= kz * kvx / s;
		p.zvz -= kz * kvz / s;
		p.vxvx = Math.max(0, p.vxvx - kvx * kvx / s);
		p.vzvz = Math.max(0, p.vzvz - kvz * kvz / s);
		p.vxvz -= kvx * kvz / s;
	}

	/** Sannsynligheten for at hypotesen ligger foran oss og lenger unna enn grensen for ren retning. */
	private static double sannsynligUtenfor(Hypotese p, double langs, double dx, double dz) {
		double s = Math.sqrt(Math.max(1e-6, variansLangs(p, dx, dz))) + 1;
		return fi((langs - MIN_AVSTAND) / s);
	}

	/** En avstand spilleren trolig er lenger unna enn. Brukes forsiktig, så støyen ikke settes for lavt. */
	private double kortAvstand(double ox, double oz) {
		double[] a = new double[ANTALL], w = new double[ANTALL];
		for (int i = 0; i < ANTALL; i++) {
			w[i] = Math.exp(h[i].logVekt);
			a[i] = Math.hypot(h[i].x - ox, h[i].z - oz);
		}
		return kvantil(a, w, 0.1);
	}

	/** Vektet kvantil. Teller opp i 256 like brede bøtter, og deler så den riktige bøtten på nytt. Raskere enn å sortere. */
	private static double kvantil(double[] verdi, double[] vekt, double andel) {
		double lav = 0, høy = 0, sum = 0;
		for (int i = 0; i < verdi.length; i++) {
			høy = Math.max(høy, verdi[i]);
			sum += vekt[i];
		}
		double mål = andel * sum, under = 0;
		double[] bøtte = new double[256];
		for (int runde = 0; runde < 5 && høy - lav > 0.01 * høy + 1e-9; runde++) {
			Arrays.fill(bøtte, 0);
			double skala = bøtte.length / (høy - lav);
			for (int i = 0; i < verdi.length; i++) {
				double p = (verdi[i] - lav) * skala;
				if (p >= 0 && p <= bøtte.length) {
					bøtte[Math.min(bøtte.length - 1, (int) p)] += vekt[i];
				}
			}
			int b = 0;
			while (b < bøtte.length - 1 && under + bøtte[b] < mål) {
				under += bøtte[b++];
			}
			lav += b / skala;
			høy = lav + 1 / skala;
		}
		return høy;
	}

	private static double variansLangs(Hypotese p, double nx, double nz) {
		return p.xx * nx * nx + 2 * p.xz * nx * nz + p.zz * nz * nz;
	}

	/** Gjør at vektene summerer til 1, og trekker nye hypoteser innenfor hver bevegelsesmåte når for få bærer vekten. */
	private void normaliser() {
		double maks = Double.NEGATIVE_INFINITY;
		for (Hypotese p : h) {
			maks = Math.max(maks, p.logVekt);
		}
		double[] sum = new double[MODUSER], sum2 = new double[MODUSER];
		int[] n = new int[MODUSER];
		double total = 0;
		for (Hypotese p : h) {
			p.logVekt = Math.max(p.logVekt - maks, -300);
			double w = Math.exp(p.logVekt);
			sum[p.modus] += w;
			sum2[p.modus] += w * w;
			n[p.modus]++;
			total += w;
		}
		boolean trekk = false;
		for (int m = 0; m < MODUSER; m++) {
			if (n[m] == 0) {
				// Kan ikke fylles på nå. Behold hypotesene til bytter har gitt modusen noen igjen.
				trekk = false;
				break;
			}
			trekk |= sum[m] * sum[m] / sum2[m] < PER_MODUS / 2.0 || n[m] < PER_MODUS / 2;
		}
		if (!trekk) {
			double logTotal = Math.log(total);
			for (Hypotese p : h) {
				p.logVekt -= logTotal;
			}
			return;
		}
		Hypotese[] ny = new Hypotese[ANTALL];
		int i = 0;
		for (int m = 0; m < MODUSER; m++) {
			double steg = sum[m] / PER_MODUS, u = tilfeldig.nextDouble() * steg, samlet = 0;
			double logVekt = Math.log(steg / total);
			int tatt = 0;
			Hypotese siste = null;
			for (Hypotese p : h) {
				if (p.modus != m) {
					continue;
				}
				siste = p;
				samlet += Math.exp(p.logVekt);
				while (tatt < PER_MODUS && u < samlet) {
					Hypotese k = p.kopi();
					k.logVekt = logVekt;
					ny[i++] = k;
					tatt++;
					u += steg;
				}
			}
			while (tatt++ < PER_MODUS) {
				Hypotese k = siste.kopi();
				k.logVekt = logVekt;
				ny[i++] = k;
			}
		}
		h = ny;
	}

	private static double sq(double v) {
		return v * v;
	}

	/** Normalfordelingens kumulative funksjon (Abramowitz og Stegun 26.2.17). */
	static double fi(double x) {
		if (x < -8) {
			return 0;
		}
		if (x > 8) {
			return 1;
		}
		double k = 1 / (1 + 0.2316419 * Math.abs(x));
		double y = 1 - 0.3989422804014327 * Math.exp(-x * x / 2)
				* k * (0.319381530 + k * (-0.356563782 + k * (1.781477937 + k * (-1.821255978 + k * 1.330274429))));
		return x >= 0 ? y : 1 - y;
	}
}
