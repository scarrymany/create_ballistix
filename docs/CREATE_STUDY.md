# Create 6.0 (NeoForge 1.21.1) — study notes for Create: Ballistix

Studied sources: `Creators-of-Create/Create` branch `mc1.21.1/dev` (6.0.11-dev, Dec 2026) and tag `mc1.21.1-6.0.10`,
`Creators-of-Create/Ponder` (`mc1.21.1/dev`, contains Catnip), `Engine-Room/Flywheel` (`1.21.1/dev`),
`tterrag1098/Registrate` (`1.21.1/dev`), `neoforged/NeoForge` (`1.21.1`).
Paths below are relative to `com.simibubi.create` unless a full package is given.

## 1. Versions and build
| Artifact | Version used by Create 6.0.10 |
|---|---|
| NeoForge | 21.1.219 (ModDevGradle `net.neoforged.moddev` 2.0.141, Java 21) |
| Parchment | 2024.11.17 |
| Registrate | `com.tterrag.registrate:Registrate:MC1.21-1.3.0+67` (maven.ithundxr.dev/snapshots) |
| Ponder | `net.createmod.ponder:ponder-neoforge:1.0.82+mc1.21.1` (maven.createmod.net) |
| Flywheel | `dev.engine-room.flywheel:flywheel-neoforge-api-1.21.1:1.0.6` (+ runtime `flywheel-neoforge-1.21.1`) |
| Vanillin | `dev.engine-room.vanillin:vanillin-neoforge-1.21.1:1.1.3-41` |
| Create | `com.simibubi.create:create-1.21.1:6.0.10-<build>:slim` (maven.createmod.net) |
| JEI | 19.21.0.247 |
Create jar-in-jars Registrate, Ponder and Flywheel, so an addon only needs them at compile time (plus Create at runtime).

License: code MIT, assets (`src/main/resources/assets`) All Rights Reserved. Addons may reference `create:` textures/models by
ResourceLocation at runtime but must not copy the files.

## 2. Registration (Registrate)
- `foundation/data/CreateRegistrate` extends `AbstractRegistrate`. Addons create their own:
  `CreateRegistrate.create(MODID).setTooltipModifierFactory(item -> new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE).andThen(TooltipModifier.mapNull(KineticStats.create(item))))`
  then `registerEventListeners(modBus)`. `setCreativeTab(holder)` assigns subsequent entries to a tab.
- Extra builders: `blockEntity(...)` -> `CreateBlockEntityBuilder` with `.visual(() -> factory, renderNormally)`,
  `.renderer(...)`, `.validBlocks(...)`; `entity(...)` -> `CreateEntityBuilder`; `standardFluid(name[, FluidTypeFactory])`
  (textures `fluid/<name>_still|_flow`); `virtualFluid(...)`; `displaySource/displayTarget(name, supplier)`;
  `paletteStoneBlock(...)`.
- Static helpers: `CreateRegistrate.connectedTextures(() -> CTBehaviour)`, `casingConnectivity((block, cc) -> cc.makeCasing(block, shift))`,
  `blockModel(...)`, `itemModel(...)`.
- `AllBlocks` patterns: `REGISTRATE.block(id, Ctor::new).initialProperties(SharedProperties::stone).properties(...)
  .transform(TagGen.pickaxeOnly()/axeOrPickaxe()).blockstate(BlockStateGen.*).transform(CStress.setImpact(x))
  .item(...).transform(ModelGen.customItemModel()).register()`.
- `foundation/data/BuilderTransformers`: `casing(ct)`, `encasedShaft(casing, ct)`, `encasedCogwheel`, `palettesIronBlock()`...
- `foundation/data/AssetLookup.partialBaseModel(c, p)` -> `block/<name>/block.json`; `customItemModel()` -> `block/<name>/item.json`.
- `AllItems`: `ingredient(name)`, `taggedIngredient(name, tags...)`, `sequencedIngredient(name)` (`SequencedAssemblyItem`).
- Tags: `AllTags.AllBlockTags/AllItemTags`, common metals via `CommonMetal` (`c:ingots/zinc`, `c:ores/zinc`...).
- Creative tabs: plain `DeferredRegister<CreativeModeTab>`; `displayItems` fills from Registrate entries.

## 3. Kinetics
- `content/kinetics/base/KineticBlock` (Block + `IRotate`): `hasShaftTowards`, `getRotationAxis`, `getMinimumRequiredSpeedLevel`.
  Variants: `DirectionalKineticBlock`, `HorizontalKineticBlock`, `RotatedPillarKineticBlock`, `HorizontalAxisKineticBlock`.
- `KineticBlockEntity` (extends `SmartBlockEntity`): `getSpeed()`, `isOverStressed()`, `calculateStressApplied()`,
  `addToGoggleTooltip` already prints stress impact; `tickAudio()` client.
- `GeneratingKineticBlockEntity` for sources.
- Stress values: `api/stress/BlockStressValues.IMPACTS / CAPACITIES` (`SimpleRegistry<Block, DoubleSupplier>`, value at 1 RPM).
  Create's own blocks use `CStress.setImpact(x)` which reads `infrastructure/config/CStress` (config-backed);
  addons register `BlockStressValues.IMPACTS.register(block, () -> configValue)` so the value is configurable.
- Overstress: network marks members `overStressed`, `getSpeed()` returns 0 in logic paths (`KineticBlockEntity#isSpeedRequirementFulfilled`).
- Minimum speed: `IRotate.SpeedLevel` (NONE/SLOW/MEDIUM/FAST) and `KineticBlockEntity#isSpeedRequirementFulfilled()`.

## 4. Smart block entities
- `foundation/blockEntity/SmartBlockEntity` + `BlockEntityBehaviour`: `addBehaviours(list)`, `write/read(tag, registries, clientPacket)`,
  `sendData()`, `notifyUpdate()`, `isVirtual()` (ponder), `invalidate()`, `destroy()`.
- Behaviours: `SmartFluidTankBehaviour.single(be, capacity)`, `FilteringBehaviour`, `ScrollValueBehaviour`,
  `BeltProcessingBehaviour` (`whenItemEnters/whileItemHeld` -> `ProcessingResult.PASS/HOLD`), `DirectBeltInputBehaviour`,
  `TransportedItemStackHandlerBehaviour`.
- Capabilities registered in `RegisterCapabilitiesEvent` (e.g. `MillstoneBlockEntity.registerCapabilities`).

## 5. Goggles
- `api/equipment/goggles/IHaveGoggleInformation#addToGoggleTooltip(List<Component>, boolean sneaking)`;
  `containedFluidTooltip(...)` helper. Text via `foundation/utility/CreateLang` (`CreateLang.translate(...).style(ChatFormatting.GRAY).forGoggles(tooltip[, indent])`).
  Lines are indented by 4 spaces (`IHaveGoggleInformation.spacing`), header gold/gray, values aqua/gold.

## 6. Rendering
- `KineticBlockEntityRenderer` (BER fallback when Flywheel backend is off) using `CachedBuffers.partial(...)` / `SuperByteBuffer`.
- Flywheel visuals: `KineticBlockEntityVisual`, `SingleAxisRotatingVisual.of(partial)` (e.g. millstone cog),
  custom visuals like `PressVisual` implement `SimpleDynamicVisual`/`SimpleTickableVisual`.
- `PartialModel.of(ResourceLocation)` (Flywheel lib) declared in `AllPartialModels`.

## 7. Connected textures
- `AllSpriteShifts` + `foundation/block/connected/CTSpriteShifter.getCT(type, blockTex, connectedTex)`.
- `AllCTTypes.OMNIDIRECTIONAL` = 8x8 sheet (128x128 for 16px tiles), `HORIZONTAL`/`VERTICAL` = 2x2, `RECTANGLE` = 4x4.
  Tile index algorithm in `AllCTTypes#getTextureIndex(CTContext)` — our sheet generator implements the same mapping.
- `EncasedCTBehaviour` for casings, `SimpleCTBehaviour` for glass/windows; `CasingConnectivity#makeCasing`.

## 8. Contraptions
- `content/contraptions/Contraption` (block capture, `assemble`, `addBlocksToWorld`), `AbstractContraptionEntity`,
  `OrientedContraptionEntity` (yaw/pitch for minecarts), `ContraptionType` registry (`api/contraption/ContraptionType`, `AllContraptionTypes`).
  Contraption entities sync via `ContraptionMovePacket`-style deltas designed for slow, anchored motion (bearings, carts, trains).

## 9. Recipes
- `content/processing/recipe/ProcessingRecipe<I, P>`; `StandardProcessingRecipe(IRecipeTypeInfo, ProcessingRecipeParams)`;
  `ProcessingRecipeBuilder`; `HeatCondition.NONE/HEATED/SUPERHEATED`.
- Basin: `content/processing/basin/BasinRecipe` (mixing/compacting). Sequenced: `content/processing/sequenced/SequencedAssemblyRecipe(Builder)`.
- Deploying: `content/kinetics/deployer/DeployerApplicationRecipe`, manual: `ManualApplicationRecipe` (item used on block -> block).
- Datagen API: `api/data/recipe/{MixingRecipeGen, PressingRecipeGen, CrushingRecipeGen, WashingRecipeGen, SequencedAssemblyRecipeGen, MechanicalCraftingRecipeGen, ...}`.

## 10. Fluids
- `AllFluids`: `REGISTRATE.standardFluid(name, SolidRenderedPlaceableFluidType.create(fog, ...))
  .properties(b -> b.viscosity().density()).fluidProperties(...).source(BaseFlowingFluid.Source::new).block().build().bucket().build().register()`.
  Pipes/spouts/drains work on any registered fluid through NeoForge fluid capabilities.

## 11. Display Link
- `api/behaviour/display/DisplaySource` / `DisplayTarget`; base `content/redstone/displayLink/source/SingleLineDisplaySource`.
  Registered as Registrate `displaySource(name, supplier)` and attached to blocks via `DisplaySource.BY_BLOCK` registry (see `AllDisplaySources`).

## 12. Item tooltips
- `foundation/item/ItemDescription` reads `<key>.tooltip.summary`, `.tooltip.condition1..n`, `.tooltip.behaviour1..n`,
  `.tooltip.control1..n`/`.action1..n`; `_word_` = highlighted with the palette (`FontHelper.Palette.STANDARD_CREATE`: gray + gold highlight).
  "Hold [Shift] for Summary" is added automatically by the modifier.

## 13. Ponder
- `net.createmod.ponder.api.registration.PonderPlugin` (`registerScenes(PonderSceneRegistrationHelper<ResourceLocation>)`,
  `registerTags(PonderTagRegistrationHelper<ResourceLocation>)`), registered with `PonderIndex.addPlugin(...)` on client setup.
- Scenes: `(SceneBuilder builder, SceneBuildingUtil util)`; Create wraps with `foundation/ponder/CreateSceneBuilder`
  (`scene.world().setKineticSpeed(...)`, `scene.overlay().showText(...)`). Schematics `.nbt` in `assets/<modid>/ponder/<name>.nbt`.

## 14. GUI
- `net.createmod.catnip.gui.AbstractSimiScreen` (client-only screens, packets to server), `foundation/gui/AllGuiTextures`,
  `widget/ScrollInput` (+ `SelectionScrollInput`), `widget/IconButton` with `AllIcons`.

## 15. Sounds and configs
- `AllSoundEvents`: builder with multiple layered `SoundEntry` variants, `playOnServer(level, pos, volume, pitch)`.
- Configs: `infrastructure/config/AllConfigs` built on `net.createmod.catnip.config.ConfigBase` (server: `CServer` -> `CKinetics` -> `CStress`).

## Decisions taken from this study
See `DECISIONS.md` (contraption vs. custom entity, datagen layout, no Create assets in repo).
