package pl.dropplugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Budowanie wszystkich GUI (widok gracza, lista kategorii admina, edytor). */
public class Menus {

    /** Sloty w dolnym rzędzie, w których pojawiają się ikony kategorii. */
    public static final int[] CAT_SLOTS = {46, 47, 48, 49, 50, 51, 52};
    public static final int VIEW_PER_PAGE = 36;   // rzędy 1-4
    public static final int EDIT_PER_PAGE = 45;   // rzędy 1-5
    public static final int ADMIN_FIRST_SLOT = 10;

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final DropPlugin plugin;

    public Menus(DropPlugin plugin) {
        this.plugin = plugin;
    }

    // ---------------------------------------------------------------- helpers

    public static Component nc(String mini) {
        return MM.deserialize(mini).decoration(TextDecoration.ITALIC, false);
    }

    public static String fmt(double d) {
        return new BigDecimal(d).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private ItemStack named(Material m, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        it.editMeta(meta -> {
            meta.displayName(nc(name));
            List<Component> l = new ArrayList<>();
            for (String s : lore) l.add(nc(s));
            meta.lore(l);
        });
        return it;
    }

    private ItemStack blankPane() {
        ItemStack it = new ItemStack(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
        it.editMeta(meta -> {
            meta.displayName(Component.text(" "));
            meta.setHideTooltip(true);
        });
        return it;
    }

    private ItemStack categoryIcon(Category k) {
        ItemStack it = new ItemStack(k.icon);
        it.editMeta(meta -> {
            meta.displayName(nc(k.name));
            List<Component> l = new ArrayList<>();
            for (String s : k.lore) l.add(nc(s));
            meta.lore(l);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        });
        return it;
    }

    private List<Component> copyLore(ItemStack it) {
        List<Component> lore = it.lore();
        return lore == null ? new ArrayList<>() : new ArrayList<>(lore);
    }

    // ---------------------------------------------------------------- widok gracza

    public void openView(Player p, Category c, int page) {
        DropHolder h = new DropHolder(DropHolder.Kind.VIEW, c.id, page);
        Inventory inv = Bukkit.createInventory(h, 54, MM.deserialize(c.title));
        h.setInventory(inv);
        fillView(inv, c, page);
        p.openInventory(inv);
    }

    public void fillView(Inventory inv, Category c, int page) {
        inv.clear();
        int start = page * VIEW_PER_PAGE;
        double total = 0;
        for (DropEntry e : c.entries) total += e.chance;

        for (int i = 0; i < VIEW_PER_PAGE && start + i < c.entries.size(); i++) {
            DropEntry e = c.entries.get(start + i);
            ItemStack it = e.item.clone();
            List<Component> lore = copyLore(it);
            double shown = (c.type == Category.Type.BOSS && total > 0) ? e.chance / total * 100.0 : e.chance;
            lore.add(Component.empty());
            lore.add(nc("<gray>Szansa: <yellow>" + fmt(shown) + "%"));
            it.lore(lore);
            inv.setItem(i, it);
        }

        List<Category> cats = new ArrayList<>(plugin.manager().all());
        for (int i = 0; i < CAT_SLOTS.length && i < cats.size(); i++) {
            Category k = cats.get(i);
            inv.setItem(CAT_SLOTS[i], categoryIcon(k));
            if (k.id.equals(c.id)) inv.setItem(CAT_SLOTS[i] - 9, blankPane()); // znacznik wybranej kategorii
        }

        if (page > 0) inv.setItem(45, named(Material.ARROW, "<yellow>« Poprzednia strona"));
        if (start + VIEW_PER_PAGE < c.entries.size()) inv.setItem(53, named(Material.ARROW, "<yellow>Następna strona »"));
    }

    // ---------------------------------------------------------------- admin: lista

    public void openAdminList(Player p) {
        DropHolder h = new DropHolder(DropHolder.Kind.ADMIN_LIST, "", 0);
        Inventory inv = Bukkit.createInventory(h, 54, Component.text("Drop - panel admina"));
        h.setInventory(inv);
        fillAdminList(inv);
        p.openInventory(inv);
    }

    public void fillAdminList(Inventory inv) {
        inv.clear();
        List<Category> cats = new ArrayList<>(plugin.manager().all());
        for (int i = 0; i < cats.size() && i < CAT_SLOTS.length; i++) {
            Category k = cats.get(i);
            ItemStack it = new ItemStack(k.icon);
            it.editMeta(meta -> {
                meta.displayName(nc(k.name));
                meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
                meta.lore(List.of(
                        nc("<gray>ID: <white>" + k.id),
                        nc("<gray>Typ: <white>" + k.type),
                        nc("<gray>Triggery: <white>" + (k.triggers.isEmpty() ? "-" : String.join(", ", k.triggers))),
                        nc("<gray>Przedmiotów: <white>" + k.entries.size()),
                        Component.empty(),
                        nc("<yellow>» Kliknij, aby edytować przedmioty")
                ));
            });
            inv.setItem(ADMIN_FIRST_SLOT + i, it);
        }
        inv.setItem(49, named(Material.PAPER, "<gold>Panel admina",
                "<gray>Komendy: <white>/dropadmin help",
                "<gray>Tu możesz edytować przedmioty w kategoriach."));
    }

    // ---------------------------------------------------------------- admin: edytor

    public void openEdit(Player p, Category c, int page) {
        DropHolder h = new DropHolder(DropHolder.Kind.ADMIN_EDIT, c.id, page);
        Inventory inv = Bukkit.createInventory(h, 54, Component.text("Edycja: " + c.id));
        h.setInventory(inv);
        fillEdit(inv, c, page);
        p.openInventory(inv);
    }

    public void fillEdit(Inventory inv, Category c, int page) {
        inv.clear();
        int start = page * EDIT_PER_PAGE;
        String unit = c.type == Category.Type.BOSS ? " (waga)" : "%";

        for (int i = 0; i < EDIT_PER_PAGE && start + i < c.entries.size(); i++) {
            DropEntry e = c.entries.get(start + i);
            ItemStack it = e.item.clone();
            List<Component> lore = copyLore(it);
            lore.add(Component.empty());
            lore.add(nc("<gray>Szansa: <yellow>" + fmt(e.chance) + unit));
            lore.add(Component.empty());
            lore.add(nc("<green>LPM <gray>+1   <red>PPM <gray>-1"));
            lore.add(nc("<green>Shift+LPM <gray>+10   <red>Shift+PPM <gray>-10"));
            lore.add(nc("<red>Q <gray>- usuń przedmiot"));
            it.lore(lore);
            inv.setItem(i, it);
        }

        inv.setItem(45, named(Material.BARRIER, "<red>« Powrót do listy"));
        if (page > 0) inv.setItem(46, named(Material.ARROW, "<yellow>« Poprzednia strona"));
        if (start + EDIT_PER_PAGE < c.entries.size()) inv.setItem(47, named(Material.ARROW, "<yellow>Następna strona »"));
        inv.setItem(49, named(Material.PAPER, "<gold>Kategoria: <white>" + c.id,
                "<gray>Kliknij przedmiot ze <white>swojego ekwipunku<gray>,",
                "<gray>aby dodać go do dropu.",
                "<gray>Domyślna szansa: <yellow>" + fmt(plugin.getConfig().getDouble("default-chance", 10.0)) + "%"));
    }
}
