# Kindred audit (branch main, NeoForge 1.21.1)

Port of the 1-20-1 audit fixes and the vanilla UI (`1-20-1` commit `f087ec6`) onto main. `./gradlew build` passes. Sources: self-audit (S) and an independent reviewer (R).

## Ported from 1-20-1
- [x] `breakBond` refuses while a revival cooldown is pending (closes the `/kindred break` bypass).
- [x] Death handler runs at `EventPriority.LOWEST`, so deaths cancelled by other mods are ignored.
- [x] Walk-range check uses 3D distance.
- [x] Summon and cross-dim teleport stamp a fresh `Bonded` instead of reading the old attachment.
- [x] Roster-related C2S packets are rate-limited; state cleared on logout.
- [x] Roster sync strips heavy NBT keys before sending.
- [x] `/kindred` commands send a roster sync; summon command uses `SummonResult.isSuccess()`.
- [x] Client ownability gate removed (server decides; client hides the not-ownable deny text).
- [x] Failed preview builds cached until the next cache clear.
- [x] Scroll offset clamped each frame before hold processing; selection no longer reset on resize and picks a default when empty.
- [x] `ui.useVanillaUI` client config (default false), vanilla panel and buttons, `ButtonState`.
- [x] No drop shadows on roster screen text.
- [x] `requireSpace` config text corrected; CI artifact renamed; dead code removed (`isOwnable`, `clearKilledOffline`, `selectActiveOnOpen`, unused imports, `kindred.screen.break`).

## Not ported (not applicable on NeoForge)
- `orElseThrow` on corrupt `Bonded` data: attachments decode through NeoForge, which drops bad data instead of throwing, and `getData` returns a default.

## Port-specific changes (S)
- [x] Vanilla buttons use `blitSprite` with the `widget/button`, `widget/button_disabled` and `widget/button_highlighted` sprites. 1.21.1 has no `WIDGETS_LOCATION` or `blitNineSliced`, and `AbstractButton.SPRITES` is protected.
- [x] Preview NBT strip list uses 1.21.1 key names (lowercase `leash`).

## Reviewer findings (R)
- [x] R1 (high). The dying filter added to `BondEntityIndex.find` hid the entity from the permanent-death `breakBond`, because `LivingDeathEvent` fires after health reaches 0. The bond was never stripped, vanilla drops were cancelled despite the config text, and `pendingDisbands` leaked. Fix: filter removed from the index; summon checks for a dying pet itself.
- [x] R2 (medium). Summoning during the death animation went to `materializeFresh`, which failed on the duplicate UUID of the corpse. Fix: summon returns `REVIVAL_PENDING` ("Pet is respawning") while the pet is dying.
- [x] R3 (high). Move Up, Move Down and Set Active send `C2SRenameBond` and then the action in the same frame. The shared rate-limit bucket dropped the action. Fix: rate limit is now per player per packet type.
- [x] R4 (low). Stripping `NeoForgeData` and `neoforge:attachments` could make compat mobs (Jurassic Reborn, Familiars Lib) render as their default variant in the preview. Fix: those two keys are no longer stripped; they are small.

## 1-20-1 follow-up
- [ ] R1, R2, R3 and R4 also apply to the 1-20-1 branch (Forge keys there are `ForgeData` and `ForgeCaps`). Not yet fixed there; 1-20-1 1.2.0 is not tagged.

## Release
- [x] Version bumped to 1.3.0 (1.2.0 already released as tag `21.1.2.0`); CHANGELOG.md rewritten for 1.3.0.
- [ ] Visual check of the vanilla roster screen on 1.21.1.

## Petting interop
- [x] Petting sets the sneak flag when it sits a pet, which dims the nametag. Wolves matched only the vanilla adapter, so Petting's `sitstill` and the sneak flag survived a walk or teleport summon. Fix: `CompanionAdapters.wake` clears the sneak flag and runs every matching adapter's wake. Not yet tested in game.

## Feature: pet nametag visibility
- [x] Server config `bonding.alwaysShowPetNames` (default false, vanilla behavior: nametag shows only while looked at). Applied on rename and whenever a bonded pet loads, so pets named under the old always-visible behavior switch over. True restores the old always-visible nametags. Not yet tested in game.

## Audit: nametag toggle and summon wake
Self-audit (S) found no style or dead-code issues. Independent reviewer (R) findings, each checked against Petting's bytecode:
- [x] R-A (medium). Petting sits vanilla-tamed wolves too (its owner check accepts `TamableAnimal.isOwnedBy`) without adding `pettingtamed`, so the Petting adapter never matched and `sitstill` survived summon. Fix: every adapter's `wake` now runs and guards its own type; Petting's wake clears its keys on any entity.
- [x] R-B (medium). Petting's follow tick stops navigation and applies a -100% `petting_stop` speed modifier while `sitstill` or `waiting` is set. Wake only cleared `sitstill`, so a waiting pet could not walk to the player. Fix: wake removes `sitstill`, `waiting` and `freewander`.
- [x] R-C (low). Claim checked only the first matching adapter's owner. Fix: `CompanionAdapters.ownerOf` returns the first owner any matching adapter reports and is now what claim uses; `adapterFor` replaced by `isOwnable`.
- [x] R-D (low). Claiming a pet already named with a name tag did not apply `alwaysShowPetNames` until the next load. Fix: claim calls `BondService.applyNameVisibility`.
- [x] R-E (low). Pets released (break, pending disband, orphan cleanup) kept the old forced-visible nametag forever. Fix: release resets nametag visibility to vanilla.
- [ ] R-F (low, accepted). Changing `alwaysShowPetNames` while the server runs only affects loaded pets after they reload, are summoned or renamed.
- [ ] Note (accepted). Petting's separate area binding (`pettingbound`) is left untouched by summon; a pet bound to an area may walk back to it.
- [ ] In-game check: wolf sat via Petting then summoned; Petting pet in waiting mode summoned; nametag toggle both ways.

# Auto-Mount port audit (main, NeoForge 1.21.1)

Port of the 1.20.1 Auto-Mount feature. `./gradlew compileJava` passes. Not tested in-game. Sources: self-audit (S) against the 1.21.1 NeoForge-patched sources, and an independent reviewer (R).

## Fixed
- [x] 1. (R) Auto-mount skipped the spawn locator's water rules: with `allowWaterSummon=false` a player on a river bed got a horse spawned underwater, and with it on, a swimming player was mounted then thrown off (horses are in `#dismounts_underwater`). `isPlayerReadyToMount` now requires `!player.isInWater()`, so those summons fall back to the normal path.
- [x] 2. (R) `startRiding(pet, true)` skipped `canAddPassenger`, so modded mounts that restrict riders (owner-only, growth stage, passenger caps) were mounted against their own rules. Now the unforced `startRiding(pet)`, matching vanilla and the "if it shouldn't be mounted, it isn't" rule. Cost: a summon within 3 seconds of dismounting leaves the pet beside you unmounted.
- [x] 3. (R) Horses summoned mid-eat or mid-rear kept that state while ridden. New `mountPet` helper clears `setEating`/`setStanding` like vanilla `doPlayerRide`, and replaces the three `startRiding` call sites.
- [x] 4. (R) Room check used `getType().getDimensions()`, ignoring the 1.21 `generic.scale` attribute. Now `pet.getDimensions(Pose.STANDING)`.

## Declined
- [x] 5. (R) `C_CHECKBOX_ACCENT` has the same value as `C_BTN_CLAIM_HOVER`. Kept separate on purpose (an earlier review split them so retheming one doesn't change the other).
- [x] 6. (R) `findSummonPosition` / `NO_SPACE` / `get()` three-line block repeats in three places. Reviewer agreed it isn't worth an abstraction.

## Open
- [x] 7. (S) Fixes 1–4 ported to 1-20-1 for its 1.4.1 release.
- [ ] 8. (S) The git-ignored `CLAUDE.md` is shared across branches and describes the Forge 1.20.1 port, so it is inaccurate on main (attachments, payloads, `entity_type/` tag folder).

## Checked and fine
- Every 1.20.1 feature file is ported; the tag lives in the 1.21 singular `tags/entity_type/` folder.
- Vanilla 1.21.1: `Llama.isSaddleable()` is false, `AbstractHorse.isSaddleable()` requires `isTamed()`, `Camel.isTamed()` is true, `teleportTo` doesn't unride, `changeDimension` does.
- Payload: `playToServer` + `StreamCodec.composite`; `enqueueWork` is redundant on 1.21.1 but matches the other handlers. Protocol versioned `"2"`; `BondView` manual codec order matches.
- `auto_mount` codec field is optional (old saves load as true); 12 fields is within `RecordCodecBuilder`'s limit.
- `allowAutoMount` is a SERVER config (synced to clients); entity tags sync too, so the client checkbox matches the server.
- No client classes referenced from common code; checkbox sits in the empty top strip of the preview pane.
- Revival heals before the mount check; `releaseFromSnapshot` never mounts.

# Auto-Mount 1.4.1 (main)

Ported three fixes found by the 1-20-1 1.4.1 audit. `./gradlew build` passes. Not tested in-game.

- [x] 1. Auto-mount position skipped the spawn locator's lava check, so a horse's box could reach into lava beside the player. `hasSafeRoomForMountAndRider` now calls `BondSpawnLocator.hasLavaInOrNear` (made package-private).
- [x] 2. `isPlayerGrounded` accepts ground up to 2 blocks below, so a summon finishing mid-jump spawned the pet in mid-air. Auto-mount now requires `player.onGround()`.
- [x] 3. A refused `startRiding` (3-second boarding cooldown after a dismount, a mount's `canAddPassenger`, a cancelled mount event) left the pet inside the player. `mountPet` returns the result and `mountPetOrPlaceNearby` moves the pet to a `BondSpawnLocator` spot on failure.

## Roster sprites (vanilla UI drawn from PNGs)

Vanilla-style roster screen shapes moved from `GuiGraphics.fill` to Kindred sprites under `textures/gui/sprites/roster/`. Buttons stay on `minecraft:widget/button*`; text and the 3D entity preview stay as they are. `./gradlew build` passes. Sources: self-audit (S) and an independent reviewer (R).

### Self-audit (S)
- [x] S1 (medium). The first panel sprite was 16x16 nine-slice, so its centre tiled into roughly 880 draw calls per frame on a 400x248 panel. Fix: `panel.png` is now 400x248 with a 3px border, one draw at full height.
- [x] S2. Row backgrounds, separator, stars, auto-mount checkbox, button hold-progress overlay and button accent were still fills in vanilla style. Fix: each has a sprite, drawn through `RosterSprites.draw`.
- [x] S3. Cooldown pie was up to 81 one-pixel fills. Fix: `cooldown_sweep.png`, an 8x8 sheet of 64 frames, used by both styles; `drawRadialSweep` deleted.
- [x] S4. Dead code removed: `drawVanillaPanel`, the panel/row/separator/star/pie colour constants, `VANILLA_HOLD_OVERLAY_COLOR`.

### Reviewer findings (R)
- [x] R1 (low). Button accent was a white sprite tinted by a colour from Java, so editing the PNG could not change the tint. Fix: `button_accent_active.png` and `button_accent_break.png` carry their own colour and alpha; `drawTinted` and `VANILLA_ACCENT_ALPHA` deleted; `ButtonState` holds the accent sprite.
- [x] R2 (low). Checkbox reused `WidgetSprites` with "enabled" meaning "checked". Fix: explicit `checkboxSprite(checked, hovered)`.
- [ ] R3 (info). The HUD hold bar (`HoldActionOverlay`) is still three fills. It has no vanilla/classic split and is not part of the roster screen. Decide whether it should get sprites.
- [ ] R4 (info). `CLAUDE.md` describes the Forge 1.20.1 branch but this tree is `main` (NeoForge 1.21.1). `blitSprite` and the `gui/sprites` atlas do not exist in 1.20.1, so this change needs a different approach there.

Reviewer confirmed by pixel comparison that the panel, rows, separator, stars, checkbox and all 64 pie frames match the old fills exactly, and found no classic-style regressions or state leaks.

### Final pass (S2, R2) before 1.4.3
- [x] S5 (nit). `ResourceLocation` import in `PreviewPane` was out of order. Fixed.
- [x] R5 (info). Classic cooldown pie is quantised to 64 frames, so it can differ from the old continuous sweep by up to 5 of 81 pixels, always showing slightly more. Accepted.
- [ ] R6 (low). `button_hold_progress`, the accent sprites and the separator are stretched to the drawn size. Identical to the old fills while they are solid colours; a gradient or pattern painted into them would squash into the filled width rather than be revealed. Revisit only if those sprites get patterned art.
- [x] Second reviewer found no bugs: ids, overloads, nine-slice at short heights, state mapping, frame index, null accent, render state and classic paths all checked.
- [x] Version bumped to 1.4.3; CHANGELOG.md rewritten for 1.4.3.

### Open
- [ ] Visual check of the vanilla and classic roster screen in-game (not run; only build-verified).
- [ ] Project Problems export into `claude_reference/problems` before the next deploy.

# Icy's Better Horses compatibility 1.5.0 (main)

Built against Better Horses 2.5.1 (file 10690166) and Icy's Lib 1.2.0 (file 10655103). `./gradlew build` passes. Sources: self-audit (S), scripted scenarios on a throwaway game-test server with both mods loaded (T), and an independent reviewer (R).

## Fixed
- [x] 1. (T) A horse that died hitched left its cart in the world and also kept it in the death snapshot. The cart is now parked before the snapshot is taken.
- [x] 2. (T) `dropLootOnDeath` left `BH_Gear`, `BH_Banner` and `BH_Chest` in the snapshot. They are now stripped.
- [x] 3. (T) Better Horses' own Kindred mixins target `materializeFresh` and `KindredData`, which do not exist on main, so its tracker was never told about summons. Kindred now calls `HorseTracker.adoptRevived` itself.
- [x] 4. (T) A copy already replaced by the whistle could take over `BondEntityIndex` when it loaded. Copies that `HorseTracker.isStale` flags are now cancelled on join and never snapshotted on leave.
- [x] 5. (T) A horse revived from the Better Horses menu stayed dead in the bond, which blocked snapshot updates. A living pet joining the world clears `diedAt`.
- [x] 6. (T) `Bond.entityType` never followed a conversion from `minecraft:horse` to a breed. Snapshots, offline snapshots and the roster preview now carry the live type.
- [x] 7. (T) Summon left the horse on Stay, Wander or Return Home. `wake` sets Follow.
- [x] 8. (S) Better Horses chest contents were sent in every roster sync. `BH_Chest` and `BH_CartChest` are now excluded from the preview.
- [x] 9. (R, high) Logging out or stopping the server during a pet's death animation replaced the good death snapshot with one taken after the drops ran, losing Better Horses gear or duplicating a saddle. `flushLoadedSnapshots` now skips dying pets.
- [x] 10. (R, high) With `dropLootOnDeath` off, a horse revived from the Better Horses menu came back without gear, and clearing `diedAt` let that bare horse overwrite the full snapshot. Its saddle, armor, gear, banner and chest are now restored from the death snapshot.
- [x] 11. (R, low) A pet revived while its owner is offline kept its offline death record. It is now cleared.
- [x] 12. (R, nit) Better Horses NBT keys moved from `EntityEvents` into `BetterHorsesCompat`.
- [x] 13. (user report) A horse ran off right after auto-mounting. V is both the summon key and the Better Horses gear-up key, and key repeats from the summon hold shifted gears. Gear-up clicks are now discarded until the summon key is released, unless the press started while riding.

## Checked
- 15 of 15 scenario checks pass with the change. The same script against the previous code fails the follow, cart, tracker, revive and stale-copy checks, then stops on the broken state before reaching the loot and type checks.
- The scenarios used a fake player and are not part of the repo.

## Open
- [ ] (R, low, accepted) If Kindred's respawn is rejected by the level, Better Horses has already dropped its own death record, so only Kindred can retry. `adoptRevived` must run first to pass the stale check.
- [ ] (R, nit, accepted) A hitched horse, or one that dropped its gear, that died before updating to 1.5.0 can still duplicate those items once when revived. Not worth migration code.
- [ ] (R, nit, accepted) If another mod revives a stripped horse while its owner is offline, its items are not restored. Better Horses cannot do this.
- [ ] In-game check: with `dropLootOnDeath` off, kill a fully geared, hitched horse, revive it from the Better Horses menu, relog, then check its inventory and the parked cart.
- [ ] In-game check with a real client: roster preview of breed horses, auto-mount, stagecoach storage across dismiss and summon, summon from an unloaded chunk.
- [ ] Hitched horses do not walk to the player on a nearby summon, because Better Horses freezes them (accepted).
- [ ] Reviving through the Better Horses menu bypasses Kindred's revival cooldown (accepted).
- [ ] A disowned horse tamed by someone else can still be summoned by its former owner. Affects any mod that transfers ownership.
- [x] (R, kept by choice) Holding V while riding the active bonded horse starts a dismiss hold, so holding it to gear up for a second (default) dismisses the horse and drops the rider. Existed before the gear-up fix. Found by reading the code.
- [ ] (R, nit) Opening and closing a screen while still holding V after an auto-mount ends the gear-up guard early.
- [ ] G opens both the Kindred roster and the Better Horses horse list by default.
- [ ] In-game check: hold V through an auto-mount and confirm the horse stands still, then release and tap V to gear up.
- [ ] 1-20-1 needs its own pass.

Reviewer verdict after fixes: approved. Gear-up fix (13) reviewed separately: approved.

# Phantom Surfing compatibility 1.5.0 (main)

Built against Phantom Surfing 0.3.0 (file 10610795). `./gradlew build` passes. Its classes are package-private, so `PhantomSurfingCompat` reads the owner and hook mode from the entity's saved data and needs no compile dependency.

## Fixed
- [x] 1. Tamed phantoms had no owner Kindred could read, so bonding was refused.
- [x] 2. A nearby summon reported success while the phantom stayed put, because it ignores navigation. Pets that cannot walk now teleport.
- [x] 3. Auto-mount and its checkbox did not recognise phantoms. They do now, except in hook mode.
- [x] 4. Phantom Surfing needs NeoForge 21.1.248. Development moved to it, and the new `neo_version_range` keeps the published minimum at 21.1.238. The reviewer confirmed the source still compiles against 21.1.238.
- [x] 5. (R, nit) The `walkRange` config text said every pet in range walks.
- [x] 6. (user report) Auto-mounting a loaded pet pulled the player to the pet. The pet was moved and mounted in the same tick, so the client took control of it before hearing its new position, ignored the move, and sent the old position back. Affected every rideable pet. `teleportSameDim` now recreates the pet on clients at its new position before mounting.
- [x] 7. (R, important) The first version of fix 6 sent the position after mounting, which did nothing for a loaded pet beyond the client's tracking range. A packet replay leaves that client 60 blocks off with the first version and 0 with the current one. Near pets go from 8 blocks off to 0.

## Checked
- 17 of 17 scripted checks pass on a throwaway game-test server with both mods loaded: claim, refusal of wild and other players' phantoms, hook mode, nearby summon, auto-mount (loaded, from snapshot, on revive), dismiss while riding, owner, skin and size kept, death, a wolf still walking, and the client's view of a near and a far phantom and horse after auto-mount. They used a fake player and are not part of the repo.

## Open
- [x] (kept by choice) Dismissing a phantom in mid-air drops the rider.
- [ ] A painted skin adds about 21 KB per phantom to each roster sync. Kept so the preview shows the right skin.
- [ ] (R, nit) `CLAUDE.md` does not mention the Better Horses or Phantom Surfing adapters, or that an adapter can make a pet rideable.
- [ ] In-game check with a real client: launch on NeoForge 21.1.248, roster preview and checkbox of a painted phantom, flying after an auto-mount.
- [ ] In-game check: summon a near and a far phantom with auto-mount, and a horse with a hitched cart. Confirm the pet comes to the player.
- [ ] (R, nit, accepted) On an auto-mount summon, clients that could see the pet may see it vanish for a frame as it moves.

Reviewer verdict: approved. The auto-mount position fix (6, 7) was reviewed separately: changes requested on the first version, approved on the current one.
