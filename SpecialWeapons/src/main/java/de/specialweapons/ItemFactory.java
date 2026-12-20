package de.specialweapons;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** Builds the weapon items and recognizes them again (via a hidden marker inside the item). */
public final class ItemFactory {

    private final SpecialWeaponsPlugin plugin;
    private final NamespacedKey weaponKey;
    private final NamespacedKey stormArrowKey;

    public ItemFactory(SpecialWeaponsPlugin plugin) {
        this.plugin = plugin;
        this.weaponKey = new NamespacedKey(plugin, "weapon");
        this.stormArrowKey = new NamespacedKey(plugin, "storm_arrow");
    }

    public ItemStack create(Weapon weapon) {
        String path = "weapons." + weapon.id();
        String name = plugin.getConfig().getString(path + ".name", weapon.defaultName());
        List<String> loreLines = plugin.getConfig().getStringList(path + ".lore");

        ItemStack stack = new ItemStack(weapon.material(), 1);
        ItemMeta meta = stack.getItemMeta();

        meta.displayName(noItalic(plugin.component(name)));

        List<Component> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(noItalic(plugin.component(line)));
        }
        meta.lore(lore);

        meta.setUnbreakable(true);
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(weaponKey, PersistentDataType.STRING, weapon.id());

        stack.setItemMeta(meta);
        return stack;
    }

    /** Returns the weapon this item is, or null if it is not a special weapon. */
    public Weapon weaponOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return null;
        }
        String id = stack.getItemMeta().getPersistentDataContainer().get(weaponKey, PersistentDataType.STRING);
        return Weapon.fromId(id);
    }

    public void markStormArrow(Entity projectile) {
        projectile.getPersistentDataContainer().set(stormArrowKey, PersistentDataType.BYTE, (byte) 1);
    }

    public boolean isStormArrow(Entity projectile) {
        PersistentDataContainer container = projectile.getPersistentDataContainer();
        return container.has(stormArrowKey, PersistentDataType.BYTE);
    }

    public void unmarkStormArrow(Entity projectile) {
        projectile.getPersistentDataContainer().remove(stormArrowKey);
    }

    private Component noItalic(Component component) {
        return component.decoration(TextDecoration.ITALIC, false);
    }
}
