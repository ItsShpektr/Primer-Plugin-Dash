package dev.esteban.primerPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class DashCommand implements CommandExecutor {

    // Referencia al plugin principal recibida por constructor (POO)
    private final PrimerPlugin plugin;

    public DashCommand(PrimerPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // Pattern matching de Java: valida y crea la variable 'player' en una línea
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Este comando solo puede ser usado por jugadores.");
            return true;
        }

        double fuerza = 1.5; // Valor por defecto si escriben solo /dash

        if (args.length > 0) {
            try {
                fuerza = Double.parseDouble(args[0]);
            } catch (NumberFormatException e) {
                player.sendMessage(Component.text(
                        "'" + args[0] + "' no es un número válido. Usa: /dash <fuerza>",
                        NamedTextColor.RED
                ));
                return true;
            }

            // Validación de rango (también frena NaN, negativos o valores absurdos)
            if (Double.isNaN(fuerza) || fuerza <= 0 || fuerza > 5.0) {
                player.sendMessage(Component.text(
                        "La fuerza debe estar entre 0.1 y 5.0.",
                        NamedTextColor.RED
                ));
                return true;
            }
        }

        // Reutiliza el método de PrimerPlugin para no duplicar lógica
        plugin.ejecutarDash(player, fuerza);
        return true;
    }
}