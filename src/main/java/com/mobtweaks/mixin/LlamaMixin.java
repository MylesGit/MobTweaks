package com.mobtweaks.mixin;

import com.mobtweaks.MobTweaks;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Llamas (and trader llamas, which extend Llama):
 * <ul>
 *   <li><b>Even strength:</b> a spawning llama rolls strength 1-5 with an equal 20% chance each, instead of
 *       vanilla's roll (about 33% each for 1-3, under 1% each for 4 and 5). Breeding is unchanged.</li>
 *   <li><b>Saddles:</b> llamas accept a saddle (they're added to {@code #minecraft:can_equip_saddle} by a data
 *       tag), and a saddled llama is ridden and steered like a donkey.</li>
 * </ul>
 */
@Mixin(Llama.class)
public abstract class LlamaMixin {
	private static final int MAX_STRENGTH = 5;

	@Shadow
	private void setStrength(int strength) {}

	@Inject(method = "finalizeSpawn", at = @At("RETURN"))
	private void mobtweaks$evenStrength(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
			SpawnGroupData data, CallbackInfoReturnable<SpawnGroupData> cir) {
		if (!MobTweaks.config().llamas.evenStrength) return;
		this.setStrength(1 + ((Llama) (Object) this).getRandom().nextInt(MAX_STRENGTH));
	}

	@Inject(method = "canUseSlot", at = @At("HEAD"), cancellable = true)
	private void mobtweaks$saddleSlot(EquipmentSlot slot, CallbackInfoReturnable<Boolean> cir) {
		if (slot == EquipmentSlot.SADDLE && MobTweaks.config().llamas.saddles) cir.setReturnValue(true);
	}
}
