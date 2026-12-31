package fakestuff;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Everything here changes only what this client shows. Nothing is sent to the server. */
public final class Fakes {
    private record FakeBlock(BlockState real, BlockState fake) {}
    private record FakeItem(ItemStack real, ItemStack fake) {}

    private static final Map<BlockPos, FakeBlock> BLOCKS = new LinkedHashMap<>();
    private static final Map<Integer, FakeItem> ITEMS = new LinkedHashMap<>();
    private static final Map<EquipmentSlot, FakeItem> ARMOR = new LinkedHashMap<>();
    private static Level world;
    public static boolean elytraAnim = true;

    public static boolean isFake(ItemStack stack) {
        return ITEMS.values().stream().anyMatch(i -> i.fake() == stack)
                || ARMOR.values().stream().anyMatch(i -> i.fake() == stack);
    }

    static void checkWorld(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            BLOCKS.clear();
            ITEMS.clear();
            ARMOR.clear();
        }
    }

    private static void set(Minecraft mc, BlockPos pos, BlockState fake) {
        FakeBlock old = BLOCKS.get(pos);
        BlockState real = old != null ? old.real() : mc.level.getBlockState(pos);
        BLOCKS.put(pos.immutable(), new FakeBlock(real, fake));
        mc.level.setBlock(pos, fake, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    static String give(Minecraft mc, ItemStack fake) {
        Equippable equip = fake.get(DataComponents.EQUIPPABLE);
        if (equip != null && equip.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
            EquipmentSlot slot = equip.slot();
            ItemStack current = mc.player.getItemBySlot(slot);
            FakeItem old = ARMOR.get(slot);
            ItemStack real = old != null && current == old.fake() ? old.real() : current;
            ARMOR.put(slot, new FakeItem(real, fake));
            mc.player.setItemSlot(slot, fake);
            return "Wearing fake " + fake.getHoverName().getString();
        }
        var inventory = mc.player.getInventory();
        int slot = inventory.getSelectedSlot();
        if (!inventory.getItem(slot).isEmpty()) {
            for (int i = 0; i < 9; i++) {
                if (inventory.getItem(i).isEmpty()) {
                    slot = i;
                    break;
                }
            }
        }
        ItemStack current = inventory.getItem(slot);
        FakeItem old = ITEMS.get(slot);
        ItemStack real = old != null && current == old.fake() ? old.real() : current;
        fake.setCount(fake.getMaxStackSize());
        ITEMS.put(slot, new FakeItem(real, fake));
        inventory.setItem(slot, fake);
        inventory.setSelectedSlot(slot);
        return "In hotbar: " + fake.getHoverName().getString();
    }

    /** Right click with a fake item. FAIL stops the click from being sent to the server. */
    static InteractionResult use(Minecraft mc, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = mc.player.getItemInHand(hand);
        if (!isFake(stack)) return InteractionResult.PASS;
        if (hit != null && stack.getItem() instanceof BlockItem blockItem) {
            BlockPlaceContext context = new BlockPlaceContext(mc.player, hand, stack, hit);
            if (context.canPlace()) {
                BlockState state = blockItem.getBlock().getStateForPlacement(context);
                if (state != null) {
                    set(mc, context.getClickedPos(), state);
                    mc.player.swing(hand);
                }
            }
        }
        return InteractionResult.FAIL;
    }

    /** Left click on a fake block breaks it on this screen only. */
    static InteractionResult attack(Minecraft mc, BlockPos pos) {
        FakeBlock block = BLOCKS.get(pos);
        if (block == null || mc.level.getBlockState(pos) != block.fake()) return InteractionResult.PASS;
        mc.level.addDestroyBlockEffect(pos, block.fake());
        mc.level.setBlock(pos, block.real(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        BLOCKS.remove(pos);
        return InteractionResult.FAIL;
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
        ARMOR.forEach((slot, i) -> {
            if (mc.player.getItemBySlot(slot) == i.fake())
                mc.player.setItemSlot(slot, i.real());
        });
        BLOCKS.clear();
        ITEMS.clear();
        ARMOR.clear();
    }
}
