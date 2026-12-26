package no.hacks.sporing.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Slår sammen alt klienten får vite om andre spillere: entiteter, locator bar og spillerlisten.
 *
 * <p>Tid er i sekunder. Alle kall må komme fra samme tråd.
 */
public final class Sporer {
	/** Standardavviket når alt vi vet er hvilken chunk spilleren er i. */
	private static final double CHUNKAVVIK = 16 / Math.sqrt(12);
	/** Så lenge vises et anslag etter siste livstegn (s). */
	private final double glemEtter;
	private final double maksAvstand;
	private final Map<UUID, Spor> spor = new HashMap<>();
	private final EgenHistorikk egen = new EgenHistorikk();
	private double egenFart;
	private double forsinkelse = 0.1;
	private int steg;

	private static final class Spor {
		final PosisjonsFilter filter;
		String navn;
		boolean pålogget;
		Kilde kilde = Kilde.UKJENT;
		double x, y = Double.NaN, z;
		double retning = Double.NaN;
		double sistSett = Double.NEGATIVE_INFINITY;
		double entitetTid = Double.NEGATIVE_INFINITY;
		/** Siste kjente posisjon som filteret ikke har fått ennå. Den overføres først når anslag trengs. */
		boolean venter;
		double venterTid, venterX, venterZ, venterAvvik;
		Kilde waypoint;
		float helse = -1;
		Estimat estimat;

		Spor(PosisjonsFilter filter) {
			this.filter = filter;
		}

		void kjent(double t, double px, double pz, double avvik) {
			venter = true;
			venterTid = t;
			venterX = px;
			venterZ = pz;
			venterAvvik = avvik;
		}

		PosisjonsFilter filter() {
			if (venter) {
				venter = false;
				filter.kjentPosisjon(venterTid, venterX, venterZ, venterAvvik);
			}
			return filter;
		}
	}

	public Sporer(double maksAvstand, double glemEtter) {
		this.maksAvstand = maksAvstand;
		this.glemEtter = glemEtter;
	}

	/** Ny verden eller dimensjon: gamle posisjoner gjelder ikke lenger. */
	public void nullstill() {
		spor.clear();
		egen.tøm();
	}

	public void egenPosisjon(double t, double x, double z, double rundturSekunder) {
		if (!egen.tom()) {
			double[] før = egen.ved(t - 0.5);
			egenFart = Math.min(100, Math.hypot(x - før[0], z - før[1]) / 0.5);
		}
		egen.legg(t, x, z);
		// Rundturen pluss omtrent ett steg i hver ende.
		forsinkelse = Math.clamp(rundturSekunder, 0, 2) + 0.05;
	}

	/** Alle påloggede spillere, unntatt oss selv. */
	public void pålogget(Map<UUID, String> spillere) {
		for (Spor s : spor.values()) {
			s.pålogget = false;
		}
		spillere.forEach((id, navn) -> {
			Spor s = hent(id);
			s.navn = navn;
			s.pålogget = true;
		});
		spor.values().removeIf(s -> !s.pålogget && s.waypoint == null && s.kilde != Kilde.ENTITET);
	}

	public void entitet(double t, UUID id, String navn, double x, double y, double z, float helse) {
		Spor s = hent(id);
		s.navn = navn;
		s.pålogget = true;
		s.kilde = Kilde.ENTITET;
		s.x = x;
		s.y = y;
		s.z = z;
		s.helse = helse;
		s.entitetTid = s.sistSett = t;
		s.kjent(t, x, z, 0.3);
	}

	public void waypointBlokk(double t, UUID id, double x, double y, double z) {
		Spor s = hent(id);
		s.waypoint = Kilde.BLOKK;
		s.retning = Double.NaN;
		s.sistSett = t;
		if (s.kilde != Kilde.ENTITET) {
			s.kjent(t, x + 0.5, z + 0.5, 0.5);
			s.x = x + 0.5;
			s.y = y;
			s.z = z + 0.5;
			s.kilde = Kilde.BLOKK;
		}
	}

	/** Chunk-koordinater, ikke blokker. */
	public void waypointChunk(double t, UUID id, int chunkX, int chunkZ) {
		Spor s = hent(id);
		s.waypoint = Kilde.CHUNK;
		s.retning = Double.NaN;
		s.sistSett = t;
		double x = chunkX * 16 + 8, z = chunkZ * 16 + 8;
		if (s.kilde != Kilde.ENTITET) {
			s.kjent(t, x, z, CHUNKAVVIK);
			s.x = x;
			s.y = Double.NaN;
			s.z = z;
			s.kilde = Kilde.CHUNK;
		}
	}

	public void waypointRetning(double t, UUID id, double vinkel) {
		if (egen.tom()) {
			return;
		}
		Spor s = hent(id);
		s.waypoint = Kilde.RETNING;
		s.retning = vinkel;
		s.sistSett = t;
		double[] o = egen.ved(t - forsinkelse);
		s.filter().vinkel(t, vinkel, o[0], o[1], egetAvvik());
		if (s.kilde != Kilde.ENTITET) {
			s.kilde = Kilde.RETNING;
			s.y = Double.NaN;
		}
	}

	public void waypointBorte(UUID id) {
		Spor s = spor.get(id);
		if (s != null) {
			s.waypoint = null;
			s.retning = Double.NaN;
			s.filter().mistetVinkel();
		}
	}

	/** Kalles hvert steg (20 ganger i sekundet). Hvert anslag regnes ut på nytt hvert fjerde steg, for å fordele arbeidet. */
	public void oppdater(double t) {
		if (egen.tom()) {
			return;
		}
		double[] o = egen.ved(t - forsinkelse);
		int nr = steg++;
		for (Spor s : spor.values()) {
			nr++;
			if (s.kilde == Kilde.ENTITET) {
				if (t - s.entitetTid <= 0.15) {
					s.estimat = null;
					continue;
				}
				s.kilde = Kilde.SIST_SETT;
			}
			if (s.waypoint != null) {
				s.kilde = s.waypoint;
				s.sistSett = t;
				if (s.waypoint != Kilde.RETNING) {
					// Ingen ny melding betyr at spilleren fortsatt er på samme sted.
					s.kjent(t, s.x, s.z, s.waypoint == Kilde.CHUNK ? CHUNKAVVIK : 0.5);
				}
			} else if (s.kilde != Kilde.UKJENT) {
				s.kilde = t - s.sistSett > glemEtter ? Kilde.UKJENT : Kilde.SIST_SETT;
			}
			boolean anslag = s.kilde == Kilde.RETNING || s.kilde == Kilde.SIST_SETT;
			if (anslag && s.estimat != null && nr % 4 != 0) {
				continue;
			}
			switch (s.kilde) {
				case RETNING -> {
					s.filter().stillhet(t, o[0], o[1], egetAvvik());
					s.filter.frem(t);
					s.estimat = s.filter.estimat();
				}
				case SIST_SETT -> {
					s.filter().frem(t);
					s.estimat = s.filter.estimat();
				}
				default -> s.estimat = null;
			}
		}
	}

	public List<Visning> visninger(double t) {
		List<Visning> ut = new ArrayList<>(spor.size());
		spor.forEach((id, s) -> {
			if (s.navn == null) {
				// Et waypoint som ikke hører til en spiller i spillerlisten.
				return;
			}
			boolean anslag = s.kilde == Kilde.RETNING || s.kilde == Kilde.SIST_SETT;
			Estimat e = s.estimat;
			double radius = s.kilde == Kilde.CHUNK ? 8 : anslag && e != null ? e.radius() : 0;
			boolean harPosisjon = s.kilde != Kilde.UKJENT && (!anslag || e != null);
			ut.add(new Visning(id, s.navn, s.kilde,
					anslag && e != null ? e.x() : s.x, s.y, anslag && e != null ? e.z() : s.z, radius, s.retning,
					anslag && e != null ? e.beveger() : 0, Math.max(0, t - s.sistSett),
					s.kilde == Kilde.ENTITET || s.kilde == Kilde.SIST_SETT ? s.helse : -1, harPosisjon));
		});
		return ut;
	}

	private double egetAvvik() {
		// 0,4 blokker i ro, pluss 50 ms usikkerhet i forsinkelsen når vi beveger oss.
		return 0.4 + 0.05 * egenFart;
	}

	private Spor hent(UUID id) {
		return spor.computeIfAbsent(id, k -> new Spor(new PosisjonsFilter(maksAvstand, k.getLeastSignificantBits())));
	}
}
