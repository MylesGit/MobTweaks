package com.mobtweaks.mixin;

import com.mobtweaks.feature.CaveSpiders;
import com.mobtweaks.feature.Chickens;
import com.mobtweaks.feature.SilverfishBehaviour;
import com.mobtweaks.feature.Slimes;
import com.mobtweaks.feature.FishPonds;
import com.mobtweaks.feature.IronGolems;
import com.mobtweaks.feature.LlamaGuards;
import com.mobtweaks.feature.Predators;
import com.mobtweaks.feature.PreyFear;
import com.mobtweaks.feature.SpiderWebs;
import com.mobtweaks.feature.Spiderlings;
import com.mobtweaks.feature.TrufflePigs;
import com.mobtweaks.feature.Witches;
import com.mobtweaks.feature.WolfPacks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import com.mobtweaks.feature.WildCats;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobMixin {
	/** Slimes are enemies, which vanilla never lets you leash; trusted slimes can be (see {@link Slimes#canBeLeashed}). */
	@Inject(method = "canBeLeashed", at = @At("HEAD"), cancellable = true)
	private void mobtweaks$leashableSlimes(CallbackInfoReturnable<Boolean> cir) {
		if (Slimes.canBeLeashed((Mob) (Object) this)) cir.setReturnValue(true);
	}

	@Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
	private void mobtweaks$naturalSpawnRules(LevelAccessor level, EntitySpawnReason reason, CallbackInfoReturnable<Boolean> cir) {
		Mob self = (Mob) (Object) this;
		if (WildCats.rejectNaturalSpawn(self, level, reason) || CaveSpiders.rejectNaturalSpawn(self, reason)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void mobtweaks$sparePreyAndRecordHunts(LivingEntity target, CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (Predators.shouldSpare(self, target) || LlamaGuards.protectsRider(self, target)
				|| SilverfishBehaviour.refusesTarget(self, target) || Slimes.refusesTarget(self, target)) {
			ci.cancel();
			return;
		}
		if (target != null) {
			PreyFear.onTargeted(self, target);
			WolfPacks.onTargetAccepted(self, target);
		}
	}

	@Inject(method = "customServerAiStep", at = @At("HEAD"))
	private void mobtweaks$customAiStep(ServerLevel level, CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		Spiderlings.serverAiStep(self);
		SpiderWebs.serverAiStep(self);
		WolfPacks.serverAiStep(self);
		LlamaGuards.serverAiStep(self);
		TrufflePigs.serverAiStep(self);
		SilverfishBehaviour.serverAiStep(self);
	}

	/** The end of every mob's AI step: unlike customServerAiStep, no subclass can skip it. */
	@Inject(method = "serverAiStep", at = @At("TAIL"))
	private void mobtweaks$afterAiStep(CallbackInfo ci) {
		FishPonds.serverAiStep((Mob) (Object) this);
		Chickens.serverAiStep((Mob) (Object) this);
		Witches.serverAiStep((Mob) (Object) this);
		IronGolems.serverAiStep((Mob) (Object) this);
		Slimes.serverAiStep((Mob) (Object) this);
	}

	@Inject(method = "finalizeSpawn", at = @At("RETURN"))
	private void mobtweaks$motherSpiders(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
			SpawnGroupData groupData, CallbackInfoReturnable<SpawnGroupData> cir) {
		Spiderlings.afterFinalizeSpawn((Mob) (Object) this, level, reason);
	}
}
