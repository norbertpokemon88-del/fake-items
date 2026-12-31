package fakestuff.mixin;

import fakestuff.Fakes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the gliding pose while you are in the air with a fake elytra. Visual only. */
@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void fakestuff$glide(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        if (!Fakes.elytraAnim || avatar != Minecraft.getInstance().player || avatar.onGround()) return;
        var chest = avatar.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.is(Items.ELYTRA) || !Fakes.isFake(chest)) return;
        state.isFallFlying = true;
        state.fallFlyingTimeInTicks = 20;
        state.elytraRotX = 0.35F;
        state.elytraRotY = 0F;
        state.elytraRotZ = -1.4F;
    }
}
