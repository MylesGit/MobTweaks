package com.mobtweaks.client;

import com.mobtweaks.MobTweaks;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.InputStream;
import java.util.Optional;

/**
 * Builds a "sleeping" copy of the phantom texture with its eyes closed, from whatever phantom texture is active
 * (so it follows resource packs, and the mod ships none of Mojang's art).
 *
 * <p>The eye pixels are found from the phantom's glowing-eyes texture ({@code phantom_eyes.png} next to the base
 * texture): any pixel that glows is an eye. Each eye pixel is painted over with the skin just above it, slightly
 * shaded, like an eyelid, and the bottom row of each eye gets a dark line: the closed eye's slit.
 *
 * <p>Built once, on the render thread, the first time a sleeping phantom is drawn. If anything goes wrong it logs
 * one warning and sleeping phantoms keep the normal texture (with their eye glow still hidden). After switching
 * resource packs, the closed-eyes texture updates the next time the game starts.
 */
public final class ClosedEyesTexture {
	private ClosedEyesTexture() {}

	private static final Identifier ID = Identifier.fromNamespaceAndPath(MobTweaks.MOD_ID, "dynamic/phantom_sleeping");
	private static final float LID_SHADE = 0.85f;
	private static final float SLIT_SHADE = 0.45f;

	private static boolean built;
	private static boolean failed;

	/** The closed-eyes texture for {@code base}, or null if it couldn't be built. */
	public static Identifier get(Identifier base) {
		if (built) return ID;
		if (failed) return null;
		try {
			build(base);
			built = true;
			return ID;
		} catch (Throwable t) {
			failed = true;
			MobTweaks.LOGGER.warn("Sleeping phantoms: couldn't build the closed-eyes texture, using the normal one", t);
			return null;
		}
	}

	private static void build(Identifier base) throws Exception {
		String path = base.getPath();
		Identifier eyes = Identifier.fromNamespaceAndPath(base.getNamespace(), path.replace(".png", "_eyes.png"));
		NativeImage skin = read(base);
		NativeImage glow;
		try {
			glow = read(eyes);
		} catch (Exception e) {
			skin.close();
			throw e;
		}

		int w = skin.getWidth(), h = skin.getHeight();
		boolean[][] eye = new boolean[w][h];
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				// The glow texture may be a different resolution in some resource packs: map coordinates across.
				int gx = x * glow.getWidth() / w, gy = y * glow.getHeight() / h;
				eye[x][y] = (glow.getPixel(gx, gy) >>> 24) > 0x20;
			}
		}
		glow.close();

		int[][] original = new int[w][h];
		for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) original[x][y] = skin.getPixel(x, y);

		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				if (!eye[x][y]) continue;
				int lid = nearestSkin(original, eye, x, y, w, h);
				boolean slit = y + 1 >= h || !eye[x][y + 1];
				skin.setPixel(x, y, shade(lid, slit ? SLIT_SHADE : LID_SHADE));
			}
		}
		Minecraft.getInstance().getTextureManager().register(ID, new DynamicTexture(() -> "mobtweaks:phantom_sleeping", skin));
	}

	private static NativeImage read(Identifier id) throws Exception {
		Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(id);
		if (resource.isEmpty()) throw new IllegalStateException("missing texture " + id);
		try (InputStream in = resource.get().open()) {
			return NativeImage.read(in);
		}
	}

	/** The closest non-eye pixel, looking up first (eyelids come down from above), then sideways, then down. */
	private static int nearestSkin(int[][] img, boolean[][] eye, int x, int y, int w, int h) {
		for (int d = 1; d <= 4; d++) {
			if (y - d >= 0 && !eye[x][y - d]) return img[x][y - d];
			if (x - d >= 0 && !eye[x - d][y]) return img[x - d][y];
			if (x + d < w && !eye[x + d][y]) return img[x + d][y];
			if (y + d < h && !eye[x][y + d]) return img[x][y + d];
		}
		return img[x][y];
	}

	/** Darkens a colour by {@code factor}, keeping it opaque. Works for ARGB or ABGR alike (all channels scale). */
	private static int shade(int color, float factor) {
		int a = 0xFF;
		int c1 = (int) (((color >> 16) & 0xFF) * factor);
		int c2 = (int) (((color >> 8) & 0xFF) * factor);
		int c3 = (int) ((color & 0xFF) * factor);
		return (a << 24) | (c1 << 16) | (c2 << 8) | c3;
	}
}
