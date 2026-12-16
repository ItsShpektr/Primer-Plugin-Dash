package dev.esteban.primerPlugin;

import org.bukkit.plugin.java.JavaPlugin;

public final class PrimerPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        PermadeathManager permadeathManager = new PermadeathManager(this);
        InventarioBloqueo inventarioBloqueo = new InventarioBloqueo(this, permadeathManager);
        PermadeathListener permadeathListener = new PermadeathListener(permadeathManager);
        PatchNotesManager patchNotesManager = new PatchNotesManager(this);

        permadeathManager.setInventarioBloqueo(inventarioBloqueo);
        permadeathManager.setListener(permadeathListener);

        getServer().getPluginManager().registerEvents(permadeathListener, this);
        getServer().getPluginManager().registerEvents(inventarioBloqueo, this);
        getServer().getPluginManager().registerEvents(patchNotesManager, this);

        var cmd = getCommand("permadeath");
        if (cmd != null) {
            cmd.setExecutor(new PermadeathCommand(permadeathManager, patchNotesManager));
        } else {
            getLogger().warning("El comando 'permadeath' no está declarado en plugin.yml.");
        }

        permadeathListener.prepararPasivosExistentes();
        permadeathListener.electrificarCreepersExistentes();
        getLogger().info("PrimerPlugin (Permadeath) activado en Paper 26.3.");
    }
}