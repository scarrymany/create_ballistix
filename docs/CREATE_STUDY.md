# Как устроена графика Create 6.0.10

Визуальный разбор для Create: Ballistix 1.2.0 от 12 декабря 2026 года. Источник измерений — клиентский JAR `com.simibubi.create:create-1.21.1:6.0.10-281:slim`, который выбрал [этот проект](../gradle.properties). В журнале загрузки Create сообщает коммит [c308d00](https://github.com/Creators-of-Create/Create/tree/c308d004788fce2998bf41653f6d39412b6fc8ed). Сверялся с [репозиторием Create](https://github.com/Creators-of-Create/Create). При расхождении использовал ресурсы установленной сборки.

[Каталог Create в локальной галерее](../art/qa/redesign/index.html#create) · [Правила для Ballistix](STYLE_GUIDE.md) · [Результаты проверки](VISUAL_REVIEW.md)

## От полного набора к аналогам

В JAR есть 643 файла состояний, 1 901 модель блока и 775 предметных моделей. Часть JSON описывает детали, шаблоны или отдельные виды одной вещи. В реестре клиента 699 предметов. Сначала сравнивал их [общий силуэт и тон](../art/qa/redesign/create/all.png) со [старой вкладкой Ballistix](../art/qa/redesign/before/catalogue.png). Затем отбирал аналоги по задаче, габариту и материалу. Два или три ориентира для каждой из 70 позиций перечислены в [таблице](visual_coverage.csv).

* [Все 643 блока](../art/qa/redesign/create/blocks.csv) проверены по состоянию по умолчанию. 608 дали видимые базовые грани. У 29 способ отображения отличается от `MODEL`. Ещё шесть базовых видов без окружения не дают картинки. В их числе вал, обе шестерни, труба, панель и технический контроллер. В таблице есть ссылки на сцены, предметный вид панели и отметки для невидимых блоков.
* [Статический просмотрщик](../art/qa/redesign/create/models/index.csv) смог собрать 2 466 из 2 676 JSON. Из оставшихся 210 клиент отдельно показал 164 модели и 24 шаблона через потомков с заданными материалами. [Протокол](../art/qa/redesign/create/probe/models.csv) содержит фактический ID и число граней после загрузки. Масштаб на этих трёх технических листах подобран по границам детали.
* Остальные 22 строки включают 15 описаний без своей геометрии, три незаполненных шаблона и четыре старые накладки пути, ссылающиеся на отсутствующую `create:block/track`. В клиенте эти четыре самостоятельные модели не зарегистрированы. Загружаются `block/track_overlay/assembling` и `block/track_overlay/station`. Проверка есть в [выгрузке клиента](../art/qa/redesign/create/probe/overlay.txt). Жидкости видны в мире, текстурные и трансформационные шаблоны проверены в составе родственных объектов там, где такой объект существует. Полный [список исключений](../art/qa/redesign/exceptions.csv) отделяет эти случаи от прямых рендеров.
* 699 реальных предметов Create сняты при ×1 и ×7. При увеличении исходный размер пикселя сохраняется в отдельном тесте с ближайшим соседом. Рендер в GUI ×7 вновь проецирует модель, поэтому он может показать более тонкую кромку.

## Масштаб и контраст

У Create 961 PNG в `textures/block` со всеми подкаталогами. 669 имеют размер 16 × 16, 179 — 32 × 32, 43 — 64 × 64, 26 — 128 × 128, 39 — 16 × 32. Ещё пять имеют другие размеры. В `textures/item` 110 из 122 имеют размер 16 × 16, десять — 32 × 32, два — 64 × 64. Большой файл может быть сеткой связанных граней или лентой анимации. Масштаб нужно устанавливать по UV и метаданным.

Для сравнения ниже взяты только самостоятельные файлы 16 × 16. Цвета посчитаны по различным RGBA вместе с прозрачностью. Переход — доля пар соседних пикселей с разным RGBA из 480 горизонтальных и вертикальных пар. Границы прозрачности тоже учитываются. Квартили взяты по отсортированным значениям с индексом `floor((n−1) × q)`. Одна ступень оттенка и смена материала дают по одному переходу, поэтому эта величина сама по себе не описывает силу контраста.

| Набор 16 × 16 | Файлов | Цветов, Q1 / медиана / Q3 | Переходы, медиана |
|---|---:|---:|---:|
| Create, блоки | 669 | 9 / 12 / 18 | 64,4% |
| Create, предметы | 110 | 9 / 11 / 15 | 39,0% |
| Ballistix, блоки | 111 | 8 / 11 / 15 | 49,4% |
| Ballistix, предметные PNG с масками | 19 | 9 / 10 / 12 | 43,8% |

Для каждого видимого пикселя посчитал `0,21 R + 0,72 G + 0,07 B` в шкале 0–255. В таблице округлены 10-й и 90-й процентили. Так единичная точка блика не определяет весь диапазон. Это оценка яркости текстур до освещения.

| Текстура | Цветов RGBA | P10–P90 | Переходы |
|---|---:|---:|---:|
| Андезитовый корпус Create | 19 | 62–134 | 73,3% |
| Латунный корпус Create | 17 | 33–206 | 70,2% |
| Железнодорожный корпус Create | 18 | 38–206 | 61,9% |
| Бок пресса Create | 20 | 62–134 | 67,7% |
| Промышленное железо Create | 11 | 52–98 | 70,6% |
| Дюралевый корпус | 24 | 39–182 | 73,5% |
| Вольфрамовый корпус | 13 | 46–125 | 62,1% |
| Боксит, основной вид | 14 | 79–130 | 82,3% |
| Бокситовый кирпич | 15 | 79–122 | 83,3% |
| Точный механизм Create | 17 | 57–247 | 53,5% |
| Незавершённая плата | 12 | 41–196 | 44,2% |
| Готовая плата | 20 | 41–207 | 54,8% |
| Латунный слиток Create | 10 | 57–233 | 37,5% |
| Дюралевый слиток | 10 | 71–231 | 43,8% |
| Вольфрамовый слиток | 10 | 43–161 | 44,0% |

У боксита много небольших переходов при узком разбросе яркости. На стене крупные вкрапления остаются видны, а фон отступает. У тонкого прибора материал легче различить, когда тёмное стекло соседствует с коротким светлым ребром. На сплошном корпусе такой же перепад по всей площади перегружал бы поверхность.

`art/palettes/create_*.gpl` содержат выборки цветов по группам материалов. Они не задают порядок пикселей. Команда `python -I art/tools/extract_palettes.py --check` повторяет выборку напрямую из кэша Gradle либо из каталога `CB_REFERENCE/create_assets`. В этой сборке совпали все 12 файлов. У дюраля холодная тень, у вольфрама тёплая графитовая. Светлый торец и тёмная нижняя плоскость связывают разные формы одного металла.

## Геометрия и инвентарь

Размеры ниже даны в шестнадцатых долях блока. Для подсчёта взята модель предмета после разрешения `parent`. Грани считаются по полям `faces` до отсечения. Отдельные анимированные части мира сюда не прибавлены.

| Модель Create | Элементы / грани | Угол Y в GUI | Масштаб | Наблюдение |
|---|---:|---:|---:|---|
| Mechanical Press | 12 / 54 | 225° | 0,55 | Крышка 2, корпус 12 × 10 × 14, щёки 2 × 12 × 16, шток 4 × 10 × 4. Смещение Y −2. |
| Mechanical Mixer | 22 / 97 | 225° | 0,45 | Весь высокий узел опущен на 2,25. В слоте виден нижний инструмент. |
| Sequenced Gearshift | 6 / 28 | 225° | 0,625 | Сердцевина 14 × 12 × 14 отступает на 1. Крышки толщиной 2, вал шириной 4. |
| Rotation Speed Controller | 7 / 39 | 45° | 0,625 | Под прибор выделена отдельная грань. |
| Stockpile Switch | 2 / 11 | −135° | 0,625 | Панель около 10,1 × 10,1 выступает на 1,95. |
| Mechanical Saw | 7 / 26 | 45° | 0,625 | Поворот открывает рабочую сторону. |
| Depot | 2 / 11 | 225° | 0,625 | Для площадки достаточно опоры и поверхности. |
| Steam Whistle | 8 / 41 | 225° | 0,625 | Узкую форму держат выступающий край и просвет. |
| Speedometer | 8 / 42 | 225° | 0,625 | Контраст сосредоточен на круглом циферблате. |
| Fluid Tank | 14 / 44 | 225° | 0,625 | Окно прерывает массивный силуэт. |

У корпуса Create есть две полосы рамки и тень на первой строке вставки. На камне шов занимает один пиксель, фаска часто прерывается. Два тёмных края на каждой плитке дают на стене неестественно широкую решётку. У пресса лицевая панель отступает на одну единицу относительно кромки. У выключателя панель, наоборот, выступает. Это три разных приёма.

Ванильный `minecraft:block/block` даёт вращение GUI `[30, 225, 0]` и масштаб 0,625. Для большинства новых панелей Ballistix фасад направлен на юг и при таком повороте был скрыт. Развернул предметные виды по назначению. Например, у вычислителя теперь 8 элементов и 41 грань, поворот `[26, 34, 0]`, масштаб 0,665. У двухъярусной камеры — 10 и 51, `[18, 30, 0]` и 0,43. Станку с заготовкой нужны 22 и 104, `[28, −56, 0]` и 0,665. См. [сравнение машин](../art/qa/redesign/families/machines.png).

## Дополнительные ориентиры

| Изученная версия | Примеры | Применение в Ballistix |
|---|---|---|
| [Crafts & Additions, 1.21.1](https://github.com/mrh0/createaddition/tree/68de30dae755a38d156870578de0170662e63542) | `coil`, `brass_motor_sides`, `copper_spool` | Медная намотка считывается за счёт смены освещённых и тёмных рядов. На стойке прибора её видно между опорами. |
| [Steam ’n’ Rails, 1.20/dev](https://github.com/Layers-of-Railways/Railway/tree/cac56b204568aafd9648122bec497c7598144ebe) | `fuel_tank_window_single`, `boiler_side`, `semaphore_arm` | Обод заканчивает ряд. Боковое окно меняет силуэт повторяющейся панели. Эту версию учитывал только как художественный ориентир. |
| [Connected, main](https://github.com/hlysine/create_connected/tree/741c951e7207db902ea18c83af9aa75870a2d833) | `dashboard_frame`, `dashboard_frame_open`, `brake_off`, `brake_on` | При изменении состояния меняется точка внимания. У пульта подсвечивается существующая клавиша, у камеры — дверца. |

[Сравнительный лист](../art/qa/redesign/create/addons.png) остаётся локальным. Установка дополнений не нужна. В игровые ресурсы записаны собственные рисунки и ссылки по ID на ресурсы обязательных зависимостей.

## Технические заметки проекта

Следующие разделы сохраняют исходную памятку по программным API. Для визуальной сверки использованы приведённые выше данные установленного клиента. Пути классов без полного имени относятся к `com.simibubi.create`.

## 1. Versions and build
| Artifact | Version used by Create 6.0.10 |
|---|---|
| NeoForge | 21.1.219 (ModDevGradle `net.neoforged.moddev` 2.0.141, Java 21) |
| Parchment | 2024.11.17 |
| Registrate | `com.tterrag.registrate:Registrate:MC1.21-1.3.0+67` (maven.ithundxr.dev/snapshots) |
| Ponder | `net.createmod.ponder:ponder-neoforge:1.0.82+mc1.21.1` (maven.createmod.net) |
| Flywheel | `dev.engine-room.flywheel:flywheel-neoforge-api-1.21.1:1.0.6` (+ runtime `flywheel-neoforge-1.21.1`) |
| Vanillin | `dev.engine-room.vanillin:vanillin-neoforge-1.21.1:1.1.3-41` |
| Create | `com.simibubi.create:create-1.21.1:6.0.10-281:slim` (maven.createmod.net) |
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
See [DECISIONS.md](../DECISIONS.md) (contraption vs. custom entity, datagen layout, no Create assets in repo).
