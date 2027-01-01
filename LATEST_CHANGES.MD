### Additions
- Added a draw time. A gun cannot fire until it has been held for its draw time, and the equip animation scales with it. The `irons_artifice:draw_speed_multiplier` attribute changes it, and gun config can set `irons_artifice:draw_time` and `irons_artifice:draw_speed_multiplier`

### Changes
- Blocks that every bullet can break, such as glass, take at least two hits unless the gun has a Breaching Shell Modifier. Blocks with no hardness, such as decorated pots, still break in one
- Gun config can set `irons_artifice:reload_speed_multiplier` and `irons_artifice:camera_recoil_multiplier` on every gun

### Fixes
- Fixed muzzle flashes appearing beside the gun in first person while walking or at a field of view other than 70
- Fixed bullet tracers not starting at the muzzle of the gun, and bending on their way to the target
- Fixed gun sounds using the Friendly Mobs volume slider. Gunshots use the shooter's category, such as Players or Hostile Mobs, and bullet impacts use Ambient/Environment
- Fixed hammer and breech sounds playing for the wrong gun after swapping guns mid-shot
- Fixed the Frozen Jacket Modifier freezing mobs that are immune to freezing

### API
#### Soft Breaking Changes
- Guns have a draw time of 15 ticks unless they set one with `ShotComponentTemplate.Builder#drawTime`
- `FireOutcome` has a new constant, `DRAW_TIME_ACTIVE`. Exhaustive switches over `FireOutcome` need a case for it
- `FireCycleCue#sound` is deprecated. `FireCycleCue` is now a record of `percent` and `effect`. The `FireCycleCue(percent, sound)` constructor still works, and `sound()` returns a silent sound when the effect is not a sound
  - Record patterns that take a `PlayableSound` no longer compile
- `FireCycleCueStack#playDueCues` now takes `(LivingEntity shooter, float percent, int cueIndex, float pitchMultiplier)`. Sound cues play at the shooter's position with `SoundSource.PLAYERS`
- `MuzzleFlashEmitter` is removed. Call `ClientHelper#handleMuzzleFlash` to show a muzzle flash

#### Additions
- Added `ShotComponents.DRAW_TIME` and `ShotComponents.DRAW_SPEED_MULTIPLIER`, and the matching `IronsArtificeAttributes.DRAW_SPEED_MULTIPLIER`
- Added `FireCycleEffect`, what a `FireCycleCue` does when the fire cycle reaches it. `FireCycleEffect.Sound` plays a sound, and `FireCycleEffect#ejectCasing` ejects a casing particle from the gun model's `ejection_port` bone
- Added `GunShotSoundStack#playGunShotSound(Level, Vec3, SoundSource)`. The overload without a `SoundSource` plays as `AMBIENT`
