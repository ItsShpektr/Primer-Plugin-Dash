package dev.esteban.primerPlugin;

import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class PatchNotesManager implements Listener {

    // Cambia este número cada vez que saques una actualización para que vuelva a avisar al entrar
    private static final String VERSION_ACTUAL = "1.4.1";
    private static final String URL_GITHUB = "https://github.com/ItsShpektr/PrimerPlugin/releases";

    private final PrimerPlugin plugin;
    private final NamespacedKey keyUltimaVersion;

    public PatchNotesManager(PrimerPlugin plugin) {
        this.plugin = plugin;
        this.keyUltimaVersion = new NamespacedKey(plugin, "ultima_version_vista");
    }

    public void abrirLibroParche(Player player) {
        Component titulo = Component.text("Permadeath v" + VERSION_ACTUAL);
        Component autor = Component.text("ItsShpektr");

        // Cada elemento de la lista es una página (máx. ~13-14 líneas por página)
        List<Component> paginas = List.of(
                // Página 1: Portada y Ghast Demoníaco
                Component.text("PERMADEATH SMP\n", NamedTextColor.DARK_RED, TextDecoration.BOLD)
                        .append(Component.text("Parche v" + VERSION_ACTUAL + " (Hotfix)\n\n", NamedTextColor.DARK_GRAY))
                        .append(Component.text("🔥 Ghast Demoníaco\n", NamedTextColor.RED, TextDecoration.BOLD))
                        .append(Component.text("Desde el Día 15 tienen 30 corazones y lanzan ráfagas triples sin crashear el server.", NamedTextColor.BLACK)),

                // Página 2: Inventario Anti-Lag
                Component.text("🛡️ Slots Sellados\n\n", NamedTextColor.DARK_BLUE, TextDecoration.BOLD)
                        .append(Component.text("• Cambiados a pedernal especial anti-lag.\n", NamedTextColor.BLACK))
                        .append(Component.text("• Bloqueado en crafteos y yunques sin afectar el pedernal normal.", NamedTextColor.BLACK)),

                // Página 3: Enlace a GitHub
                Component.text("📦 Descargas y Releases\n\n", NamedTextColor.DARK_GREEN, TextDecoration.BOLD)
                        .append(Component.text("Consulta el historial completo de versiones aquí:\n\n", NamedTextColor.BLACK))
                        .append(Component.text("[Ver en GitHub ↗]", NamedTextColor.BLUE, TextDecoration.UNDERLINED)
                                .clickEvent(ClickEvent.openUrl(URL_GITHUB))
                                .hoverEvent(HoverEvent.showText(Component.text("Abrir releases en el navegador"))))
        );

        Book libro = Book.book(titulo, autor, paginas);
        player.openBook(libro);
        player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);

        // Marca esta versión como leída para este jugador
        player.getPersistentDataContainer().set(keyUltimaVersion, PersistentDataType.STRING, VERSION_ACTUAL);
    }

    @EventHandler
    public void alEntrar(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String versionVista = player.getPersistentDataContainer().get(keyUltimaVersion, PersistentDataType.STRING);

        if (VERSION_ACTUAL.equals(versionVista)) return;

        // Espera 2 segundos (40 ticks) para que no se pierda entre los mensajes de conexión
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;

            Component aviso = Component.text("✦ ¡Hay un nuevo parche de Permadeath (v" + VERSION_ACTUAL + ")! ", NamedTextColor.GOLD)
                    .append(Component.text("[Leer cambios]", NamedTextColor.GREEN, TextDecoration.BOLD)
                            .clickEvent(ClickEvent.runCommand("/permadeath parche"))
                            .hoverEvent(HoverEvent.showText(Component.text("Haz clic para abrir el libro de cambios"))));

            player.sendMessage(aviso);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
        }, 40L);
    }
}