package pl.dropplugin;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

public class DropHolder implements InventoryHolder {

    public enum Kind { VIEW, ADMIN_LIST, ADMIN_EDIT }

    public final Kind kind;
    public final String categoryId;
    public int page;
    private Inventory inventory;

    public DropHolder(Kind kind, String categoryId, int page) {
        this.kind = kind;
        this.categoryId = categoryId;
        this.page = page;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
