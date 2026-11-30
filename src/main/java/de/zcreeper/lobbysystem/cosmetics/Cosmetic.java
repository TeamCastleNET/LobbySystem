package de.zcreeper.lobbysystem.cosmetics;

import de.zcreeper.lobbysystem.LobbySystem;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public interface Cosmetic {

    long DEFAULT_PRICE = 1000L;

    String getId();

    String getDisplayName();

    Material getIcon();

    String getDescription();

    CosmeticCategory getCategory();

    default String getPermission() {
        return "lobbysystem.cosmetics." + getCategory().getId() + "." + getId();
    }

    default long getPrice() {
        FileConfiguration config = LobbySystem.getInstance().getConfig();
        String path = "cosmetics.prices." + getCategory().getId() + "." + getId();

        return config.contains(path) ? config.getLong(path) : DEFAULT_PRICE;
    }

    default boolean isFree() {
        return getPrice() <= 0;
    }

    default boolean isUnlocked(Player player) {
        return isFree() || CosmeticManager.owns(player, this) || player.hasPermission(getPermission());
    }

}
