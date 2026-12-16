package dev.esteban.primerPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Cat;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class PermadeathListener implements Listener {

    private final PermadeathManager manager;
    private final Set<UUID> gatosConMecha = new HashSet<>();

    public PermadeathListener(PermadeathManager manager) {
        this.manager = manager;
    }

    @EventHandler
    public void alMorir(PlayerDeathEvent event) {
        if (!manager.isActivo()) return;

        Player player = event.getEntity();
        player.getWorld().strikeLightningEffect(player.getLocation());

        for (Player conectado : Bukkit.getOnlinePlayers()) {
            conectado.playSound(conectado.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.8f, 0.8f);
        }

        event.deathMessage(Component.text(
                "☠ " + player.getName() + " ha caído en el Día " + manager.getDia() + ".",
                NamedTextColor.DARK_RED
        ));

        if (manager.isBanAlMorir()) {
            player.ban("Has muerto en Permadeath (Día " + manager.getDia() + ").", (Instant) null, "Permadeath", true);
        } else {
            player.setGameMode(GameMode.SPECTATOR);
            player.sendMessage(Component.text("Modo prueba activo (ban-al-morir: false). Pasaste a Espectador.", NamedTextColor.GRAY));
        }
    }

    @EventHandler
    public void alAparecerMob(CreatureSpawnEvent event) {
        LivingEntity entity = event.getEntity();

        // Prepara animales y aldeanos (excluyendo gatos) para atacar cuando llegue su día
        if (entity instanceof Mob mob && esPasivoConvertible(mob)) {
            prepararPasivo(mob);
        }

        if (!manager.isActivo()) return;
        if (!(entity instanceof Monster monster)) return;

        int dia = manager.getDia();
        if (dia < 5) return;

        double multVida = dia >= 15 ? 2.0 : 1.5;
        double multDano = dia >= 10 ? 1.5 : 1.25;

        AttributeInstance vidaAttr = monster.getAttribute(Attribute.MAX_HEALTH);
        if (vidaAttr != null) {
            double nuevaVida = vidaAttr.getBaseValue() * multVida;
            vidaAttr.setBaseValue(nuevaVida);
            monster.setHealth(nuevaVida);
        }

        AttributeInstance danoAttr = monster.getAttribute(Attribute.ATTACK_DAMAGE);
        if (danoAttr != null) {
            danoAttr.setBaseValue(danoAttr.getBaseValue() * multDano);
        }

        if (dia >= 10) {
            monster.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0));
            monster.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 0));
        }
    }

    public boolean esPasivoConvertible(Mob mob) {
        if (mob instanceof Cat) return false; // Los gatos mantienen su modo kamikaze
        return mob instanceof Animals || mob instanceof AbstractVillager;
    }

    public void prepararPasivosExistentes() {
        for (World world : Bukkit.getWorlds()) {
            for (Mob mob : world.getEntitiesByClass(Mob.class)) {
                if (esPasivoConvertible(mob)) {
                    prepararPasivo(mob);
                }
            }
        }
    }

    public void prepararPasivo(Mob mob) {
        // Registra el atributo de daño si el mob pacífico no lo trae de fábrica
        if (mob.getAttribute(Attribute.ATTACK_DAMAGE) == null) {
            mob.registerAttribute(Attribute.ATTACK_DAMAGE);
        }
        AttributeInstance danoAttr = mob.getAttribute(Attribute.ATTACK_DAMAGE);
        if (danoAttr != null) {
            double danoBase = manager.getDia() >= 15 ? 6.0 : 4.0;
            danoAttr.setBaseValue(danoBase);
        }

        var key = PasivoAgresivoGoal.crearKey(manager.getPlugin());
        if (!Bukkit.getMobGoals().hasGoal(mob, key)) {
            Bukkit.getMobGoals().addGoal(mob, 0, new PasivoAgresivoGoal(manager.getPlugin(), manager, mob));
        }
    }

    // --- Bloqueo de sueño y reinicio de Phantoms ---

    @EventHandler
    public void alHacerClicEnCama(PlayerInteractEvent event) {
        if (!manager.isActivo() || manager.getDia() < manager.getDiaSinDormir()) return;
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Block block = event.getClickedBlock();
        if (block == null || !(block.getBlockData() instanceof Bed)) return;

        Player player = event.getPlayer();
        if (player.isSneaking()) return;
        if (block.getWorld().getEnvironment() != World.Environment.NORMAL) return;

        event.setCancelled(true);
        player.setStatistic(Statistic.TIME_SINCE_REST, 0);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.7f, 1.0f);
        player.sendActionBar(Component.text(
                "No puedes dormir desde el Día " + manager.getDiaSinDormir() + " (Phantoms reiniciados)",
                NamedTextColor.YELLOW
        ));
    }

    @EventHandler
    public void alIntentarDormir(PlayerBedEnterEvent event) {
        if (!manager.isActivo() || manager.getDia() < manager.getDiaSinDormir()) return;

        event.setCancelled(true);
        event.getPlayer().setStatistic(Statistic.TIME_SINCE_REST, 0);
    }

    // --- Gatos kamikaze ---

    @EventHandler
    public void alAcariciarGato(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (!(event.getRightClicked() instanceof Cat cat)) return;

        activarMechaGato(cat, event.getPlayer());
    }

    @EventHandler
    public void alPegarGato(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Cat cat)) return;

        Player atacante = null;
        if (event.getDamager() instanceof Player p) {
            atacante = p;
        } else if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            atacante = p;
        }

        if (atacante != null) {
            activarMechaGato(cat, atacante);
        }
    }

    private void activarMechaGato(Cat cat, Player objetivo) {
        if (!manager.isActivo()) return;
        if (!gatosConMecha.add(cat.getUniqueId())) return;

        cat.setSitting(false);
        Bukkit.getMobGoals().removeAllGoals(cat);

        Location loc = cat.getLocation();
        cat.getWorld().playSound(loc, Sound.ENTITY_CAT_HISS, 1.5f, 0.8f);
        cat.getWorld().spawnParticle(Particle.LARGE_SMOKE, loc.clone().add(0, 0.5, 0), 15, 0.2, 0.2, 0.2, 0.02);

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (!cat.isValid() || cat.isDead()) {
                    gatosConMecha.remove(cat.getUniqueId());
                    cancel();
                    return;
                }

                if (objetivo.isOnline() && !objetivo.isDead() && objetivo.getWorld().equals(cat.getWorld())) {
                    cat.getPathfinder().moveTo(objetivo, 1.8);
                }

                if (ticks >= 30) {
                    gatosConMecha.remove(cat.getUniqueId());
                    Location explosionLoc = cat.getLocation();
                    cat.remove();

                    explosionLoc.getWorld().createExplosion(explosionLoc, 16.0f, false, false);

                    int radio = 16;
                    int radioCuadrado = radio * radio;
                    for (int x = -radio; x <= radio; x++) {
                        for (int y = -radio; y <= radio; y++) {
                            for (int z = -radio; z <= radio; z++) {
                                if (x * x + y * y + z * z <= radioCuadrado) {
                                    var block = explosionLoc.getWorld().getBlockAt(
                                            explosionLoc.getBlockX() + x,
                                            explosionLoc.getBlockY() + y,
                                            explosionLoc.getBlockZ() + z
                                    );
                                    if (!block.getType().isAir() && block.getType().getBlastResistance() < 1200f) {
                                        block.setType(Material.AIR, false);
                                    }
                                }
                            }
                        }
                    }

                    cancel();
                    return;
                }

                ticks += 2;
            }
        }.runTaskTimer(manager.getPlugin(), 1L, 2L);
    }
}