# Compatibility checklist

Every place where MobTweaks depends on Minecraft internals that can change between versions. Work through
this list when updating to a new Minecraft version.

Most names below were checked against the **1.21.11** Mojang mappings, then built against **26.2**. Hooks
added for bees, hives, drowned, herds and rabbits have not yet been confirmed in game.

**How things fail:**

- **Crash:** the game stops at startup with a mixin error that names the target.
- **Compile:** `./gradlew build` fails with "cannot find symbol".
- **Silent:** the game runs, but the feature quietly does nothing or behaves differently. These need in-game testing.

## 1. Mixins

| Mixin | Target | Hook | If it breaks | Feature |
|---|---|---|---|---|
| `MobMixin` | `Mob.checkSpawnRules` | HEAD, cancellable | Crash | Wild cats, cave spiders |
| `MobMixin` | `Mob.canBeLeashed` | HEAD, cancellable | Crash | Slimes on leads (slimes are enemies, which vanilla won't leash). If 26.x slimes override `canBeLeashed`, leads stop working for them |
| `MobMixin` | `Mob.setTarget` | HEAD, cancellable | Crash | Predators, prey fear, wolf packs, light-shy silverfish, trusted slimes |
| `MobMixin` | `Mob.customServerAiStep` | HEAD | Crash | Spiderlings, spider webs, wolf packs, truffle pigs, darting silverfish |
| `MobMixin` | `Mob.finalizeSpawn` | RETURN | Crash | Mother spiders |
| `AnimalMixin` | `Animal.finalizeSpawnChildFromBreeding` | HEAD | Crash | Litters |
| `AnimalMixin` | `Animal.customServerAiStep` | HEAD | Crash | Natural breeding, herds |
| `BeeMixin` | `Bee.customServerAiStep` (Bee overrides it) | HEAD | Crash | All per-tick bee logic |
| `BeePollinateGoalMixin` | `Bee$BeePollinateGoal.findNearbyFlower` (private inner class) | RETURN, cancellable | Crash | Flower constancy |
| `BeehiveBlockEntityMixin` | `BeehiveBlockEntity.isFull` | HEAD, cancellable | Crash | Bigger colonies |
| `BeehiveBlockEntityMixin` | `addOccupant` / `storeBee` / `addBee`, constant `3` | `@ModifyConstant`, `require = 0` | Silent: hives stay at 3 if the limit is checked elsewhere | Bigger colonies |
| `BatMixin` | `Bat.customServerAiStep` | HEAD | Crash | Bats flee danger, guano |
| `ItemEntityMixin` | `ItemEntity.hurtServer` | HEAD, cancellable | Crash | Creepers spare items |
| `SnowballMixin` | `Snowball.onHitEntity` | TAIL | Crash | Snowball damage |
| `PolarBearMixin` | `PolarBear.isFood`, `PolarBear.registerGoals` | HEAD / TAIL | Crash | Polar bear breeding |
| `PhantomMixin` | `Phantom.getAmbientSound` | HEAD, cancellable | Crash | Silent while asleep |
| `PhantomMixin` | `Phantom.tick` calls to `Level.addParticle(ParticleOptions, 6×double)` and `Level.playLocalSound(…, boolean)` | MixinExtras `@WrapWithCondition`, `require = 0` | Silent: perched phantoms keep their wing trail / flap sound | Perched phantoms |
| `client.LlamaRendererMixin` | `LlamaRenderer.extractRenderState(Llama, LlamaRenderState, float)` | TAIL | Crash on client launch only | Llama saddle look |
| `client.LlamaRenderStateMixin` | `LlamaRenderState` (adds a field) | Interface | Crash on client launch only | Llama saddle look |
| `client.LivingEntityRendererMixin` | `LivingEntityRenderer.isEntityUpsideDown` | HEAD, cancellable | Crash on client launch only | Perched phantoms upside down |
| `client.IronGolemModelMixin` | `IronGolemModel.setupAnim(IronGolemRenderState)` | TAIL | Crash on client launch only | Ground slam arm and head pose |
| `client.IronGolemRendererMixin` | `IronGolemRenderer.extractRenderState(IronGolem, IronGolemRenderState, float)` | TAIL | Crash on client launch only | Slam timer in the render state |
| `client.PhantomModelMixin` | `PhantomModel.setupAnim(PhantomRenderState)` | TAIL | Crash on client launch only | Folded wings, slow tail |
| `client.EyesLayerMixin` | `EyesLayer.submit(PoseStack, SubmitNodeCollector, int, S, float, float)` | HEAD, cancellable | Crash on client launch only | No eye glow while asleep |
| `client.PhantomRendererMixin` | `PhantomRenderer.getTextureLocation(PhantomRenderState)`, shadowed `PHANTOM_LOCATION` | HEAD, cancellable | Crash on client launch only | Closed-eyes texture |
| `LlamaMixin` | `Llama.finalizeSpawn` (RETURN), `Llama.canUseSlot` (HEAD, cancellable) | Inject | Crash | Even llama strength, llama saddles |
| `MobMixin` | `Mob.serverAiStep` | TAIL | Crash | Fish ponds, molting chickens, witch covens, iron golem ground slam, slime budding |
| `MineShaftCorridorMixin` | `MineshaftPieces$MineShaftCorridor.maybePlaceCobWeb` (extends `StructurePiece`) | TAIL | Crash | Mineshaft egg sacs |

## 2. Accessors, shadows and name lookups

| Where | Vanilla name | If it breaks |
|---|---|---|
| `MobAccessor` | `Mob.goalSelector`, `Mob.targetSelector` | Crash |
| `BeeAccessor` | `Bee.ticksWithoutNectarSinceExitingHive` | Crash |
| `PhantomAccessor` | `Phantom.moveTargetPoint`, `Phantom.anchorPoint` | Crash |
| `client.IronGolemModelMixin` | `IronGolemModel.head` / `rightArm` / `leftArm` (shadowed) | Crash on client launch |
| `client.IronGolemRenderStateMixin` | `IronGolemRenderState` (adds a field) | Crash on client launch |
| `client.PhantomModelMixin` | `PhantomModel.leftWingBase` / `leftWingTip` / `rightWingBase` / `rightWingTip` / `tailBase` / `tailTip` (shadowed) | Crash on client launch |
| `ClosedEyesTexture` | The eye-glow texture sits next to the base texture as `<name>_eyes.png`; `NativeImage.read/getPixel/setPixel`, `DynamicTexture(Supplier<String>, NativeImage)`, `TextureManager.register` | Silent; logs a warning and sleeping phantoms keep the normal texture |
| `PhantomAI` | Phantom goal class names `PhantomAttackStrategyGoal`, `PhantomSweepAttackGoal` | Silent; logs a warning and phantoms stay vanilla |
| `BatMixin` | `Bat.targetPosition` (shadowed field) | Crash |
| `LlamaMixin` | `Llama.setStrength` (private, shadowed); vanilla max strength 5 | Crash |
| `BeehiveBlockEntityMixin` | `BeehiveBlockEntity.getOccupantCount` (shadowed) | Crash |
| `PassiveEndermen` | Enderman stare goal class name contains `LookForPlayer` | Silent; logs a warning and endermen stay vanilla |
| `BeeForaging` | Pollinate goal found via `Bee`'s goal selector | Silent: flower constancy off |

## 3. Vanilla behaviour the code relies on

These don't fail to build. They only show up as wrong behaviour in game.

| Assumption | Used by | Symptom if it changes |
|---|---|---|
| A bee entering its hive is removed with `RemovalReason.DISCARDED` | Waggle dance, variety bonus | No patch sharing, no extra honey |
| Bee no-nectar timer: go-to-known-flower above 2400 ticks, "tired, go home" above 3600 | Remembered patches, cold | Bees don't fly to patches, or trips end too early or too late |
| Goats and camels (brain AI) still call `super.customServerAiStep` | Herds, natural breeding | These animals ignore both features |
| `finalizeSpawnChildFromBreeding` runs once per breeding, after the first baby exists | Litters | Wrong litter sizes, or none |
| A saddled llama is steered by vanilla's horse riding code (`AbstractHorse`), and saddles equip through the `can_equip_saddle` tag plus `canUseSlot` | Llama saddles | Saddle won't equip, or the llama can't be steered |
| Vanilla `NeutralMob.stopBeingAngry()` clears a wolf's anger, target and persistent anger | Llama riders protected from wolves | A wolf you hit from a llama keeps coming back |
| Rabbit avoid-player goal at priority 4 | Wary rabbits (priority 3) | Vanilla fleeing overrides freezing and sneaking |
| Bee goals: pollinate 4, go home 5, known flower 6, wander 8 | Guard (2), orientation (3), rest (7) | Guards and orientation fight foraging; resting never happens |
| Wolf melee 5, stroll 8; skeleton bow attack 4; animal avoid-on-sight 4 | Wolf packs, skeleton retreat, prey fear | Added goals never run, or override too much |
| Kill credit comes from `LivingEntity.setLastHurtByPlayer(UUID, int)` (the `killed_by_player` loot condition and XP read it), and Fabric's `ALLOW_DEATH` runs before loot is rolled | Sun-kill credit | Burnt phantoms you hit drop nothing |
| A phantom burns only if it can see the sky from its eyes (`isSunBurnTick`) | Phantom perches | Perched phantoms burn |
| `LivingEntityRenderState.isUpsideDown` is set from `isEntityUpsideDown` and flips the model in `setupRotations` | Perched phantoms (client) | They render the right way up |
| Phantom move control steers toward `moveTargetPoint`, blending about 20% per tick | Smarter phantoms (glider speed boost) | Phantoms can't keep up with gliders, or overshoot |
| `FlyingMoveControl` with hover leaves bees without gravity | Resting bees (pushed down manually) | Resting bees sink oddly or float |
| Vanilla squid set their velocity at the end of `Squid.aiStep` (after `super.aiStep`, which moves them) and move by it on the next tick | Squid jets, migration, partners swimming together | Squid stop jetting and migrating (the velocity set at the end of the level tick is overwritten before they move) |
| Silverfish don't override `customServerAiStep`, and only blocks with an infested form (`InfestedBlock.isCompatibleHostBlock`) can hide them | Darting, light-shy silverfish | Silverfish stop darting, or hide in the wrong blocks |
| Squid and glow squid are `AgeableMob`s (`AgeableWaterCreature`) that age up on their own | Squid breeding | Babies can't be made, or never grow up |

## 4. Vanilla APIs called directly

A rename shows up as a compile error, which is easy to fix but needs looking up.

- **Entity classes by package:** `ambient.Bat`, `animal.bee.Bee`, `animal.golem.SnowGolem`, `animal.polarbear.PolarBear`, `monster.Creeper`, `projectile.throwableitemprojectile.Snowball`, `monster.Phantom`. Other mob types are looked up by registry ID in `VanillaRefs` to avoid this.
- **Attributes:** `SCALE`, `FLYING_SPEED`, `SAFE_FALL_DISTANCE`, `FALL_DAMAGE_MULTIPLIER`, `KNOCKBACK_RESISTANCE`.
- **Level and biome:** `Biome.coldEnoughToSnow(BlockPos, int)`, `Level.getSeaLevel`, `Level.isDarkOutside`, `Level.getHeight(Heightmap.Types, x, z)`.
- **Blocks:** `CampfireBlock.isSmokeyPos(Level, BlockPos)`, `BeehiveBlock.HONEY_LEVEL` / `MAX_HONEY_LEVELS`.
- **Phantoms and combat:** `monster.Phantom`, `LivingEntity.isBlocking`, `isFallFlying`, `hasLineOfSight(Entity)`, `doHurtTarget(ServerLevel, Entity)`, `Level.clip(ClipContext)`, `getBrightness(LightLayer.BLOCK, pos)`.
- **Drop chances:** `Mob.setDropChance(EquipmentSlot, float)`, `Mob.getDropChances()`, `DropChances.byEquipment` / `isPreserved` (the 1.21.5+ drop-chance system).
- **Network:** `ClientboundSetActionBarTextPacket` for the drowned messages. 26.2 removed `displayClientMessage`.
- **Tags:** `BlockTags.BEE_ATTRACTIVE`, `SMALL_FLOWERS`, `FLOWERS`, `LEAVES`, `DIRT`; `ItemTags.RABBIT_FOOD`. Entity tag checks use `BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type).is(tag)`, because `EntityType.is(TagKey)` was removed in 26.2.

- **Kittens:** `TamableAnimal.isInSittingPose` / `setInSittingPose` / `isOrderedToSit`; the cat's lying pose (`isLying` / `setLying`, only on the `Cat` class) is called by name through reflection, since `Cat` has moved package between versions; if those methods are renamed, kittens just don't curl up (a warning is logged once), `ServerLevel.getEntity(UUID)`; saved attachment `mobtweaks:kitten_mother` (UUID). Cat goals: sit-when-ordered at priority 2 outranks both kitten goals.
- **Slimes:** slime goals (attack, random direction, keep jumping) use MOVE/LOOK/JUMP flags; the merge goal (priority 1) and rancher goal (2) override them, and the calm-hop goal (4, MOVE + JUMP) replaces vanilla's keep-jumping goal only while the slime has no target, so vanilla's hopping still drives fights; `monster.cubemob.Slime.getSize()` and `setSize(int, boolean)` (moved from `monster` in 26.2, now extending `AbstractCubeMob`) (also sets health, speed and damage for the size); saved attachments `mobtweaks:slime_growth` (int), `mobtweaks:slime_well_fed_until` (long), `mobtweaks:slime_next_bud` (long), `mobtweaks:slime_fondness` (map of player UUID string to count), `mobtweaks:slime_bound` (bool), and `mobtweaks:slime_trusted` / `mobtweaks:slime_ranchers` (UUID lists, `UUIDUtil.CODEC.listOf()`). Trusted slimes rely on slime touch damage coming from the slime itself as the damage source. Assumes a dying slime's pieces appear at its body within 3 seconds of death (vanilla splits when the body is removed, about 1 second after death); if that changes, marked slimes split the vanilla way.
- **Iron golems:** `client.model.animal.golem.IronGolemModel` fields `head`, `rightArm`, `leftArm`; `world.entity.animal.golem.IronGolem`; synced attachment `mobtweaks:golem_slam` (`VAR_LONG`, not saved).
- **Shulkers:** `levelgen.feature.Feature(Codec)` with `place(FeaturePlaceContext)`, registered in `BuiltInRegistries.FEATURE`; `NoneFeatureConfiguration.CODEC`; `Heightmap.Types.OCEAN_FLOOR_WG`; `WorldGenLevel.getLevel()` and `addFreshEntityWithPassengers` (as End cities place their shulkers); worldgen JSON `mobtweaks:outer_island_shulker` added to `minecraft:end_highlands` and `minecraft:end_midlands`.
- **Witches:** `projectile.throwableitemprojectile.ThrownSplashPotion(Level, LivingEntity, ItemStack)`, `Projectile.spawnProjectileUsingShoot(ProjectileFactory, ServerLevel, ItemStack, LivingEntity, double, double, double, float, float)`, `PotionContents.createItemStack(Item, Holder<Potion>)`. A witch drinking holds a potion in her main hand (used to skip heals mid-drink).
- **Silverfish:** `InfestedBlock.isCompatibleHostBlock` / `infestedStateByHost` (static), `GameRules.MOB_GRIEFING` read with `getGameRules().get(...)`, `Level.getBrightness(LightLayer.BLOCK, pos)`; worldgen JSON `mobtweaks:ore_infested_damp` (configured and placed feature, `minecraft:ore` format) added to `minecraft:dripstone_caves` and `minecraft:lush_caves`.
- **Fish:** `animal.fish.AbstractFish`, `AbstractSchoolingFish`, `EntityType.spawn(ServerLevel, BlockPos, EntitySpawnReason)`, `Mob.setPersistenceRequired`, `SoundType.FROGSPAWN`, `SoundEvents.FISH_SWIM`, `ParticleTypes.SPLASH`.
- **Llama saddle layer:** `SimpleEquipmentLayer` (6-argument constructor), `EquipmentClientInfo.LayerType.LLAMA_BODY`, `ModelLayers.LLAMA_DECOR` / `LLAMA_BABY_DECOR`, `LlamaModel(ModelPart)`, `EntityRendererProvider.Context.getEquipmentRenderer()` / `bakeLayer`.
- **Saddle equipment asset:** `assets/minecraft/equipment/saddle.json` replaces vanilla's file (its layers plus `llama_body`). If vanilla adds a saddle layer for a new mob, copy it in here, or that mob's saddle goes invisible. A resource pack that replaces `saddle.json` hides the llama saddle.

## 5. Known changes coming in later versions

- **26.3: brewing becomes data-driven.** The Haste and Luck recipes are registered in code through Fabric's `FabricPotionBrewingBuilder` (`SilverfishScales`, `TrufflePigs`). On 26.3+ they should move to data files.
- **Worldgen JSON** (`data/mobtweaks/worldgen/`) uses the 26.2 block-state format (`"Name"`). Check this after any worldgen format change.

## 6. Optional mod integrations

| Mod | What's used (through reflection, only when installed) | If it breaks |
|---|---|---|
| Entity Model Features (`entity_model_features`) | `traben.entity_model_features.EMFAnimationApi`: `registerVanillaModelCondition(Function)`, `registerSingletonAnimationVariable(String, String, String, BooleanSupplier)`, `getCurrentEntity()`. Assumes EMF's entity view is the entity object itself | Silent; logs a warning, and sleeping phantoms keep the pack's animations |

## 7. Fabric API

Events used (squid tracking, ink, breeding included): `ServerEntityEvents.ENTITY_LOAD` / `ENTITY_UNLOAD`, `ServerLivingEntityEvents.ALLOW_DAMAGE` / `AFTER_DAMAGE` / `AFTER_DEATH`, `ServerTickEvents.END_LEVEL_TICK` / `END_SERVER_TICK`, `UseEntityCallback`, `LootTableEvents.MODIFY` / `MODIFY_DROPS`, `BiomeModifications`, `CreativeModeTabEvents`, `FabricPotionBrewingBuilder.BUILD`, and the data attachment API (`AttachmentRegistry`, `AttachmentSyncPredicate`) for the perched flag and spiderling age. These are stable public APIs, but check Fabric's changelog when bumping `fabric_api_version`.
