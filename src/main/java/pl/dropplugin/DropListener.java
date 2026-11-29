package pl.dropplugin;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Mechanika dropu: bloki, moby, bossy (TOP 1), gracze. */
public class DropListener implements Listener {

    private final DropPlugin plugin;
    /** boss UUID -> (gracz UUID -> zadane obrażenia) */
    private final Map<UUID, Map<UUID, Double>> damage = new HashMap<>();

    public DropListener(DropPlugin plugin) {
        this.plugin = plugin;
    }

    // ---------------------------------------------------------------- bloki

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (p.getGameMode() == GameMode.CREATIVE) return;
        Location loc = e.getBlock().getLocation().add(0.5, 0.5, 0.5);
        for (Category c : plugin.manager().find(Category.Type.BLOCK, e.getBlock().getType().name())) {
            for (ItemStack it : plugin.manager().roll(c)) {
                e.getBlock().getWorld().dropItemNaturally(loc, it);
            }
        }
    }

    // ---------------------------------------------------------------- bossy: liczenie obrażeń

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        Entity victim = e.getEntity();
        if (plugin.manager().find(Category.Type.BOSS, victim.getType().name()).isEmpty()) return;

        Player p = null;
        if (e.getDamager() instanceof Player pl) {
            p = pl;
        } else if (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player pl) {
            p = pl;
        }
        if (p == null) return;
        damage.computeIfAbsent(victim.getUniqueId(), k -> new HashMap<>())
                .merge(p.getUniqueId(), e.getFinalDamage(), Double::sum);
    }

    // ---------------------------------------------------------------- śmierć mobów / bossów

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        LivingEntity ent = e.getEntity();
        if (ent instanceof Player) return;
        String type = ent.getType().name();

        // BOSS: TOP 1 dostaje 1 losową nagrodę
        Map<UUID, Double> dm = damage.remove(ent.getUniqueId());
        for (Category c : plugin.manager().find(Category.Type.BOSS, type)) {
            if (dm == null || dm.isEmpty()) continue;
            UUID top = null;
            double best = -1;
            for (Map.Entry<UUID, Double> en : dm.entrySet()) {
                if (en.getValue() > best) {
                    best = en.getValue();
                    top = en.getKey();
                }
            }
            ItemStack reward = plugin.manager().rollOne(c);
            if (reward == null || top == null) continue;

            Player winner = Bukkit.getPlayer(top);
            if (winner == null) {
                ent.getWorld().dropItemNaturally(ent.getLocation(), reward);
            } else {
                give(winner, reward);
                String name = reward.getAmount() + "x " + reward.getType().name();
                String text = plugin.msg("boss-reward").replace("%item%", name);
                plugin.send(winner, text);
            }
        }

        // MOB: zwykły drop dla zabójcy
        if (ent.getKiller() == null) return;
        for (Category c : plugin.manager().find(Category.Type.MOB, type)) {
            e.getDrops().addAll(plugin.manager().roll(c));
        }
    }

    // ---------------------------------------------------------------- drop z gracza

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer == null || killer.equals(e.getEntity())) return;
        for (Category c : plugin.manager().find(Category.Type.PLAYER, null)) {
            e.getDrops().addAll(plugin.manager().roll(c));
        }
    }

    // ---------------------------------------------------------------- util

    private void give(Player p, ItemStack it) {
        Map<Integer, ItemStack> left = p.getInventory().addItem(it);
        for (ItemStack rest : left.values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), rest);
        }
    }
}
