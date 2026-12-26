package no.hacks.sporing.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import no.hacks.sporing.core.Etikettplass;
import no.hacks.sporing.core.Kilde;
import no.hacks.sporing.core.Visning;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Navn, avstand, bokser, piler og liste. Tegnes flatt på skjermen, så vegger og shaderpakker ikke er i veien. */
final class SporingHud implements HudElement {
	private static final int GRÅ = 0xFFAAAAAA, HVIT = 0xFFFFFFFF, BAKGRUNN = 0x80000000, STREK = 0xA0FFFFFF;
	private static final int MAKS_PILER = 24, MAKS_LISTE = 20;
	/** Lenger unna enn dette er silhuetten så liten at en boks er lettere å se. */
	private static final double BOKS_FRA = 48;
	/** Spillere som fyller mer enn dette på skjermen, får ha navn foran seg. */
	private static final int STORT_MERKE = 40;
	/** Nærmere enn dette er boksen rundt blokken tydelig nok. */
	private static final double PUNKT_FRA = 32;

	/** Et navn som venter på plass. Merket det hører til, dekker y1 til y2 ved x. */
	private record Etikett(String tekst, int x, int y1, int y2, int topp, int farge) { }

	private final Matrix4f matrise = new Matrix4f();
	private final List<Etikett> etiketter = new ArrayList<>();
	private Etikettplass plass = new Etikettplass(0, 0);
	private Vec3 kamera = Vec3.ZERO;

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Innstillinger valg = SporingClient.valg();
		if (!valg.aktiv || mc.level == null || mc.player == null || mc.gui.hud.isHidden()) {
			return;
		}
		Camera c = mc.gameRenderer.mainCamera();
		if (!c.isInitialized()) {
			return;
		}
		c.getViewRotationProjectionMatrix(matrise);
		kamera = c.position();
		double ox = kamera.x, oz = kamera.z;
		List<Visning> alle = SporingClient.visninger().stream()
				.sorted(Comparator.comparingInt((Visning v) -> v.kilde().ordinal()).thenComparingDouble(v -> avstand(v, ox, oz)))
				.toList();
		etiketter.clear();
		plass = new Etikettplass(1, g.guiHeight() - 2);
		int piler = 0;
		for (Visning v : alle) {
			if (v.kilde() == Kilde.UKJENT) {
				continue;
			}
			if (tegnSpiller(g, mc, valg, v, valg.piler && piler < MAKS_PILER)) {
				piler++;
			}
		}
		if (valg.liste) {
			tegnListe(g, mc, alle, ox, oz);
		}
		if (!valg.navn) {
			etiketter.clear();
		}
		if (valg.xray) {
			merkXray(g, valg);
		}
		tegnEtiketter(g, mc);
	}

	private static double avstand(Visning v, double ox, double oz) {
		return Math.hypot(v.x() - ox, v.z() - oz);
	}

	/** Returnerer true når spilleren var utenfor skjermen og fikk en pil. */
	private boolean tegnSpiller(GuiGraphicsExtractor g, Minecraft mc, Innstillinger valg, Visning v, boolean pil) {
		double x = v.x(), y = Double.isNaN(v.y()) ? kamera.y : v.y() + 1, z = v.z();
		double høyde = 1.8, bredde = 0.6;
		int farge = SporingClient.farge(v);
		if (v.kilde() == Kilde.ENTITET) {
			Player p = mc.level.getPlayerByUUID(v.id());
			if (p == null) {
				return false;
			}
			Vec3 fot = p.getPosition(g.partialTicks());
			høyde = p.getBbHeight();
			bredde = p.getBbWidth();
			x = fot.x;
			y = fot.y + høyde / 2;
			z = fot.z;
			farge = SporingClient.farge(p);
		} else if (v.kilde() == Kilde.SIST_SETT) {
			farge = GRÅ;
		} else if (!v.presis(kamera.x, kamera.z)) {
			// Bare retningen er sikker. Legg merket i horisonten i den retningen serveren oppga.
			x = kamera.x - Math.sin(v.retning()) * 1000;
			z = kamera.z + Math.cos(v.retning()) * 1000;
		}

		Vector4f s = projiser(x, y, z);
		int b = g.guiWidth(), h = g.guiHeight();
		float sx = (s.x / Math.abs(s.w) + 1) * b / 2, sy = (1 - s.y / Math.abs(s.w)) * h / 2;
		String tekst = tekst(v, Math.sqrt(kamera.distanceToSqr(x, y, z)));
		if (s.w > 0 && sx >= 0 && sx <= b && sy >= 0 && sy <= h) {
			int topp = Math.round(sy) - 5, halvMerke = 2, m1 = Math.round(sy) - 2, m2 = Math.round(sy) + 2;
			if (v.kilde() == Kilde.ENTITET) {
				Vector4f o = projiser(x, y + høyde / 2, z), u = projiser(x, y - høyde / 2, z);
				if (o.w > 0 && u.w > 0) {
					int y1 = Math.round((1 - o.y / o.w) * h / 2), y2 = Math.round((1 - u.y / u.w) * h / 2);
					int halv = Math.max(2, (int) Math.round((y2 - y1) * bredde / høyde / 2) + 1);
					if (!valg.glød || kamera.distanceToSqr(x, y, z) > BOKS_FRA * BOKS_FRA) {
						g.outline(Math.round(sx) - halv, y1 - 1, halv * 2, Math.max(4, y2 - y1 + 2), farge);
					}
					topp = y1 - 3;
					halvMerke = halv;
					m1 = y1 - 1;
					m2 = Math.max(y1 + 3, y2 + 1);
				}
			} else {
				g.fill(Math.round(sx) - 2, Math.round(sy) - 2, Math.round(sx) + 2, Math.round(sy) + 2, farge);
			}
			if (m2 - m1 < STORT_MERKE) {
				plass.reserver(Math.round(sx) - halvMerke, m1, Math.round(sx) + halvMerke, m2);
			}
			etiketter.add(new Etikett(tekst, Math.round(sx), m1, m2, topp - 10, farge));
			return false;
		}
		if (!pil) {
			return false;
		}
		// Retningen fra midten av skjermen. Bak kameraet er projeksjonen speilvendt.
		float dx = s.x, dy = -s.y * h / b;
		if (s.w <= 0) {
			dy = Math.abs(dy) + 0.2f * Math.abs(s.w);
		}
		float lengde = (float) Math.hypot(dx, dy);
		if (lengde < 1e-6f) {
			dy = 1;
			lengde = 1;
		}
		dx /= lengde;
		dy /= lengde;
		float px = b / 2f + dx * b * 0.36f, py = h / 2f + dy * h * 0.33f;
		tegnPil(g, px, py, (float) Math.atan2(dy, dx), farge);
		int ax = Math.round(px), ay = Math.round(py);
		plass.reserver(ax - 8, ay - 8, ax + 8, ay + 8);
		etiketter.add(new Etikett(tekst, ax, ay - 8, ay + 8, ay + (dy < 0 ? 11 : -20), farge));
		return true;
	}

	/** Punkt på hvert funn som er langt unna, og navn på de nærmeste. Bokser rundt blokkene tegnes i verden. */
	private void merkXray(GuiGraphicsExtractor g, Innstillinger valg) {
		int b = g.guiWidth(), h = g.guiHeight(), navn = 0;
		for (Xray.Funn f : Xray.funn()) {
			Vector4f s = projiser(f.x(), f.y(), f.z());
			if (s.w <= 0 || Math.abs(s.x) > s.w || Math.abs(s.y) > s.w) {
				continue;
			}
			int x = Math.round((s.x / s.w + 1) * b / 2), y = Math.round((1 - s.y / s.w) * h / 2);
			double avstand = Math.sqrt(f.avstand2(kamera.x, kamera.y, kamera.z));
			if (avstand > PUNKT_FRA || !valg.xrayBokser) {
				g.fill(x - 1, y - 1, x + 1, y + 1, f.farge());
			}
			if (navn < valg.xrayEtiketter) {
				navn++;
				etiketter.add(new Etikett(f.navn() + (f.antall() > 1 ? " x" + f.antall() : "") + "  " + meter(avstand), x, y - 1, y + 1, y - 14, f.farge()));
			}
		}
	}

	private Vector4f projiser(double x, double y, double z) {
		return matrise.transform(new Vector4f((float) (x - kamera.x), (float) (y - kamera.y), (float) (z - kamera.z), 1));
	}

	private static void tegnPil(GuiGraphicsExtractor g, float x, float y, float vinkel, int farge) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().rotate(vinkel);
		// Lang og smal, så det er tydelig hvilken ende som er spissen.
		for (int i = 0; i < 8; i++) {
			int halv = i / 2 + 1;
			g.fill(6 - 2 * i, -halv, 8 - 2 * i, halv, farge);
		}
		g.pose().popMatrix();
	}

	/** Nærmeste spiller står først og får beste plass. Er det helt fullt, står navnet bare i listen. */
	private void tegnEtiketter(GuiGraphicsExtractor g, Minecraft mc) {
		List<Runnable> navn = new ArrayList<>();
		for (Etikett e : etiketter) {
			int halv = mc.font.width(e.tekst) / 2 + 2;
			int midt = Math.clamp(e.x, Math.min(halv + 1, g.guiWidth() / 2), Math.max(g.guiWidth() - halv - 1, g.guiWidth() / 2));
			int y = plass.plasser(midt - halv, midt + halv, 10, e.topp - 1);
			if (y == Etikettplass.INGEN) {
				continue;
			}
			if (Math.abs(y - e.topp + 1) > 2) {
				// Navnet er flyttet: en strek viser hvilket merke det hører til.
				if (y + 10 < e.y1) {
					g.fill(e.x, y + 10, e.x + 1, e.y1, STREK & e.farge);
				} else if (y > e.y2) {
					g.fill(e.x, e.y2, e.x + 1, y, STREK & e.farge);
				}
			}
			navn.add(() -> {
				g.fill(midt - halv, y, midt + halv, y + 10, BAKGRUNN);
				g.text(mc.font, e.tekst, midt - halv + 2, y + 1, e.farge);
			});
		}
		// Navnene sist, så ingen strek går over teksten.
		navn.forEach(Runnable::run);
	}

	private String tekst(Visning v, double avstand) {
		double flat = avstand(v, kamera.x, kamera.z);
		return switch (v.kilde()) {
			case ENTITET -> v.navn() + String.format(Locale.ROOT, "  %.0f m  %.0f HP", avstand, v.helse());
			case SIST_SETT -> v.navn() + "  last seen " + tid(v.alder()) + " ago  ~" + meter(flat) + " ±" + meter(v.radius());
			default -> v.navn() + "  " + sted(v, kamera.x, kamera.z);
		};
	}

	/** Avstanden til spilleren, eller det vi ellers vet. */
	static String sted(Visning v, double ox, double oz) {
		double flat = avstand(v, ox, oz);
		return switch (v.kilde()) {
			case ENTITET, BLOKK -> meter(flat);
			case CHUNK -> "~" + meter(flat) + " ±8 m";
			case RETNING -> v.presis(ox, oz) ? "~" + meter(flat) + " ±" + meter(v.radius()) : "over 332 m, move sideways";
			case SIST_SETT -> "last seen " + tid(v.alder()) + " ago";
			case UKJENT -> "unknown location";
		};
	}

	private static String meter(double m) {
		return m < 9950 ? String.format(Locale.ROOT, "%.0f m", m) : String.format(Locale.ROOT, "%.1f km", m / 1000);
	}

	private static String tid(double s) {
		return s < 60 ? (int) s + " s" : (int) (s / 60) + " min";
	}

	private void tegnListe(GuiGraphicsExtractor g, Minecraft mc, List<Visning> alle, double ox, double oz) {
		if (alle.isEmpty()) {
			return;
		}
		int y = 4, vis = Math.min(MAKS_LISTE, alle.size());
		String tittel = "Players: " + alle.size();
		int bredde = mc.font.width(tittel);
		for (Visning v : alle.subList(0, vis)) {
			bredde = Math.max(bredde, mc.font.width(v.navn() + linje(v, ox, oz)));
		}
		int rader = vis + 1 + (alle.size() > vis ? 1 : 0);
		g.fill(2, 2, bredde + 8, 6 + rader * 10, BAKGRUNN);
		plass.reserver(2, 2, bredde + 8, 6 + rader * 10);
		g.text(mc.font, tittel, 5, y, 0xFFFFFFFF);
		for (Visning v : alle.subList(0, vis)) {
			y += 10;
			boolean kjent = v.kilde() != Kilde.SIST_SETT && v.kilde() != Kilde.UKJENT;
			g.text(mc.font, v.navn(), 5, y, SporingClient.farge(v));
			g.text(mc.font, linje(v, ox, oz), 5 + mc.font.width(v.navn()), y, kjent ? HVIT : GRÅ);
		}
		if (alle.size() > vis) {
			g.text(mc.font, "+ " + (alle.size() - vis) + " more", 5, y + 10, GRÅ);
		}
	}

	private String linje(Visning v, double ox, double oz) {
		String l = "  " + sted(v, ox, oz);
		return v.presis(ox, oz) ? l + String.format(Locale.ROOT, "  (%.0f, %.0f)", v.x(), v.z()) : l;
	}
}
