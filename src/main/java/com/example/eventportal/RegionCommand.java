package com.example.eventportal;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class RegionCommand implements CommandExecutor, TabCompleter {

    private final EventPortalPlugin plugin;
    private final RegionManager manager;

    public RegionCommand(EventPortalPlugin plugin, RegionManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cКоманда доступна только игрокам.");
            return true;
        }
        Player player = (Player) sender;
        if (!player.isOp()) {
            player.sendMessage("§cДля использования приватов нужна опка (OP).");
            return true;
        }

        if (args.length == 0) {
            player.sendMessage("§eПриват деревянным топором: ЛКМ — точка 1, ПКМ — точка 2.");
            player.sendMessage("§eКоманды: /rg claim <имя>, /rg delete <имя>, /rg info, /rg list, /rg addmember <имя> <ник>, /rg removemember <имя> <ник>");
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "claim": {
                if (args.length < 2) {
                    player.sendMessage("§cИспользование: /rg claim <имя>");
                    return true;
                }
                String name = args[1];
                if (manager.getRegion(name) != null) {
                    player.sendMessage("§cРегион с таким именем уже существует.");
                    return true;
                }
                Location p1 = manager.getPos1(player.getUniqueId());
                Location p2 = manager.getPos2(player.getUniqueId());
                if (p1 == null || p2 == null) {
                    player.sendMessage("§cСначала выделите обе точки деревянным топором (ЛКМ и ПКМ).");
                    return true;
                }
                if (p1.getWorld() == null || p2.getWorld() == null || !p1.getWorld().equals(p2.getWorld())) {
                    player.sendMessage("§cТочки должны быть в одном мире.");
                    return true;
                }

                Region temp = new Region(name, p1.getWorld().getName(),
                        p1.getBlockX(), p1.getBlockY(), p1.getBlockZ(),
                        p2.getBlockX(), p2.getBlockY(), p2.getBlockZ(),
                        player.getUniqueId(), null);

                if (!manager.claimRegion(name, player.getUniqueId(), p1, p2)) {
                    player.sendMessage("§cНе удалось создать регион (возможно, он пересекается с чужим приватом).");
                    return true;
                }
                player.sendMessage("§aРегион §f" + name + " §aзапривачен! Объём: §f" + temp.getVolume() + " §aблоков.");
                return true;
            }
            case "delete": {
                if (args.length < 2) {
                    player.sendMessage("§cИспользование: /rg delete <имя>");
                    return true;
                }
                Region r = manager.getRegion(args[1]);
                if (r == null) {
                    player.sendMessage("§cРегион не найден.");
                    return true;
                }
                manager.deleteRegion(args[1]);
                player.sendMessage("§eРегион §f" + args[1] + " §eудалён.");
                return true;
            }
            case "info": {
                Region r = args.length >= 2 ? manager.getRegion(args[1]) : manager.getRegionAt(player.getLocation());
                if (r == null) {
                    player.sendMessage("§eЗдесь нет заприваченного региона.");
                    return true;
                }
                OfflinePlayer owner = Bukkit.getOfflinePlayer(r.getOwner());
                player.sendMessage("§aРегион: §f" + r.getName() + " §7(" + r.getWorldName() + ")");
                player.sendMessage("§7Владелец: §f" + (owner.getName() != null ? owner.getName() : r.getOwner()));
                player.sendMessage("§7Границы: §f" + r.getMinX() + "," + r.getMinY() + "," + r.getMinZ()
                        + " -> " + r.getMaxX() + "," + r.getMaxY() + "," + r.getMaxZ());
                return true;
            }
            case "list": {
                List<String> names = new ArrayList<>();
                for (Region r : manager.getAllRegions()) {
                    names.add(r.getName());
                }
                player.sendMessage("§aРегионы: §f" + (names.isEmpty() ? "нет" : String.join(", ", names)));
                return true;
            }
            case "addmember": {
                if (args.length < 3) {
                    player.sendMessage("§cИспользование: /rg addmember <регион> <ник>");
                    return true;
                }
                Region r = manager.getRegion(args[1]);
                if (r == null) {
                    player.sendMessage("§cРегион не найден.");
                    return true;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
                r.getMembers().add(target.getUniqueId());
                manager.saveRegions();
                player.sendMessage("§aИгрок §f" + args[2] + " §aдобавлен в регион §f" + r.getName() + "§a.");
                return true;
            }
            case "removemember": {
                if (args.length < 3) {
                    player.sendMessage("§cИспользование: /rg removemember <регион> <ник>");
                    return true;
                }
                Region r = manager.getRegion(args[1]);
                if (r == null) {
                    player.sendMessage("§cРегион не найден.");
                    return true;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
                r.getMembers().remove(target.getUniqueId());
                manager.saveRegions();
                player.sendMessage("§eИгрок §f" + args[2] + " §eудалён из региона §f" + r.getName() + "§e.");
                return true;
            }
            default:
                player.sendMessage("§cНеизвестная подкоманда: " + args[0]);
                return true;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (sender instanceof Player && !sender.isOp()) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            return Arrays.asList("claim", "delete", "info", "list", "addmember", "removemember");
        }
        if (args.length == 2 && !args[0].equalsIgnoreCase("list")) {
            List<String> names = new ArrayList<>();
            for (Region r : manager.getAllRegions()) {
                names.add(r.getName());
            }
            return names;
        }
        if (args.length == 3 && (args[0].equalsIgnoreCase("addmember") || args[0].equalsIgnoreCase("removemember"))) {
            List<String> players = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                players.add(p.getName());
            }
            return players;
        }
        return Collections.emptyList();
    }
}
