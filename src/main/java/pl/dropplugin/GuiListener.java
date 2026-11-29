package pl.dropplugin;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class GuiListener implements Listener {

    private final DropPlugin plugin;

    public GuiListener(DropPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof DropHolder) e.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof DropHolder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;

        Inventory top = e.getInventory();
        boolean inTop = e.getClickedInventory() != null && e.getClickedInventory().equals(top);
        int slot = e.getSlot();

        switch (h.kind) {
            case VIEW -> handleView(p, h, top, inTop, slot, e.getCurrentItem());
            case ADMIN_LIST -> handleAdminList(p, inTop, slot);
            case ADMIN_EDIT -> handleEdit(p, h, top, inTop, slot, e);
        }
    }

    // ---------------------------------------------------------------- widok gracza

    private void handleView(Player p, DropHolder h, Inventory top, boolean inTop, int slot, ItemStack clicked) {
        Category c = plugin.manager().get(h.categoryId);
        if (c == null) {
            p.closeInventory();
            return;
        }
        if (!inTop) return;

        List<Category> cats = new ArrayList<>(plugin.manager().all());
        for (int i = 0; i < Menus.CAT_SLOTS.length; i++) {
            if (slot == Menus.CAT_SLOTS[i] && i < cats.size()) {
                plugin.menus().openView(p, cats.get(i), 0);
                return;
            }
        }
        if (slot == 45 && h.page > 0) {
            h.page--;
            plugin.menus().fillView(top, c, h.page);
        } else if (slot == 53 && clicked != null && clicked.getType() == Material.ARROW) {
            h.page++;
            plugin.menus().fillView(top, c, h.page);
        }
    }

    // ---------------------------------------------------------------- admin: lista

    private void handleAdminList(Player p, boolean inTop, int slot) {
        if (!p.hasPermission("drop.admin")) {
            p.closeInventory();
            return;
        }
        if (!inTop) return;
        int idx = slot - Menus.ADMIN_FIRST_SLOT;
        List<Category> cats = new ArrayList<>(plugin.manager().all());
        if (idx >= 0 && idx < cats.size() && idx < Menus.CAT_SLOTS.length) {
            plugin.menus().openEdit(p, cats.get(idx), 0);
        }
    }

    // ---------------------------------------------------------------- admin: edytor

    private void handleEdit(Player p, DropHolder h, Inventory top, boolean inTop, int slot, InventoryClickEvent e) {
        if (!p.hasPermission("drop.admin")) {
            p.closeInventory();
            return;
        }
        Category c = plugin.manager().get(h.categoryId);
        if (c == null) {
            p.closeInventory();
            return;
        }

        // Klik w swój ekwipunek = dodanie przedmiotu do dropu
        if (!inTop) {
            ItemStack cur = e.getCurrentItem();
            if (cur == null || cur.getType().isAir()) return;
            double def = plugin.getConfig().getDouble("default-chance", 10.0);
            c.entries.add(new DropEntry(cur.clone(), def));
            plugin.manager().save();
            plugin.menus().fillEdit(top, c, h.page);
            return;
        }

        if (slot == 45) {
            plugin.menus().openAdminList(p);
            return;
        }
        if (slot == 46 && h.page > 0) {
            h.page--;
            plugin.menus().fillEdit(top, c, h.page);
            return;
        }
        if (slot == 47 && e.getCurrentItem() != null && e.getCurrentItem().getType() == Material.ARROW) {
            h.page++;
            plugin.menus().fillEdit(top, c, h.page);
            return;
        }
        if (slot >= Menus.EDIT_PER_PAGE) return;

        int idx = h.page * Menus.EDIT_PER_PAGE + slot;
        if (idx >= c.entries.size()) return;
        DropEntry entry = c.entries.get(idx);

        ClickType ct = e.getClick();
        double delta = 0;
        switch (ct) {
            case LEFT -> delta = 1;
            case RIGHT -> delta = -1;
            case SHIFT_LEFT -> delta = 10;
            case SHIFT_RIGHT -> delta = -10;
            case DROP, CONTROL_DROP -> {
                c.entries.remove(idx);
                plugin.manager().save();
                plugin.menus().fillEdit(top, c, h.page);
                return;
            }
            default -> {
                return;
            }
        }
        entry.chance = Math.max(0.01, Math.min(100.0, Math.round((entry.chance + delta) * 100.0) / 100.0));
        plugin.manager().save();
        plugin.menus().fillEdit(top, c, h.page);
    }
}
