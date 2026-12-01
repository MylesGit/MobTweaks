package com.mobtweaks.client;

import com.mobtweaks.MobTweaks;
import com.mobtweaks.VanillaRefs;
import com.mobtweaks.feature.PhantomPerch;
import net.minecraft.world.entity.Entity;

import java.lang.reflect.Method;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/**
 * Compatibility with Entity Model Features (EMF), which Fresh Animations and other animation packs run on.
 * Used only when EMF is installed; it's called through reflection, so MobTweaks needs no EMF dependency.
 *
 * <ul>
 *   <li><b>Sleeping phantoms use the vanilla model.</b> EMF's custom phantom animations (e.g. Fresh Animations'
 *       wing flapping) would override the folded wings and slow tail, so while a phantom is perched EMF is asked
 *       to draw it with the vanilla model ({@code EMFAnimationApi.registerVanillaModelCondition}). Awake phantoms
 *       keep the pack's animations.</li>
 *   <li><b>A {@code perched} animation variable</b> is registered for mod id {@code mobtweaks}, true while the
 *       phantom being drawn is perched, so a pack author can give sleeping phantoms their own pose in a pack's
 *       style.</li>
 * </ul>
 *
 * <p>Any failure (EMF API changed, method missing) logs one warning and leaves EMF alone.
 */
public final class EmfCompat {
	private EmfCompat() {}

	private static final String API = "traben.entity_model_features.EMFAnimationApi";

	public static void register() {
		try {
			Class<?> api = Class.forName(API);

			Method vanillaCondition = api.getMethod("registerVanillaModelCondition", Function.class);
			Function<Object, Boolean> sleepingPhantom = EmfCompat::isSleepingPhantom;
			vanillaCondition.invoke(null, sleepingPhantom);

			Method currentEntity = api.getMethod("getCurrentEntity");
			Method variable = api.getMethod("registerSingletonAnimationVariable",
					String.class, String.class, String.class, BooleanSupplier.class);
			BooleanSupplier perched = () -> {
				try {
					return isSleepingPhantom(currentEntity.invoke(null));
				} catch (Throwable t) {
					return false;
				}
			};
			variable.invoke(null, MobTweaks.MOD_ID, "perched", "True while the phantom being drawn is perched (asleep)", perched);

			MobTweaks.LOGGER.info("Entity Model Features found: sleeping phantoms use the vanilla model; 'perched' animation variable registered");
		} catch (Throwable t) {
			MobTweaks.LOGGER.warn("Entity Model Features found, but its API couldn't be used; sleeping phantoms may keep the pack's animations", t);
		}
	}

	/** EMF passes its EMFEntity view, which for entities is the entity object itself. */
	private static boolean isSleepingPhantom(Object emfEntity) {
		return emfEntity instanceof Entity entity && entity.getType() == VanillaRefs.PHANTOM && PhantomPerch.isPerched(entity);
	}
}
