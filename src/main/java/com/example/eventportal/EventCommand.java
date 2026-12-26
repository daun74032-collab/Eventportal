package com.example.eventportal;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class EventCommand implements CommandExecutor, TabCompleter {

    private final EventPortalPlugin plugin;

    public EventCommand(EventPortalPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean isAdmin(CommandSender sender) {
        return !(sender instanceof Player) || sender.isOp() || sender.hasPermission("eventportal.admin");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player) {
                plugin.sendToEvent((Player) sender, false);
            } else {
                sender.sendMessage("§cИз консоли укажите ник: /event <игрок> или /event startall");
            }
            return true;
        }

        String sub = args[0].toLowerCase();
        if ("reload".equals(sub)) {
            if (!isAdmin(sender)) {
                sender.sendMessage("§cИгрокам доступна только команда /event.");
                return true;
            }
            plugin.reloadConfig();
            plugin.getRegionManager().loadRegions();
            sender.sendMessage("§aКонфиг и регионы EventPortal перезагружены.");
        } else if ("setspawn".equals(sub)) {
            if (!isAdmin(sender)) {
                sender.sendMessage("§cИгрокам доступна только команда /event.");
                return true;
            }
            if (!(sender instanceof Player)) {
                sender.sendMessage("§cКоманда доступна только игроку.");
                return true;
            }
            plugin.setEventSpawnFromPlayer((Player) sender);
        } else if ("setreturn".equals(sub)) {
            if (!isAdmin(sender)) {
                sender.sendMessage("§cИгрокам доступна только команда /event.");
                return true;
            }
            if (!(sender instanceof Player)) {
                sender.sendMessage("§cКоманда доступна только игроку.");
                return true;
            }
            plugin.setReturnSpawnFromPlayer((Player) sender);
        } else if ("bindworld".equals(sub)) {
            if (!isAdmin(sender)) {
                sender.sendMessage("§cИгрокам доступна только команда /event.");
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage("§cИспользование: /event bindworld <имя_мира>");
                return true;
            }
            plugin.bindWorld(args[1]);
            sender.sendMessage("§aМир ивента привязан: §f" + args[1]);
        } else if ("startall".equals(sub)) {
            if (!isAdmin(sender)) {
                sender.sendMessage("§cИгрокам доступна только команда /event.");
                return true;
            }
            for (Player p : Bukkit.getOnlinePlayers()) {
                plugin.sendToEvent(p, true);
            }
            sender.sendMessage("§aВсе игроки онлайн отправлены на ивент.");
        } else if ("leave".equals(sub)) {
            if (args.length >= 2 && !isAdmin(sender)) {
                sender.sendMessage("§cИгрокам доступна только команда /event.");
                return true;
            }
            Player target = resolveTarget(sender, args);
            if (target == null) return true;
            plugin.returnFromEvent(target);
        } else if ("join".equals(sub)) {
            if (args.length >= 2 && !isAdmin(sender)) {
                sender.sendMessage("§cИгрокам доступна только команда /event.");
                return true;
            }
            Player target = resolveTarget(sender, args);
            if (target == null) return true;
            plugin.sendToEvent(target, isAdmin(sender));
        } else {
            if (!isAdmin(sender)) {
                sender.sendMessage("§cИгрокам доступна только команда /event.");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage("§cИгрок '" + args[0] + "' не найден.");
                return true;
            }
            plugin.sendToEvent(target, true);
        }
        return true;
    }

    private Player resolveTarget(CommandSender sender, String[] args) {
        if (args.length >= 2) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage("§cИгрок не найден.");
            }
            return target;
        }
        if (sender instanceof Player) {
            return (Player) sender;
        }
        sender.sendMessage("§cИз консоли укажите ник: /event " + args[0] + " <игрок>");
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!isAdmin(sender)) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            return Arrays.asList("leave", "startall", "reload", "join", "setspawn", "setreturn", "bindworld");
        }
        if (args.length == 2 && ("join".equalsIgnoreCase(args[0]) || "leave".equalsIgnoreCase(args[0]))) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                names.add(p.getName());
            }
            return names;
        }
        return Collections.emptyList();
    }
}
