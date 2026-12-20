package de.specialweapons;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class SpecialWeaponsPlugin extends JavaPlugin {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private ItemFactory items;
    private Cooldowns cooldowns;
    private FreezeManager freeze;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        items = new ItemFactory(this);
        cooldowns = new Cooldowns();
        freeze = new FreezeManager(this);
        freeze.start();

        getServer().getPluginManager().registerEvents(new WeaponListener(this), this);

        PluginCommand command = getCommand("specialweapons");
        if (command != null) {
            WeaponCommand handler = new WeaponCommand(this);
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }
    }

    @Override
    public void onDisable() {
        if (freeze != null) {
            freeze.stop();
        }
    }

    public void reload() {
        reloadConfig();
    }

    public ItemFactory items() {
        return items;
    }

    public Cooldowns cooldowns() {
        return cooldowns;
    }

    public FreezeManager freeze() {
        return freeze;
    }

    public Component component(String legacyText) {
        return LEGACY.deserialize(legacyText);
    }

    /** Short message above the hotbar. Replacements come in pairs: "%key%", "value". */
    public void bar(Player player, String key, String... replacements) {
        String text = getConfig().getString("messages." + key, key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace(replacements[i], replacements[i + 1]);
        }
        player.sendActionBar(component(text));
    }

    /** Chat message for commands. Replacements come in pairs: "%key%", "value". */
    public void send(CommandSender to, String key, String... replacements) {
        String text = getConfig().getString("messages." + key, "&cMissing message: " + key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace(replacements[i], replacements[i + 1]);
        }
        String prefix = getConfig().getString("messages.prefix", "");
        for (String line : text.split("\n")) {
            to.sendMessage(component(prefix + line));
        }
    }
}
