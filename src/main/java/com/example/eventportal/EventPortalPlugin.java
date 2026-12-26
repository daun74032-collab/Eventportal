package com.example.eventportal;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

public final class EventPortalPlugin extends JavaPlugin {

    private RegionManager regionManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.regionManager = new RegionManager(this);
        this.regionManager.loadRegions();

        EventCommand eventCmd = new EventCommand(this);
        if (getCommand("event") != null) {
            getCommand("event").setExecutor(eventCmd);
            getCommand("event").setTabCompleter(eventCmd);
        }

        RegionCommand rgCmd = new RegionCommand(this, regionManager);
        if (getCommand("rg") != null) {
            getCommand("rg").setExecutor(rgCmd);
            getCommand("rg").setTabCompleter(rgCmd);
        }

        getServer().getPluginManager().registerEvents(new RegionListener(this, regionManager), this);
        if (isMultiversePresent()) {
            getLogger().info("Обнаружен Multiverse-Core — интеграция миров активна.");
        }
        getLogger().info("EventPortal включён.");
    }

    @Override
    public void onDisable() {
        if (regionManager != null) {
            regionManager.saveRegions();
        }
    }

    public boolean isMultiversePresent() {
        Plugin mv = Bukkit.getPluginManager().getPlugin("Multiverse-Core");
        return mv != null && mv.isEnabled();
    }

    public RegionManager getRegionManager() {
        return regionManager;
    }

    public World resolveEventWorld(boolean allowMultiverseLoad) {
        FileConfiguration cfg = getConfig();
        String worldName = cfg.getString("event.world", "event_world");
        World world = Bukkit.getWorld(worldName);
        if (world != null) {
            return world;
        }
        if (allowMultiverseLoad && cfg.getBoolean("event.use-multiverse-load", true) && isMultiversePresent()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mv load " + worldName);
            world = Bukkit.getWorld(worldName);
        }
        return world;
    }

    public void setEventSpawnFromPlayer(Player player) {
        Location loc = player.getLocation();
        FileConfiguration cfg = getConfig();
        cfg.set("event.world", loc.getWorld().getName());
        cfg.set("event.spawn.x", loc.getX());
        cfg.set("event.spawn.y", loc.getY());
        cfg.set("event.spawn.z", loc.getZ());
        cfg.set("event.spawn.yaw", loc.getYaw());
        cfg.set("event.spawn.pitch", loc.getPitch());
        saveConfig();
        player.sendMessage("§aСпавн ивента сохранён: мир §f" + loc.getWorld().getName()
                + " §a(" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ").");
    }

    public void setReturnSpawnFromPlayer(Player player) {
        Location loc = player.getLocation();
        FileConfiguration cfg = getConfig();
        cfg.set("return.world", loc.getWorld().getName());
        cfg.set("return.spawn.x", loc.getX());
        cfg.set("return.spawn.y", loc.getY());
        cfg.set("return.spawn.z", loc.getZ());
        cfg.set("return.spawn.yaw", loc.getYaw());
        cfg.set("return.spawn.pitch", loc.getPitch());
        saveConfig();
        player.sendMessage("§aТочка возврата сохранена: мир §f" + loc.getWorld().getName()
                + " §a(" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ").");
    }

    public void bindWorld(String worldName) {
        FileConfiguration cfg = getConfig();
        cfg.set("event.world", worldName);
        saveConfig();
    }

    public void sendToEvent(Player player) {
        sendToEvent(player, false);
    }

    public void sendToEvent(Player player, boolean bypassWorldCheck) {
        FileConfiguration cfg = getConfig();
        String requiredFrom = cfg.getString("event.required-from-world", "");
        if (!bypassWorldCheck && requiredFrom != null && !requiredFrom.trim().isEmpty()) {
            if (!player.getWorld().getName().equalsIgnoreCase(requiredFrom.trim())) {
                player.sendMessage("§cКоманда /event доступна только из мира '" + requiredFrom.trim() + "'.");
                return;
            }
        }

        String worldName = cfg.getString("event.world", "event_world");
        World world = resolveEventWorld(true);

        if (world == null) {
            player.sendMessage("§cМир ивента '" + worldName + "' не загружен. Проверьте Multiverse-Core или /event bindworld <мир>.");
            return;
        }

        Location spawn = new Location(
                world,
                cfg.getDouble("event.spawn.x", 0.5),
                cfg.getDouble("event.spawn.y", 100.0),
                cfg.getDouble("event.spawn.z", 0.5),
                (float) cfg.getDouble("event.spawn.yaw", 0.0),
                (float) cfg.getDouble("event.spawn.pitch", 0.0)
        );

        player.teleport(spawn);

        PlayerInventory inv = player.getInventory();
        if (cfg.getBoolean("event.clear-inventory", true)) {
            inv.clear();
        }

        inv.setHelmet(parseItem(cfg.getString("event.armor.helmet"), 1));
        inv.setChestplate(parseItem(cfg.getString("event.armor.chestplate"), 1));
        inv.setLeggings(parseItem(cfg.getString("event.armor.leggings"), 1));
        inv.setBoots(parseItem(cfg.getString("event.armor.boots"), 1));

        ItemStack food = parseItem(
                cfg.getString("event.food.material", "COOKED_BEEF"),
                Math.max(1, cfg.getInt("event.food.amount", 16))
        );
        if (food != null) {
            inv.addItem(food);
        }

        int seconds = Math.max(1, cfg.getInt("event.invisibility-seconds", 600));
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.INVISIBILITY,
                seconds * 20,
                0,
                false,
                false,
                true
        ));

        List<String> extraCmds = cfg.getStringList("event.on-join-commands");
        for (String rawCmd : extraCmds) {
            if (rawCmd == null || rawCmd.trim().isEmpty()) continue;
            String parsed = rawCmd
                    .replace("%player%", player.getName())
                    .replace("%world%", world.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
        }

        player.sendMessage("§aВы перемещены в мир ивента и получили снаряжение!");
    }

    public void returnFromEvent(Player player) {
        FileConfiguration cfg = getConfig();
        String worldName = cfg.getString("return.world", "world");
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            world = Bukkit.getWorlds().get(0);
        }

        Location spawn = new Location(
                world,
                cfg.getDouble("return.spawn.x", 0.5),
                cfg.getDouble("return.spawn.y", 65.0),
                cfg.getDouble("return.spawn.z", 0.5),
                (float) cfg.getDouble("return.spawn.yaw", 0.0),
                (float) cfg.getDouble("return.spawn.pitch", 0.0)
        );

        player.removePotionEffect(PotionEffectType.INVISIBILITY);
        player.teleport(spawn);
        player.sendMessage("§eВы вернулись из мира ивента.");
    }

    private ItemStack parseItem(String materialName, int amount) {
        if (materialName == null || materialName.trim().isEmpty() || materialName.equalsIgnoreCase("AIR")) {
            return null;
        }
        Material mat = Material.matchMaterial(materialName);
        if (mat == null || mat == Material.AIR) {
            getLogger().warning("Неизвестный материал в config.yml: " + materialName);
            return null;
        }
        return new ItemStack(mat, amount);
    }
}
