package com.swordevolution;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SwordManager {

    private static final String[] RGB_COLORS = {
            "§c", "§6", "§e", "§a", "§b", "§9", "§d"
    };

    private final SwordEvolution plugin;
    private final DataManager dataManager;
    private final NamespacedKey swordKey;
    private final Map<UUID, Long> lightningCooldowns = new HashMap<>();
    private int rgbTick = 0;

    public SwordManager(SwordEvolution plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.swordKey = new NamespacedKey(plugin, "evolution_sword");
    }

    public boolean isEvolutionSword(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta.getPersistentDataContainer().has(swordKey, PersistentDataType.BYTE);
    }

    public ItemStack createSwordForTier(SwordTier tier, int kills, boolean rgbGod) {
        ItemStack item = new ItemStack(tier.getMaterial());
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String prefix = (tier == SwordTier.GOD && rgbGod)
                    ? RGB_COLORS[rgbTick % RGB_COLORS.length]
                    : tier.getColorCode();

            meta.setDisplayName(prefix + "§l" + tier.getDisplayName());
            List<String> lore = new ArrayList<>();
            lore.add("§7Kills: §e" + kills);
            lore.add("§7Tier: " + tier.getColorCode() + tier.name());
            if (tier == SwordTier.GOD) {
                lore.add("§6Right-click: §eLightning Strike");
                lore.add("§cWarning: §7God Sword kill = 1h Ban");
            }
            lore.add("§8Soulbound Evolution Sword");
            meta.setLore(lore);
            meta.setUnbreakable(true);
            meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);
            meta.getPersistentDataContainer().set(swordKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public void syncPlayerSword(Player player) {
        int kills = dataManager.getKills(player.getUniqueId());
        SwordTier tier = SwordTier.fromKills(kills);
        ItemStack updated = createSwordForTier(tier, kills, false);

        boolean replaced = false;
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            ItemStack slot = player.getInventory().getItem(i);
            if (isEvolutionSword(slot)) {
                if (!replaced) {
                    player.getInventory().setItem(i, updated);
                    replaced = true;
                } else {
                    player.getInventory().setItem(i, null);
                }
            }
        }

        if (!replaced) {
            if (player.getInventory().firstEmpty() != -1) {
                player.getInventory().addItem(updated);
            } else {
                player.getInventory().setItem(0, updated);
            }
        }
    }

    public void applyPermanentEffects(Player player) {
        int kills = dataManager.getKills(player.getUniqueId());
        SwordTier tier = SwordTier.fromKills(kills);

        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.HASTE);
        player.removePotionEffect(PotionEffectType.STRENGTH);
        player.removePotionEffect(PotionEffectType.RESISTANCE);
        player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);

        if (tier.ordinal() >= SwordTier.STONE.ordinal()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0, true, false, false));
        }
        if (tier.ordinal() >= SwordTier.IRON.ordinal()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, Integer.MAX_VALUE, 0, true, false, false));
        }
        if (tier.ordinal() >= SwordTier.DIAMOND.ordinal()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 0, true, false, false));
        }
        if (tier.ordinal() >= SwordTier.NETHERITE.ordinal()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 0, true, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, true, false, false));
        }
        if (tier == SwordTier.GOD) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 1, true, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1, true, false, false));
        }
    }

    public void ensureSwordAndEffects(Player player) {
        syncPlayerSword(player);
        applyPermanentEffects(player);
    }

    public boolean canUseLightning(Player player) {
        long now = System.currentTimeMillis();
        long last = lightningCooldowns.getOrDefault(player.getUniqueId(), 0L);
        return (now - last) >= 8000L;
    }

    public long getRemainingLightningSeconds(Player player) {
        long now = System.currentTimeMillis();
        long last = lightningCooldowns.getOrDefault(player.getUniqueId(), 0L);
        long rem = 8000L - (now - last);
        return Math.max(1L, (rem + 999L) / 1000L);
    }

    public void markLightningUsed(Player player) {
        lightningCooldowns.put(player.getUniqueId(), System.currentTimeMillis());
    }

    public void startRgbAnimationTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            rgbTick++;
            for (Player player : Bukkit.getOnlinePlayers()) {
                int kills = dataManager.getKills(player.getUniqueId());
                if (SwordTier.fromKills(kills) != SwordTier.GOD) {
                    continue;
                }
                String color = RGB_COLORS[rgbTick % RGB_COLORS.length];
                for (int i = 0; i < player.getInventory().getSize(); i++) {
                    ItemStack slot = player.getInventory().getItem(i);
                    if (isEvolutionSword(slot) && slot.getType() != Material.AIR) {
                        ItemMeta meta = slot.getItemMeta();
                        if (meta != null) {
                            meta.setDisplayName(color + "§lGod Sword");
                            slot.setItemMeta(meta);
                        }
                    }
                }
            }
        }, 2L, 2L);
    }
}
