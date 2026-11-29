package pl.dropplugin;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class DropCommand implements TabExecutor {

    private final DropPlugin plugin;

    public DropCommand(DropPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender s, @NotNull Command cmd, @NotNull String label, @NotNull String[] a) {
        if (!(s instanceof Player p)) {
            plugin.send(s, plugin.msg("only-player"));
            return true;
        }
        if (!p.hasPermission("drop.use")) {
            plugin.send(p, plugin.msg("no-permission"));
            return true;
        }
        DropManager m = plugin.manager();
        if (m.all().isEmpty()) {
            plugin.send(p, plugin.msg("no-categories"));
            return true;
        }
        Category c = a.length > 0 ? m.get(a[0]) : null;
        if (c == null) c = m.all().iterator().next();
        plugin.menus().openView(p, c, 0);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender s, @NotNull Command cmd, @NotNull String label, @NotNull String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) {
            for (Category c : plugin.manager().all()) {
                if (c.id.startsWith(a[0].toLowerCase())) out.add(c.id);
            }
        }
        return out;
    }
}
