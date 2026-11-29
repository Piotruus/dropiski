package pl.dropplugin;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public class DropPlugin extends JavaPlugin {

    private DropManager manager;
    private Menus menus;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        manager = new DropManager(this);
        manager.load();
        menus = new Menus(this);

        getCommand("drop").setExecutor(new DropCommand(this));
        DropAdminCommand admin = new DropAdminCommand(this);
        getCommand("dropadmin").setExecutor(admin);
        getCommand("dropadmin").setTabCompleter(admin);

        getServer().getPluginManager().registerEvents(new GuiListener(this), this);
        getServer().getPluginManager().registerEvents(new DropListener(this), this);

        getLogger().info("Wczytano kategorii dropu: " + manager.all().size());
    }

    @Override
    public void onDisable() {
        if (manager != null) manager.save();
    }

    public DropManager manager() { return manager; }

    public Menus menus() { return menus; }

    public String msg(String key) {
        return getConfig().getString("messages." + key, key);
    }

    /** Wysyła wiadomość w formacie MiniMessage z prefixem. */
    public void send(CommandSender to, String miniMessage) {
        to.sendMessage(MiniMessage.miniMessage().deserialize(getConfig().getString("messages.prefix", "") + miniMessage));
    }
}
