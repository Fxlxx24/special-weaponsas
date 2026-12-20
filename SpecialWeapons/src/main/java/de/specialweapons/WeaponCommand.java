package de.specialweapons;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class WeaponCommand implements TabExecutor {

    private final SpecialWeaponsPlugin plugin;

    public WeaponCommand(SpecialWeaponsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("specialweapons.admin")) {
            plugin.send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            plugin.send(sender, "usage");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "list" -> list(sender);
            case "give" -> give(sender, args);
            case "reload" -> {
                plugin.reload();
                plugin.send(sender, "reloaded");
            }
            default -> plugin.send(sender, "usage");
        }
        return true;
    }

    private void list(CommandSender sender) {
        plugin.send(sender, "list-header");
        for (Weapon weapon : Weapon.values()) {
            sender.sendMessage(plugin.component("&8- &e" + weapon.id()));
        }
    }

    private void give(CommandSender sender, String[] args) {
        if (args.length < 3) {
            plugin.send(sender, "usage");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            plugin.send(sender, "player-not-found");
            return;
        }
        Weapon weapon = Weapon.fromId(args[2]);
        if (weapon == null) {
            plugin.send(sender, "unknown-weapon");
            return;
        }
        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Integer.parseInt(args[3]);
            } catch (NumberFormatException e) {
                plugin.send(sender, "invalid-amount");
                return;
            }
            if (amount < 1 || amount > 16) {
                plugin.send(sender, "invalid-amount");
                return;
            }
        }

        // Weapons do not stack, so every copy is its own item.
        for (int i = 0; i < amount; i++) {
            Map<Integer, ItemStack> leftover = target.getInventory().addItem(plugin.items().create(weapon));
            for (ItemStack stack : leftover.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), stack);
            }
        }

        plugin.send(sender, "given",
                "%amount%", String.valueOf(amount),
                "%weapon%", weapon.id(),
                "%player%", target.getName());
        if (!sender.equals(target)) {
            plugin.send(target, "received",
                    "%amount%", String.valueOf(amount),
                    "%weapon%", weapon.id());
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<>();
        if (!sender.hasPermission("specialweapons.admin")) {
            return result;
        }
        if (args.length == 1) {
            StringUtil.copyPartialMatches(args[0], List.of("give", "list", "reload"), result);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            List<String> names = new ArrayList<>();
            for (Player online : Bukkit.getOnlinePlayers()) {
                names.add(online.getName());
            }
            StringUtil.copyPartialMatches(args[1], names, result);
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            List<String> ids = new ArrayList<>();
            for (Weapon weapon : Weapon.values()) {
                ids.add(weapon.id());
            }
            StringUtil.copyPartialMatches(args[2], ids, result);
        }
        return result;
    }
}
