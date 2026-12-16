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
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Creeper;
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
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.concurrent.ThreadLocalRandom;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.LargeFireball;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;


public class PermadeathListener implements Listener {

    private static final int RADIO_CRATER = 24;
    private static final double RADIO_MORTAL = 16.0;
    private static final double RADIO_DANO_TOTAL = 26.0;
    private final NamespacedKey keyGhastDemoniaco;
    private final NamespacedKey keyBolaDemoniaca;
    private final PermadeathManager manager;
    private final Set<UUID> gatosConMecha = new HashSet<>();

    public PermadeathListener(PermadeathManager manager) {
        this.manager = manager;
        var plugin = org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(PermadeathListener.class);
        this.keyGhastDemoniaco = new NamespacedKey(plugin, "ghast_demoniaco");
        this.keyBolaDemoniaca = new NamespacedKey(plugin, "bola_demoniaca");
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

        if (entity instanceof Mob mob && esPasivoConvertible(mob)) {
            prepararPasivo(mob);
        }

        if (!manager.isActivo()) return;

        if (entity instanceof Creeper creeper && manager.getDia() >= manager.getDiaCreepersElectricos()) {
            creeper.setPowered(true);
        }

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
        if (mob instanceof Cat) return false;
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

    public void electrificarCreepersExistentes() {
        if (!manager.isActivo() || manager.getDia() < manager.getDiaCreepersElectricos()) return;

        for (World world : Bukkit.getWorlds()) {
            for (Creeper creeper : world.getEntitiesByClass(Creeper.class)) {
                if (!creeper.isPowered()) {
                    creeper.setPowered(true);
                }
            }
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

    // --- Gatos kamikaze (solo al recibir daño de un jugador) ---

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
    @EventHandler
    public void alSpawnearGhast(CreatureSpawnEvent event) {
        if (!manager.estaActivo()) return;
        if (manager.getDia() < manager.getDiaGhastDemoniaco()) return;
        if (!(event.getEntity() instanceof Ghast ghast)) return;

        ghast.getPersistentDataContainer().set(keyGhastDemoniaco, PersistentDataType.BYTE, (byte) 1);
        ghast.customName(Component.text("Ghast Demoníaco", NamedTextColor.DARK_RED, TextDecoration.BOLD));
        ghast.setCustomNameVisible(false);

        var maxHealth = ghast.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(60.0); // 30 corazones
            ghast.setHealth(60.0);
        }
    }

    private boolean disparandoRafaga = false;

    @EventHandler
    public void alDispararGhastDemoniaco(ProjectileLaunchEvent event) {
        if (disparandoRafaga) return;
        if (!manager.estaActivo()) return;
        if (!(event.getEntity() instanceof LargeFireball fireball)) return;

        if (fireball.getPersistentDataContainer().has(keyBolaDemoniaca, PersistentDataType.BYTE)) {
            return;
        }

        if (!(fireball.getShooter() instanceof Ghast ghast)) return;
        if (!ghast.getPersistentDataContainer().has(keyGhastDemoniaco, PersistentDataType.BYTE)) {
            return;
        }

        Vector baseVel = fireball.getVelocity().multiply(1.35);
        configurarBolaDemoniaca(fireball, baseVel);

        double[] angulos = {Math.toRadians(-12), Math.toRadians(12)};

        disparandoRafaga = true;
        try {
            for (double angulo : angulos) {
                Vector velLateral = baseVel.clone().rotateAroundY(angulo);
                ghast.launchProjectile(LargeFireball.class, velLateral, extra ->
                        configurarBolaDemoniaca(extra, velLateral)
                );
            }
        } finally {
            disparandoRafaga = false;
        }
    }

    private void configurarBolaDemoniaca(LargeFireball fireball, Vector velocidad) {
        fireball.getPersistentDataContainer().set(keyBolaDemoniaca, PersistentDataType.BYTE, (byte) 1);
        fireball.setYield(4.0f); // Vanilla es 1.0f
        fireball.setIsIncendiary(true);
        fireball.setVelocity(velocidad);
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
                    World world = explosionLoc.getWorld();
                    cat.remove();

                    if (world != null) {
                        world.createExplosion(explosionLoc, 30.0f, false, false);

                        DamageSource fuenteExplosion = DamageSource.builder(DamageType.EXPLOSION)
                                .withDamageLocation(explosionLoc)
                                .build();

                        for (LivingEntity entidad : world.getNearbyLivingEntities(explosionLoc, RADIO_DANO_TOTAL)) {
                            if (entidad instanceof Player p && (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR)) {
                                continue;
                            }

                            double distancia = entidad.getLocation().distance(explosionLoc);
                            double dano = distancia <= RADIO_MORTAL
                                    ? 1000.0
                                    : Math.max(0.0, 80.0 * (1.0 - (distancia / (RADIO_DANO_TOTAL + 2.0))));
                            entidad.damage(dano, fuenteExplosion);
                        }

                        // Ampliamos el límite del bucle para que los lóbulos estirados no choquen contra un cubo plano
                        int maxR = (int) Math.ceil(RADIO_CRATER * 1.4);
                        int maxRSq = maxR * maxR;
                        double nucleoSeguro = RADIO_CRATER * 0.45;

                        for (int x = -maxR; x <= maxR; x++) {
                            for (int y = -maxR; y <= maxR; y++) {
                                for (int z = -maxR; z <= maxR; z++) {
                                    int distSq = x * x + y * y + z * z;
                                    if (distSq > maxRSq) continue;

                                    var block = world.getBlockAt(
                                            explosionLoc.getBlockX() + x,
                                            explosionLoc.getBlockY() + y,
                                            explosionLoc.getBlockZ() + z
                                    );
                                    if (block.getType().isAir() || block.getType().getBlastResistance() >= 1200f) {
                                        continue;
                                    }

                                    double dist = Math.sqrt(distSq);

                                    // El centro cercano siempre se destruye por completo
                                    if (dist <= nucleoSeguro) {
                                        block.setType(Material.AIR, false);
                                        continue;
                                    }

                                    // 1. Deformación asimétrica por ángulos (crea brazos/lóbulos irregulares)
                                    double anguloXZ = Math.atan2(z, x);
                                    double anguloY = Math.atan2(y, Math.hypot(x, z));
                                    double deformacion = 1.0
                                            + 0.38 * Math.sin(anguloXZ * 4.0 + anguloY * 2.0)
                                            + 0.25 * Math.cos(anguloXZ * 7.0 - anguloY * 3.0);

                                    // 2. Variación aleatoria en el borde (-2.5 a +2.5 bloques)
                                    double ruido = ThreadLocalRandom.current().nextDouble(-2.5, 2.5);

                                    // 3. Los bloques blandos (tierra/hojas) ceden más que la piedra
                                    double penalizacionDureza = Math.min(block.getType().getBlastResistance() * 0.35, 6.0);

                                    double radioEfectivo = (RADIO_CRATER * deformacion) + ruido - penalizacionDureza;

                                    if (dist <= radioEfectivo) {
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