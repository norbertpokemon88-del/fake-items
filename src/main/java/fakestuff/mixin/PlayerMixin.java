package fakestuff.mixin;

import fakestuff.Fakes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A fake elytra must not start real gliding, or the server would disagree about where you are. */
@Mixin(Player.class)
public class PlayerMixin {
    @Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
    private void fakestuff$noRealGlide(CallbackInfoReturnable<Boolean> cir) {
        Player player = (Player) (Object) this;
        if (Fakes.isFake(player.getItemBySlot(EquipmentSlot.CHEST))) cir.setReturnValue(false);
    }
}
