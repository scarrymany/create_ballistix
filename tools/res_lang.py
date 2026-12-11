"""Language files: en_us, ru_ru and uk_ua.

Every entry is (key, English, Russian, Ukrainian). Terms follow Create's own official ru/uk translations
(e.g. "корпус"/"корпус" for casing, "Горелка всполоха"/"Пальник пломеня" for the Blaze Burner,
"Инженерные очки"/"Інженерні окуляри" for goggles). Tooltips use Create's ItemDescription format, where
_underscored_ words are highlighted.

Ponder text is read from CBPonderScenes.java (tools/ponder_text.py), so the English always matches the
scenes; the translations below are keyed by that English text and the build fails if one is missing.
"""
from ponder_text import scenes

OUT = {}

M = "create_ballistix"

# ---------------------------------------------------------------- registry names
BLOCKS = [
	("wolframite_ore", "Wolframite Ore", "Вольфрамитовая руда", "Вольфрамітова руда"),
	("deepslate_wolframite_ore", "Deepslate Wolframite Ore", "Вольфрамитоносный глубинный сланец",
		"Глибосланцева вольфрамітова руда"),
	("nitre_ore", "Nitre Ore", "Селитровая руда", "Селітрова руда"),
	("bauxite", "Bauxite", "Боксит", "Боксит"),
	("cut_bauxite", "Cut Bauxite", "Резной боксит", "Тесаний боксит"),
	("cut_bauxite_bricks", "Cut Bauxite Bricks", "Резные бокситовые кирпичи", "Тесана бокситова цегла"),
	("polished_cut_bauxite", "Polished Cut Bauxite", "Полированный резной боксит", "Полірований тесаний боксит"),
	("raw_wolframite_block", "Block of Raw Wolframite", "Блок рудного вольфрамита", "Блок необробленого вольфраміту"),
	("tungsten_block", "Block of Tungsten", "Вольфрамовый блок", "Блок вольфраму"),
	("duralumin_block", "Block of Duralumin", "Дюралевый блок", "Блок дюралю"),
	("duralumin_casing", "Duralumin Casing", "Дюралевый корпус", "Дюралевий корпус"),
	("tungsten_casing", "Tungsten Casing", "Вольфрамовый корпус", "Вольфрамовий корпус"),
	("duralumin_framed_glass", "Duralumin Framed Glass", "Стекло в дюралевой раме", "Скло в дюралевій рамі"),
	("duralumin_encased_shaft", "Duralumin Encased Shaft", "Вал в дюралевом корпусе", "Облицьований дюралем вал"),
	("duralumin_encased_cogwheel", "Duralumin Encased Cogwheel", "Шестерня в дюралевом корпусе",
		"Облицьована дюралем шестірня"),
	("duralumin_encased_large_cogwheel", "Duralumin Encased Large Cogwheel",
		"Большая шестерня в дюралевом корпусе", "Облицьована дюралем велика шестірня"),
	("launch_plating", "Launch Plating", "Стартовая обшивка", "Стартова обшивка"),
	("propellant_caster", "Propellant Caster", "Заливщик топлива", "Заливальник палива"),
	("curing_chamber", "Curing Chamber", "Камера отверждения", "Камера затвердіння"),
	("nozzle_lathe", "Nozzle Lathe", "Токарный станок для сопел", "Токарний верстат для сопел"),
	("solid_rocket_motor", "Solid Rocket Motor", "Твердотопливный двигатель", "Твердопаливний двигун"),
	("liquid_rocket_engine", "Liquid Rocket Engine", "Жидкостный ракетный двигатель", "Рідинний ракетний двигун"),
	("liquid_fuel_tank", "Liquid Fuel Tank", "Топливный бак", "Паливний бак"),
	("fin_section", "Fin Section", "Секция стабилизаторов", "Секція стабілізаторів"),
	("stage_separator", "Stage Separator", "Разделитель ступеней", "Роздільник ступенів"),
	("guidance_module", "Guidance Module", "Модуль наведения", "Модуль наведення"),
	("nose_cone", "Nose Cone", "Носовой обтекатель", "Носовий обтічник"),
	("he_warhead", "HE Warhead", "Фугасная боеголовка", "Фугасна боєголовка"),
	("cluster_warhead", "Cluster Warhead", "Кассетная боеголовка", "Касетна боєголовка"),
	("incendiary_warhead", "Incendiary Warhead", "Зажигательная боеголовка", "Запальна боєголовка"),
	("bunker_buster_warhead", "Bunker Buster Warhead", "Бетонобойная боеголовка", "Бетонобійна боєголовка"),
	("mining_charge_warhead", "Mining Charge Warhead", "Горнопроходческая боеголовка", "Гірничопрохідницька боєголовка"),
	("launch_pad", "Launch Pad", "Стартовая площадка", "Стартовий майданчик"),
	("launch_rail", "Launch Rail", "Пусковая направляющая", "Пускова напрямна"),
	("umbilical_mast", "Umbilical Mast", "Заправочная мачта", "Заправна щогла"),
	("launch_controller", "Launch Controller", "Пульт запуска", "Пульт запуску"),
	("targeting_computer", "Targeting Computer", "Вычислитель наведения", "Обчислювач наведення"),
	("blast_deflector", "Blast Deflector", "Газоотбойник", "Газовідбійник"),
	("silo_hatch", "Silo Hatch", "Люк шахты", "Люк шахти"),
	("radar_dish", "Radar Dish", "Радарная антенна", "Радарна антена"),
	("telemetry_receiver", "Telemetry Receiver", "Приёмник телеметрии", "Приймач телеметрії"),
	("launch_clamp", "Launch Clamp", "Стартовый захват", "Стартовий захват"),
	("warning_siren", "Warning Siren", "Сирена оповещения", "Сирена оповіщення"),
	("drone_dock", "Drone Dock", "Станция дрона", "Станція дрона"),
	("decoy_dispenser", "Decoy Dispenser", "Отстрел ловушек", "Відстріл пасток"),
	("interceptor_launcher", "Interceptor Launcher", "Пусковая установка перехватчиков",
		"Пускова установка перехоплювачів"),
	("air_defence_console", "Air Defence Console", "Пульт ПВО", "Пульт ППО"),
	("drone_jammer", "Drone Jammer", "Глушилка дронов", "Глушилка дронів"),
	("rocket_fuel", "Rocket Fuel", "Ракетное топливо", "Ракетне паливо"),
	("propellant_slurry", "Propellant Slurry", "Топливная масса", "Паливна маса"),
]

ITEMS = [
	("raw_wolframite", "Raw Wolframite", "Рудный вольфрамит", "Необроблений вольфраміт"),
	("crushed_raw_wolframite", "Crushed Raw Wolframite", "Дроблёный рудный вольфрамит",
		"Подрібнений необроблений вольфраміт"),
	("tungsten_ingot", "Tungsten Ingot", "Вольфрамовый слиток", "Вольфрамовий злиток"),
	("tungsten_nugget", "Tungsten Nugget", "Кусочек вольфрама", "Вольфрамовий самородок"),
	("duralumin_ingot", "Duralumin Ingot", "Дюралевый слиток", "Дюралевий злиток"),
	("duralumin_nugget", "Duralumin Nugget", "Кусочек дюраля", "Дюралевий самородок"),
	("duralumin_sheet", "Duralumin Sheet", "Дюралевый лист", "Дюралевий лист"),
	("nitre", "Nitre", "Селитра", "Селітра"),
	("rocket_nozzle_blank", "Nozzle Blank", "Заготовка сопла", "Заготовка сопла"),
	("rocket_nozzle", "Rocket Nozzle", "Ракетное сопло", "Ракетне сопло"),
	("guidance_circuit", "Guidance Circuit", "Плата наведения", "Плата наведення"),
	("incomplete_guidance_circuit", "Incomplete Guidance Circuit", "Незаконченная плата наведения",
		"Незавершена плата наведення"),
	("target_designator", "Target Designator", "Целеуказатель", "Цілевказівник"),
	("packed_rocket", "Packed Rocket", "Собранная ракета", "Зібрана ракета"),
	("recon_drone", "Recon Drone", "Разведывательный дрон", "Розвідувальний дрон"),
	("drone_tablet", "Drone Tablet", "Планшет оператора дрона", "Планшет оператора дрона"),
	("interceptor", "Interceptor", "Ракета-перехватчик", "Ракета-перехоплювач"),
	("rocket_scrap", "Rocket Scrap", "Ракетный лом", "Ракетний брухт"),
	("rocket_fuel_bucket", "Rocket Fuel Bucket", "Ведро ракетного топлива", "Відро ракетного палива"),
	("propellant_slurry_bucket", "Propellant Slurry Bucket", "Ведро топливной массы", "Відро паливної маси"),
]

ENTITIES = [
	("rocket", "Rocket", "Ракета", "Ракета"),
	("stage_debris", "Spent Stage", "Отработавшая ступень", "Відпрацьований ступінь"),
	("submunition", "Submunition", "Суббоеприпас", "Суббоєприпас"),
	("recon_drone", "Recon Drone", "Разведывательный дрон", "Розвідувальний дрон"),
	("cargo_drop", "Parachute Drop", "Груз на парашюте", "Вантаж на парашуті"),
	("interceptor", "Interceptor", "Ракета-перехватчик", "Ракета-перехоплювач"),
	("decoy_flare", "Decoy Flare", "Тепловая ловушка", "Теплова пастка"),
	("rocket_debris", "Rocket Debris", "Обломок ракеты", "Уламок ракети"),
]

SOUNDS = [
	("countdown_beep", "Countdown beeps", "Сигнал отсчёта", "Сигнал відліку"),
	("countdown_final", "Countdown ends", "Отсчёт завершён", "Відлік завершено"),
	("ignition", "Rocket engine ignites", "Двигатель зажигается", "Двигун запалюється"),
	("engine_loop", "Rocket engine roars", "Ревёт ракетный двигатель", "Реве ракетний двигун"),
	("engine_far", "Distant rocket rumbles", "Вдали гудит ракета", "Вдалині гуде ракета"),
	("solid_motor_loop", "Solid motor burns", "Горит твердотопливный двигатель", "Горить твердопаливний двигун"),
	("staging", "Rocket stage separates", "Отделяется ступень", "Відокремлюється ступінь"),
	("whistle", "Rocket whistles", "Свист ракеты", "Свист ракети"),
	("explosion_near", "Warhead explodes", "Взрыв боеголовки", "Вибух боєголовки"),
	("explosion_far", "Distant explosion", "Далёкий взрыв", "Далекий вибух"),
	("explosion_crack", "Blast cracks", "Резкий хлопок взрыва", "Різкий ляск вибуху"),
	("explosion_distant", "Far-off boom rolls", "Далёкий раскат взрыва", "Далекий гуркіт вибуху"),
	("fire_crackle", "Fire crackles", "Трещит огонь", "Тріщить вогонь"),
	("shockwave", "Shockwave passes", "Проходит ударная волна", "Проходить ударна хвиля"),
	("debris", "Debris falls", "Падают обломки", "Падають уламки"),
	("siren", "Siren wails", "Воет сирена", "Виє сирена"),
	("caster_pour", "Caster pours", "Заливщик льёт массу", "Заливальник ллє масу"),
	("lathe_cut", "Lathe cuts", "Станок точит", "Верстат точить"),
	("curing_hiss", "Curing chamber hisses", "Шипит камера отверждения", "Шипить камера затвердіння"),
	("hatch_move", "Silo hatch moves", "Движется люк шахты", "Рухається люк шахти"),
	("radar_ping", "Radar pings", "Сигнал радара", "Сигнал радара"),
	("clamp_release", "Launch clamps release", "Раскрываются захваты", "Розкриваються захвати"),
	("umbilical_detach", "Umbilical detaches", "Отстыковывается заправочная мачта", "Від'єднується заправна щогла"),
	("designator_mark", "Target marked", "Цель отмечена", "Ціль позначено"),
	("drone_rotor", "Drone buzzes", "Жужжит дрон", "Дзижчить дрон"),
	("drone_feed_static", "Video static hisses", "Шипят помехи видеосигнала", "Шиплять завади відеосигналу"),
	("drone_battery_low", "Drone battery beeps", "Пищит батарея дрона", "Пищить батарея дрона"),
	("interceptor_launch", "Interceptor launches", "Стартует перехватчик", "Стартує перехоплювач"),
	("intercept_burst", "Rocket shot down", "Ракета сбита", "Ракету збито"),
	("decoy_flare", "Decoy flare fired", "Отстрел ловушки", "Відстріл пастки"),
]

# ---------------------------------------------------------------- everything else (full keys)
MISC = [
	("itemGroup.create_ballistix.main", "Create: Ballistix", "Create: Ballistix", "Create: Ballistix"),
	("key.categories.create_ballistix", "Create: Ballistix", "Create: Ballistix", "Create: Ballistix"),
	("key.create_ballistix.rocket_cam", "Follow Rocket", "Следить за ракетой", "Стежити за ракетою"),
	("key.create_ballistix.drone_orbit_here", "Drone: Circle Here", "Дрон: кружить здесь", "Дрон: кружляти тут"),
	("key.create_ballistix.drone_strike_here", "Drone: Strike Here", "Дрон: удар сюда", "Дрон: удар сюди"),
	("key.create_ballistix.drone_disconnect", "Drone: Leave Camera", "Дрон: выйти из камеры",
		"Дрон: вийти з камери"),
	("key.create_ballistix.drone_manual", "Drone: Fly by Hand", "Дрон: ручное управление", "Дрон: ручне керування"),
	("key.create_ballistix.drone_vision", "Drone: Camera Mode", "Дрон: режим камеры", "Дрон: режим камери"),
	("key.create_ballistix.drone_photo", "Drone: Take Photo", "Дрон: сделать фото", "Дрон: зробити фото"),
	("item.create_ballistix.drone_photo", "Drone Photo", "Фото с дрона", "Фото з дрона"),
	("gamerule.ballistixBlockDamage", "Ballistix explosions break blocks", "Взрывы Ballistix разрушают блоки",
		"Вибухи Ballistix руйнують блоки"),
	("gamerule.ballistixBlockDamage.description",
		"When off, rocket warheads still hurt entities but leave terrain intact",
		"Если выключено, боеголовки ранят существ, но не разрушают местность",
		"Якщо вимкнено, боєголовки ранять істот, але не руйнують місцевість"),

	("fluid_type.create_ballistix.rocket_fuel", "Rocket Fuel", "Ракетное топливо", "Ракетне паливо"),
	("fluid_type.create_ballistix.propellant_slurry", "Propellant Slurry", "Топливная масса", "Паливна маса"),
	("fluid.create_ballistix.rocket_fuel", "Rocket Fuel", "Ракетное топливо", "Ракетне паливо"),
	("fluid.create_ballistix.propellant_slurry", "Propellant Slurry", "Топливная масса", "Паливна маса"),

	# solid motor names by fill state (SolidRocketMotorBlock / item)
	("block.create_ballistix.solid_rocket_motor.empty", "Empty Solid Rocket Motor", "Пустой твердотопливный двигатель",
		"Порожній твердопаливний двигун"),
	("block.create_ballistix.solid_rocket_motor.uncured", "Uncured Solid Rocket Motor",
		"Неотверждённый твердотопливный двигатель", "Незатверділий твердопаливний двигун"),
	("block.create_ballistix.solid_rocket_motor.cured", "Solid Rocket Motor", "Твердотопливный двигатель",
		"Твердопаливний двигун"),

	# damage
	("death.attack.create_ballistix.blast", "%1$s was blown up by a rocket", "%1$s разорвало ракетой",
		"%1$s розірвало ракетою"),
	("death.attack.create_ballistix.blast.player", "%1$s was blown up by a rocket launched by %2$s",
		"%1$s разорвало ракетой игрока %2$s", "%1$s розірвало ракетою гравця %2$s"),
	("death.attack.create_ballistix.rocket_impact", "%1$s was hit by a rocket", "В %1$s попала ракета",
		"У %1$s влучила ракета"),
	("death.attack.create_ballistix.rocket_impact.player", "%1$s was hit by a rocket launched by %2$s",
		"В %1$s попала ракета игрока %2$s", "У %1$s влучила ракета гравця %2$s"),
	("death.attack.create_ballistix.shrapnel", "%1$s was cut down by shrapnel", "%1$s посекло осколками",
		"%1$s посікло уламками"),
	("death.attack.create_ballistix.shrapnel.player", "%1$s was cut down by shrapnel from %2$s's rocket",
		"%1$s посекло осколками ракеты игрока %2$s", "%1$s посікло уламками ракети гравця %2$s"),
	("death.attack.create_ballistix.rocket_exhaust", "%1$s was burnt to a crisp by rocket exhaust",
		"%1$s испепелило реактивной струёй", "%1$s спопелило реактивним струменем"),
	("death.attack.create_ballistix.rocket_exhaust.player", "%1$s stood under %2$s's rocket at liftoff",
		"%1$s стоял(а) под ракетой игрока %2$s при старте", "%1$s стояв(-ла) під ракетою гравця %2$s на старті"),

	# display sources
	("create_ballistix.display_source.radar_contacts", "Radar Contacts", "Цели на радаре", "Цілі на радарі"),
	("create_ballistix.display_source.telemetry", "Flight Telemetry", "Телеметрия полёта", "Телеметрія польоту"),
	("create_ballistix.display_source.launch_status", "Launch Status", "Статус запуска", "Стан запуску"),

	# controller links (ClickToLinkBlockItem prefixes "create.")
	*[(f"create.ballistix.{b}.{k}", en, ru, uk)
		for b in ("targeting_computer", "telemetry_receiver", "warning_siren")
		for k, en, ru, uk in (
			("set", "Launch Controller selected", "Пульт запуска выбран", "Пульт запуску вибрано"),
			("success", "Linked to the Launch Controller", "Привязано к пульту запуска",
				"Прив'язано до пульта запуску"),
			("clear", "Cleared controller selection", "Выбор пульта сброшен", "Вибір пульта скинуто"),
			("invalid", "No Launch Controller there, placed unlinked", "Там нет пульта запуска, блок не привязан",
				"Там немає пульта запуску, блок не прив'язано"),
			("too_far", "The Launch Controller is too far from here", "Пульт запуска слишком далеко",
				"Пульт запуску задалеко"),
		)],

	# Jade
	("config.jade.plugin_create_ballistix.launch_controller", "Launch Controller status", "Статус пульта запуска",
		"Стан пульта запуску"),
	("config.jade.plugin_create_ballistix.telemetry_receiver", "Telemetry", "Телеметрия", "Телеметрія"),
	("config.jade.plugin_create_ballistix.radar_dish", "Radar contacts", "Цели на радаре", "Цілі на радарі"),

	# JEI / EMI
	("create_ballistix.recipe.lathing", "Nozzle Lathing", "Токарная обработка", "Токарна обробка"),
	("create_ballistix.recipe.casting", "Propellant Casting", "Заливка топлива", "Заливання палива"),
	("create_ballistix.recipe.curing", "Curing", "Отверждение", "Затвердіння"),
	("create_ballistix.jei.lathing.caption", "%s s at 64 RPM", "%s с при 64 об/мин", "%s с при 64 об/хв"),
	("create_ballistix.jei.casting.caption", "Pours %s mB", "Заливает %s мВ", "Заливає %s мВ"),
	("create_ballistix.jei.curing.caption", "%s s on a heated Blaze Burner", "%s с на нагретой горелке всполоха",
		"%s с на нагрітому пальнику пломеня"),

	# Ponder tag
	("create_ballistix.ponder.tag.rocketry", "Rocketry", "Ракетостроение", "Ракетобудування"),
	("create_ballistix.ponder.tag.rocketry.description", "Building, fuelling, aiming and launching rockets",
		"Сборка, заправка, наведение и запуск ракет", "Збирання, заправка, наведення та запуск ракет"),
]

# keys below are prefixed with "create_ballistix."
MOD = [
	# recon drone
	("drone.tuned", "Drone tuned to %s (%s MHz)", "Дрон настроен на %s (%s МГц)", "Дрон налаштовано на %s (%s МГц)"),
	("drone.armed", "Fitted: %s", "Установлено: %s", "Встановлено: %s"),
	("drone.already_armed", "A warhead is already fitted", "Боевая часть уже установлена",
		"Бойову частину вже встановлено"),
	("drone.land_first", "Land the drone first", "Сначала посадите дрон", "Спершу посадіть дрон"),
	("drone.tooltip.channel", "Channel %s, %s MHz", "Канал %s, %s МГц", "Канал %s, %s МГц"),
	("drone.tooltip.battery", "Battery: %s%%", "Батарея: %s%%", "Батарея: %s%%"),
	("drone.tooltip.warhead", "Warhead: ", "Боевая часть: ", "Бойова частина: "),
	("drone.mode.landed", "Landed", "На земле", "На землі"),
	("drone.mode.surveil", "Surveillance", "Наблюдение", "Спостереження"),
	("drone.mode.strike", "Strike", "Удар", "Удар"),
	("drone.mode.return", "Returning", "Возврат", "Повернення"),
	("drone.mode.land", "Landing", "Посадка", "Посадка"),
	("drone.mode.falling", "Falling", "Падение", "Падіння"),
	("drone.mode.deliver", "Delivering", "Доставка", "Доставка"),
	("drone.mode.manual", "Manual", "Ручной", "Ручний"),
	("drone.mode.descent", "Battery empty", "Батарея пуста", "Батарея порожня"),
	("drone.photo_taken", "Photo taken", "Снимок сделан", "Знімок зроблено"),
	("drone.photo_no_paper", "A photo needs a sheet of paper", "Для снимка нужен лист бумаги",
		"Для знімка потрібен аркуш паперу"),
	("drone.has_cargo", "The drone is carrying a package", "Дрон везёт груз", "Дрон везе вантаж"),
	("drone.cargo_dropped", "Drone: package dropped at %s / %s", "Дрон: груз сброшен в %s / %s",
		"Дрон: вантаж скинуто в %s / %s"),
	("drone.cargo_home", "Drone: back on its dock", "Дрон: вернулся на станцию", "Дрон: повернувся на станцію"),

	("dock.drone", "Drone", "Дрон", "Дрон"),
	("dock.package", "Package", "Груз", "Вантаж"),
	("dock.distance", "Distance", "Дистанция", "Відстань"),
	("dock.needed", "Battery needed", "Нужно заряда", "Потрібно заряду"),
	("dock.none", "None", "Нет", "Немає"),
	("dock.empty", "No package", "Груза нет", "Вантажу немає"),
	("dock.charge_rate", "Charging x%s", "Зарядка x%s", "Заряджання x%s"),
	("dock.drone_battery", "Drone battery %s%%", "Батарея дрона %s%%", "Батарея дрона %s%%"),
	("dock.battery", "Battery %s%%", "Батарея %s%%", "Батарея %s%%"),
	("dock.blocks", "%s blocks", "%s блоков", "%s блоків"),
	("dock.send", "Send", "Отправить", "Надіслати"),
	("dock.ready", "Ready to send", "Готов к отправке", "Готовий до відправлення"),
	("dock.sent", "Drone sent: %s blocks to the drop point", "Дрон вылетел: до точки сброса %s блоков",
		"Дрон вилетів: до точки скидання %s блоків"),
	("dock.already_loaded", "A package is already in the dock", "На станции уже лежит груз",
		"На станції вже лежить вантаж"),
	("dock.no_package", "Put a Create package in the dock", "Положите на станцию коробку Create",
		"Покладіть на станцію коробку Create"),
	("dock.no_drone", "Set a landed drone on the dock", "Поставьте дрон на станцию", "Поставте дрон на станцію"),
	("dock.drone_armed", "A drone with a warhead cannot carry cargo", "Дрон с боевой частью не возит грузы",
		"Дрон із бойовою частиною не возить вантажі"),
	("dock.no_target", "Enter the drop point X and Z", "Введите X и Z точки сброса",
		"Введіть X і Z точки скидання"),
	("dock.too_close", "The drop point is too close", "Точка сброса слишком близко", "Точка скидання надто близько"),
	("dock.too_far", "Too far: the dock reaches %1$s blocks", "Слишком далеко: станция достаёт на %1$s блоков",
		"Надто далеко: станція дістає на %1$s блоків"),
	("dock.low_battery", "Not enough battery: the trip takes %2$s%%", "Не хватит заряда: нужно %2$s%%",
		"Не вистачить заряду: потрібно %2$s%%"),

	("tablet.band", "Band", "Диапазон", "Діапазон"),
	("tablet.channel", "Channel", "Канал", "Канал"),
	("tablet.detected", "Other signals", "Другие сигналы", "Інші сигнали"),
	("tablet.no_signal", "No signal on this channel", "Нет сигнала на этом канале", "Немає сигналу на цьому каналі"),
	("tablet.signal", "Signal", "Сигнал", "Сигнал"),
	("tablet.battery", "Battery", "Батарея", "Батарея"),
	("tablet.mode", "Mode", "Режим", "Режим"),
	("tablet.altitude", "Altitude", "Высота", "Висота"),
	("tablet.distance", "Distance", "Дистанция", "Відстань"),
	("tablet.warhead", "Warhead", "Боевая часть", "Бойова частина"),
	("tablet.none", "None", "Нет", "Немає"),
	("tablet.camera", "Camera", "Камера", "Камера"),
	("tablet.surveil", "Surveil", "Слежка", "Стеження"),
	("tablet.return", "Home", "Домой", "Додому"),
	("tablet.land", "Land", "Посадка", "Посадка"),
	("tablet.strike", "Strike", "Удар", "Удар"),
	("tablet.strike_target", "Striking", "Удар по", "Удар по"),
	("tablet.from_designator", "Take the mark from your Target Designator", "Взять отметку целеуказателя",
		"Взяти позначку цілевказівника"),
	("tablet.no_designator", "No Target Designator with a mark in your inventory",
		"В инвентаре нет целеуказателя с отметкой", "В інвентарі немає цілевказівника з позначкою"),
	("tablet.help", "Camera: WASD, Space, Shift, wheel; B hand flight, J mode, K photo; G, H, V",
		"Камера: WASD, пробел, Shift, колесо; B ручной полёт, J режим, K фото; G, H, V",
		"Камера: WASD, пробіл, Shift, коліщатко; B ручний політ, J режим, K фото; G, H, V"),

	("osd.no_signal", "NO SIGNAL", "НЕТ СИГНАЛА", "НЕМАЄ СИГНАЛУ"),
	("osd.low_battery", "LOW BATTERY", "БАТАРЕЯ РАЗРЯЖЕНА", "БАТАРЕЯ РОЗРЯДЖЕНА"),
	("osd.weak_signal", "WEAK SIGNAL", "СЛАБЫЙ СИГНАЛ", "СЛАБКИЙ СИГНАЛ"),
	("osd.strike_confirm", "Press again to confirm the strike", "Нажмите ещё раз, чтобы подтвердить удар",
		"Натисніть ще раз, щоб підтвердити удар"),
	("osd.strike_sent", "Striking %s %s %s", "Удар по %s %s %s", "Удар по %s %s %s"),
	("osd.orbit_set", "Circling %s %s %s", "Кружу над %s %s %s", "Кружляю над %s %s %s"),
	("osd.no_point", "Nothing under the crosshair", "Под перекрестием ничего нет", "Під перехрестям нічого немає"),
	("osd.body_hit", "You were hit: link dropped", "Вас ранили: связь с дроном прервана",
		"Вас поранено: зв'язок із дроном перервано"),
	("osd.battery_empty", "BATTERY EMPTY: LANDING", "БАТАРЕЯ ПУСТА: ПОСАДКА", "БАТАРЕЯ ПОРОЖНЯ: ПОСАДКА"),
	("osd.manual_on", "Hand flight: WASD, Space, Shift, Sprint", "Ручной полёт: WASD, пробел, Shift, бег",
		"Ручний політ: WASD, пробіл, Shift, біг"),
	("osd.manual_off", "Autopilot: circling here", "Автопилот: кружу здесь", "Автопілот: кружляю тут"),
	("osd.vision.day", "Camera: day", "Камера: дневная", "Камера: денна"),
	("osd.vision.night", "Camera: night vision", "Камера: ночное видение", "Камера: нічне бачення"),
	("osd.vision.thermal", "Camera: thermal", "Камера: тепловизор", "Камера: тепловізор"),
	("osd.vision_short.day", "DAY", "ДЕНЬ", "ДЕНЬ"),
	("osd.vision_short.night", "NV", "НВ", "НБ"),
	("osd.vision_short.thermal", "IR", "ИК", "ІЧ"),

	# rocket errors
	("rocket.error.no_pad", "No Launch Pad next to the controller", "Рядом с пультом нет стартовой площадки",
		"Поруч із пультом немає стартового майданчика"),
	("rocket.error.no_rocket", "No rocket on the pad", "На площадке нет ракеты", "На майданчику немає ракети"),
	("rocket.error.too_short", "The rocket is too short", "Ракета слишком короткая", "Ракета закоротка"),
	("rocket.error.too_tall", "The rocket is too tall", "Ракета слишком высокая", "Ракета зависока"),
	("rocket.error.no_propulsion", "No engine or motor at the bottom", "Внизу нет двигателя",
		"Унизу немає двигуна"),
	("rocket.error.bad_order", "Segments are stacked in the wrong order", "Сегменты стоят в неверном порядке",
		"Сегменти стоять у неправильному порядку"),
	("rocket.error.no_warhead", "No warhead", "Нет боеголовки", "Немає боєголовки"),
	("rocket.error.multiple_warheads", "Only one warhead per rocket", "Только одна боеголовка на ракету",
		"Лише одна боєголовка на ракету"),
	("rocket.error.too_many_stages", "Too many stages", "Слишком много ступеней", "Забагато ступенів"),
	("rocket.error.empty_stage", "A stage has no engine or motor", "У одной из ступеней нет двигателя",
		"Одна зі ступенів не має двигуна"),
	("rocket.error.no_fuel", "The fuel tanks are empty", "Топливные баки пусты", "Паливні баки порожні"),
	("rocket.error.uncured_motor", "A solid motor is not cured yet", "Твердотопливный двигатель ещё не отверждён",
		"Твердопаливний двигун ще не затверділий"),
	("rocket.error.low_twr", "Not enough thrust to lift off", "Тяги не хватает для взлёта",
		"Тяги не вистачає для зльоту"),
	("rocket.error.hatch_closed", "A closed Silo Hatch is in the way", "Мешает закрытый люк шахты",
		"Заважає закритий люк шахти"),
	("rocket.error.no_target", "No target set", "Цель не задана", "Ціль не задано"),
	("rocket.error.out_of_range", "The target is out of range", "Цель вне досягаемости", "Ціль поза досяжністю"),
	("rocket.error.too_close", "The target is too close", "Цель слишком близко", "Ціль надто близько"),
	("rocket.error.blocked", "Something blocks the way up", "Путь вверх загорожен", "Шлях угору заблоковано"),
	("rocket.error.too_many_rockets", "Too many rockets in flight", "Слишком много ракет в полёте",
		"Забагато ракет у польоті"),

	# flight phases
	("phase.hold", "Hold-down", "Удержание", "Утримання"),
	("phase.rail", "On the rail", "На направляющей", "На напрямній"),
	("phase.pitch", "Pitch-over", "Разворот по тангажу", "Розворот за тангажем"),
	("phase.powered", "Powered flight", "Активный участок", "Активна ділянка"),
	("phase.coast", "Coasting", "Полёт по инерции", "Політ за інерцією"),
	("phase.ballistic", "Ballistic", "Баллистический участок", "Балістична ділянка"),
	("phase.terminal", "Terminal", "Конечный участок", "Кінцева ділянка"),

	("telemetry.result.in_flight", "In flight", "В полёте", "У польоті"),
	("telemetry.result.hit", "Impact", "Попадание", "Влучання"),
	("telemetry.result.self_destruct", "Self-destructed", "Самоликвидация", "Самоліквідація"),
	("telemetry.result.lost", "Signal lost", "Сигнал потерян", "Сигнал втрачено"),
	("telemetry.result.intercepted", "Shot down", "Сбита", "Збито"),

	("telemetry.altitude", "Altitude: %s", "Высота: %s", "Висота: %s"),
	("telemetry.speed", "Speed: %s m/s", "Скорость: %s м/с", "Швидкість: %s м/с"),
	("telemetry.fuel", "Fuel: %s%%", "Топливо: %s%%", "Паливо: %s%%"),
	("telemetry.eta", "Impact in %s s", "До попадания %s с", "До влучання %s с"),
	("telemetry.eta_unknown", "Impact time unknown", "Время до попадания неизвестно", "Час до влучання невідомий"),
	("telemetry.phase", "Phase: %s", "Фаза: %s", "Фаза: %s"),
	("telemetry.no_data", "No launch data yet", "Данных о запуске пока нет", "Даних про запуск поки немає"),

	# solid motor
	("motor.fill.empty", "Empty", "Пустой", "Порожній"),
	("motor.fill.uncured", "Uncured", "Не отверждён", "Не затверділий"),
	("motor.fill.cured", "Cured, ready to fly", "Отверждён, готов к полёту", "Затверділий, готовий до польоту"),
	("motor.not_cured", "This motor has to be cured first", "Двигатель сначала нужно отвердить",
		"Двигун спершу треба затвердити"),

	# controller
	("controller.aborted", "Launch aborted", "Запуск отменён", "Запуск скасовано"),
	("controller.busy", "The countdown is already running", "Отсчёт уже идёт", "Відлік уже триває"),
	("controller.countdown_started", "Countdown started", "Отсчёт начат", "Відлік розпочато"),
	("controller.launched", "Liftoff!", "Есть подъём!", "Є підйом!"),
	("controller.mass", "Mass: %s", "Масса: %s", "Маса: %s"),
	("controller.twr", "Thrust to weight: %s", "Тяговооружённость: %s", "Тягоозброєність: %s"),
	("controller.range", "Range: %s of max. %s blocks", "Дальность: %s из макс. %s блоков",
		"Дальність: %s із макс. %s блоків"),
	("controller.target", "Target: %s, %s, %s", "Цель: %s, %s, %s", "Ціль: %s, %s, %s"),
	("controller.status.countdown", "Countdown: T-%s", "Отсчёт: T-%s", "Відлік: T-%s"),
	("controller.status.ready", "Ready to launch", "Готов к запуску", "Готовий до запуску"),

	# designator
	("designator.hud.no_hit", "No block in sight", "Блок не в прицеле", "Блок не в прицілі"),
	("designator.hud.range", "%s blocks  |  %s, %s, %s", "%s бл.  |  %s, %s, %s", "%s бл.  |  %s, %s, %s"),
	("designator.marked", "Marked %s, %s, %s (%s blocks away)", "Отмечено %s, %s, %s (%s блоков)",
		"Позначено %s, %s, %s (%s блоків)"),
	("designator.no_hit", "Nothing in range to mark", "В пределах дальности нечего отметить",
		"У межах дальності нічого позначити"),
	("designator.no_mark", "Mark a target first", "Сначала отметьте цель", "Спершу позначте ціль"),
	("designator.stored", "Target stored in slot %s", "Цель сохранена в ячейку %s", "Ціль збережено в комірку %s"),
	("designator.tooltip.empty", "No target marked", "Цель не отмечена", "Ціль не позначено"),
	("designator.tooltip.target", "Target: %s, %s, %s", "Цель: %s, %s, %s", "Ціль: %s, %s, %s"),

	# goggles
	("gui.goggles.caster", "Propellant Caster:", "Заливщик топлива:", "Заливальник палива:"),
	("gui.goggles.curing_chamber", "Curing Chamber:", "Камера отверждения:", "Камера затвердіння:"),
	("gui.goggles.lathe", "Nozzle Lathe:", "Токарный станок:", "Токарний верстат:"),
	("gui.goggles.fuel_tank", "Liquid Fuel Tank:", "Топливный бак:", "Паливний бак:"),
	("gui.goggles.launch_controller", "Launch Controller:", "Пульт запуска:", "Пульт запуску:"),
	("gui.goggles.drone_dock", "Drone Dock:", "Станция дрона:", "Станція дрона:"),
	("gui.goggles.targeting_computer", "Targeting Computer:", "Вычислитель наведения:", "Обчислювач наведення:"),
	("gui.goggles.telemetry", "Telemetry Receiver:", "Приёмник телеметрии:", "Приймач телеметрії:"),
	("gui.goggles.radar", "Radar Dish:", "Радарная антенна:", "Радарна антена:"),
	("gui.goggles.silo_hatch", "Silo Hatch:", "Люк шахты:", "Люк шахти:"),
	("gui.goggles.umbilical_mast", "Umbilical Mast:", "Заправочная мачта:", "Заправна щогла:"),
	("gui.goggles.progress", "Progress: %s%%", "Прогресс: %s%%", "Прогрес: %s%%"),
	("gui.goggles.hatch_open", "Open: %s%%", "Открыт на %s%%", "Відкрито на %s%%"),
	("gui.goggles.fuel", "Fuel: %s / %s mB", "Топливо: %s / %s мВ", "Паливо: %s / %s мВ"),
	("gui.goggles.tank_column", "Column of %s tanks", "Столб из %s баков", "Стовп із %s баків"),
	("gui.goggles.tank_empty", "No slurry inside", "Внутри нет массы", "Усередині немає маси"),
	("gui.goggles.heated", "Heated", "Нагрев", "Нагріто"),
	("gui.goggles.superheated", "Superheated", "Супернагрев", "Сильно нагріто"),
	("gui.goggles.requires_heat", "Needs a heated Blaze Burner below", "Нужна нагретая горелка всполоха снизу",
		"Потрібен нагрітий пальник пломеня знизу"),
	("gui.goggles.too_slow", "Too slow, needs %s RPM", "Слишком медленно, нужно %s об/мин",
		"Надто повільно, потрібно %s об/хв"),
	("gui.goggles.active_target", "Active target: #%s", "Активная цель: №%s", "Активна ціль: №%s"),
	("gui.goggles.no_target", "No target stored", "Цель не сохранена", "Ціль не збережено"),
	("gui.goggles.not_linked", "Not linked to a Launch Controller", "Не привязан к пульту запуска",
		"Не прив'язаний до пульта запуску"),
	("gui.goggles.mast_retracted", "Arm retracted", "Стрела отведена", "Стрілу відведено"),
	("gui.goggles.mast_connected", "Docked to the rocket", "Пристыкована к ракете", "Пристикована до ракети"),
	("gui.goggles.mast_fuelling", "Fuelling the rocket", "Заправляет ракету", "Заправляє ракету"),

	# air defence
	("gui.goggles.interceptor_launcher", "Interceptor Launcher:", "Пусковая установка перехватчиков:",
		"Пускова установка перехоплювачів:"),
	("gui.goggles.air_defence", "Air Defence Console:", "Пульт ПВО:", "Пульт ППО:"),
	("gui.goggles.drone_jammer", "Drone Jammer:", "Глушилка дронов:", "Глушилка дронів:"),
	("jammer.range", "Jamming drones within %s blocks", "Глушит дроны в радиусе %s блоков",
		"Глушить дрони в радіусі %s блоків"),
	("jammer.off", "Switched off by redstone", "Выключена редстоун-сигналом", "Вимкнена редстоун-сигналом"),
	("launcher.loaded", "Loaded: %s / %s", "Заряжено: %s / %s", "Заряджено: %s / %s"),
	("launcher.safe", "On safe: redstone signal", "На предохранителе: редстоун-сигнал",
		"На запобіжнику: редстоун-сигнал"),
	("launcher.empty", "Empty", "Не заряжена", "Не заряджена"),
	("launcher.tracking", "Tracking a target", "Ведёт цель", "Веде ціль"),
	("launcher.ready", "Ready", "Готова", "Готова"),
	("defence.no_radar", "No Radar Dish linked", "Нет связи с радаром", "Немає зв'язку з радаром"),
	("defence.range", "Radar range: %s blocks", "Дальность радара: %s блоков", "Дальність радара: %s блоків"),
	("defence.zone", "Protected zone: %s blocks", "Зона защиты: %s блоков", "Зона захисту: %s блоків"),
	("defence.launchers", "Launchers: %s, interceptors: %s", "Пусковых: %s, перехватчиков: %s",
		"Пускових: %s, перехоплювачів: %s"),
	("defence.armed", "Firing at threats", "Огонь по угрозам", "Вогонь по загрозах"),
	("defence.holding", "Holding fire", "Огонь запрещён", "Вогонь заборонено"),
	("defence.threats", "Threats: %s", "Угроз: %s", "Загроз: %s"),
	("screen.defence.no_radar", "No radar", "Нет радара", "Немає радара"),
	("screen.defence.clear", "Sky clear", "Небо чистое", "Небо чисте"),
	("screen.defence.zone", "Zone", "Зона", "Зона"),
	("screen.defence.armed", "Fire: on", "Огонь: да", "Вогонь: так"),
	("screen.defence.holding", "Fire: held", "Огонь: нет", "Вогонь: ні"),
	("screen.defence.links", "Radars %s · launchers %s · ready %s", "Радаров %s · пусковых %s · заряжено %s",
		"Радарів %s · пускових %s · заряджено %s"),
	("screen.defence.alert", "THREATS: %s", "УГРОЗ: %s", "ЗАГРОЗ: %s"),
	("screen.defence.kind.threat", "THR", "УГР", "ЗАГ"),
	("screen.defence.kind.friendly", "OWN", "СВОЯ", "СВОЯ"),
	("screen.defence.kind.passing", "PASS", "МИМО", "ПОВЗ"),
	("screen.defence.kind.interceptor", "INT", "ПЕРЕХ", "ПЕРЕХ"),
	("screen.defence.kind.falling", "DOWN", "ПАДАЕТ", "ПАДАЄ"),

	# radar
	("radar.clear", "No contacts within %s blocks", "Нет целей в радиусе %s блоков", "Немає цілей у радіусі %s блоків"),
	("radar.contact", "Contact: %s blocks, altitude %s", "Цель: %s блоков, высота %s", "Ціль: %s блоків, висота %s"),
	("radar.contact_eta", "Contact: %s blocks, altitude %s, impact in %s s",
		"Цель: %s блоков, высота %s, попадание через %s с", "Ціль: %s блоків, висота %s, влучання через %s с"),
	("radar.too_slow", "Spinning too slowly to sweep", "Вращается слишком медленно для обзора",
		"Обертається надто повільно для огляду"),

	# client
	("packed_rocket.segments", "%1$s segments, %2$s stage(s)", "Сегментов: %1$s, ступеней: %2$s",
		"Сегментів: %1$s, ступенів: %2$s"),
	("packed_rocket.warhead", "Warhead: ", "Боеголовка: ", "Боєголовка: "),
	("packed_rocket.fuel", "Fuel: %s mB", "Топливо: %s mB", "Паливо: %s mB"),
	("packed_rocket.how", "Use on the centre of a Launch Pad to stand it up",
		"Используйте на центре стартовой площадки, чтобы поставить ракету",
		"Використайте на центрі стартового майданчика, щоб поставити ракету"),
	("packed_rocket.empty", "Sneak-click a rocket on a Launch Pad with a Wrench to pick it up",
		"Чтобы взять ракету с площадки, кликните по ней гаечным ключом сидя",
		"Щоб узяти ракету з майданчика, клацніть по ній гайковим ключем присівши"),
	("packed_rocket.no_room", "There is no room above the pad", "Над площадкой нет места",
		"Над майданчиком немає місця"),
	("rocket_cam.none", "None of your rockets is in flight", "Ни одна ваша ракета не в полёте",
		"Жодна ваша ракета не в польоті"),
	("screen.launch", "Launch", "Пуск", "Пуск"),
	("screen.abort", "Abort", "Отмена", "Скасувати"),
	("screen.countdown", "Countdown: %s s", "Отсчёт: %s с", "Відлік: %s с"),
	("screen.selected_hint", "The redstone level it receives picks the active target",
		"Уровень редстоун-сигнала выбирает активную цель", "Рівень редстоун-сигналу обирає активну ціль"),
]

# ---------------------------------------------------------------- tooltips (Create ItemDescription format)
# id -> (summary, [(condition, behaviour), ...]) per locale
TOOLTIPS = {
	"tungsten_ingot": (
		("A very dense, heat-resistant metal. It melts far too hot for a _Furnace_: only a _Blast Furnace_ or "
			"_washing_ crushed ore gets it out.", []),
		("Очень плотный и жаростойкий металл. Плавится слишком горячо для _печи_: подойдёт только _плавильная "
			"печь_ или _промывка_ дроблёной руды.", []),
		("Дуже щільний і жаростійкий метал. Плавиться загаряче для _печі_: підійде лише _доменна піч_ або "
			"_промивання_ подрібненої руди.", [])),
	"raw_wolframite": (
		("Tungsten ore. A normal _Furnace_ is not hot enough to smelt it.", []),
		("Вольфрамовая руда. Обычная _печь_ недостаточно горячая, чтобы её переплавить.", []),
		("Вольфрамова руда. Звичайна _піч_ недостатньо гаряча, щоб її переплавити.", [])),
	"propellant_caster": (
		("Pours _Propellant Slurry_ into empty _Solid Rocket Motors_ below it, like a _Spout_.",
			[("When powered", "Lowers its nozzle and casts the motor on the _Depot_ or _Belt_ underneath.")]),
		("Заливает _топливную массу_ в пустые _твердотопливные двигатели_ под собой, как _дозатор_.",
			[("При вращении", "Опускает сопло и заливает двигатель на _депо_ или _конвейере_ снизу.")]),
		("Заливає _паливну масу_ в порожні _твердопаливні двигуни_ під собою, як _дозатор_.",
			[("Під час обертання", "Опускає сопло й заливає двигун на _депо_ або _конвеєрі_ знизу.")])),
	"curing_chamber": (
		("Slowly bakes freshly cast _motors_ until they are flight-ready.",
			[("On a Blaze Burner", "Needs a _heated_ burner. _Superheating_ makes curing three times as fast.")]),
		("Медленно запекает только что залитые _двигатели_, пока они не будут готовы к полёту.",
			[("На горелке всполоха", "Нужен _нагрев_. _Супернагрев_ ускоряет отверждение в три раза.")]),
		("Повільно запікає щойно залиті _двигуни_, доки вони не будуть готові до польоту.",
			[("На пальнику пломеня", "Потрібне _нагрівання_. _Сильне нагрівання_ пришвидшує затвердіння втричі.")])),
	"nozzle_lathe": (
		("Turns metal blanks into _Rocket Nozzles_ and motor casings.",
			[("When powered", "Needs at least _64 RPM_ from the back. Faster rotation works faster.")]),
		("Вытачивает из заготовок _ракетные сопла_ и корпуса двигателей.",
			[("При вращении", "Нужно не меньше _64 об/мин_ сзади. Чем быстрее, тем быстрее работа.")]),
		("Виточує із заготовок _ракетні сопла_ та корпуси двигунів.",
			[("Під час обертання", "Потрібно щонайменше _64 об/хв_ ззаду. Що швидше, то швидше робота.")])),
	"solid_rocket_motor": (
		("Simple and powerful, but it burns until it is empty. Cast it with slurry, then _cure_ it.", []),
		("Простой и мощный, но горит, пока не выгорит. Залейте массу, затем _отвердите_.", []),
		("Простий і потужний, але горить, доки не вигорить. Залийте масу, потім _затвердіть_.", [])),
	"liquid_rocket_engine": (
		("Burns _Rocket Fuel_ from the tanks of its stage. Goes at the _bottom_ of a stage.", []),
		("Сжигает _ракетное топливо_ из баков своей ступени. Ставится в _низ_ ступени.", []),
		("Спалює _ракетне паливо_ з баків свого ступеня. Ставиться в _низ_ ступеня.", [])),
	"liquid_fuel_tank": (
		("Holds _Rocket Fuel_ for the engines of its stage. Stacked tanks fill as one column.", []),
		("Хранит _ракетное топливо_ для двигателей своей ступени. Баки в столбе заполняются вместе.", []),
		("Зберігає _ракетне паливо_ для двигунів свого ступеня. Баки в стовпі заповнюються разом.", [])),
	"fin_section": (
		("Keeps an _unguided_ rocket flying straight. Without fins it starts to tumble.", []),
		("Держит _неуправляемую_ ракету на курсе. Без стабилизаторов она начинает кувыркаться.", []),
		("Тримає _некеровану_ ракету на курсі. Без стабілізаторів вона починає перекидатися.", [])),
	"stage_separator": (
		("Splits the rocket into _stages_. The spent stage falls away when its fuel runs out.", []),
		("Делит ракету на _ступени_. Отработавшая ступень отделяется, когда кончается топливо.", []),
		("Ділить ракету на _ступені_. Відпрацьований ступінь відокремлюється, коли закінчується паливо.", [])),
	"guidance_module": (
		("Steers the rocket onto its _target_ during the final approach, for pinpoint hits.", []),
		("Направляет ракету на _цель_ на конечном участке для точного попадания.", []),
		("Спрямовує ракету на _ціль_ на кінцевій ділянці для точного влучання.", [])),
	"nose_cone": (
		("Lowers _drag_ and caps the top of the rocket.", []),
		("Снижает _сопротивление_ воздуха и закрывает верх ракеты.", []),
		("Знижує _опір_ повітря й закриває верх ракети.", [])),
	"he_warhead": (
		("A large _high-explosive_ blast with a shockwave.", []),
		("Мощный _фугасный_ взрыв с ударной волной.", []),
		("Потужний _фугасний_ вибух з ударною хвилею.", [])),
	"cluster_warhead": (
		("Bursts above the target and scatters _submunitions_ over a wide area.", []),
		("Раскрывается над целью и рассеивает _суббоеприпасы_ по большой площади.", []),
		("Розкривається над ціллю й розсіює _суббоєприпаси_ по великій площі.", [])),
	"incendiary_warhead": (
		("A small blast that sets the area on _fire_.", []),
		("Небольшой взрыв, поджигающий всё вокруг.", []),
		("Невеликий вибух, що підпалює все довкола.", [])),
	"bunker_buster_warhead": (
		("Drills _deep_ into the ground before it explodes.", []),
		("Уходит _глубоко_ в землю и только потом взрывается.", []),
		("Заглиблюється _глибоко_ в землю й лише потім вибухає.", [])),
	"mining_charge_warhead": (
		("Clears a crater and _drops_ every block it breaks, like a giant drill.", []),
		("Выбивает воронку и _выбрасывает_ все разрушенные блоки, как огромный бур.", []),
		("Вибиває вирву й _викидає_ всі зруйновані блоки, як величезний бур.", [])),
	"launch_pad": (
		("A _3x3_ base for building a rocket. Place it from the centre.", []),
		("Основание _3x3_ для сборки ракеты. Ставится из центра.", []),
		("Основа _3x3_ для збирання ракети. Ставиться з центру.", [])),
	"launch_rail": (
		("Lets the rocket climb _straight up_ for a while before it turns toward the target.", []),
		("Ракета поднимается по ней _вертикально_, прежде чем повернуть к цели.", []),
		("Ракета піднімається нею _вертикально_, перш ніж повернути до цілі.", [])),
	"umbilical_mast": (
		("Pumps _Rocket Fuel_ into the tanks next to it and retracts at liftoff.", []),
		("Закачивает _ракетное топливо_ в соседние баки и отводится при старте.", []),
		("Закачує _ракетне паливо_ в сусідні баки й відводиться на старті.", [])),
	"launch_controller": (
		("Checks the rocket on a nearby _Launch Pad_, computes the flight and runs the countdown.",
			[("When given a redstone pulse", "Starts the _countdown_.")]),
		("Проверяет ракету на соседней _стартовой площадке_, рассчитывает полёт и ведёт отсчёт.",
			[("При импульсе редстоуна", "Начинает _отсчёт_.")]),
		("Перевіряє ракету на сусідньому _стартовому майданчику_, розраховує політ і веде відлік.",
			[("Під час імпульсу редстоуну", "Починає _відлік_.")])),
	"targeting_computer": (
		("Stores up to _eight targets_ for a Launch Controller.",
			[("When powered by redstone", "The _signal level_ picks the active target.")]),
		("Хранит до _восьми целей_ для пульта запуска.",
			[("При сигнале редстоуна", "_Уровень сигнала_ выбирает активную цель.")]),
		("Зберігає до _восьми цілей_ для пульта запуску.",
			[("Під час сигналу редстоуну", "_Рівень сигналу_ обирає активну ціль.")])),
	"blast_deflector": (
		("Protects the surroundings of the pad from _exhaust_ and fire.", []),
		("Защищает окрестности площадки от _реактивной струи_ и огня.", []),
		("Захищає околиці майданчика від _реактивного струменя_ та вогню.", [])),
	"silo_hatch": (
		("Armoured leaf for a launch _silo_. Rotation opens and closes it.", []),
		("Бронированная створка _шахты_. Вращение открывает и закрывает её.", []),
		("Броньована стулка _шахти_. Обертання відкриває й закриває її.", [])),
	"radar_dish": (
		("Detects rockets in flight while it spins. _Faster_ rotation means longer range.",
			[("Redstone output", "Grows stronger as an incoming rocket gets _closer_.")]),
		("Обнаруживает ракеты в полёте, пока вращается. Чем _быстрее_, тем больше дальность.",
			[("Сигнал редстоуна", "Усиливается по мере _приближения_ ракеты.")]),
		("Виявляє ракети в польоті, поки обертається. Що _швидше_, то більша дальність.",
			[("Сигнал редстоуну", "Посилюється в міру _наближення_ ракети.")])),
	"telemetry_receiver": (
		("Shows altitude, speed, fuel and _time to impact_ of the last launch. Works with _Display Links_.", []),
		("Показывает высоту, скорость, топливо и _время до попадания_ последнего запуска. Работает с "
			"_передатчиками информации_.", []),
		("Показує висоту, швидкість, паливо та _час до влучання_ останнього запуску. Працює зі "
			"_сполучниками відображення_.", [])),
	"launch_clamp": (
		("Holds the rocket on the pad until the engines reach _full thrust_.", []),
		("Удерживает ракету на площадке, пока двигатели не выйдут на _полную тягу_.", []),
		("Утримує ракету на майданчику, доки двигуни не вийдуть на _повну тягу_.", [])),
	"warning_siren": (
		("Sounds during the _countdown_ of its Launch Controller.", []),
		("Звучит во время _отсчёта_ своего пульта запуска.", []),
		("Звучить під час _відліку_ свого пульта запуску.", [])),
	"target_designator": (
		("Marks a block from far away as a _target_.",
			[("When used", "Marks the block you look at."),
				("When used on a Targeting Computer", "Stores the mark in its _active slot_.")]),
		("Отмечает блок вдалеке как _цель_.",
			[("При использовании", "Отмечает блок, на который вы смотрите."),
				("При использовании на вычислителе наведения", "Сохраняет отметку в _активную ячейку_.")]),
		("Позначає далекий блок як _ціль_.",
			[("Під час використання", "Позначає блок, на який ви дивитеся."),
				("Під час використання на обчислювачі наведення", "Зберігає позначку в _активну комірку_.")])),
	"recon_drone": (
		("A quadcopter with a camera. Fly it and watch through a _Drone Tablet_ tuned to its channel.",
			[("When used on a block", "Sets the drone down there."),
				("When a warhead is used on it", "Hangs it underneath as a _kamikaze charge_."),
				("Sneak-use with an empty hand", "Picks up a landed drone.")]),
		("Квадрокоптер с камерой. Управление и картинка через _планшет оператора_, настроенный на его канал.",
			[("При использовании на блоке", "Ставит дрон."),
				("Если применить на нём боеголовку", "Подвешивает её как _заряд камикадзе_."),
				("Shift + ПКМ пустой рукой", "Подбирает приземлившийся дрон.")]),
		("Квадрокоптер із камерою. Керування та картинка через _планшет оператора_, налаштований на його канал.",
			[("Під час використання на блоці", "Ставить дрон."),
				("Якщо застосувати на ньому боєголовку", "Підвішує її як _заряд камікадзе_."),
				("Shift + ПКМ порожньою рукою", "Підбирає дрон, що приземлився.")])),
	"drone_dock": (
		("Sends a drone to drop a _Create package_ by parachute, up to thousands of blocks away; the drone flies back "
			"and lands here.",
			[("When a package is used on it", "Puts it in the _cradle_."),
				("When used", "Opens the screen: drop point and _Send_."),
				("Sneak-use with an empty hand", "Takes the package back."),
				("When rotated from below", "Charges a landed drone faster: _one more charge rate_ for every 32 RPM.")]),
		("Отправляет дрон сбросить _коробку Create_ на парашюте, хоть за тысячи блоков; дрон возвращается и садится "
			"сюда же.",
			[("Если применить коробку", "Кладёт её в _гнездо_."),
				("При использовании", "Открывает экран: точка сброса и _отправка_."),
				("Shift + ПКМ пустой рукой", "Забирает коробку обратно."),
				("При вращении снизу", "Заряжает дрон быстрее: _ещё одна скорость зарядки_ за каждые 32 об/мин.")]),
		("Надсилає дрон скинути _коробку Create_ на парашуті, хоч за тисячі блоків; дрон повертається й сідає "
			"сюди ж.",
			[("Якщо застосувати коробку", "Кладе її в _гніздо_."),
				("Під час використання", "Відкриває екран: точка скидання та _відправлення_."),
				("Shift + ПКМ порожньою рукою", "Забирає коробку назад."),
				("Під час обертання знизу", "Заряджає дрон швидше: _ще одна швидкість заряджання_ за кожні 32 об/хв.")])),
	"drone_tablet": (
		("Ground station for drones. Shows the strongest drone on its _5.8 GHz_ channel.",
			[("When used", "Opens the screen: channel, scanner, commands and the _camera_."),
				("When used on a drone", "Moves the drone to this _channel_.")]),
		("Наземная станция для дронов. Показывает самый сильный дрон на своём канале _5,8 ГГц_.",
			[("При использовании", "Открывает экран: канал, сканер, команды и _камера_."),
				("При использовании на дроне", "Переводит дрон на этот _канал_.")]),
		("Наземна станція для дронів. Показує найсильніший дрон на своєму каналі _5,8 ГГц_.",
			[("Під час використання", "Відкриває екран: канал, сканер, команди та _камера_."),
				("Під час використання на дроні", "Переводить дрон на цей _канал_.")])),
	"air_defence_console": (
		("Watches the sky through _Radar Dishes_ within 16 blocks and sends _Interceptor Launchers_ after rockets that "
			"would come down inside its _zone_.",
			[("When used", "Opens the scope: marks, courses, impact points and the _zone_ setting."),
				("Redstone output", "A full signal while a _threat_ is tracked, for sirens.")]),
		("Следит за небом через _радары_ в радиусе 16 блоков и посылает _пусковые установки_ на ракеты, которые "
			"упадут внутри его _зоны_.",
			[("При использовании", "Открывает экран: метки, курсы, точки падения и настройка _зоны_."),
				("Редстоун-сигнал", "Полный сигнал, пока ведётся _угроза_, для сирен.")]),
		("Стежить за небом через _радари_ в радіусі 16 блоків і посилає _пускові установки_ на ракети, які "
			"впадуть усередині його _зони_.",
			[("Під час використання", "Відкриває екран: мітки, курси, точки падіння та налаштування _зони_."),
				("Редстоун-сигнал", "Повний сигнал, поки ведеться _загроза_, для сирен.")])),
	"interceptor_launcher": (
		("A turret with four _Interceptors_. An _Air Defence Console_ nearby picks its targets.",
			[("When powered", "Needs a shaft from _below_: faster rotation turns the turret faster."),
				("When used with an Interceptor", "Loads it. _Funnels_ and _hoppers_ load it too."),
				("When powered by redstone", "Puts it on _safe_: it holds fire.")]),
		("Турель на четыре _перехватчика_. Цели выбирает _пульт ПВО_ рядом.",
			[("При вращении", "Нужен вал _снизу_: чем быстрее, тем быстрее поворачивается турель."),
				("Если применить перехватчик", "Заряжает его. Заряжают и _воронки_."),
				("При редстоун-сигнале", "Ставит на _предохранитель_: огонь не ведёт.")]),
		("Турель на чотири _перехоплювачі_. Цілі обирає _пульт ППО_ поруч.",
			[("Під час обертання", "Потрібен вал _знизу_: що швидше, то швидше повертається турель."),
				("Якщо застосувати перехоплювач", "Заряджає його. Заряджають і _лійки_."),
				("При редстоун-сигналі", "Ставить на _запобіжник_: вогонь не веде.")])),
	"drone_jammer": (
		("Floods the _drone channels_ around it with noise. A drone close in loses its _link_ and flies home; "
			"further out its picture breaks up.",
			[("When powered", "Needs a shaft from _below_: faster rotation covers a _wider_ area."),
				("When powered by redstone", "Switches it _off_, so your own drones can fly.")]),
		("Забивает шумом _каналы дронов_ вокруг. Дрон вблизи теряет _связь_ и летит домой, дальше у него "
			"_рассыпается_ картинка.",
			[("При вращении", "Нужен вал _снизу_: чем быстрее, тем _шире_ зона."),
				("При редстоун-сигнале", "_Выключается_, чтобы могли летать свои дроны.")]),
		("Забиває шумом _канали дронів_ навколо. Дрон поблизу втрачає _зв'язок_ і летить додому, далі в нього "
			"_розсипається_ картинка.",
			[("Під час обертання", "Потрібен вал _знизу_: що швидше, то _ширша_ зона."),
				("При редстоун-сигналі", "_Вимикається_, щоб могли літати свої дрони.")])),
	"decoy_dispenser": (
		("A rocket segment that fires _flares_ when an _Interceptor_ closes in. It goes where _fins_ go.",
			[("In flight", "Three flares; each can pull an interceptor away.")]),
		("Сегмент ракеты, который отстреливает _ловушки_, когда приближается _перехватчик_. Ставится туда же, "
			"где _стабилизаторы_.",
			[("В полёте", "Три ловушки; каждая может увести перехватчик.")]),
		("Сегмент ракети, який відстрілює _пастки_, коли наближається _перехоплювач_. Ставиться туди ж, де "
			"_стабілізатори_.",
			[("У польоті", "Три пастки; кожна може відвести перехоплювач.")])),
	"interceptor": (
		("A small, fast guided missile for the _Interceptor Launcher_. Its proximity fuse goes off next to the target.",
			[]),
		("Маленькая быстрая управляемая ракета для _пусковой установки перехватчиков_. Неконтактный взрыватель "
			"срабатывает рядом с целью.", []),
		("Маленька швидка керована ракета для _пускової установки перехоплювачів_. Неконтактний підривник "
			"спрацьовує поруч із ціллю.", [])),
	"rocket_scrap": (
		("What is left of a rocket that was shot down. _Crush_ it to get some metal back.", []),
		("Что осталось от сбитой ракеты. _Измельчите_, чтобы вернуть часть металла.", []),
		("Що лишилося від збитої ракети. _Подрібніть_, щоб повернути частину металу.", [])),
}
TOOLTIP_ITEMS = {"tungsten_ingot", "raw_wolframite", "target_designator", "recon_drone", "drone_tablet", "interceptor",
	"rocket_scrap"}

# ---------------------------------------------------------------- Ponder translations, keyed by English
PONDER = {
	# headers
	"Casting Solid Rocket Motors": ("Заливка твердотопливных двигателей", "Заливання твердопаливних двигунів"),
	"Curing Rocket Motors": ("Отверждение ракетных двигателей", "Затвердіння ракетних двигунів"),
	"Turning Rocket Nozzles": ("Токарная обработка сопел", "Токарна обробка сопел"),
	"Building a Rocket": ("Сборка ракеты", "Збирання ракети"),
	"Launching a Rocket": ("Запуск ракеты", "Запуск ракети"),
	"Aiming, Telemetry and Radar": ("Наведение, телеметрия и радар", "Наведення, телеметрія та радар"),
	"Silo Hatches": ("Люки шахт", "Люки шахт"),
	# caster
	"The Propellant Caster pours slurry into motor casings below it, like a Spout": (
		"Заливщик топлива заливает массу в корпуса двигателей под собой, как дозатор",
		"Заливальник палива заливає масу в корпуси двигунів під собою, як дозатор"),
	"It needs Rotational Force to lower its nozzle": (
		"Чтобы опустить сопло, ему нужна сила вращения", "Щоб опустити сопло, йому потрібна сила обертання"),
	"Fill it with Propellant Slurry through pipes from any side": (
		"Подавайте топливную массу по трубам с любой стороны", "Подавайте паливну масу трубами з будь-якого боку"),
	"Empty Solid Rocket Motors placed on a Depot or Belt are filled with 1000 mB of slurry": (
		"Пустые твердотопливные двигатели на депо или конвейере заполняются 1000 мВ массы",
		"Порожні твердопаливні двигуни на депо або конвеєрі заповнюються 1000 мВ маси"),
	"The motor comes out uncured. It must be cured before it can fly": (
		"Двигатель выходит неотверждённым. Перед полётом его нужно отвердить",
		"Двигун виходить незатверділим. Перед польотом його треба затвердити"),
	# curing
	"The Curing Chamber bakes cast motors and other parts slowly": (
		"Камера отверждения медленно запекает залитые двигатели и другие детали",
		"Камера затвердіння повільно запікає залиті двигуни та інші деталі"),
	"It needs a heated Blaze Burner below": (
		"Снизу нужна нагретая горелка всполоха", "Знизу потрібен нагрітий пальник пломеня"),
	"Insert up to four items by hand, with Funnels or with Chutes": (
		"Положите до четырёх предметов вручную, шлюзами или жёлобами",
		"Покладіть до чотирьох предметів уручну, передавачами або жолобами"),
	"Superheating the burner makes curing three times as fast": (
		"Супернагрев горелки ускоряет отверждение в три раза", "Сильне нагрівання пальника пришвидшує затвердіння втричі"),
	"Finished items can be taken out or extracted from below": (
		"Готовые предметы можно забрать вручную или вытянуть снизу",
		"Готові предмети можна забрати вручну або витягти знизу"),
	# lathe
	"The Nozzle Lathe turns metal blanks into precise parts": (
		"Токарный станок для сопел вытачивает из заготовок точные детали",
		"Токарний верстат для сопел виточує із заготовок точні деталі"),
	"Power it from the back. It needs at least 64 RPM, and works faster at higher speeds": (
		"Вращение подаётся сзади. Нужно не меньше 64 об/мин, на большей скорости работа идёт быстрее",
		"Обертання подається ззаду. Потрібно щонайменше 64 об/хв, на більшій швидкості робота йде швидше"),
	"Put the blank on the spindle by hand or with a Funnel": (
		"Установите заготовку на шпиндель вручную или шлюзом",
		"Установіть заготовку на шпиндель уручну або передавачем"),
	"Finished nozzles are dropped on top and can be pulled out with a Funnel": (
		"Готовые сопла выпадают сверху, их можно забрать шлюзом",
		"Готові сопла випадають зверху, їх можна забрати передавачем"),
	# assembly
	"Rockets are built block by block on a 3x3 Launch Pad": (
		"Ракеты собираются по блоку на стартовой площадке 3x3",
		"Ракети збираються поблоково на стартовому майданчику 3x3"),
	"Engines or Solid Motors go at the bottom": (
		"Жидкостные или твердотопливные двигатели ставятся вниз", "Рідинні чи твердопаливні двигуни ставляться вниз"),
	"Fuel Tanks above the engine hold the fuel of the stage": (
		"Баки над двигателем хранят топливо ступени", "Баки над двигуном зберігають паливо ступеня"),
	"Fins keep an unguided rocket stable": (
		"Стабилизаторы держат неуправляемую ракету на курсе", "Стабілізатори тримають некеровану ракету на курсі"),
	"Then the Warhead decides what happens on impact": (
		"Боеголовка определяет, что произойдёт при попадании", "Боєголовка визначає, що станеться при влучанні"),
	"A Guidance Module steers the rocket onto its target": (
		"Модуль наведения направляет ракету на цель", "Модуль наведення спрямовує ракету на ціль"),
	"A Nose Cone lowers drag and finishes the rocket": (
		"Носовой обтекатель снижает сопротивление и завершает ракету",
		"Носовий обтічник знижує опір і завершує ракету"),
	"An Umbilical Mast next to the tanks pumps Rocket Fuel into the whole tank column": (
		"Заправочная мачта рядом с баками закачивает ракетное топливо во весь столб баков",
		"Заправна щогла поруч із баками закачує ракетне паливо в увесь стовп баків"),
	"Separators split the rocket into up to three stages, each with its own engines and tanks": (
		"Разделители делят ракету на ступени, до трёх, у каждой свои двигатели и баки",
		"Роздільники ділять ракету на ступені, до трьох, у кожного свої двигуни та баки"),
	# launch
	"Place the Launch Controller within six blocks of the pad; it finds the rocket by itself": (
		"Поставьте пульт запуска не дальше шести блоков от площадки, ракету он найдёт сам",
		"Поставте пульт запуску не далі ніж за шість блоків від майданчика, ракету він знайде сам"),
	"Its screen and goggle tooltip show the checks: fuel, thrust to weight ratio, range and target": (
		"Экран и подсказка очков показывают проверки: топливо, тяговооружённость, дальность и цель",
		"Екран і підказка окулярів показують перевірки: паливо, тягоозброєність, дальність і ціль"),
	"Launch Clamps hold the rocket down until the engines are at full thrust": (
		"Стартовые захваты держат ракету, пока двигатели не выйдут на полную тягу",
		"Стартові захвати тримають ракету, доки двигуни не вийдуть на повну тягу"),
	"A Warning Siren next to or linked with the controller sounds during the countdown": (
		"Сирена рядом с пультом или привязанная к нему звучит во время отсчёта",
		"Сирена поруч із пультом або прив'язана до нього звучить під час відліку"),
	"Press Launch, or give the controller a redstone pulse, to start the countdown": (
		"Нажмите «Пуск» или подайте на пульт импульс редстоуна, чтобы начать отсчёт",
		"Натисніть «Пуск» або подайте на пульт імпульс редстоуну, щоб почати відлік"),
	"At zero the rocket lifts off and flies a computed ballistic path to its target": (
		"На нуле ракета взлетает и летит к цели по рассчитанной баллистической траектории",
		"На нулі ракета злітає й летить до цілі розрахованою балістичною траєкторією"),
	# electronics
	"A Targeting Computer next to (or linked to) the controller supplies the target": (
		"Вычислитель наведения рядом с пультом (или привязанный к нему) задаёт цель",
		"Обчислювач наведення поруч із пультом (або прив'язаний до нього) задає ціль"),
	"It stores eight targets; the redstone level it receives picks the active one": (
		"Он хранит восемь целей, уровень редстоун-сигнала выбирает активную",
		"Він зберігає вісім цілей, рівень редстоун-сигналу обирає активну"),
	"Mark a block from afar with the Target Designator, then use it on the computer to store the mark": (
		"Отметьте блок вдалеке целеуказателем, затем примените его на вычислителе, чтобы сохранить отметку",
		"Позначте далекий блок цілевказівником, потім застосуйте його на обчислювачі, щоб зберегти позначку"),
	"A Telemetry Receiver reports altitude, speed, fuel and time to impact of the last launch": (
		"Приёмник телеметрии сообщает высоту, скорость, топливо и время до попадания последнего запуска",
		"Приймач телеметрії повідомляє висоту, швидкість, паливо та час до влучання останнього запуску"),
	"Read it with Goggles, or show it on a Display Board with a Display Link": (
		"Смотрите данные в инженерных очках или выводите на табло через передатчик информации",
		"Дивіться дані в інженерних окулярах або виводьте на табло через сполучник відображення"),
	"A spinning Radar Dish detects rockets in flight; faster rotation means longer range": (
		"Вращающаяся радарная антенна обнаруживает ракеты в полёте; чем быстрее, тем дальше",
		"Радарна антена, що обертається, виявляє ракети в польоті; що швидше, то далі"),
	"It emits a redstone signal that grows as an incoming rocket gets closer": (
		"Она выдаёт сигнал редстоуна, который растёт по мере приближения ракеты",
		"Вона видає сигнал редстоуну, що зростає в міру наближення ракети"),
	# hatch
	"Silo Hatch leaves cover a launch silo and protect it from blasts": (
		"Створки люка закрывают пусковую шахту и защищают её от взрывов",
		"Стулки люка закривають пускову шахту й захищають її від вибухів"),
	"Each leaf is hinged on the side facing away from its neighbours": (
		"Каждая створка крепится петлёй на стороне, обращённой от соседних",
		"Кожна стулка кріпиться завісою на боці, оберненому від сусідніх"),
	"Turning the hinge shafts opens the leaves; touching leaves turn together": (
		"Вращение валов петель открывает створки; соприкасающиеся створки движутся вместе",
		"Обертання валів завіс відкриває стулки; стулки, що торкаються, рухаються разом"),
	"A closed hatch above the rocket blocks the launch": (
		"Закрытый люк над ракетой не даёт её запустить", "Закритий люк над ракетою не дає її запустити"),
	"Reverse the rotation to close it again. Moving leaves need stress, idle ones none": (
		"Обратное вращение закрывает люк. Нагрузку создают только движущиеся створки",
		"Зворотне обертання закриває люк. Навантаження створюють лише стулки, що рухаються"),
	# air defence
	"Air Defence": ("Противовоздушная оборона", "Протиповітряна оборона"),
	"The Air Defence Console watches the sky and defends the area around it": (
		"Пульт ПВО следит за небом и защищает область вокруг себя",
		"Пульт ППО стежить за небом і захищає область навколо себе"),
	"It sees through every spinning Radar Dish nearby; the fastest dish sets the scope range": (
		"Он видит через каждую вращающуюся радарную антенну рядом; самая быстрая задаёт дальность экрана",
		"Він бачить через кожну радарну антену, що обертається поруч; найшвидша задає дальність екрана"),
	"Rockets show up as marks; a red mark is coming down inside the dashed defended zone": (
		"Ракеты видны как отметки; красная отметка падает внутри пунктирной зоны защиты",
		"Ракети видно як позначки; червона позначка падає всередині пунктирної зони захисту"),
	"Open the console to change the zone radius and to arm or hold the defence": (
		"Откройте пульт, чтобы изменить радиус зоны и включить или придержать оборону",
		"Відкрийте пульт, щоб змінити радіус зони та увімкнути або притримати оборону"),
	"An Interceptor Launcher takes Rotational Force from below to turn its rack": (
		"Пусковая установка перехватчиков получает силу вращения снизу и ею поворачивает направляющие",
		"Пускова установка перехоплювачів отримує силу обертання знизу й нею повертає напрямні"),
	"Load up to four Interceptors by hand or with a Funnel": (
		"Зарядите до четырёх перехватчиков рукой или через воронку",
		"Зарядіть до чотирьох перехоплювачів рукою або через лійку"),
	"While armed, the console hands each threat to a loaded launcher in reach, which aims ahead of it and fires": (
		"Во включённом режиме пульт отдаёт каждую угрозу заряженной установке в зоне досягаемости; она берёт упреждение и стреляет",
		"В увімкненому режимі пульт віддає кожну загрозу зарядженій установці в межах досяжності; вона бере упередження і стріляє"),
	"A hit breaks the rocket apart; burning pieces fall and may set fires where they land": (
		"Попадание разрывает ракету; горящие обломки падают и могут поджечь место падения",
		"Влучання розриває ракету; палаючі уламки падають і можуть підпалити місце падіння"),
	"Caught too low, a warhead can still go off, so set the zone wider than what you defend": (
		"Сбитая слишком низко боеголовка всё ещё может взорваться, поэтому делайте зону шире защищаемого",
		"Збита занадто низько бойова частина все ще може вибухнути, тому робіть зону ширшою за те, що захищаєте"),
	"Attackers can fit a Decoy Dispenser: its flares may lure an interceptor away": (
		"Нападающий может поставить отстрел ловушек: его ракеты-приманки могут увести перехватчик",
		"Нападник може поставити відстріл пасток: його ракети-приманки можуть відвести перехоплювач"),
	"The console gives a redstone signal while a threat is inside the zone": (
		"Пульт выдаёт сигнал редстоуна, пока угроза находится в зоне",
		"Пульт видає сигнал редстоуну, поки загроза перебуває в зоні"),
}

LOCALES = ("en_us", "ru_ru", "uk_ua")


def build():
	langs = {l: {} for l in LOCALES}

	def put(key, *vals):
		for l, v in zip(LOCALES, vals):
			if key in langs[l] and langs[l][key] != v:
				raise ValueError(f"duplicate lang key {key}")
			langs[l][key] = v

	for i, *v in BLOCKS:
		put(f"block.{M}.{i}", *v)
	for i, *v in ITEMS:
		put(f"item.{M}.{i}", *v)
	for i, *v in ENTITIES:
		put(f"entity.{M}.{i}", *v)
	for i, *v in SOUNDS:
		put(f"{M}.subtitle.{i}", *v)
	for k, *v in MISC:
		put(k, *v)
	for k, *v in MOD:
		put(f"{M}.{k}", *v)

	for i, per_locale in TOOLTIPS.items():
		base = f"{'item' if i in TOOLTIP_ITEMS else 'block'}.{M}.{i}.tooltip"
		for l, (summary, pairs) in zip(LOCALES, per_locale):
			langs[l][f"{base}.summary"] = summary
			for n, (cond, beh) in enumerate(pairs, 1):
				langs[l][f"{base}.condition{n}"] = cond
				langs[l][f"{base}.behaviour{n}"] = beh

	missing = []
	for sid, header, texts in scenes():
		for suffix, en in [("header", header)] + [(f"text_{n}", t) for n, t in enumerate(texts, 1)]:
			tr = PONDER.get(en)
			if tr is None:
				missing.append(en)
				tr = (en, en)
			put(f"{M}.ponder.{sid}.{suffix}", en, *tr)
	if missing:
		raise ValueError("Ponder text without translation:\n  " + "\n  ".join(missing))

	for l in LOCALES:
		OUT[f"lang/{l}.json"] = dict(sorted(langs[l].items()))
