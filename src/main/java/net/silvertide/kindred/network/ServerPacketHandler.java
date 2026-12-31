package net.silvertide.kindred.network;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.silvertide.kindred.attachment.Bond;
import net.silvertide.kindred.attachment.BondRoster;
import net.silvertide.kindred.bond.HoldManager;
import net.silvertide.kindred.bond.bond_results.ClaimResult;
import net.silvertide.kindred.config.Config;
import net.silvertide.kindred.bond.BondEntityIndex;
import net.silvertide.kindred.network.packet.C2SCancelHold;
import net.silvertide.kindred.network.packet.C2SCheckBindCandidate;
import net.silvertide.kindred.network.packet.C2SClaimEntity;
import net.silvertide.kindred.network.packet.C2SOpenRoster;
import net.silvertide.kindred.network.packet.C2SRenameBond;
import net.silvertide.kindred.network.packet.C2SReorderBond;
import net.silvertide.kindred.network.packet.C2SRequestHold;
import net.silvertide.kindred.network.packet.C2SSetActivePet;
import net.silvertide.kindred.network.packet.C2SSetAutoMount;
import net.silvertide.kindred.network.packet.S2CBindCandidateResult;
import net.silvertide.kindred.network.packet.S2CRosterSync;
import net.silvertide.kindred.registry.ModAttachments;
import net.silvertide.kindred.bond.BondService;
import net.silvertide.kindred.bond.GlobalSummonCooldownTracker;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ServerPacketHandler {

    // Server-side guard against spoofed claim packets
    private static final double MAX_CLAIM_DISTANCE_SQ = 12.0D * 12.0D;

    public static void onOpenRoster(C2SOpenRoster payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (isRosterPacketRateLimited(player, payload)) return;
            sendRosterSync(player);
        });
    }

    public static void onRequestHold(C2SRequestHold payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            HoldManager.get().requestStart(player, payload.action(), payload.bondId().orElse(null));
        });
    }

    public static void onCancelHold(C2SCancelHold payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            HoldManager.get().cancel(player);
        });
    }

    public static void onCheckBindCandidate(C2SCheckBindCandidate payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ServerLevel level = (ServerLevel) player.level();
            Entity target = level.getEntity(payload.entityUUID());
            if (target == null || target.distanceToSqr(player) > MAX_CLAIM_DISTANCE_SQ) {
                PacketDistributor.sendToPlayer(player, new S2CBindCandidateResult(
                        payload.entityUUID(), false, Optional.empty()));
                return;
            }
            ClaimResult result = BondService.checkClaimEligibility(player, target);
            boolean canBind = result == ClaimResult.CLAIMED;
            Optional<String> denyKey = canBind ? Optional.empty() : Optional.of(denyKeyFor(result));
            PacketDistributor.sendToPlayer(player, new S2CBindCandidateResult(
                    payload.entityUUID(), canBind, denyKey));
        });
    }

    private static String denyKeyFor(ClaimResult result) {
        return switch (result) {
            case NOT_OWNABLE -> "kindred.bind.deny.not_ownable";
            case NOT_OWNED_BY_PLAYER -> "kindred.bind.deny.not_owned";
            case NOT_ALLOWED -> "kindred.bind.deny.not_allowed";
            case REQUIRES_SADDLEABLE -> "kindred.bind.deny.requires_saddleable";
            case AT_CAPACITY -> "kindred.bind.deny.at_capacity";
            case BONDING_LOCKED -> "kindred.bind.deny.locked";
            case ALREADY_BONDED -> "kindred.bind.deny.already_bonded";
            case NOT_ENOUGH_XP -> "kindred.bind.deny.not_enough_xp";
            case CANCELLED -> "kindred.bind.deny.cancelled";
            default -> "kindred.bind.deny.generic";
        };
    }

    public static void onClaimEntity(C2SClaimEntity payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ServerLevel level = (ServerLevel) player.level();
            Entity target = level.getEntity(payload.entityUUID());
            if (target == null || target.distanceToSqr(player) > MAX_CLAIM_DISTANCE_SQ) {
                return;
            }
            ClaimResult result = BondService.tryClaim(player, target);
            if (result == ClaimResult.CLAIMED) {
                sendRosterSync(player);
            } else {
                player.sendSystemMessage(claimDenyMessage(result));
            }
        });
    }

    private static Component claimDenyMessage(ClaimResult result) {
        String key = denyKeyFor(result);
        return switch (result) {
            case NOT_ENOUGH_XP ->
                    Component.translatable(key, Config.BOND_XP_LEVEL_COST.get());
            default -> Component.translatable(key);
        };
    }

    private static final int MAX_NAME_LEN = 32;
    private static final int MIN_TICKS_BETWEEN_ROSTER_PACKETS = 2;

    private record RosterPacketRateKey(UUID playerId, Class<?> packetType) {}

    private static final Map<RosterPacketRateKey, Integer> lastRosterPacketTick = new ConcurrentHashMap<>();

    private static boolean isRosterPacketRateLimited(ServerPlayer player, Object payload) {
        int nowTick = player.server.getTickCount();
        Integer lastTick = lastRosterPacketTick.put(new RosterPacketRateKey(player.getUUID(), payload.getClass()), nowTick);
        return lastTick != null && nowTick - lastTick < MIN_TICKS_BETWEEN_ROSTER_PACKETS;
    }

    public static void forgetRosterPacketRate(ServerPlayer player) {
        lastRosterPacketTick.keySet().removeIf(key -> key.playerId().equals(player.getUUID()));
    }

    private static final List<String> PREVIEW_EXCLUDED_NBT_KEYS =
            List.of("Items", "Brain", "Motion", "Passengers", "leash", "BH_Chest", "BH_CartChest");

    public static void onRenameBond(C2SRenameBond payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (isRosterPacketRateLimited(player, payload)) return;
            if (!Config.ALLOW_RENAME.get()) return;
            BondRoster roster = player.getData(ModAttachments.BOND_ROSTER.get());
            Optional<Bond> bond = roster.get(payload.bondId());
            if (bond.isEmpty()) return;
            Optional<String> sanitized = payload.newName()
                    .map(ServerPacketHandler::sanitizeName)
                    .filter(s -> !s.isEmpty());
            Bond updated = bond.get().withDisplayName(sanitized);
            player.setData(ModAttachments.BOND_ROSTER.get(), roster.with(updated));
            BondEntityIndex.get().find(payload.bondId())
                    .ifPresent(e -> BondService.applyDisplayName(e, sanitized));
            sendRosterSync(player);
        });
    }

    private static String sanitizeName(String raw) {
        if (raw == null) return "";
        String s = raw.replace("§", "");
        s = s.replaceAll("\\p{Cntrl}", "");
        s = s.trim();
        if (s.length() > MAX_NAME_LEN) s = s.substring(0, MAX_NAME_LEN);
        return s;
    }

    public static void onReorderBond(C2SReorderBond payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (isRosterPacketRateLimited(player, payload)) return;
            BondRoster roster = player.getData(ModAttachments.BOND_ROSTER.get());
            BondRoster updated = roster.withMoved(payload.bondId(), payload.delta());
            if (updated != roster) {
                player.setData(ModAttachments.BOND_ROSTER.get(), updated);
                sendRosterSync(player);
            }
        });
    }

    public static void onSetActivePet(C2SSetActivePet payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (isRosterPacketRateLimited(player, payload)) return;
            BondRoster roster = player.getData(ModAttachments.BOND_ROSTER.get());
            BondRoster updated = roster.withActive(payload.bondId());
            if (updated != roster) {
                player.setData(ModAttachments.BOND_ROSTER.get(), updated);
            }
            sendRosterSync(player);
        });
    }

    public static void onSetAutoMount(C2SSetAutoMount payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (isRosterPacketRateLimited(player, payload)) return;
            if (!Config.ALLOW_AUTO_MOUNT.get()) return;
            BondRoster roster = player.getData(ModAttachments.BOND_ROSTER.get());
            Optional<Bond> bond = roster.get(payload.bondId());
            if (bond.isEmpty()) return;
            player.setData(ModAttachments.BOND_ROSTER.get(), roster.with(bond.get().withAutoMount(payload.autoMount())));
            sendRosterSync(player);
        });
    }

    public static void sendRosterSync(ServerPlayer player) {
        BondRoster roster = player.getData(ModAttachments.BOND_ROSTER.get());
        long now = System.currentTimeMillis();
        long cooldownMs = Config.summonCooldownMs();
        long revivalCooldownMs = Config.revivalCooldownMs();
        List<BondView> views = roster.bonds().values().stream()
                .map(b -> {
                    long remaining = Math.max(0L, cooldownMs - (now - b.lastSummonedAt()));
                    long revivalRemaining = 0L;
                    if (revivalCooldownMs > 0L && b.diedAt().isPresent()) {
                        revivalRemaining = Math.max(0L, revivalCooldownMs - (now - b.diedAt().get()));
                    }
                    Optional<Entity> live = BondEntityIndex.get().find(b.bondId());
                    boolean loaded = live.isPresent();
                    CompoundTag nbt = (loaded
                            ? live.get().saveWithoutId(new CompoundTag())
                            : b.nbtSnapshot().copy());
                    ResourceLocation entityType = live
                            .map(entity -> BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()))
                            .orElse(b.entityType());
                    PREVIEW_EXCLUDED_NBT_KEYS.forEach(nbt::remove);
                    return BondView.from(b, entityType, roster.isActive(b.bondId()), loaded, remaining, revivalRemaining, nbt);
                })
                .toList();
        long globalRemaining = GlobalSummonCooldownTracker.get()
                .remainingMs(player.getUUID(), Config.summonGlobalCooldownMs());
        int effectiveCap = BondService.effectiveMaxBonds(player);
        PacketDistributor.sendToPlayer(player, new S2CRosterSync(views, globalRemaining, effectiveCap));
    }

    private ServerPacketHandler() {}
}
