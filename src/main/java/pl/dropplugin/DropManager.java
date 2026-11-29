package pl.dropplugin;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class DropManager {

    private final DropPlugin plugin;
    private final File file;
    private final Map<String, Category> categories = new LinkedHashMap<>();

    public DropManager(DropPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "categories.yml");
    }

    // ---------------------------------------------------------------- load/save

    public void load() {
        if (!file.exists()) plugin.saveResource("categories.yml", false);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        categories.clear();

        ConfigurationSection root = y.getConfigurationSection("categories");
        if (root == null) return;

        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) continue;

            Category c = new Category(id.toLowerCase());
            c.title = s.getString("title", "Drop");
            c.name = s.getString("name", "<white>" + id);
            Material icon = Material.matchMaterial(s.getString("icon", "CHEST"));
            c.icon = icon == null ? Material.CHEST : icon;
            try {
                c.type = Category.Type.valueOf(s.getString("type", "DISPLAY").toUpperCase());
            } catch (IllegalArgumentException ex) {
                c.type = Category.Type.DISPLAY;
            }
            c.lore = new ArrayList<>(s.getStringList("lore"));
            for (String t : s.getStringList("triggers")) c.triggers.add(t.toUpperCase());

            ConfigurationSection es = s.getConfigurationSection("entries");
            if (es != null) {
                for (String key : es.getKeys(false)) {
                    ItemStack item = es.getItemStack(key + ".item");
                    if (item == null) continue;
                    c.entries.add(new DropEntry(item, es.getDouble(key + ".chance", 10.0)));
                }
            }
            categories.put(c.id, c);
        }
    }

    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Category c : categories.values()) {
            String p = "categories." + c.id + ".";
            y.set(p + "title", c.title);
            y.set(p + "name", c.name);
            y.set(p + "icon", c.icon.name());
            y.set(p + "type", c.type.name());
            y.set(p + "triggers", c.triggers);
            y.set(p + "lore", c.lore);
            for (int i = 0; i < c.entries.size(); i++) {
                DropEntry e = c.entries.get(i);
                y.set(p + "entries." + i + ".item", e.item);
                y.set(p + "entries." + i + ".chance", e.chance);
            }
        }
        try {
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("Nie udało się zapisać categories.yml: " + ex.getMessage());
        }
    }

    // ---------------------------------------------------------------- access

    public Collection<Category> all() {
        return categories.values();
    }

    public Category get(String id) {
        return id == null ? null : categories.get(id.toLowerCase());
    }

    public void add(Category c) {
        categories.put(c.id, c);
    }

    public void remove(String id) {
        categories.remove(id.toLowerCase());
    }

    public List<Category> find(Category.Type type, String trigger) {
        List<Category> out = new ArrayList<>();
        for (Category c : categories.values()) {
            if (c.type != type) continue;
            if (type == Category.Type.PLAYER || (trigger != null && c.triggers.contains(trigger.toUpperCase()))) {
                out.add(c);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- losowanie

    /** Każdy przedmiot losowany niezależnie według swojej szansy (%). */
    public List<ItemStack> roll(Category c) {
        List<ItemStack> out = new ArrayList<>();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (DropEntry e : c.entries) {
            if (r.nextDouble() * 100.0 < e.chance) out.add(e.item.clone());
        }
        return out;
    }

    /** Losuje 1 przedmiot, gdzie "chance" jest wagą (system TOP 1). */
    public ItemStack rollOne(Category c) {
        double total = 0;
        for (DropEntry e : c.entries) total += e.chance;
        if (total <= 0) return null;
        double pick = ThreadLocalRandom.current().nextDouble() * total;
        for (DropEntry e : c.entries) {
            pick -= e.chance;
            if (pick <= 0) return e.item.clone();
        }
        return c.entries.get(c.entries.size() - 1).item.clone();
    }
}
