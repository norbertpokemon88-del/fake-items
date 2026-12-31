package fakestuff;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

class FakeMenu extends Screen {
    private static final String[] TABS = {"Blocks", "Items", "Armor"};
    private static final int COLUMNS = 9, ROWS = 5, CELL = 20;
    private static int tab = 0;
    private static int page = 0;
    private static String search = "";

    private final List<Button> cells = new ArrayList<>();
    private List<Item> found = List.of();
    private String status = "Click an icon. Only you can see it";

    FakeMenu() {
        super(Component.literal("Fake Stuff"));
    }

    private int left() { return width / 2 - COLUMNS * CELL / 2; }
    private int top() { return height / 2 - 90; }

    private static boolean inTab(Item item) {
        if (item == Items.AIR) return false;
        if (tab == 0) return item instanceof BlockItem;
        if (tab == 1) return true;
        var equip = new ItemStack(item).get(DataComponents.EQUIPPABLE);
        return equip != null && equip.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
    }

    private void refresh() {
        String query = search.toLowerCase().replace(' ', '_');
        found = BuiltInRegistries.ITEM.stream()
                .filter(FakeMenu::inTab)
                .filter(item -> BuiltInRegistries.ITEM.getKey(item).toString().contains(query))
                .sorted(Comparator.comparing((Item item) -> BuiltInRegistries.ITEM.getKey(item).toString()))
                .toList();
        page = Math.floorMod(page, pages());
        for (int i = 0; i < cells.size(); i++) {
            int n = page * COLUMNS * ROWS + i;
            Button cell = cells.get(i);
            cell.visible = n < found.size();
            if (cell.visible) cell.setTooltip(Tooltip.create(new ItemStack(found.get(n)).getHoverName()));
        }
    }

    private int pages() {
        return Math.max(1, (found.size() + COLUMNS * ROWS - 1) / (COLUMNS * ROWS));
    }

    private Button button(String label, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
    }

    @Override
    protected void init() {
        int x = left();
        int y = top();
        cells.clear();

        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            button(TABS[i], x + i * 60, y, 60, () -> { tab = n; page = 0; rebuildWidgets(); }).active = tab != i;
        }
        EditBox box = new EditBox(font, x, y + 24, COLUMNS * CELL, 16, Component.literal("Search"));
        box.setValue(search);
        box.setResponder(text -> { search = text; page = 0; refresh(); });
        addRenderableWidget(box);

        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int n = i;
            cells.add(button("", x + i % COLUMNS * CELL, y + 44 + i / COLUMNS * CELL, CELL, () -> {
                int index = page * COLUMNS * ROWS + n;
                if (index < found.size()) status = Fakes.give(minecraft, new ItemStack(found.get(index)));
            }));
        }

        int bottom = y + 44 + ROWS * CELL + 4;
        button("<", x, bottom, 30, () -> { page--; refresh(); });
        button(">", x + 150, bottom, 30, () -> { page++; refresh(); });
        button("Clear fakes", x + 34, bottom, 112, () -> { Fakes.clear(minecraft); status = "Cleared"; });
        button("Elytra anim: " + (Fakes.elytraAnim ? "ON" : "OFF"), x, bottom + 24, COLUMNS * CELL, () -> {
            Fakes.elytraAnim = !Fakes.elytraAnim;
            rebuildWidgets();
        });
        refresh();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        for (int i = 0; i < cells.size(); i++) {
            Button cell = cells.get(i);
            if (cell.visible)
                graphics.renderFakeItem(new ItemStack(found.get(page * COLUMNS * ROWS + i)), cell.getX() + 2, cell.getY() + 2);
        }
        graphics.drawCenteredString(font, "Fake Stuff  " + (page + 1) + "/" + pages(), width / 2, top() - 12, 0xFFFFFFFF);
        graphics.drawCenteredString(font, status, width / 2, top() + 196, 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
