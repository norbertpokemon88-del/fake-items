package fakestuff;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Everything here changes only what this client shows. Nothing is sent to the server. */
final class Fakes {
    private record FakeBlock(BlockState real, BlockState fake) {}
    private record FakeItem(ItemStack real, ItemStack fake) {}

    private static final Map<BlockPos, FakeBlock> BLOCKS = new LinkedHashMap<>();
    private static final Map<Integer, FakeItem> ITEMS = new LinkedHashMap<>();
    private static Level world;

    static void checkWorld(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            BLOCKS.clear();
            ITEMS.clear();
        }
    }

    private static BlockHitResult target(Minecraft mc) {
        HitResult hit = mc.player.pick(20, 0, false);
        return hit.getType() == HitResult.Type.BLOCK ? (BlockHitResult) hit : null;
    }

    static boolean place(Minecraft mc, Block block) {
        BlockHitResult hit = target(mc);
        if (hit == null) return false;
        set(mc, hit.getBlockPos().relative(hit.getDirection()), block.defaultBlockState());
        return true;
    }

    static boolean remove(Minecraft mc) {
        BlockHitResult hit = target(mc);
        if (hit == null) return false;
        set(mc, hit.getBlockPos(), Blocks.AIR.defaultBlockState());
        return true;
    }

    private static void set(Minecraft mc, BlockPos pos, BlockState fake) {
        FakeBlock old = BLOCKS.get(pos);
        BlockState real = old != null ? old.real() : mc.level.getBlockState(pos);
        BLOCKS.put(pos.immutable(), new FakeBlock(real, fake));
        mc.level.setBlock(pos, fake, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    static void give(Minecraft mc, ItemStack fake) {
        int slot = mc.player.getInventory().getSelectedSlot();
        ItemStack current = mc.player.getInventory().getItem(slot);
        FakeItem old = ITEMS.get(slot);
        ItemStack real = old != null && current == old.fake() ? old.real() : current;
        ITEMS.put(slot, new FakeItem(real, fake));
        mc.player.getInventory().setItem(slot, fake);
    }

    static void clear(Minecraft mc) {
        // Only undo what is still fake, so newer updates from the server are kept
        BLOCKS.forEach((pos, b) -> {
            if (mc.level.getBlockState(pos) == b.fake())
                mc.level.setBlock(pos, b.real(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        });
        ITEMS.forEach((slot, i) -> {
            if (mc.player.getInventory().getItem(slot) == i.fake())
                mc.player.getInventory().setItem(slot, i.real());
        });
        BLOCKS.clear();
        ITEMS.clear();
    }
}
