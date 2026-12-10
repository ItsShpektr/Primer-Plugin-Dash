package dev.esteban.primerPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.UUID;

public final class PrimerPlugin extends JavaPlugin implements Listener {

    private final HashMap<UUID, Long> cooldown = new HashMap<>();
    private static final long COOLDOWN_MS = 3000;

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);

        if (getCommand("dash") != null) {
            getCommand("dash").setExecutor(new DashCommand(this));
        } else {
            getLogger().warning("El comando 'dash' no está declarado en plugin.yml.");
        }

        getLogger().info("Primer Plugin activado.");
    }

    @EventHandler
    public void alHacerClic(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;

        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        if (player.getInventory().getItemInMainHand().getType() != Material.STICK) return;

        ejecutarDash(player, 1.4);
    }

    public void ejecutarDash(Player player, double fuerza) {
        UUID id = player.getUniqueId();
        long ahora = System.currentTimeMillis();

        if (cooldown.containsKey(id)) {
            long restante = (cooldown.get(id) + COOLDOWN_MS) - ahora;
            if (restante > 0) {
                double segundos = restante / 1000.0;
                player.sendActionBar(Component.text(
                        String.format("Cooldown: %.1fs", segundos),
                        NamedTextColor.RED
                ));
                return;
            }
        }

        Vector impulso = player.getLocation().getDirection().multiply(fuerza).setY(0.45);
        player.setVelocity(impulso);
        player.playSound(player.getLocation(), Sound.ENTITY_BREEZE_JUMP, 1.0f, 1.2f);

        cooldown.put(id, ahora);
    }
}