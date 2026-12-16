package dev.esteban.primerPlugin;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.EnumSet;

public class PasivoAgresivoGoal implements Goal<Mob> {

    private final GoalKey<Mob> key;
    private final Mob mob;
    private final PermadeathManager manager;
    private Player objetivo;
    private int cooldownGolpe = 0;

    public PasivoAgresivoGoal(PrimerPlugin plugin, PermadeathManager manager, Mob mob) {
        this.key = crearKey(plugin);
        this.manager = manager;
        this.mob = mob;
    }

    public static GoalKey<Mob> crearKey(PrimerPlugin plugin) {
        return GoalKey.of(Mob.class, new NamespacedKey(plugin, "pasivo_agresivo"));
    }

    @Override
    public boolean shouldActivate() {
        if (!manager.isActivo() || manager.getDia() < manager.getDiaPasivosAgresivos()) {
            return false;
        }
        objetivo = buscarJugadorCercano(16.0);
        return objetivo != null;
    }

    @Override
    public boolean shouldStayActive() {
        if (!manager.isActivo() || manager.getDia() < manager.getDiaPasivosAgresivos()) {
            return false;
        }
        return esObjetivoValido(objetivo, 22.0);
    }

    @Override
    public void start() {
        mob.setTarget(objetivo);
    }

    @Override
    public void stop() {
        objetivo = null;
        mob.setTarget(null);
        mob.getPathfinder().stopPathfinding();
    }

    @Override
    public void tick() {
        if (objetivo == null) return;

        mob.lookAt(objetivo);
        mob.getPathfinder().moveTo(objetivo, 1.35);

        if (cooldownGolpe > 0) {
            cooldownGolpe--;
            return;
        }

        // Ataca cuando está a 2 bloques o menos (2^2 = 4.0) y tiene línea de visión
        if (mob.getLocation().distanceSquared(objetivo.getLocation()) <= 4.0 && mob.hasLineOfSight(objetivo)) {
            mob.attack(objetivo);
            cooldownGolpe = 20; // 1 golpe por segundo
        }
    }

    @Override
    public GoalKey<Mob> getKey() {
        return key;
    }

    @Override
    public EnumSet<GoalType> getTypes() {
        return EnumSet.of(GoalType.MOVE, GoalType.LOOK, GoalType.TARGET);
    }

    private Player buscarJugadorCercano(double radio) {
        Player masCercano = null;
        double mejorDistanciaSq = radio * radio;

        for (Player p : mob.getWorld().getPlayers()) {
            if (!esObjetivoValido(p, radio)) continue;
            double distSq = mob.getLocation().distanceSquared(p.getLocation());
            if (distSq < mejorDistanciaSq) {
                mejorDistanciaSq = distSq;
                masCercano = p;
            }
        }
        return masCercano;
    }

    private boolean esObjetivoValido(Player p, double radioMax) {
        if (p == null || !p.isOnline() || p.isDead()) return false;
        if (!p.getWorld().equals(mob.getWorld())) return false;
        if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) return false;
        return mob.getLocation().distanceSquared(p.getLocation()) <= radioMax * radioMax;
    }
}