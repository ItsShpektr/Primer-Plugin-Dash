package dev.esteban.primerPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class InventarioBloqueo implements Listener {

    // Columna central: hotbar (4) + inventario (13, 22, 31) + mano izquierda (40)
    private static final int[] SLOTS_BLOQUEADOS = {4, 13, 22, 31, 40};

    private final PrimerPlugin plugin;
    private final PermadeathManager manager;
    private final NamespacedKey keyBloqueo;
    private final NamespacedKey keyGema;
    private final NamespacedKey keyRecetaGema;

    public InventarioBloqueo(PrimerPlugin plugin, PermadeathManager manager) {
        this.plugin = plugin;
        this.manager = manager;
        this.keyBloqueo = new NamespacedKey(plugin, "slot_bloqueado");
        this.keyGema = new NamespacedKey(plugin, "gema_desbloqueo");
        this.keyRecetaGema = new NamespacedKey(plugin, "receta_gema_desbloqueo");

        registrarReceta();
    }

    private void registrarReceta() {
        Bukkit.removeRecipe(keyRecetaGema);

        ShapedRecipe receta = new ShapedRecipe(keyRecetaGema, crearGemaDesbloqueo());
        receta.shape("DGD", "GTG", "DGD");
        receta.setIngredient('D', Material.DIAMOND_BLOCK);
        receta.setIngredient('G', Material.GOLD_BLOCK);
        receta.setIngredient('T', Material.TOTEM_OF_UNDYING);

        Bukkit.addRecipe(receta);
    }

    public ItemStack crearItemBloqueo() {
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("✖ Slot Bloqueado", NamedTextColor.RED)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    Component.text("Este espacio está sellado por Permadeath.", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("Debes llevar la Gema Desbloqueadora en tu inventario.", NamedTextColor.YELLOW)
                            .decoration(TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(keyBloqueo, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack crearGemaDesbloqueo() {
        ItemStack gema = new ItemStack(Material.AMETHYST_SHARD);
        ItemMeta meta = gema.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("✦ Gema Desbloqueadora", NamedTextColor.LIGHT_PURPLE)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    Component.text("Mientras la lleves en tu inventario,", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("libera la columna central y la mano izquierda.", NamedTextColor.AQUA)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("Si te la sacas, los slots volverán a bloquearse.", NamedTextColor.RED)
                            .decoration(TextDecoration.ITALIC, false)
            ));
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(keyGema, PersistentDataType.BYTE, (byte) 1);
            gema.setItemMeta(meta);
        }
        return gema;
    }

    public boolean esItemBloqueo(ItemStack item) {
        if (item == null || item.getType() != Material.BARRIER || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(keyBloqueo, PersistentDataType.BYTE);
    }

    public boolean esGemaDesbloqueo(ItemStack item) {
        if (item == null || item.getType() != Material.AMETHYST_SHARD || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(keyGema, PersistentDataType.BYTE);
    }

    public boolean tieneGemaEnInventario(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (esGemaDesbloqueo(item)) {
                return true;
            }
        }
        return false;
    }

    public void actualizarEstadoInventario(Player player) {
        if (!player.isOnline()) return;

        if (!manager.isActivo() || tieneGemaEnInventario(player)) {
            quitarBloqueo(player);
        } else {
            aplicarBloqueo(player);
        }
    }

    private void programarRevision(Player player) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> actualizarEstadoInventario(player), 1L);
    }

    public void aplicarBloqueo(Player player) {
        if (!manager.isActivo() || tieneGemaEnInventario(player)) return;

        boolean huboCambio = false;
        for (int slot : SLOTS_BLOQUEADOS) {
            ItemStack actual = player.getInventory().getItem(slot);
            if (esItemBloqueo(actual)) continue;

            // Si había un ítem en ese slot al perder la gema, lo suelta al suelo
            if (actual != null && !actual.getType().isAir()) {
                player.getWorld().dropItemNaturally(player.getLocation(), actual);
            }
            player.getInventory().setItem(slot, crearItemBloqueo());
            huboCambio = true;
        }

        if (huboCambio) {
            player.playSound(player.getLocation(), Sound.BLOCK_IRON_TRAPDOOR_CLOSE, 0.7f, 0.8f);
        }
    }

    public void quitarBloqueo(Player player) {
        boolean huboCambio = false;
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            if (esItemBloqueo(player.getInventory().getItem(i))) {
                player.getInventory().setItem(i, null);
                huboCambio = true;
            }
        }

        if (huboCambio && manager.isActivo()) {
            player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.2f);
        }
    }

    // --- Eventos de entrada, salida y muerte ---

    @EventHandler
    public void alEntrar(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        player.discoverRecipe(keyRecetaGema);
        actualizarEstadoInventario(player);
    }

    @EventHandler
    public void alReaparecer(PlayerRespawnEvent event) {
        programarRevision(event.getPlayer());
    }

    @EventHandler
    public void alMorir(PlayerDeathEvent event) {
        event.getDrops().removeIf(this::esItemBloqueo);
    }

    // --- Protección de slots bloqueados y detección al mover o soltar la gema ---

    @EventHandler
    public void alHacerClicInventario(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (esItemBloqueo(event.getCurrentItem()) || esItemBloqueo(event.getCursor())) {
            event.setCancelled(true);
            return;
        }

        // Bloquea mover hacia el slot 4 con teclas numéricas (1-9)
        if (event.getClick() == ClickType.NUMBER_KEY) {
            ItemStack hotbarItem = player.getInventory().getItem(event.getHotbarButton());
            if (esItemBloqueo(hotbarItem)) {
                event.setCancelled(true);
                return;
            }
        }

        // Bloquea intercambiar con la mano izquierda usando la tecla F dentro de un menú
        if (event.getClick() == ClickType.SWAP_OFFHAND && esItemBloqueo(player.getInventory().getItemInOffHand())) {
            event.setCancelled(true);
            return;
        }

        programarRevision(player);
    }

    @EventHandler
    public void alArrastrarInventario(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (esItemBloqueo(event.getOldCursor())) {
            event.setCancelled(true);
            return;
        }

        programarRevision(player);
    }

    @EventHandler
    public void alCerrarInventario(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            programarRevision(player);
        }
    }

    @EventHandler
    public void alSoltarItem(PlayerDropItemEvent event) {
        if (esItemBloqueo(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
            return;
        }

        programarRevision(event.getPlayer());
    }

    @EventHandler
    public void alRecogerItem(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player) {
            programarRevision(player);
        }
    }

    @EventHandler
    public void alCambiarMano(PlayerSwapHandItemsEvent event) {
        if (esItemBloqueo(event.getMainHandItem()) || esItemBloqueo(event.getOffHandItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void alInteractuarEntidad(PlayerInteractEntityEvent event) {
        // Cubre si el jugador mete la gema en un marco de ítems (ItemFrame) o se la da a un Allay
        programarRevision(event.getPlayer());
    }
}