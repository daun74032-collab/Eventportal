package com.example.eventportal;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class RegionManager {

    private final EventPortalPlugin plugin;
    private final Map<String, Region> regions = new HashMap<>();
    private final Map<UUID, Location> pos1 = new HashMap<>();
    private final Map<UUID, Location> pos2 = new HashMap<>();
    private final File regionsFile;

    public RegionManager(EventPortalPlugin plugin) {
        this.plugin = plugin;
        this.regionsFile = new File(plugin.getDataFolder(), "regions.yml");
    }

    public void setPos1(UUID playerId, Location loc) { pos1.put(playerId, loc.clone()); }
    public void setPos2(UUID playerId, Location loc) { pos2.put(playerId, loc.clone()); }
    public Location getPos1(UUID playerId) { return pos1.get(playerId); }
    public Location getPos2(UUID playerId) { return pos2.get(playerId); }
    public Region getRegion(String name) { return regions.get(name.toLowerCase()); }
    public List<Region> getAllRegions() { return new ArrayList<>(regions.values()); }

    public Region getRegionAt(Location loc) {
        for (Region region : regions.values()) {
            if (region.contains(loc)) {
                return region;
            }
        }
        return null;
    }

    public int countRegionsByOwner(UUID owner) {
        int count = 0;
        for (Region r : regions.values()) {
            if (owner.equals(r.getOwner())) count++;
        }
        return count;
    }

    public boolean claimRegion(String name, UUID owner, Location p1, Location p2) {
        String key = name.toLowerCase();
        if (regions.containsKey(key)) return false;

        Region candidate = new Region(
                name,
                p1.getWorld().getName(),
                p1.getBlockX(), p1.getBlockY(), p1.getBlockZ(),
                p2.getBlockX(), p2.getBlockY(), p2.getBlockZ(),
                owner,
                new HashSet<>()
        );

        FileConfiguration cfg = plugin.getConfig();
        if (!cfg.getBoolean("regions.allow-overlap", false)) {
            for (Region existing : regions.values()) {
                if (existing.overlaps(candidate)) return false;
            }
        }

        regions.put(key, candidate);
        saveRegions();
        return true;
    }

    public boolean deleteRegion(String name) {
        Region removed = regions.remove(name.toLowerCase());
        if (removed != null) {
            saveRegions();
            return true;
        }
        return false;
    }

    public void loadRegions() {
        regions.clear();
        if (!regionsFile.exists()) return;

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(regionsFile);
        ConfigurationSection section = yaml.getConfigurationSection("regions");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            ConfigurationSection rSec = section.getConfigurationSection(key);
            if (rSec == null) continue;

            String name = rSec.getString("name", key);
            String world = rSec.getString("world", "world");
            int x1 = rSec.getInt("min.x");
            int y1 = rSec.getInt("min.y");
            int z1 = rSec.getInt("min.z");
            int x2 = rSec.getInt("max.x");
            int y2 = rSec.getInt("max.y");
            int z2 = rSec.getInt("max.z");

            String ownerStr = rSec.getString("owner");
            UUID owner = ownerStr != null ? UUID.fromString(ownerStr) : null;

            Set<UUID> members = new HashSet<>();
            for (String m : rSec.getStringList("members")) {
                try { members.add(UUID.fromString(m)); } catch (IllegalArgumentException ignored) {}
            }

            regions.put(name.toLowerCase(), new Region(name, world, x1, y1, z1, x2, y2, z2, owner, members));
        }
    }

    public void saveRegions() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Region r : regions.values()) {
            String path = "regions." + r.getName().toLowerCase();
            yaml.set(path + ".name", r.getName());
            yaml.set(path + ".world", r.getWorldName());
            yaml.set(path + ".min.x", r.getMinX());
            yaml.set(path + ".min.y", r.getMinY());
            yaml.set(path + ".min.z", r.getMinZ());
            yaml.set(path + ".max.x", r.getMaxX());
            yaml.set(path + ".max.y", r.getMaxY());
            yaml.set(path + ".max.z", r.getMaxZ());
            yaml.set(path + ".owner", r.getOwner() != null ? r.getOwner().toString() : null);

            List<String> memberStrings = new ArrayList<>();
            for (UUID m : r.getMembers()) memberStrings.add(m.toString());
            yaml.set(path + ".members", memberStrings);
        }
        try {
            yaml.save(regionsFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Не удалось сохранить regions.yml: " + e.getMessage());
        }
    }
}
