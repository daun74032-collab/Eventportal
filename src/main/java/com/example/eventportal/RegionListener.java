package com.example.eventportal;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class RegionListener implements Listener {

    private final EventPortalPlugin plugin;
    private final RegionManager manager;

    public RegionListener(EventPortalPlugin plugin, RegionManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWandInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        if (!player.isOp()) return;

        ItemStack item = event.getItem();
        if (item == null) return;

        String wandName = plugin.getConfig().getString("regions.wand-material", "WOODEN_AXE");
        Material wandMat = Material.matchMaterial(wandName);
        if (wandMat == null) wandMat = Material.WOODEN_AXE;
        if (item.getType() != wandMat) return;

        Block clicked = event.getClickedBlock();
        if (clicked == null) return;

        Action action = event.getAction();
        if (action == Action.LEFT_CLICK_BLOCK) {
            event.setCancelled(true);
            manager.setPos1(player.getUniqueId(), clicked.getLocation());
            player.sendMessage("§aТочка 1 установлена: §f"
                    + clicked.getX() + ", " + clicked.getY() + ", " + clicked.getZ());
        } else if (action == Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            manager.setPos2(player.getUniqueId(), clicked.getLocation());
            player.sendMessage("§aТочка 2 установлена: §f"
                    + clicked.getX() + ", " + clicked.getY() + ", " + clicked.getZ());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.isOp()) return;

        Region region = manager.getRegionAt(event.getBlock().getLocation());
        if (region != null && !region.isOwnerOrMember(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage("§cЭтот регион ('" + region.getName() + "') запривачен.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (player.isOp()) return;

        Region region = manager.getRegionAt(event.getBlock().getLocation());
        if (region != null && !region.isOwnerOrMember(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage("§cЭтот регион ('" + region.getName() + "') запривачен.");
        }
    }
}
