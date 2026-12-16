package dev.esteban.primerPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;


public class PermadeathCommand implements CommandExecutor {

    private final PermadeathManager manager;
    private final PatchNotesManager patchNotesManager;

    public PermadeathCommand(PermadeathManager manager, PatchNotesManager patchNotesManager) {
        this.manager = manager;
        this.patchNotesManager = patchNotesManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("Uso: /permadeath <on|off|dia <número>|gema|parche|info>", NamedTextColor.YELLOW));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "on" -> {
                manager.setActivo(true);
                sender.sendMessage(Component.text("Permadeath ACTIVADO (Día " + manager.getDia() + ").", NamedTextColor.RED));
            }
            case "off" -> {
                manager.setActivo(false);
                sender.sendMessage(Component.text("Permadeath DESACTIVADO.", NamedTextColor.GREEN));
            }
            case "dia" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Indica el número de día: /permadeath dia <número>", NamedTextColor.RED));
                    return true;
                }
                try {
                    int nuevoDia = Integer.parseInt(args[1]);
                    manager.setDia(nuevoDia);
                    manager.anunciarCambioDia();
                } catch (NumberFormatException e) {
                    sender.sendMessage(Component.text("'" + args[1] + "' no es un número válido.", NamedTextColor.RED));
                }
            }
            case "gema" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Este subcomando solo puede usarlo un jugador.");
                    return true;
                }
                player.getInventory().addItem(manager.getInventarioBloqueo().crearGemaDesbloqueo());
                player.sendMessage(Component.text("Has recibido una Gema Desbloqueadora.", NamedTextColor.LIGHT_PURPLE));
            }
            case "parche", "patchnotes" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Este subcomando solo puede usarlo un jugador.");
                    return true;
                }
                patchNotesManager.abrirLibroParche(player);
            }
            case "info" -> sender.sendMessage(Component.text(
                    "Estado: " + (manager.isActivo() ? "ACTIVO" : "INACTIVO")
                            + " | Día actual: " + manager.getDia()
                            + " | Ban al morir: " + manager.isBanAlMorir(),
                    NamedTextColor.AQUA
            ));
            default -> sender.sendMessage(Component.text("Subcomando desconocido. Usa: on, off, dia, gema, parche, info", NamedTextColor.RED));
        }

        return true;

    }

}