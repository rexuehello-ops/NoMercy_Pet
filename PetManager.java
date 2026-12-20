package com.excerpets;

import org.bukkit.*;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import java.util.*;

public class PetManager {
    private final ExcerPets plugin;
    private final NamespacedKey petKey;
    private final Map<UUID, ItemDisplay> activePets = new HashMap<>();

    public PetManager(ExcerPets plugin) {
        this.plugin = plugin;
        this.petKey = new NamespacedKey(plugin, "pet_id");
    }

    public NamespacedKey getPetKey() {
        return petKey;
    }

    // Spawns ONLY a floating ItemDisplay head — NO ArmorStand, NO body, NO armor
    public void summonPet(Player player, String petId) {
        dismissPet(player);

        Location loc = player.getLocation().clone()
                .add(player.getLocation().getDirection().multiply(-1))
                .add(0, 1.5, 0);

        ItemDisplay display = player.getWorld().spawn(loc, ItemDisplay.class, d -> {
            d.setItemStack(createPetHead(petId));
            d.setBillboard(Display.Billboard.CENTER);
            d.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new AxisAngle4f(0f, 0f, 1f, 0f),
                    new Vector3f(0.8f, 0.8f, 0.8f),
                    new AxisAngle4f(0f, 0f, 1f, 0f)
            ));
        });

        activePets.put(player.getUniqueId(), display);
        plugin.getPetData().setEquipped(player.getUniqueId(), petId);
    }

    public void dismissPet(Player player) {
        ItemDisplay old = activePets.remove(player.getUniqueId());
        if (old != null && !old.isDead()) {
            old.remove();
        }
        plugin.getPetData().setEquipped(player.getUniqueId(), null);
    }

    // Creates the tagged pet head item given by /pet give
    @SuppressWarnings("deprecation")
    public ItemStack createPetTokenItem(String petId) {
        ItemStack head = createPetHead(petId);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(petKey, PersistentDataType.STRING, petId.toLowerCase());
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.YELLOW + "Place or right-click to bind to /pet!");
            lore.add(ChatColor.RED + "Once bound, it stays in /pet forever.");
            meta.setLore(lore);
            head.setItemMeta(meta);
        }
        return head;
    }

    @SuppressWarnings("deprecation")
    public ItemStack createPetHead(String petId) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta != null) {
            String skinName = plugin.getConfig().getString("pets." + petId + ".skin-name", "Steve");
            meta.setOwner(skinName);
            String displayName = plugin.getConfig().getString("pets." + petId + ".name", petId);
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', displayName));
            List<String> configLore = plugin.getConfig().getStringList("pets." + petId + ".lore");
            if (!configLore.isEmpty()) {
                List<String> lore = new ArrayList<>();
                for (String line : configLore) {
                    lore.add(ChatColor.translateAlternateColorCodes('&', line));
                }
                meta.setLore(lore);
            }
            head.setItemMeta(meta);
        }
        return head;
    }

    public String getPetIdFromItem(ItemStack item) {
        if (item == null || item.getType() != Material.PLAYER_HEAD || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(petKey, PersistentDataType.STRING);
    }

    public Map<UUID, ItemDisplay> getActivePets() {
        return activePets;
    }
}
