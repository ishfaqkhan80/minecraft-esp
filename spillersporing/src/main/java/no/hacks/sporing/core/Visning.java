package no.hacks.sporing.core;

import java.util.UUID;

/**
 * Det som skal vises for én spiller. Ingen Minecraft-klasser, så det kan testes for seg.
 *
 * @param y        høyde, eller NaN når den er ukjent
 * @param radius   usikkerhet i blokker (0 for nøyaktig posisjon)
 * @param retning  siste vinkel fra serveren i radianer, eller NaN
 * @param alder    sekunder siden siste data om spilleren
 * @param helse    helse, eller -1 når den er ukjent
 */
public record Visning(UUID id, String navn, Kilde kilde, double x, double y, double z, double radius, double retning,
		double beveger, double alder, float helse, boolean harPosisjon) {

	/** Er det beregnede stedet presist nok til å vises som et punkt, sett fra (ox, oz)? */
	public boolean presis(double ox, double oz) {
		return harPosisjon && radius <= Math.max(24, 0.25 * Math.hypot(x - ox, z - oz));
	}
}
