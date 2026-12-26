package no.hacks.sporing.core;

/** Husker hvor vi selv har vært, så en vinkel kan kobles til stedet serveren så oss da den regnet den ut. */
public final class EgenHistorikk {
	private static final int STØRRELSE = 128;
	private final double[] tid = new double[STØRRELSE], x = new double[STØRRELSE], z = new double[STØRRELSE];
	private int antall;

	public void legg(double t, double px, double pz) {
		int i = antall++ % STØRRELSE;
		tid[i] = t;
		x[i] = px;
		z[i] = pz;
	}

	public void tøm() {
		antall = 0;
	}

	public boolean tom() {
		return antall == 0;
	}

	/** Egen posisjon på tidspunktet {t}, som {x, z}. Utenfor historikken brukes nærmeste kjente posisjon. */
	public double[] ved(double t) {
		if (antall == 0) {
			throw new IllegalStateException("ingen historikk");
		}
		int eldste = Math.max(0, antall - STØRRELSE);
		for (int n = antall - 1; n >= eldste; n--) {
			int i = n % STØRRELSE;
			if (tid[i] <= t) {
				if (n == antall - 1) {
					return new double[] {x[i], z[i]};
				}
				int j = (n + 1) % STØRRELSE;
				double a = (t - tid[i]) / Math.max(1e-9, tid[j] - tid[i]);
				return new double[] {x[i] + a * (x[j] - x[i]), z[i] + a * (z[j] - z[i])};
			}
		}
		int i = eldste % STØRRELSE;
		return new double[] {x[i], z[i]};
	}
}
