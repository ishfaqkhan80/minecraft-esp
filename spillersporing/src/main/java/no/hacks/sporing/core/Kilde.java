package no.hacks.sporing.core;

/** Hvor en posisjon kommer fra, ordnet fra best til dårligst. */
public enum Kilde {
	/** Spilleren er sendt som entitet: nøyaktig posisjon. */
	ENTITET,
	/** Locator bar med nøyaktig blokk. */
	BLOKK,
	/** Locator bar med chunk (16 x 16 blokker). */
	CHUNK,
	/** Bare retning er sendt. Avstanden er beregnet. */
	RETNING,
	/** Ingen ferske data. Posisjonen er et anslag ut fra sist kjente posisjon. */
	SIST_SETT,
	/** Pålogget, men posisjonen er ukjent. */
	UKJENT
}
