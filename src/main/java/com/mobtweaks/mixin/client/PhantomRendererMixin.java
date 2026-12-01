package com.mobtweaks.mixin.client;

import com.mobtweaks.client.ClosedEyesTexture;
import net.minecraft.client.renderer.entity.PhantomRenderer;
import net.minecraft.client.renderer.entity.state.PhantomRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A sleeping (perched) phantom uses a closed-eyes copy of its texture, built from the active one. */
@Mixin(PhantomRenderer.class)
public abstract class PhantomRendererMixin {
	@Shadow @Final private static Identifier PHANTOM_LOCATION;

	@Inject(method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/PhantomRenderState;)Lnet/minecraft/resources/Identifier;",
			at = @At("HEAD"), cancellable = true)
	private void mobtweaks$closedEyesWhenSleeping(PhantomRenderState state, CallbackInfoReturnable<Identifier> cir) {
		if (!state.isUpsideDown) return;
		Identifier closed = ClosedEyesTexture.get(PHANTOM_LOCATION);
		if (closed != null) cir.setReturnValue(closed);
	}
}
