package dev.glitchmace.trims;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class TrimListener implements Listener {

    private final AbilityManager abilities;

    public TrimListener(AbilityManager abilities) {
        this.abilities = abilities;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && event.getFinalDamage() > 0) {
            abilities.onDamaged(player, event.getFinalDamage());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        abilities.forget(event.getPlayer().getUniqueId());
    }
}
