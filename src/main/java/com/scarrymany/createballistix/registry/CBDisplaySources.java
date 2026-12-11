package com.scarrymany.createballistix.registry;

import static com.scarrymany.createballistix.CreateBallistix.REGISTRATE;

import com.scarrymany.createballistix.content.display.ControllerDisplaySource;
import com.scarrymany.createballistix.content.display.RadarDisplaySource;
import com.scarrymany.createballistix.content.display.TelemetryDisplaySource;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.tterrag.registrate.util.entry.RegistryEntry;

/** Display Link sources; lang keys are create_ballistix.display_source.&lt;name&gt;. */
public class CBDisplaySources {
	public static final RegistryEntry<DisplaySource, RadarDisplaySource> RADAR_CONTACTS =
		REGISTRATE.displaySource("radar_contacts", RadarDisplaySource::new).register();
	public static final RegistryEntry<DisplaySource, TelemetryDisplaySource> TELEMETRY =
		REGISTRATE.displaySource("telemetry", TelemetryDisplaySource::new).register();
	public static final RegistryEntry<DisplaySource, ControllerDisplaySource> LAUNCH_STATUS =
		REGISTRATE.displaySource("launch_status", ControllerDisplaySource::new).register();

	public static void register() {}
}
