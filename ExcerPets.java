package com.excerpets;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.Map;
import java.util.UUID;

public class ExcerPets extends JavaPlugin implements CommandExecutor {
    private PetData petData;
    private PetManager petManager;
    private PetGUI petGUI;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.petData = new PetData(this);
        this.petManager = new PetManager(this);
        this.petGUI = new PetGUI(this);

        getServer().getPluginManager().registerEvents(petGUI, this);
        if (getCommand("pet") != null) {
            getCommand("pet").setExecutor(this);
        }

        // Keep floating heads following their owners
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Map.Entry<UUID, ItemDisplay> entry : petManager.getActivePets().entrySet()) {
                Player p = Bukkit.getPlayer(entry.getKey());
                ItemDisplay display = entry.getValue();
                if (p == null || !p.isOnline() || display.isDead()) continue;
                Location target = p.getLocation().clone()
                        .add(p.getLocation().getDirection().multiply(-1))
                        .add(0, 1.5, 0);
                display.teleport(target);
            }
        }, 0L, 2L);
    }

    @Override
    public void onDisable() {
        petManager.getActivePets().values().forEach(ItemDisplay::remove);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("gui")) {
            if (sender instanceof Player p) {
                petGUI.open(p);
            } else {
                sender.sendMessage("Only players can open the /pet menu.");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("give") && args.length == 3) {
            if (!sender.isOp()) {
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
                        getConfig().getString("messages.no-permission", "&cOnly OPs can use this command.")));
                return true;
            }
            Player target = Bukkit.getPlayer(args[1]);
            String petId = args[2].toLowerCase();
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found.");
                return true;
            }
            if (!getConfig().contains("pets." + petId)) {
                sender.sendMessage(ChatColor.RED + "Unknown pet: " + petId);
                return true;
            }

            // Give the player the pet head item; when they place it, it binds permanently to /pet
            target.getInventory().addItem(petManager.createPetTokenItem(petId));
            sender.sendMessage(ChatColor.GREEN + "Gave " + petId + " pet item to " + target.getName() + "!");
            target.sendMessage(ChatColor.GREEN + "You received a " + petId + " pet! Place it to lock it into /pet.");
            return true;
        }

        return true;
    }

    public PetData getPetData() { return petData; }
    public PetManager getPetManager() { return petManager; }
}
