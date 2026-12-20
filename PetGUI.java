package com.excerpets;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.Collections;

public class PetGUI implements Listener {
    private final ExcerPets plugin;

    public PetGUI(ExcerPets plugin) {
        this.plugin = plugin;
    }

    private String getTitle() {
        return ChatColor.translateAlternateColorCodes('&',
                plugin.getConfig().getString("gui.title", "&8&lPets Menu"));
    }

    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, getTitle());

        // Background filler glass
        ItemStack filler = makeItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 27; i++) inv.setItem(i, filler);

        // Slot 4: Equip slot (shows active pet head)
        String equipped = plugin.getPetData().getEquipped(player.getUniqueId());
        if (equipped != null && plugin.getPetData().hasPet(player.getUniqueId(), equipped)) {
            inv.setItem(4, plugin.getPetManager().createPetHead(equipped));
        } else {
            inv.setItem(4, makeItem(Material.LIGHT_GRAY_STAINED_GLASS_PANE, ChatColor.GRAY + "No Pet Equipped"));
        }

        // Pet slots (locked until obtained via /pet give and placed)
        ConfigurationSection pets = plugin.getConfig().getConfigurationSection("pets");
        if (pets != null) {
            for (String petId : pets.getKeys(false)) {
                int slot = pets.getInt(petId + ".slot", -1);
                if (slot < 0 || slot >= 27) continue;

                if (plugin.getPetData().hasPet(player.getUniqueId(), petId)) {
                    inv.setItem(slot, plugin.getPetManager().createPetHead(petId));
                } else {
                    ItemStack locked = makeItem(Material.RED_STAINED_GLASS_PANE,
                            ChatColor.RED + "Locked: " + petId.toUpperCase());
                    ItemMeta meta = locked.getItemMeta();
                    if (meta != null) {
                        meta.setLore(Collections.singletonList(ChatColor.GRAY + "Obtain via OP command only."));
                        locked.setItemMeta(meta);
                    }
                    inv.setItem(slot, locked);
                }
            }
        }

        // Slot 22: Dismiss button
        inv.setItem(22, makeItem(Material.BARRIER, ChatColor.RED + "Dismiss Pet"));
        player.openInventory(inv);
    }

    // When a player places a pet head given by /pet give, bind it permanently into /pet
    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        ItemStack item = e.getItemInHand();
        String petId = plugin.getPetManager().getPetIdFromItem(item);
        if (petId == null) return;

        e.setCancelled(true); // Never place the block in the world
        Player player = e.getPlayer();

        if (!plugin.getConfig().contains("pets." + petId)) {
            player.sendMessage(ChatColor.RED + "Unknown pet.");
            return;
        }

        if (plugin.getPetData().hasPet(player.getUniqueId(), petId)) {
            player.sendMessage(ChatColor.YELLOW + "You already have " + petId + " in your /pet menu!");
            return;
        }

        // Consume 1 pet item and permanently lock it into /pet
        item.setAmount(item.getAmount() - 1);
        plugin.getPetData().grantPet(player.getUniqueId(), petId);
        plugin.getPetManager().summonPet(player, petId);
        player.sendMessage(ChatColor.GREEN + "Your " + petId + " pet is now permanently in /pet and cannot be removed!");
    }

    // Prevent taking ANY item out of the /pet GUI
    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        if (!e.getView().getTitle().equals(getTitle())) return;

        e.setCancelled(true); // Completely locked — cannot take items out or shift-click them

        int slot = e.getRawSlot();
        if (slot < 0 || slot >= 27) return;

        if (slot == 22) {
            plugin.getPetManager().dismissPet(player);
            player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    plugin.getConfig().getString("messages.dismissed", "&7Your pet was dismissed.")));
            open(player);
            return;
        }

        ConfigurationSection pets = plugin.getConfig().getConfigurationSection("pets");
        if (pets != null) {
            for (String petId : pets.getKeys(false)) {
                if (slot == pets.getInt(petId + ".slot", -1)) {
                    if (plugin.getPetData().hasPet(player.getUniqueId(), petId)) {
                        plugin.getPetManager().summonPet(player, petId);
                        String petName = plugin.getConfig().getString("pets." + petId + ".name", petId);
                        String msg = plugin.getConfig().getString("messages.summoned", "&aYour &f%pet% &ais now following you!")
                                .replace("%pet%", petName);
                        player.sendMessage(ChatColor.translateAlternateColorCodes('&', msg));
                        open(player);
                    } else {
                        player.sendMessage(ChatColor.RED + "You don't own this pet! Only OPs can give it.");
                    }
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTitle().equals(getTitle())) {
            e.setCancelled(true);
        }
    }

    private ItemStack makeItem(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            item.setItemMeta(meta);
        }
        return item;
    }
}
