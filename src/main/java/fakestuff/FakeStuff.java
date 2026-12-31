package fakestuff;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class FakeStuff implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping open = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Open Fake Stuff menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, KeyMapping.Category.MISC));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> level.isClientSide()
                ? Fakes.use(Minecraft.getInstance(), hand, hit) : InteractionResult.PASS);
        UseItemCallback.EVENT.register((player, level, hand) -> level.isClientSide()
                ? Fakes.use(Minecraft.getInstance(), hand, null) : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> level.isClientSide()
                ? Fakes.attack(Minecraft.getInstance(), pos) : InteractionResult.PASS);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Fakes.checkWorld(mc);
            while (open.consumeClick()) {
                if (mc.player != null && mc.screen == null) mc.setScreen(new FakeMenu());
            }
        });
    }
}
