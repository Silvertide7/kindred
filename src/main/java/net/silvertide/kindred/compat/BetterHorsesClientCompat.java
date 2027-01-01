package net.silvertide.kindred.compat;

import icy.betterhorses.net.IcysBetterHorsesClient;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.fml.ModList;

public final class BetterHorsesClientCompat {
    private static final boolean IS_LOADED = ModList.get().isLoaded(BetterHorsesCompat.MODID);

    public static void discardGearUpClicksSharingKeyWith(KeyMapping heldKey) {
        if (IS_LOADED) GearUpKey.discardClicksIfSharedWith(heldKey);
    }

    private static final class GearUpKey {
        private static void discardClicksIfSharedWith(KeyMapping heldKey) {
            KeyMapping gearUp = IcysBetterHorsesClient.GEAR_KEY;
            if (!gearUp.getKey().equals(heldKey.getKey())) return;
            while (gearUp.consumeClick()) {}
        }
    }

    private BetterHorsesClientCompat() {}
}
