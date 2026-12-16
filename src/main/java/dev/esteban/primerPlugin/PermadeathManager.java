package dev.esteban.primerPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;

public class PermadeathManager {

    private final PrimerPlugin plugin;
    private InventarioBloqueo inventarioBloqueo;
    private PermadeathListener listener;
    private boolean activo;
    private int dia;
    private int diaSinDormir;
    private int diaPasivosAgresivos;
    private int diaCreepersElectricos;
    private boolean banAlMorir;
    private long ultimoDiaMundo = -1;

    public PermadeathManager(PrimerPlugin plugin) {
        this.plugin = plugin;
        cargarConfig();
        iniciarRelojDias();
    }

    public void setInventarioBloqueo(InventarioBloqueo inventarioBloqueo) {
        this.inventarioBloqueo = inventarioBloqueo;
    }

    public InventarioBloqueo getInventarioBloqueo() {
        return inventarioBloqueo;
    }
    public boolean estaActivo() {
        return this.activo; // reemplaza 'activo' por el nombre de tu variable o método boolean
    }

    public void setListener(PermadeathListener listener) {
        this.listener = listener;
    }
    public int getDiaGhastDemoniaco() {
        return plugin.getConfig().getInt("dias.ghast-demoniaco", 15);
    }

    public void cargarConfig() {
        plugin.getConfig().addDefault("permadeath.activo", false);
        plugin.getConfig().addDefault("permadeath.dia", 1);
        plugin.getConfig().addDefault("permadeath.dia-sin-dormir", 10);
        plugin.getConfig().addDefault("permadeath.dia-pasivos-agresivos", 15);
        plugin.getConfig().addDefault("permadeath.dia-creepers-electricos", 10);
        plugin.getConfig().addDefault("permadeath.ban-al-morir", false);
        plugin.getConfig().options().copyDefaults(true);
        plugin.saveConfig();

        this.activo = plugin.getConfig().getBoolean("permadeath.activo");
        this.dia = plugin.getConfig().getInt("permadeath.dia");
        this.diaSinDormir = plugin.getConfig().getInt("permadeath.dia-sin-dormir");
        this.diaPasivosAgresivos = plugin.getConfig().getInt("permadeath.dia-pasivos-agresivos");
        this.diaCreepersElectricos = plugin.getConfig().getInt("permadeath.dia-creepers-electricos");
        this.banAlMorir = plugin.getConfig().getBoolean("permadeath.ban-al-morir");
    }

    private void iniciarRelojDias() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!activo) return;

            World overworld = Bukkit.getWorlds().getFirst();
            long diaMundoActual = overworld.getFullTime() / 24000L;

            if (ultimoDiaMundo == -1) {
                ultimoDiaMundo = diaMundoActual;
                return;
            }

            if (diaMundoActual > ultimoDiaMundo) {
                ultimoDiaMundo = diaMundoActual;
                setDia(this.dia + 1);
                anunciarCambioDia();
            }
        }, 20L, 100L);
    }

    public void anunciarCambioDia() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendMessage(Component.text("☀ Comienza el Día " + dia + " de Permadeath.", NamedTextColor.GOLD));
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.0f);
        }
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
        plugin.getConfig().set("permadeath.activo", activo);
        plugin.saveConfig();

        if (inventarioBloqueo != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                inventarioBloqueo.actualizarEstadoInventario(p);
            }
        }
        if (activo && listener != null) {
            listener.prepararPasivosExistentes();
            listener.electrificarCreepersExistentes();
        }
    }

    public int getDia() {
        return dia;
    }

    public void setDia(int dia) {
        this.dia = Math.max(1, dia);
        plugin.getConfig().set("permadeath.dia", this.dia);
        plugin.saveConfig();

        if (activo && listener != null) {
            if (this.dia >= diaPasivosAgresivos) {
                listener.prepararPasivosExistentes();
            }
            if (this.dia >= diaCreepersElectricos) {
                listener.electrificarCreepersExistentes();
            }
        }
    }

    public int getDiaSinDormir() {
        return diaSinDormir;
    }

    public int getDiaPasivosAgresivos() {
        return diaPasivosAgresivos;
    }

    public int getDiaCreepersElectricos() {
        return diaCreepersElectricos;
    }

    public boolean isBanAlMorir() {
        return banAlMorir;
    }

    public PrimerPlugin getPlugin() {
        return plugin;
    }
}