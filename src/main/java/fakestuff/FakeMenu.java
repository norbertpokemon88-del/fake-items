package fakestuff;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

class FakeMenu extends Screen {
    private static boolean items = false;
    private static String search = "";
    private static int index = 0;
    private String status = "Only you can see fake stuff";

    FakeMenu() {
        super(Component.literal("Fake Stuff"));
    }

    private List<Identifier> matches() {
        var keys = items ? BuiltInRegistries.ITEM.keySet() : BuiltInRegistries.BLOCK.keySet();
        return keys.stream()
                .filter(id -> id.toString().contains(search.toLowerCase().replace(' ', '_')))
                .sorted((a, b) -> a.toString().compareTo(b.toString()))
                .toList();
    }

    private Identifier selected() {
        List<Identifier> list = matches();
        return list.isEmpty() ? null : list.get(Math.floorMod(index, list.size()));
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 80;

        button("Mode: " + (items ? "Items" : "Blocks"), x, y, 200, () -> {
            items = !items;
            index = 0;
            rebuildWidgets();
        });
        EditBox box = new EditBox(font, x, y + 26, 200, 20, Component.literal("Search"));
        box.setValue(search);
        box.setResponder(text -> { search = text; index = 0; });
        addRenderableWidget(box);
        setInitialFocus(box);

        button("<", x, y + 52, 30, () -> index--);
        button(">", x + 170, y + 52, 30, () -> index++);

        if (items) {
            button("Put in my hand", x, y + 80, 200, () -> {
                Identifier id = selected();
                if (id == null) return;
                BuiltInRegistries.ITEM.getOptional(id)
                        .ifPresent(item -> Fakes.give(minecraft, new ItemStack(item)));
                status = "Fake item added";
            });
        } else {
            button("Place where I look", x, y + 80, 98, () -> {
                Identifier id = selected();
                if (id == null) return;
                BuiltInRegistries.BLOCK.getOptional(id).ifPresent(block ->
                        status = Fakes.place(minecraft, block) ? "Placed" : "Look at a block first");
            });
            button("Remove where I look", x + 102, y + 80, 98, () ->
                    status = Fakes.remove(minecraft) ? "Removed" : "Look at a block first");
        }
        button("Clear all fakes", x, y + 106, 200, () -> {
            Fakes.clear(minecraft);
            status = "Cleared";
        });
        button("Close", x, y + 132, 200, this::onClose);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        int y = height / 2 - 80;
        Identifier id = selected();
        graphics.drawCenteredString(font, title, width / 2, y - 16, 0xFFFFFFFF);
        graphics.drawCenteredString(font, id == null ? "nothing found" : id.toString(), width / 2, y + 58, 0xFFFFFF55);
        graphics.drawCenteredString(font, status, width / 2, y + 158, 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
