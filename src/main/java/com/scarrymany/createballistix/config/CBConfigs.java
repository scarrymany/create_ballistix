package com.scarrymany.createballistix.config;

import org.apache.commons.lang3.tuple.Pair;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

public class CBConfigs {
	private static CBServerConfig server;
	private static CBClientConfig client;
	private static ModConfigSpec serverSpec;
	private static ModConfigSpec clientSpec;

	public static void register(ModContainer container) {
		Pair<CBServerConfig, ModConfigSpec> s = new ModConfigSpec.Builder().configure(CBServerConfig::new);
		server = s.getLeft();
		serverSpec = s.getRight();
		Pair<CBClientConfig, ModConfigSpec> c = new ModConfigSpec.Builder().configure(CBClientConfig::new);
		client = c.getLeft();
		clientSpec = c.getRight();
		container.registerConfig(ModConfig.Type.SERVER, serverSpec);
		container.registerConfig(ModConfig.Type.CLIENT, clientSpec);
	}

	public static CBServerConfig server() {
		return server;
	}

	public static CBClientConfig client() {
		return client;
	}

	/** True once the server config has been loaded (it is unavailable on the main menu). */
	public static boolean serverLoaded() {
		return serverSpec != null && serverSpec.isLoaded();
	}
}
