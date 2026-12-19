package com.swordevolution;

import org.bukkit.Material;

public enum SwordTier {
    WOOD(0, "Wooden Sword", "§7", Material.WOODEN_SWORD),
    STONE(2, "Stone Sword", "§8", Material.STONE_SWORD),
    IRON(4, "Iron Sword", "§f", Material.IRON_SWORD),
    DIAMOND(6, "Diamond Sword", "§b", Material.DIAMOND_SWORD),
    NETHERITE(8, "Netherite Sword", "§5", Material.NETHERITE_SWORD),
    GOD(10, "God Sword", "§c", Material.NETHERITE_SWORD);

    private final int requiredKills;
    private final String displayName;
    private final String colorCode;
    private final Material material;

    SwordTier(int requiredKills, String displayName, String colorCode, Material material) {
        this.requiredKills = requiredKills;
        this.displayName = displayName;
        this.colorCode = colorCode;
        this.material = material;
    }

    public int getRequiredKills() {
        return requiredKills;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getColorCode() {
        return colorCode;
    }

    public Material getMaterial() {
        return material;
    }

    public static SwordTier fromKills(int kills) {
        SwordTier result = WOOD;
        for (SwordTier tier : values()) {
            if (kills >= tier.requiredKills) {
                result = tier;
            }
        }
        return result;
    }
}
