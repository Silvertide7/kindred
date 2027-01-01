package net.silvertide.kindred.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Phantom;
import net.silvertide.kindred.bond.CompanionAdapter;

import java.util.Optional;
import java.util.UUID;

public final class PhantomSurfingCompat implements CompanionAdapter {
    public static final String MODID = "phantomsurfing";

    private static final ResourceLocation TAMED_PHANTOM = ResourceLocation.fromNamespaceAndPath(MODID, "tamed_phantom");
    private static final String OWNER_KEY = "Owner";
    private static final String HOOK_MODE_KEY = "HookRide";

    @Override
    public boolean handles(Entity entity) {
        return entity instanceof Phantom && EntityType.getKey(entity.getType()).equals(TAMED_PHANTOM);
    }

    @Override
    public Optional<UUID> ownerOf(Entity entity) {
        CompoundTag phantomData = savedDataOf(entity);
        return phantomData.hasUUID(OWNER_KEY) ? Optional.of(phantomData.getUUID(OWNER_KEY)) : Optional.empty();
    }

    @Override
    public boolean canWalkToOwner(Entity entity) {
        return !handles(entity);
    }

    @Override
    public boolean isRideable(Entity entity) {
        return handles(entity) && !savedDataOf(entity).getBoolean(HOOK_MODE_KEY);
    }

    private static CompoundTag savedDataOf(Entity entity) {
        CompoundTag phantomData = new CompoundTag();
        ((Phantom) entity).addAdditionalSaveData(phantomData);
        return phantomData;
    }
}
