package net.silvertide.kindred.bond;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

import java.util.Optional;
import java.util.UUID;

public interface CompanionAdapter {
    boolean handles(Entity entity);

    Optional<UUID> ownerOf(Entity entity);

    default void wake(Entity entity) {}

    default boolean canWalkToOwner(Entity entity) {
        return true;
    }

    default boolean isRideable(Entity entity) {
        return false;
    }

    default void beforeRespawn(Entity entity) {}

    default boolean isStaleCopy(Entity entity) {
        return false;
    }

    default void beforeDeathSnapshot(Entity entity) {}

    default void stripItemsFromDeathSnapshot(CompoundTag deathSnapshot) {}

    default void restoreItemsFromDeathSnapshot(Entity revived, CompoundTag deathSnapshot) {}
}
