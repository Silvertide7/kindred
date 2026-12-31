package net.silvertide.kindred.compat;

import icy.betterhorses.net.BhHorseKind;
import icy.betterhorses.net.HorseTracker;
import icy.betterhorses.net.IHorseData;
import icy.betterhorses.net.entity.HorseCartEntity;
import icy.betterhorses.net.registry.BhContent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.silvertide.kindred.bond.CompanionAdapter;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class BetterHorsesCompat {
    public static final String MODID = "icys_better_horses";

    public static CompanionAdapter adapter() {
        return new BetterHorseAdapter();
    }

    private static final class BetterHorseAdapter implements CompanionAdapter {
        private static final List<String> BETTER_HORSES_ITEM_KEYS = List.of("BH_Gear", "BH_Banner", "BH_Chest");
        private static final List<String> VANILLA_TACK_KEYS = List.of("SaddleItem", "body_armor_item");

        @Override
        public boolean handles(Entity entity) {
            return BhHorseKind.managed(entity);
        }

        @Override
        public Optional<UUID> ownerOf(Entity entity) {
            return Optional.ofNullable(IHorseData.of((AbstractHorse) entity).bh_getOwner());
        }

        @Override
        public void wake(Entity entity) {
            if (!handles(entity)) return;
            IHorseData.of((AbstractHorse) entity).bh_setCommand(BhContent.COMMAND_FOLLOW.getKey());
        }

        @Override
        public void beforeRespawn(Entity entity) {
            if (handles(entity)) HorseTracker.adoptRevived((AbstractHorse) entity);
        }

        @Override
        public boolean isStaleCopy(Entity entity) {
            return handles(entity) && HorseTracker.isStale((AbstractHorse) entity);
        }

        @Override
        public void beforeDeathSnapshot(Entity entity) {
            if (handles(entity)) HorseCartEntity.strand((AbstractHorse) entity);
        }

        @Override
        public void stripItemsFromDeathSnapshot(CompoundTag deathSnapshot) {
            BETTER_HORSES_ITEM_KEYS.forEach(deathSnapshot::remove);
        }

        @Override
        public void restoreItemsFromDeathSnapshot(Entity revived, CompoundTag deathSnapshot) {
            if (!handles(revived) || IHorseData.of((AbstractHorse) revived).bh_hasAnyEquipment()) return;
            CompoundTag revivedNbt = revived.saveWithoutId(new CompoundTag());
            copyPresentKeys(BETTER_HORSES_ITEM_KEYS, deathSnapshot, revivedNbt);
            copyPresentKeys(VANILLA_TACK_KEYS, deathSnapshot, revivedNbt);
            revived.load(revivedNbt);
        }

        private static void copyPresentKeys(List<String> keys, CompoundTag from, CompoundTag to) {
            for (String key : keys) {
                if (from.contains(key)) to.put(key, from.get(key).copy());
            }
        }
    }

    private BetterHorsesCompat() {}
}
