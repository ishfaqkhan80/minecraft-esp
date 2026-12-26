package no.hacks.sporing.core;

/**
 * Anslått posisjon.
 *
 * @param radius    omtrent 80 % sannsynlighet for at spilleren er innenfor denne avstanden (blokker)
 * @param beveger   sannsynlighet (0-1) for at spilleren er i bevegelse
 */
public record Estimat(double x, double z, double radius, double beveger) {
}
