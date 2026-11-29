package pl.dropplugin;

import org.bukkit.inventory.ItemStack;

/** Pojedynczy przedmiot w dropie + szansa (dla BOSS: waga losowania). */
public class DropEntry {
    public ItemStack item;
    public double chance;

    public DropEntry(ItemStack item, double chance) {
        this.item = item;
        this.chance = chance;
    }
}
