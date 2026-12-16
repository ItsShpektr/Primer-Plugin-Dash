package dev.esteban.primerPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.List;
import java.util.Set;

public class InventarioBloqueo implements Listener {

    private static final Set<Integer> SLOTS_BLOQUEADOS = Set.of(4, 13, 22, 31, 40);

    private final JavaPlugin plugin;
    private final PermadeathManager manager;
    private final NamespacedKey keySlotBloqueado;
    private final NamespacedKey keyGemaDesbloqueadora;
    private final NamespacedKey keyRecetaGema;

    public void actualizarEstadoInventario(Player player) {
        actualizarInventario(player);
    }

    public InventarioBloqueo(JavaPlugin plugin, PermadeathManager manager) {
        this.plugin = plugin;
        this.manager = manager;
        this.keySlotBloqueado = new NamespacedKey(plugin, "slot_bloqueado");
        this.keyGemaDesbloqueadora = new NamespacedKey(plugin, "gema_desbloqueadora");
        this.keyRecetaGema = new NamespacedKey(plugin, "receta_gema_desbloqueadora");
        registrarReceta();
    }

    public void registrarReceta() {
        if (Bukkit.getRecipe(keyRecetaGema) != null) return;

        ShapedRecipe receta = new ShapedRecipe(keyRecetaGema, crearGema());
        receta.shape("DGD", "GTG", "DGD");
        receta.setIngredient('D', Material.DIAMOND_BLOCK);
        receta.setIngredient('G', Material.GOLD_BLOCK);
        receta.setIngredient('T', Material.TOTEM_OF_UNDYING);
        Bukkit.addRecipe(receta);
    }

    public ItemStack crearItemBloqueo() {
        ItemStack item = new ItemStack(Material.FLINT);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("✖ Slot Bloqueado", NamedTextColor.RED, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    Component.text("Necesitas la Gema Desbloqueadora", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("en tu inventario para liberar este espacio.", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(keySlotBloqueado, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack crearGema() {
        ItemStack gema = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = gema.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("✦ Gema Desbloqueadora ✦", NamedTextColor.AQUA, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    Component.text("Libera los espacios sellados de tu inventario", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("mientras la lleves contigo.", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(keyGemaDesbloqueadora, PersistentDataType.BYTE, (byte) 1);
            gema.setItemMeta(meta);
        }
        return gema;
    }

    public boolean esItemBloqueo(ItemStack item) {
        if (item == null || item.getType() != Material.FLINT || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(keySlotBloqueado, PersistentDataType.BYTE);
    }

    public boolean esGema(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(keyGemaDesbloqueadora, PersistentDataType.BYTE);
    }

    public boolean tieneGema(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (esGema(item)) {
                return true;
            }
        }
        return false;
    }

    public void actualizarInventario(Player player) {
        PlayerInventory inv = player.getInventory();

        // Si el modo Permadeath está apagado, limpia cualquier ítem de bloqueo
        if (manager != null && !manager.estaActivo()) {
            limpiarTodosLosBloqueos(inv);
            return;
        }

        boolean tieneGema = tieneGema(player);

        if (tieneGema) {
            limpiarTodosLosBloqueos(inv);
            return;
        }

        // Asegura que los slots sellados tengan el pedernal de bloqueo
        for (int slot : SLOTS_BLOQUEADOS) {
            ItemStack actual = inv.getItem(slot);
            if (actual == null || actual.getType().isAir() || actual.getType() == Material.BARRIER) {
                inv.setItem(slot, crearItemBloqueo());
            } else if (!esItemBloqueo(actual)) {
                player.getWorld().dropItemNaturally(player.getLocation(), actual);
                inv.setItem(slot, crearItemBloqueo());
            }
        }

        // Limpia si por algún motivo quedó un pedernal de bloqueo fuera de los slots sellados
        for (int i = 0; i < inv.getSize(); i++) {
            if (!SLOTS_BLOQUEADOS.contains(i)) {
                ItemStack item = inv.getItem(i);
                if (esItemBloqueo(item) || (item != null && item.getType() == Material.BARRIER)) {
                    inv.setItem(i, null);
                }
            }
        }
    }

    private void limpiarTodosLosBloqueos(PlayerInventory inv) {
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (esItemBloqueo(item) || (item != null && item.getType() == Material.BARRIER)) {
                inv.setItem(i, null);
            }
        }
    }

    private void programarActualizacion(Player player) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                actualizarInventario(player);
            }
        });
    }

    @EventHandler
    public void alEntrar(PlayerJoinEvent event) {
        programarActualizacion(event.getPlayer());
    }

    @EventHandler
    public void alReaparecer(PlayerRespawnEvent event) {
        programarActualizacion(event.getPlayer());
    }

    @EventHandler
    public void alRecogerItem(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player) {
            programarActualizacion(player);
        }
    }

    @EventHandler
    public void alSoltarItem(PlayerDropItemEvent event) {
        if (esItemBloqueo(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
            return;
        }
        programarActualizacion(event.getPlayer());
    }

    @EventHandler
    public void alHacerClicInventario(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (esItemBloqueo(event.getCurrentItem()) || esItemBloqueo(event.getCursor())) {
            event.setCancelled(true);
            return;
        }

        int hotbarButton = event.getHotbarButton();
        if (hotbarButton >= 0 && esItemBloqueo(player.getInventory().getItem(hotbarButton))) {
            event.setCancelled(true);
            return;
        }

        programarActualizacion(player);
    }

    @EventHandler
    public void alArrastrarInventario(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (esItemBloqueo(event.getOldCursor())) {
            event.setCancelled(true);
            return;
        }

        programarActualizacion(player);
    }

    @EventHandler
    public void alCambiarMano(PlayerSwapHandItemsEvent event) {
        if (esItemBloqueo(event.getMainHandItem()) || esItemBloqueo(event.getOffHandItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void alInteractuar(PlayerInteractEvent event) {
        if (esItemBloqueo(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void alInteractuarEntidad(PlayerInteractEntityEvent event) {
        ItemStack enMano = event.getPlayer().getInventory().getItem(event.getHand());
        if (esItemBloqueo(enMano)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void alPrepararCrafteo(PrepareItemCraftEvent event) {
        for (ItemStack ingrediente : event.getInventory().getMatrix()) {
            if (esItemBloqueo(ingrediente)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler
    public void alUsarYunque(PrepareAnvilEvent event) {
        if (esItemBloqueo(event.getInventory().getFirstItem()) || esItemBloqueo(event.getInventory().getSecondItem())) {
            event.setResult(null);
        }
    }



    @EventHandler
    public void alMorir(PlayerDeathEvent event) {
        event.getDrops().removeIf(drop -> esItemBloqueo(drop) || drop.getType() == Material.BARRIER);
    }
}