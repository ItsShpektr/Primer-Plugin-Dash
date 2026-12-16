package dev.esteban.primerPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.time.Instant;

public class PermadeathListener implements Listener {

    @EventHandler
    public void alMorir(PlayerDeathEvent event) {
        Player player = event.getEntity();

        // Rayo sin daño ni fuego + sonido global para todos los conectados
        player.getWorld().strikeLightningEffect(player.getLocation());
        for (Player conectado : Bukkit.getOnlinePlayers()) {
            conectado.playSound(conectado.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.8f, 0.8f);
        }

        // Mensaje dramático en el chat
        event.deathMessage(Component.text(
                "☠ " + player.getName() + " ha caído en Permadeath.",
                NamedTextColor.DARK_RED
        ));

        // Baneo permanente y expulsión inmediata (expires = null significa para siempre)
        player.ban("Has muerto en Permadeath.", (Instant) null, "Permadeath", true);
    }
}