package pl.dropplugin;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

public class Category {

    public enum Type { BLOCK, MOB, BOSS, PLAYER, DISPLAY }

    public final String id;
    public String title = "Drop";
    public String name = "<white>Drop";
    public Material icon = Material.CHEST;
    public Type type = Type.DISPLAY;
    public List<String> lore = new ArrayList<>();
    public List<String> triggers = new ArrayList<>();
    public List<DropEntry> entries = new ArrayList<>();

    public Category(String id) {
        this.id = id;
    }
}
