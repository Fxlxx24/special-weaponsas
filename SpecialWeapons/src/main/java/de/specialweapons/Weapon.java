package de.specialweapons;

import org.bukkit.Material;

/** All special weapons. The id is used in commands, config and as the hidden marker on the item. */
public enum Weapon {
    FROST_HORN("frost_horn", Material.GOAT_HORN, "&b&lFrost Horn"),
    STORM_BOW("storm_bow", Material.BOW, "&e&lStormcaller Bow"),
    SEISMIC_MACE("seismic_mace", Material.MACE, "&6&lSeismic Mace"),
    BLINK_BLADE("blink_blade", Material.NETHERITE_SWORD, "&5&lBlink Blade");

    private final String id;
    private final Material material;
    private final String defaultName;

    Weapon(String id, Material material, String defaultName) {
        this.id = id;
        this.material = material;
        this.defaultName = defaultName;
    }

    public String id() {
        return id;
    }

    public Material material() {
        return material;
    }

    public String defaultName() {
        return defaultName;
    }

    public static Weapon fromId(String id) {
        if (id == null) {
            return null;
        }
        for (Weapon weapon : values()) {
            if (weapon.id.equalsIgnoreCase(id)) {
                return weapon;
            }
        }
        return null;
    }
}
