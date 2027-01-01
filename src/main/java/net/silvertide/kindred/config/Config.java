package net.silvertide.kindred.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private Config() {}

    static { BUILDER.push("bonding"); }

    public static final ForgeConfigSpec.IntValue STARTING_COMPANION_BONDS = BUILDER
            .comment("",
                     "Base value for the max_companion_bonds attribute. Synced onto each " +
                     "player's attribute base value on login whenever it doesn't already match, " +
                     "so changing this also updates existing players on their next login. The " +
                     "attribute itself (not this config) is what bond-capacity checks read — use " +
                     "attribute modifiers (not base-value edits, which this sync overwrites) for " +
                     "per-player or mod-driven adjustments.")
            .defineInRange("startingCompanionBonds", 10, 0, 64);

    public static final ForgeConfigSpec.BooleanValue REQUIRE_SADDLEABLE = BUILDER
            .comment("",
                     "If true, only entities implementing Saddleable can be bonded (mount-only mode).")
            .define("requireSaddleable", false);

    public static final ForgeConfigSpec.IntValue BOND_XP_LEVEL_COST = BUILDER
            .comment("",
                     "XP levels consumed per successful bond claim. 0 disables (default). " +
                     "Acts as a balance lever: makes bonding feel earned. The screen previews " +
                     "the cost above the Bind button and refuses the bind if the player's level " +
                     "is below the cost.")
            .defineInRange("bondXpLevelCost", 0, 0, 1000);

    public static final ForgeConfigSpec.BooleanValue ALLOW_RENAME = BUILDER
            .comment("",
                     "If true (default), players can rename their bonded pets via the roster screen. " +
                     "If false, the Rename button is hidden and rename packets are rejected server-side.")
            .define("allowRename", true);

    public static final ForgeConfigSpec.BooleanValue ALWAYS_SHOW_PET_NAMES = BUILDER
            .comment("",
                     "If true, named bonded pets show their nametag at all times. " +
                     "If false (default), the nametag only shows while a player looks at the pet, like vanilla name tags.")
            .define("alwaysShowPetNames", false);

    static { BUILDER.pop(); }

    static { BUILDER.push("summoning"); }

    public static final ForgeConfigSpec.DoubleValue WALK_RANGE = BUILDER
            .comment("If a summoned pet is within this distance (blocks) and in the same dimension, it walks instead of teleporting (if it can walk).")
            .defineInRange("walkRange", 30.0D, 0.0D, 256.0D);

    public static final ForgeConfigSpec.DoubleValue WALK_SPEED = BUILDER
            .comment("",
                     "Pathfinding speed multiplier when walking to the player.")
            .defineInRange("walkSpeed", 1.8D, 0.1D, 8.0D);

    public static final ForgeConfigSpec.BooleanValue CROSS_DIM_ALLOWED = BUILDER
            .comment("",
                     "Allow summoning a pet from another dimension.")
            .define("crossDimAllowed", true);

    public static final ForgeConfigSpec.BooleanValue REQUIRE_SPACE = BUILDER
            .comment("",
                     "If true, refuse to summon when the area around the player (5x5 footprint) is obstructed.")
            .define("requireSpace", true);

    public static final ForgeConfigSpec.BooleanValue ALLOW_WATER_SUMMON = BUILDER
            .comment("",
                     "If true, allow summoning while the player is swimming/floating in water, " +
                     "and spawn the pet at the player's position when no land footprint is available " +
                     "(e.g. open ocean). Disable to keep the stricter dry-land-only behavior — pets " +
                     "won't summon while you're in deep water. Aquatic mobs benefit; non-aquatic mobs " +
                     "summoned this way will start drowning.")
            .define("allowWaterSummon", true);

    public static final ForgeConfigSpec.BooleanValue ALLOW_AUTO_MOUNT = BUILDER
            .comment("",
                     "If true (default), summoned rideable pets with Auto-Mount checked appear under the player " +
                     "and are mounted. Pets that take a saddle must be wearing one. Sneaking when a keybind " +
                     "summon completes skips mounting. Exclude entity types with the kindred:auto_mount_denylist " +
                     "tag. If false, the checkbox is hidden.")
            .define("allowAutoMount", true);

    static { BUILDER.pop(); }

    static { BUILDER.push("cooldowns"); }

    public static final ForgeConfigSpec.IntValue SUMMON_COOLDOWN_SECONDS = BUILDER
            .comment("Cooldown between summons of the same bond, in seconds.")
            .defineInRange("summonCooldownSeconds", 5, 0, 3600);

    public static final ForgeConfigSpec.IntValue SUMMON_GLOBAL_COOLDOWN_SECONDS = BUILDER
            .comment("",
                     "Per-player cooldown (in seconds) between any two summons regardless of which bond. " +
                     "0 disables. Distinct from summonCooldownSeconds which only blocks summoning the same pet repeatedly.")
            .defineInRange("summonGlobalCooldownSeconds", 10, 0, 86400);

    static { BUILDER.pop(); }

    static { BUILDER.push("death"); }

    public static final ForgeConfigSpec.BooleanValue DEATH_IS_PERMANENT = BUILDER
            .comment("If true, a bonded pet's death breaks the bond. If false, summoning a dead pet respawns it.")
            .define("deathIsPermanent", false);

    public static final ForgeConfigSpec.BooleanValue DROP_LOOT_ON_DEATH = BUILDER
            .comment("",
                     "If true (vanilla), bonded pets drop their inventory and loot on death. " +
                     "Default is false to pair with deathIsPermanent=false (the default): if the " +
                     "pet is going to be resummoned, scattering its saddle/armor/chest contents " +
                     "across the death site is just an item-recovery chore. Set to true if you " +
                     "want vanilla drop behavior, e.g. when running deathIsPermanent=true. " +
                     "Note: ignored when deathIsPermanent=true — the bond is stripped before " +
                     "the drops event fires, so vanilla drops always happen in that mode.")
            .define("dropLootOnDeath", false);

    public static final ForgeConfigSpec.IntValue REVIVAL_COOLDOWN_SECONDS = BUILDER
            .comment("",
                     "Per-bond cooldown (in seconds) after a non-permanent death before the bond can be summoned again. " +
                     "0 disables. Adds weight to deaths without going full permadeath. Has no effect when deathIsPermanent=true.")
            .defineInRange("revivalCooldownSeconds", 0, 0, 86400);

    static { BUILDER.pop(); }

    static { BUILDER.push("input"); }

    public static final ForgeConfigSpec.DoubleValue HOLD_TO_SUMMON_SECONDS = BUILDER
            .comment("Seconds to hold the summon keybind (or screen Summon button) to confirm summoning.")
            .defineInRange("holdToSummonSeconds", 1.0D, 0.1D, 10.0D);

    public static final ForgeConfigSpec.DoubleValue HOLD_TO_DISMISS_SECONDS = BUILDER
            .comment("",
                     "Seconds to hold the summon keybind (or screen Dismiss button) to confirm dismissing the active pet.")
            .defineInRange("holdToDismissSeconds", 1.0D, 0.1D, 10.0D);

    public static final ForgeConfigSpec.BooleanValue ALLOW_DISMISSING = BUILDER
            .comment("",
                     "If true (default), bonded pets can be dismissed: holding the summon keybind near a " +
                     "loaded pet recalls it without breaking the bond, and the roster screen shows a Dismiss button. " +
                     "If false, dismissing is disabled entirely — the Dismiss button is hidden from the roster screen " +
                     "and holding the keybind near a pet summons it instead of dismissing it.")
            .define("allowDismissing", true);

    public static final ForgeConfigSpec.BooleanValue CANCEL_HOLD_ON_DAMAGE = BUILDER
            .comment("",
                     "If true, taking damage cancels any in-progress summon/dismiss hold (mirrors vanilla bow-draw / eating interrupt).")
            .define("cancelHoldOnDamage", true);

    static { BUILDER.pop(); }

    public static final ForgeConfigSpec SPEC = BUILDER.build();


    /** Hold durations in ticks for server-authoritative timing — gameTime advances
     *  with the world clock (pauses with the game in single-player), unlike wall
     *  clock. Floor at 1 tick so a 0-second config doesn't trip a divide-by-zero
     *  in the client's progress math. */
    public static long holdToDismissTicks() {
        return Math.max(1L, Math.round(HOLD_TO_DISMISS_SECONDS.get() * 20.0D));
    }

    public static long holdToSummonTicks() {
        return Math.max(1L, Math.round(HOLD_TO_SUMMON_SECONDS.get() * 20.0D));
    }

    public static long summonCooldownMs() {
        return SUMMON_COOLDOWN_SECONDS.get() * 1000L;
    }

    public static long summonGlobalCooldownMs() {
        return SUMMON_GLOBAL_COOLDOWN_SECONDS.get() * 1000L;
    }

    public static long revivalCooldownMs() {
        return REVIVAL_COOLDOWN_SECONDS.get() * 1000L;
    }

}
