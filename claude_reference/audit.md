# Kindred audit (branch 1-20-1, Forge 1.20.1)

`./gradlew compileJava` passes. Sources: self-audit (S) and an independent reviewer (R).

## Medium
- [x] 1. (R) Petting-tamed mobs can't be bonded from the GUI: `BindFooter.java:191` calls `CompanionAdapters.isOwnable` client-side, but `PettingCompat.handles` reads `getPersistentData()`, which the client never receives. Only `/kindred claim` works.
- [x] 2. (R) `/kindred break` skips `isRevivalPending` (only `HoldEligibility.checkBreak` checks it), so a dead pet is revived via `materializeFresh` and can be re-claimed, bypassing `revivalCooldownSeconds`. Fix inside `BondService.breakBond`.
- [x] 3. (R) `EntityEvents.onLivingDeath` records `diedAt` even if another mod cancels the death afterwards. The pet then stays stuck behind the revival cooldown and its snapshots are skipped. Set the handler to `priority = LOWEST` so it only sees uncancelled deaths.
- [x] 4. (R) `BondService.summon` accepts an entity that is dying (`BondEntityIndex.find` only checks `isRemoved`), so it teleports the corpse, reports success and burns the cooldowns. Reject `isDeadOrDying`.
- [x] 5. (S) `S2CRosterSync` sends full entity NBT for every bond in one packet. Clientbound custom payloads are capped at 1 MiB in 1.20.1, so a large roster of NBT-heavy pets would disconnect the player. Trim the NBT to what the preview needs or split the packet.

## Low
- [x] 6. (R) No throttling on open-roster, rename, reorder or set-active. Each one triggers a full `sendRosterSync` with `saveWithoutId` on every loaded pet.
- [x] 7. (R) `PreviewEntityCache` doesn't cache failed builds, so it retries and logs every frame.
- [x] 8. (R) `RosterScreen` scroll offset isn't clamped when bonds shrink (the list looks empty after a break). `init()` resets the selection on every window resize.
- [x] 9. (R) `getBonded(...).orElseThrow()` at `BondService:289,351` and `EntityEvents:41,76,88` throws if the Bonded NBT is corrupt, which can crash the server tick. Handle the empty case.
- [x] 10. (R) Commands (`claim`, `summon`, `break`, `dismiss`) never call `sendRosterSync`, so the client view goes stale.
- [x] 11. (R) Walk-range check uses horizontal distance only, so a pet far above or below takes the WALKING path and may never arrive.
- [ ] 12. (S) Commands at permission level 0 bypass hold-to-confirm for summon and break. Decide whether that is intended and, if not, gate them.
- [ ] 13. (S) `KindredData.getRoster` decodes the whole roster, including every NBT snapshot, on every call. This is hot in `EntityLeaveLevelEvent` and packet handlers. Cache per tick or per player if it shows up in profiling.
- [ ] 14. (S) `pendingDisbands`, `diedWhileOffline` and `offlineSnapshots` entries leak if the entity never rejoins or the owner never logs in again.

## Dead code / cleanup
- [x] 15. (S) Unused: `KindredSavedData.clearKilledOffline`.
- [x] 16. (R) Unused imports in `HoldManager` (`ServerLevel`), `ServerPacketHandler` (`UUID`) and `RosterScreen` (`InventoryScreen`, `LivingEntity`).
- [x] 17. (R) Unused lang key `kindred.screen.break`. `kindred.dim.` is used through dynamic key building, so it is fine.
- [x] 18. (R) `KeybindHandler` has a private constructor whose only body is an unreachable trace log.
- [x] 19. (S) `KindredCommand.runSummon` hand-lists the success results instead of calling `SummonResult.isSuccess()`.
- [ ] 20. (S) About 300 comment/javadoc lines remain. The project rules say to delete them when touching the surrounding code.

## Docs / build
- [x] 21. (S) `CLAUDE.md` still describes NeoForge 1.21.1 (attachments, payload API, `neoforge.mods.toml`), but this branch is Forge 1.20.1 (capability-free persistent NBT, SimpleChannel, `mods.toml` in `src/main/resources`).
- [x] 22. (S) `.github/workflows/build.yml` artifact is still named `structure_shield-jar`.
- [x] 23. (R) Misleading docs: `PreviewEntityCache` javadoc (when it is cleared) and the `requireSpace` config text (says 3x3x3, the locator searches 5x5).
- [ ] 24. (S) No automated tests. The revision/dedupe logic in particular has none.

## Checked and fine
- Packet handlers run on the main thread via `consumerMainThread`.
- Revision-counter dedupe path, access transformer entry, tag directories, `mods.toml` dependencies.
- `dropLootOnDeath` is ignored when `deathIsPermanent=true`, and the config text says so, so it is documented behaviour.

## Not done
- Step 4 (the IDE Problems-tab export into `claude_reference/problems`) needs you to supply the file.

# useVanillaUI audit

`./gradlew compileJava` passes. Sources: self-audit (S) and an independent reviewer (R). 1.20.1 API use (`blitNineSliced`, `WIDGETS_LOCATION`, texture Y offsets, mouse scaling) was checked and is correct.

## Medium
- [x] V1. (S, R) `ScreenDrawUtil.drawVanillaButton` infers the disabled state from `textColor == BUTTON_TEXT_DISABLED_COLOR`. The "Active" button (`PreviewPane` set-active) looks enabled and lights on hover in vanilla mode. Fix: pass an explicit `enabled` boolean to `drawButton` and drop the magic-color check.
- [x] V2. (R) Vanilla mode ignores the `color` argument, so rename-while-editing looks idle and break-confirm has no red warning. The hold overlay `0x66FFFFFF` on the light gray texture is nearly invisible. Fix: use a darker or colored hold overlay in vanilla mode, and tint the confirm/editing buttons.
- [x] V3. (S, R) `drawVanillaButton` recomputes the mouse position from `mouseHandler` while every caller already has `mouseX`/`mouseY`. Pass hover in from the caller.

## Low
- [x] V4. (R) `C_XP_COST_UNAFFORDABLE` (`0xFFE57878`) on the `0xFFC6C6C6` panel is about 2:1 contrast.
- [x] V5. (S, R) Inactive star `0xFF4A5260` on vanilla row `0xFF373737` is almost invisible.
- [x] V6. (R) `panelMutedTextColor` `0xFF555555` on the panel is about 4:1, borderline for small text.
- [ ] V7. (S) The radial cooldown sweep (`C_PIE_FILL`) on the gray vanilla button has not been checked visually.
- [ ] V8. (R) `vanillaStyle()` reads the config on every draw call. Optionally cache once per `render`.

## Cleanup
- [x] V9. (R) Stray 8-space indent on `C_BTN_CLAIM` in `BindFooter` and `C_BTN_TEXT_DISABLED` in `PreviewPane`.
- [x] V10. (R) Inline vanilla row and separator hex literals in `RosterScreen` should be named constants.
- [x] V11. (R) `C_BTN_TEXT_DISABLED` aliases in `RosterScreen` and `PreviewPane` duplicate `ScreenDrawUtil.BUTTON_TEXT_DISABLED_COLOR`. Use the util constant directly.
- [x] V12. (R) New imports are out of alphabetical order in `ScreenDrawUtil`, `BindFooter` and `PreviewPane`.
- [x] V13. (R) Javadoc above `C_BTN_TEXT_DISABLED` in `RosterScreen` is on a line I touched. Per the style rules it should be deleted.

# Summon "puff, then no horse" audit (Icy's Better Horses 2.0.6)

**Status: accepted, not pursued.** The Icy's Better Horses adapter and the `prepareRebuilt` hook were removed on 2026-10-23. The analysis below is kept for reference.

Method: read Kindred's summon path, then decompiled the mod jar (`javap -c` on the Gradle-cached dep, closed source so this is bytecode reading, not source). Nothing was run in a client. Mod jar version is the one pinned in `gradle.properties` (`icys_better_horses_version=9022115`); the reporting user's version is unknown.

## What the puff proves
`playSummonFx` (POOF + chime) only runs after every success path in `BondService` (`teleportSameDim`, `teleportLoaded`, `materializeFresh`). So the server believed it placed a live entity. The horse then vanished, was moved away, or is not rendered. Kindred has no post-spawn check, so it reports success, burns both cooldowns, sets `dismissed=false`, and clears `diedAt` regardless.

## Hypotheses, ranked

### H1 Mod silently discards the rebuilt horse as a "stale copy" (mechanism confirmed, trigger unconfirmed)
- `HorseTracker.isStale` is true if (a) another live, registered body has the same identity, or (b) the horse's `BH_Generation` NBT is lower than the tracker's stored generation for that UUID.
- Checked on join (`IcysBetterHorses.onEntityJoinLevel` queues it, `discardStaleHorses` discards at server tick), every 100 ticks in `AbstractHorseMixin` (tickCount 0 included), and by `BhTwinWatch` every 600 ticks. All call `discard()` with no player message.
- Generation only rises when the mod's own whistle/call rebuilds a horse (`HorseManagement.respawnFromSnapshot`). So a Kindred snapshot taken before a mod whistle/call is permanently stale.
- Self-perpetuating: the discarded body fires `EntityLeaveLevelEvent`, Kindred's `snapshotEntity` re-saves the stale body into the bond, so every later summon repeats the puff.
- Log signature: `[whistle] discarding stale horse copy ... (generation X < Y)` or `[twin] discarding stale body ...`.
- Already mitigated in part: `IcysBetterHorsesCompat.prepareRebuilt` lifts the rebuilt horse's generation to the tracker value. Does not cover path (a) or a snapshot that is stale for other reasons.

### H2 Horse is commanded Return Home / Wander and leaves right after the summon (mechanism confirmed)
- `HorseReturnHomeGoal` walks the horse home and teleports it (`HorsePlacement.teleport`) after a 32-block walk or when stuck. `HorseWanderBoundsGoal` walks it back to its wander centre.
- `IcysBetterHorsesCompat.wake` only clears Stay. Return Home and Wander survive a summon, so the horse appears, then heads off.
- Needs the player to have used the mod's radial menu on that horse.

### H3 Stay survives a summon (fixed)
Horse stays where Kindred put it. Visible, so not a vanish. Fixed by the adapter's `wake`.

### H4 Vanilla Horse is auto-converted by the mod on its first tick (risk, probably works)
- `AbstractHorseMixin.bh_tick` calls `BhVanillaHorseSwap.trySwap` on every non-mod `Horse`: saves NBT, loads it into a new breed horse, removes the old with `CHANGED_DIMENSION`, `addFreshEntity`s the new one, and restores the old one if that fails.
- Kindred handles the swap through join/leave events, but the bond keeps `entityType = minecraft:horse`, and its snapshot flips between vanilla and breed-horse NBT. Any failure in the swap (including Kindred cancelling the new body's join) would look exactly like a vanish.
- Relevant to anyone who bonded a vanilla horse before installing the mod.

### H5 Kindred cancels the mod's own respawn (reverse interop bug, confirmed by reading both sides)
- Kindred's `EntityEvents.onEntityJoinLevel` cancels any bonded entity whose `Bonded.revision` is below the world revision.
- The mod's whistle rebuilds from its own stored snapshot, which contains the `Bonded` tag from the last time the mod recorded it. Every Kindred summon bumps the revision, so that snapshot is usually behind. The join is cancelled, the mod logs `failed to spawn respawned horse`, and the whistle silently does nothing for bonded horses.
- Not the reported symptom, but the same interop family.

### H6 Client cannot render the horse (unverified)
Mod uses GeckoLib-style custom renderers, plus `BhMountedHorseVisibility`. Entity would exist server-side. Check client log for renderer exceptions.

### Ruled out
- `dismiss` dropping items: mod's `bh_onRemoved` only cleans up breed-ability modifiers.
- `entity.saveWithoutId` being hijacked: the mod's "save as plain horse" hook is on `saveAsPassenger`, which Kindred never calls.
- Client preview entity polluting the mod's static tracker: `bh_setOwner` registers only when `!level.isClientSide`.
- Stale `BondEntityIndex` entry: `find` already drops removed and dying entities.

## Gaps in Kindred itself
- [ ] G1. No verification that a summoned entity survives. A success result with a missing entity is indistinguishable from a real success. Cooldowns are burned.
- [ ] G2. `snapshotEntity` on leave trusts any body, including one another mod just discarded, so a bad body overwrites a good snapshot.
- [ ] G3. `Bond.entityType` never updates when a mod swaps the entity class (vanilla Horse -> breed horse).
- [ ] G4. `wake` only clears Stay; Return Home and Wander are left in place.
- [ ] G5. `materializeFresh` bumps the world revision and stamps `Bonded` before `addFreshEntity`; if the add is rejected the bump is not rolled back (harmless today, but it culls any unindexed live copy).
- [ ] G6. No success-path logging, so none of this is diagnosable from a user's `latest.log`.

## Plan

### Step 0. Diagnose (no code; ask the user)
- [ ] Mod version, singleplayer vs server, horse type (vanilla or breed), bonded before or after the mod was added.
- [ ] Did they use the mod's radial menu (Stay, Return Home, Wander), whistle, or call on that horse?
- [ ] `latest.log` lines: `discarding stale horse copy`, `[twin]`, `failed to spawn respawned horse`, `cancelled stale duplicate`, `released orphaned copy`, `SPAWN_FAILED`.
- [ ] Right after a failed summon: `/data get entity @e[type=!player,limit=1,sort=nearest]` to see if a horse exists (invisible) or not (discarded).

### Step 1. Make failures visible (Kindred only, small)
- [ ] `SummonWatch`: after any successful summon, remember (entity, bondId, playerId). On the next tick and again ~20 ticks later, if `entity.isRemoved()`, log WARN with bond id, type, `getRemovalReason()`, position; tell the player (new lang key `kindred.summon.vanished`); undo `lastSummonedAt` and the global cooldown so they can retry.
- [ ] INFO log on every successful summon (type, path taken, position).

### Step 2. Stop the bleeding in the BH adapter
- [ ] `wake`: set Follow for any command other than Follow (covers Stay, Return Home, Wander).
- [ ] New adapter hook `shouldSnapshot(entity)`; BH implementation returns `!HorseTracker.isStale(horse)`. Used by `EntityEvents.snapshotEntity` (fixes G2, breaks the self-perpetuating loop).
- [ ] Keep the generation sync already added in `prepareRebuilt`.

### Step 3. Keep the bond truthful
- [ ] In `snapshotEntity`, if the live entity's registry type differs from `Bond.entityType`, write the new type (needs `Bond.withEntityType`). Fixes G3 and stops the vanilla/breed flip-flop.

### Step 4. Decide on the two-way conflict (needs a product decision)
- [ ] H5: either (a) accept that the mod's whistle/call does not work for Kindred-bonded horses and say so in the README, (b) let the adapter veto Kindred's stale-revision cull when the mod's own rebuild is the source, or (c) re-stamp revision from the mod side. (b) weakens dedupe; (a) is the cheapest.

### Step 5. Verify (user runs these in a client; compile-only on my side)
1. Bond a fresh breed horse, dismiss, summon.
2. Bond, travel far so it unloads, summon.
3. Set Stay / Return Home / Wander in the mod menu, then summon.
4. Use the mod's whistle, then Kindred summon, and the reverse.
5. Bond a vanilla horse with the mod installed, summon twice.
6. Cross-dimension summon.
7. Log out and back in, then summon.
Expected: horse visible after every step, and no `discarding stale horse copy` / `vanished` lines in the log.

### Order
Step 0 and Step 1 first, because they tell us which hypothesis is real. Step 2 is cheap and safe regardless. Step 3 is a general fix. Step 4 waits on the answer to Step 0.

## Review status
Self-audit only. The independent reviewer pass (`/code-review`) has not been run, since there is no fix diff beyond the small adapter yet. Run it after Steps 1-3.

# Release audit 1.2.0 (vanilla UI + text shadows)

`./gradlew compileJava` passes. Sources: self-audit (S) and an independent reviewer (R). Scope: `git diff 9ec52fd -- client/ config/ClientConfig.java`.

## Checked and fine
- `blitNineSliced(WIDGETS_LOCATION, x, y, w, h, 20, 4, 200, 20, 0, textureY)` and the 46/66/86 texture rows match vanilla `AbstractButton` in 1.20.1. Small 14x14 buttons are safe.
- Every text draw in the roster screen passes shadow `false`. `HoldActionOverlay` keeps its shadow on purpose (HUD, not the menu).
- Hover is masked by enabled; accent tint only on the active Set Active button and the Break confirm button; draw order is background, accent, hold fill, text.
- `PreviewEntityCache.failedBuilds` is cleared with the cache on roster sync, screen close, and logout.
- Dropping the client-side `isOwnable` gate is safe: the server returns `NOT_OWNABLE`, which the client filters to show the generic hint.
- `ClientConfig` static initializer order is correct; the new `ui.useVanillaUI` key defaults to false so existing configs are unaffected.

## Low
- [x] R1. (R) Scroll clamp ran after `processRowHold`, so a sync that shrank the list could cancel a hold that was still pressed. Clamp moved above the hold check.
- [x] R2. (R) Selection stayed empty if the screen opened before the first roster sync. `PreviewPane.refreshSelection` now picks the active pet (or first bond) whenever nothing is selected, which made `selectActiveOnOpen` redundant; removed.
- [x] R3. (S) Touched class javadocs on `PreviewEntityCache` and `RosterScreen` deleted per the style rules.

## Release
- [x] `mod_version` 1.1.1 -> 1.2.0, `CHANGELOG.md` rewritten for 1.2.0 (compat, vanilla UI, shadow removal, audit fixes).
- [ ] Visual check of the vanilla roster screen in a client (V7 radial sweep still unchecked).
- [ ] IDE Problems-tab export into `claude_reference/problems` (needs the user).

# Port from main (1.3.0)

Ported from main commit `666e495`, where these were reviewed by an independent reviewer. 1.20.1 1.2.0 was released as `20.1.2.0` (compat only), so this branch is now 1.3.0 to match main.

## Review fixes from main
- [x] R1. Dying filter removed from `BondEntityIndex.find`; it hid the entity from the permanent-death `breakBond` (bond never stripped, drops cancelled, `pendingDisbands` leaked).
- [x] R2. Summon returns `REVIVAL_PENDING` while the pet is dying instead of rebuilding a duplicate.
- [x] R3. Roster packet rate limit is per player per packet type, so Move Up/Down and Set Active after a pending rename are no longer dropped.
- [x] R4. Preview NBT no longer strips `ForgeData`/`ForgeCaps`, so compat mob variants render correctly.

## Summon wake and claim
- [x] `CompanionAdapters.wake` clears the sneak flag and runs every adapter's wake; each adapter guards its own type. Petting 1.20.1 uses the same `sitstill`/`waiting`/`freewander` keys and `setShiftKeyDown`, all cleared on summon.
- [x] Claim uses `CompanionAdapters.ownerOf` (first owner from any matching adapter) and `isOwnable`; `adapterFor` removed.

## Nametags
- [x] Server config `bonding.alwaysShowPetNames` (default false, vanilla behavior). Applied on rename, claim and every bonded-pet load; all four release paths reset visibility to vanilla.

## Other
- [x] `zh_cn.json` from PR #6 (nil0bug), minus the unused `kindred.screen.break` key, LF line endings.
- [x] `mod_version` 1.2.0 -> 1.3.0; `CHANGELOG.md` rewritten for 1.3.0.
- [ ] Accepted: V on a pet during its death animation dismisses the corpse (pet is still loaded). Harmless: death snapshot already recorded, next summon revives it; refused anyway when a revival cooldown is set.
- [ ] In-game check: permanent death, summon while dying, Petting-sat wolf summoned, waiting Petting pet summoned, nametag toggle both ways.

# Auto-mount audit

Feature: summoned rideable pets spawn under the player and mount them. Per-bond `autoMount` flag (default on), `autoMountEnabled` + `mountableInterface` server config, `kindred:auto_mount_denylist` tag, preview-pane checkbox via `C2SSetAutoMount`. `./gradlew compileJava` passes. Not tested in-game. Sources: self-audit (S) and an independent reviewer (R).

## Medium
- [x] 1. (S) No headroom check for the rider: a player summoning in a 2-high tunnel would be mounted with their head in the ceiling. `hasRoomForMountAndRider` now checks the mount's box plus a standing player's height.
- [x] 2. (S) `startRiding(entity)` fails during the 60-tick boarding cooldown after a dismount, leaving the pet inside the player. Now `startRiding(entity, true)`; shift and passenger checks are done in `shouldAutoMount` instead.
- [x] 3. (R) Untamed `AbstractHorse` (e.g. bonded through Petting) passed the saddle check because vanilla `isSaddleable()` requires `isTamed()`; the horse would buck the rider off. `shouldAutoMount` now rejects untamed horses.
- [x] 4. (R) A pet sitting in a boat or minecart was teleported but stayed a passenger, so the vehicle snapped it (and the newly mounted player) back. `teleportSameDim` now calls `old.stopRiding()` first; this also fixes the same pre-existing snap-back for normal summons.

## Low
- [x] 5. (S) A pet already carrying a passenger can't be mounted; `shouldAutoMount` now requires `!entity.isVehicle()`.
- [x] 6. (R) With `requireSpace=false`, an elytra or creative-flying player would pull the pet into mid-air. `shouldAutoMount` now requires `BondSpawnLocator.isPlayerGrounded`.
- [x] 7. (R) Headroom used pose-dependent sizes (sitting camel, crawling player). Now uses `getType().getDimensions()` and `Pose.STANDING`.
- [x] 8. (R) Sneak-to-skip only works for keybind summons; opening the roster screen releases sneak. Config text corrected.
- [x] 9. (R) `PLAYER_RIDEABLE` config text said "horse-like only" but llamas qualify. Text corrected.
- [x] 10. (R) Accepted as-is: if another mod cancels the mount, the pet shouldn't be mounted. `startRiding` can still return false if another mod cancels `EntityMountEvent` (e.g. claim protection). The pet is then left at the player's position and the summon reports success. Options: fall back to `BondSpawnLocator` on failure, or accept the overlap.
- [x] 11. (R) Llamas auto-mounted by default and can't be steered. `minecraft:llama` and `minecraft:trader_llama` now ship in `auto_mount_denylist`.

## Checked and fine
- Server config and entity tags are synced to the client, so `isMountable` and the checkbox agree with the server; `isMountable(null)` is safe.
- `auto_mount` codec field is optional (old saves load; old builds ignore it). `BondView` encode/decode order matches; protocol bumped to `"2"`.
- `C2SSetAutoMount` is rate-limited, config-gated, rejects unknown bonds, and sends an absolute value.
- Checkbox hover/click share one rectangle above the entity render area.
- `materializeFresh` heals revived pets before the saddle check; `breakBond` never auto-mounts.
- Cross-dimension: `changeDimension` already unrides; the player mounts the returned entity.
- Camels override `isTamed()` to true, so finding 3 doesn't affect them.

# Auto-mount code-quality audit

Pass for simplicity, naming and smells. `./gradlew compileJava` passes. Not tested in-game. Sources: self-audit (S) and an independent reviewer (R).

- [x] 1. (S) Spawn-position branching repeated in `teleportSameDim`, `teleportLoaded` and `materializeFresh`. Extracted `findSummonPosition`. Side effect: with `requireSpace=false`, cross-dim and snapshot summons now also try the spawn locator before falling back to the player's position, like same-dim teleports already did.
- [x] 2. (S) `shouldAutoMount` was one 11-condition chain. Split into `isPlayerReadyToMount`, `isPetReadyToBeRidden` and `hasRoomForMountAndRider`.
- [x] 3. (S) `teleportLoaded` took a `successResult` parameter that was always `SUMMONED_FRESH`. Removed.
- [x] 4. (S) Checkbox hit-box computed two ways (click used `buttonsX`, hover used `previewX + 4`). One `isOverAutoMountCheckbox` now serves both.
- [x] 5. (R) Boolean flag `materializeFresh(..., true/false)`. Replaced by `summonFromSnapshot` and `releaseFromSnapshot` over a private `materializeFromSnapshot`.
- [x] 6. (R) Triple-negation saddle check. Rewritten as `if (saddleable && isSaddleable()) return isSaddled(); return true;`.
- [x] 7. (R) Config key didn't match its section's `allowX` naming. Renamed `autoMountEnabled` to `allowAutoMount` (`ALLOW_AUTO_MOUNT`); description no longer says "default" twice. Not yet released, so no migration needed.
- [x] 8. (R) `previewX + 4` / `PREVIEW_W - 8` repeated three times. Added `PANE_INNER_PADDING` with `paneInnerX()` / `paneInnerWidth()`, also used by the existing buttons. Label nudge is now `CHECKBOX_LABEL_TOP_OFFSET`.
- [x] 9. (R) Checkbox reused the claim button's hover colour. Own `C_CHECKBOX_ACCENT` constant.
- [x] 10. (R) Client UI called `BondService.isMountable`. Moved the predicate to `bond/Mountability`.
- [x] 11. (R) `mountableInterface` config was redundant with the `auto_mount_denylist` tag. Removed; mountable is now `PlayerRideable` or `Saddleable`, minus the tag.
- [ ] 12. (R) `tryClaim` builds `Bond` with trailing positional booleans (`false, true`). Existing pattern; consider a `Bond.newlyClaimed(...)` factory if another field is added.

# Auto-Mount 1.4.1 audit (1-20-1, Forge 1.20.1)

Ported the four main-branch audit fixes (water check, unforced `startRiding`, `mountPet` horse eat/rear reset, `getDimensions(Pose.STANDING)`), bumped to 1.4.1, then audited the whole feature against the Forge 1.20.1 sources. `./gradlew build` passes. Not tested in-game. Sources: self-audit (S) and an independent reviewer (R). The reviewer confirmed all four ported fixes are implemented correctly for 1.20.1.

## Fixed
- [x] 1. (R) The auto-mount position skipped the spawn locator's lava check: next to a lava pool a horse's box (1.4 wide vs the player's 0.6) reached into the lava and it caught fire. `hasSafeRoomForMountAndRider` now also calls `BondSpawnLocator.hasLavaInOrNear` (made package-private).
- [x] 2. (R) `isPlayerGrounded` passes with sturdy ground up to 2 blocks below, so a summon finishing mid-jump spawned the pet in mid-air. Auto-mount now requires `player.onGround()`.

## Open
- [x] 3. (R) Fixed: `mountPet` now returns the `startRiding` result and `mountPetOrPlaceNearby` moves the pet to a `BondSpawnLocator` spot on failure (left in place if none is found). Original issue: unforced `startRiding` can fail (3-second boarding cooldown after a dismount, a mount's own `canAddPassenger`, a cancelled `EntityMountEvent`). The pet was already placed at the player's exact position, so it is left inside the player and the summon still reports success. Realistic case: dismiss horse A while riding it, then summon horse B within 3 seconds. Fix: have `mountPet` return the result and move the pet to a `BondSpawnLocator` spot on failure.
- [ ] 4. (R) Headroom check requires full pet height + standing player height (horse: 3.4 blocks), but vanilla riding fits in a 3-high tunnel. Safe, just stricter than needed; auto-mount falls back to a normal summon there.
- [ ] 5. (S) Fixes 1, 2 and 3 above are only on 1-20-1; main (1.4.0) needs them too.
- [ ] 6. (R) The git-ignored `CLAUDE.md` says `tags/entity_type/`; 1.20.1 uses `entity_types/`.

## Checked and fine
- Unforced mount respects `canRide`/`canAddPassenger`; the Forge mount event fired even when forced. `old.stopRiding()` before `teleportTo` is required.
- Cross-dimension: `changeDimension` unrides and adds the new entity first; the room check uses the destination level.
- Snapshot path mounts after `addFreshEntity`; saddle state loads before the check; revived pets are healed first; loot-stripped death snapshots without a saddle fall back to a normal summon.
- Camel `isTamed()` is true; llamas are denylisted; pigs and striders need a saddle.
- Networking, codec default, config sync and checkbox layout unchanged from the 1.4.0 audit and still correct.
- Logging out while mounted saves the pet as the player's root vehicle with the same revision, so it isn't culled. Worth a manual test since auto-mount makes it common.

# Better Horses and Phantom Surfing compatibility 1.5.0 (1-20-1)

Port of main's 1.5.0 work (commits 371c78d and 1458659) to Forge 1.20.1. Built against Better Horses 2.5.1 (file 10690184), Icy's Lib 1.2.0 (file 10655085) and Phantom Surfing 0.3.0 (file 10610835). `./gradlew build` passes. Sources: scripted scenarios (T) and an independent reviewer (R). The reasoning behind each fix is in main's audit.

## Ported
- [x] 1. (T) Better Horses: Follow on summon, tracker sync, stale copies rejected, cart parked at death, items stripped or restored with the death snapshot, and the bond's entity type following conversions.
- [x] 2. (T) Phantom Surfing: owner read from saved data, teleport instead of walk, auto-mount except in hook mode.
- [x] 3. (T) Auto-mounting a pet the client can already see pulled the player to it.
- [x] 4. (T) Logging out or stopping the server during a pet's death animation overwrote the good death snapshot.
- [x] 5. (T) A pet revived by another mod stayed dead in the bond.
- [x] 6. Better Horses' gear-up key ignores a held summon key until it is released.
- [x] 7. Better Horses chest contents are left out of the roster sync.

## Differences from main
- Horse armor is saved as `ArmorItem`, not `body_armor_item`.
- Better Horses' own `KindredReviveMixin` matches `KindredData.setBonded` here, so a respawned horse is adopted twice. Both calls agree on the new generation, so it is harmless. Kindred's own call stays so it does not depend on that mixin.
- No minimum Forge version change: both mods accept any Forge 47.

## Checked
- 31 of 31 scripted checks pass on a throwaway game-test server with both mods loaded. The previous code fails 12 of the 19 it reached.
- With only fix 3 removed, the client has a phantom and a horse 8 blocks off after auto-mounting. With it, 0.
- The gear-up key fix is client-only and was checked by reading the code.

## Open
- [ ] In-game check: hold V through an auto-mount and confirm the horse stands still, then release and tap V to gear up.
- [ ] In-game check: auto-mount a near phantom, a near horse, and a horse with a hitched cart.
- [ ] In-game check: roster preview of breed horses and painted phantoms.
- [ ] In-game check: with `dropLootOnDeath` off, kill a geared, hitched horse, revive it from the Better Horses menu, relog, then check its inventory and the parked cart.
- [ ] (R, nit) `CLAUDE.md` does not mention the two new adapters, or that an adapter can make a pet rideable.
- [ ] The accepted limitations in main's audit apply here too.

Reviewer verdict: approved.
