package net.silvertide.kindred.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.silvertide.kindred.attachment.Bond;

import java.util.Optional;
import java.util.UUID;

public record BondView(
        UUID bondId,
        UUID entityUUID,
        ResourceLocation entityType,
        Optional<String> displayName,
        ResourceLocation lastSeenDim,
        Vec3 lastSeenPos,
        boolean isActive,
        boolean loaded,
        long cooldownRemainingMs,
        long revivalRemainingMs,
        boolean autoMount,
        CompoundTag nbtSnapshot
) {
    public static final StreamCodec<ByteBuf, Vec3> VEC3_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x,
            ByteBufCodecs.DOUBLE, Vec3::y,
            ByteBufCodecs.DOUBLE, Vec3::z,
            Vec3::new
    );

    public static final StreamCodec<ByteBuf, BondView> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public BondView decode(ByteBuf buf) {
            UUID bondId = UUIDUtil.STREAM_CODEC.decode(buf);
            UUID entityUUID = UUIDUtil.STREAM_CODEC.decode(buf);
            ResourceLocation entityType = ResourceLocation.STREAM_CODEC.decode(buf);
            Optional<String> displayName = ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).decode(buf);
            ResourceLocation lastSeenDim = ResourceLocation.STREAM_CODEC.decode(buf);
            Vec3 lastSeenPos = VEC3_STREAM_CODEC.decode(buf);
            boolean isActive = ByteBufCodecs.BOOL.decode(buf);
            boolean loaded = ByteBufCodecs.BOOL.decode(buf);
            long cooldownRemainingMs = ByteBufCodecs.VAR_LONG.decode(buf);
            long revivalRemainingMs = ByteBufCodecs.VAR_LONG.decode(buf);
            boolean autoMount = ByteBufCodecs.BOOL.decode(buf);
            CompoundTag nbtSnapshot = ByteBufCodecs.TRUSTED_COMPOUND_TAG.decode(buf);
            return new BondView(bondId, entityUUID, entityType, displayName, lastSeenDim, lastSeenPos, isActive, loaded, cooldownRemainingMs, revivalRemainingMs, autoMount, nbtSnapshot);
        }

        @Override
        public void encode(ByteBuf buf, BondView v) {
            UUIDUtil.STREAM_CODEC.encode(buf, v.bondId());
            UUIDUtil.STREAM_CODEC.encode(buf, v.entityUUID());
            ResourceLocation.STREAM_CODEC.encode(buf, v.entityType());
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).encode(buf, v.displayName());
            ResourceLocation.STREAM_CODEC.encode(buf, v.lastSeenDim());
            VEC3_STREAM_CODEC.encode(buf, v.lastSeenPos());
            ByteBufCodecs.BOOL.encode(buf, v.isActive());
            ByteBufCodecs.BOOL.encode(buf, v.loaded());
            ByteBufCodecs.VAR_LONG.encode(buf, v.cooldownRemainingMs());
            ByteBufCodecs.VAR_LONG.encode(buf, v.revivalRemainingMs());
            ByteBufCodecs.BOOL.encode(buf, v.autoMount());
            ByteBufCodecs.TRUSTED_COMPOUND_TAG.encode(buf, v.nbtSnapshot());
        }
    };

    private static final UUID NO_UUID = new UUID(0L, 0L);

    /**
     * Build a view using a specific NBT snapshot — caller passes the live entity's
     * current NBT when the pet is loaded, so changes made while the pet is in-world
     * (saddling, putting on armor, breeding, etc.) show up in the preview without
     * waiting for the entity to leave its chunk.
     */
    public static BondView from(Bond bond, ResourceLocation entityType, boolean isActive, boolean loaded, long cooldownRemainingMs, long revivalRemainingMs, CompoundTag nbtSnapshot) {
        UUID entityUUID = nbtSnapshot.hasUUID("UUID")
                ? nbtSnapshot.getUUID("UUID")
                : NO_UUID;
        return new BondView(
                bond.bondId(),
                entityUUID,
                entityType,
                bond.displayName(),
                bond.lastSeenDim().location(),
                bond.lastSeenPos(),
                isActive,
                loaded,
                cooldownRemainingMs,
                revivalRemainingMs,
                bond.autoMount(),
                nbtSnapshot
        );
    }
}
