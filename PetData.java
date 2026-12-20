package com.excerpets;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.util.*;

public class PetData {
    private final File file;
    private final FileConfiguration config;

    public PetData(ExcerPets plugin) {
        this.file = new File(plugin.getDataFolder(), "players.yml");
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            } catch (IOException ignored) {}
        }
        this.config = YamlConfiguration.loadConfiguration(file);
    }

    public boolean hasPet(UUID uuid, String petId) {
        return getOwnedPets(uuid).contains(petId.toLowerCase());
    }

    public List<String> getOwnedPets(UUID uuid) {
        return new ArrayList<>(config.getStringList(uuid.toString() + ".owned"));
    }

    public void grantPet(UUID uuid, String petId) {
        List<String> owned = getOwnedPets(uuid);
        String id = petId.toLowerCase();
        if (!owned.contains(id)) {
            owned.add(id);
            config.set(uuid.toString() + ".owned", owned);
            save();
        }
    }

    public void setEquipped(UUID uuid, String petId) {
        config.set(uuid.toString() + ".equipped", petId);
        save();
    }

    public String getEquipped(UUID uuid) {
        return config.getString(uuid.toString() + ".equipped", null);
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException ignored) {}
    }
}
