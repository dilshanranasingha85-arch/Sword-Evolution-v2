package com.swordevolution;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class SwordEvolution extends JavaPlugin {

    private DataManager dataManager;
    private SwordManager swordManager;

    @Override
    public void onEnable() {
        this.dataManager = new DataManager(this);
        this.swordManager = new SwordManager(this, dataManager);

        Bukkit.getPluginManager().registerEvents(new SwordListener(this, dataManager, swordManager), this);
        swordManager.startRgbAnimationTask();

        for (Player player : Bukkit.getOnlinePlayers()) {
            swordManager.ensureSwordAndEffects(player);
        }

        getLogger().info("SwordEvolution v2 enabled!");
    }

    @Override
    public void onDisable() {
        if (dataManager != null) {
            dataManager.save();
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("swordkills")) {
            return false;
        }
        if (args.length < 1) {
            sender.sendMessage("§cUsage: /swordkills <player> [amount]");
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            sender.sendMessage("§cPlayer not found online.");
            return true;
        }

        if (args.length == 1) {
            int kills = dataManager.getKills(target.getUniqueId());
            SwordTier tier = SwordTier.fromKills(kills);
            sender.sendMessage("§e" + target.getName() + " §7has §e" + kills + " §7kills (" + tier.getColorCode() + tier.getDisplayName() + "§7).");
            return true;
        }

        if (!sender.hasPermission("swordevolution.admin") && !sender.isOp()) {
            sender.sendMessage("§cNo permission.");
            return true;
        }

        try {
            int amount = Integer.parseInt(args[1]);
            dataManager.setKills(target.getUniqueId(), amount);
            swordManager.ensureSwordAndEffects(target);
            sender.sendMessage("§aSet " + target.getName() + "'s kills to " + amount + ".");
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid number.");
        }
        return true;
    }
}
