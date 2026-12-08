package dev.lumenmc.totemrefill.mixin;

import dev.lumenmc.totemrefill.LumenTotemRefill;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** The totem has just been used up (the method returns true): put the next one in the offhand. */
    @Inject(method = "checkTotemDeathProtection", at = @At("RETURN"))
    private void lumentotemrefill$refill(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && (Object) this instanceof ServerPlayer player) {
            LumenTotemRefill.refill(player);
        }
    }
}
