package com.scarrymany.createballistix.client;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;
import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.client.drone.DroneFeed;
import com.scarrymany.createballistix.client.drone.DroneOsd;
import com.scarrymany.createballistix.client.drone.DronePhoto;
import com.scarrymany.createballistix.client.fx.ClientFx;
import com.scarrymany.createballistix.client.particle.CBParticle;
import com.scarrymany.createballistix.client.particle.CBParticle.Style;
import com.scarrymany.createballistix.client.render.PackedRocketItemRenderer;
import com.scarrymany.createballistix.compat.ponder.CBPonderPlugin;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.equipment.TargetDesignatorItem;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.registry.CBEntities;
import com.scarrymany.createballistix.registry.CBItems;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBPartialModels;

import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterEntitySpectatorShadersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = CreateBallistix.MOD_ID, dist = Dist.CLIENT)
public class CreateBallistixClient {
	public static final KeyMapping ROCKET_CAM = new KeyMapping("key.create_ballistix.rocket_cam",
		InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.create_ballistix");
	public static final KeyMapping DRONE_ORBIT_HERE = droneKey("drone_orbit_here", GLFW.GLFW_KEY_G);
	public static final KeyMapping DRONE_STRIKE_HERE = droneKey("drone_strike_here", GLFW.GLFW_KEY_H);
	public static final KeyMapping DRONE_DISCONNECT = droneKey("drone_disconnect", GLFW.GLFW_KEY_V);
	public static final KeyMapping DRONE_MANUAL = droneKey("drone_manual", GLFW.GLFW_KEY_B);
	public static final KeyMapping DRONE_VISION = droneKey("drone_vision", GLFW.GLFW_KEY_J);
	public static final KeyMapping DRONE_PHOTO = droneKey("drone_photo", GLFW.GLFW_KEY_K);

	/** Degrees of camera jolt per unit of drone picture tear. */
	private static final float DRONE_JOLT = 2.5f;
	private static final ResourceLocation SCOPE = CreateBallistix.asResource("textures/misc/designator_scope.png");

	public CreateBallistixClient(IEventBus modBus, ModContainer container) {
		CBPartialModels.init();
		modBus.addListener(CreateBallistixClient::setup);
		modBus.addListener(CreateBallistixClient::particles);
		modBus.addListener(CreateBallistixClient::keys);
		modBus.addListener(CreateBallistixClient::guiLayers);
		modBus.addListener(CreateBallistixClient::itemExtensions);
		modBus.addListener(CreateBallistixClient::spectatorShaders);
		NeoForge.EVENT_BUS.addListener(CreateBallistixClient::clientTick);
		NeoForge.EVENT_BUS.addListener(CreateBallistixClient::clientTickPre);
		NeoForge.EVENT_BUS.addListener(CreateBallistixClient::droneInteraction);
		NeoForge.EVENT_BUS.addListener(DronePhoto::capture);
		NeoForge.EVENT_BUS.addListener(CreateBallistixClient::fov);
		NeoForge.EVENT_BUS.addListener(CreateBallistixClient::cameraAngles);
		NeoForge.EVENT_BUS.addListener(CreateBallistixClient::droneFov);
		NeoForge.EVENT_BUS.addListener(CreateBallistixClient::droneInput);
		NeoForge.EVENT_BUS.addListener(CreateBallistixClient::droneScroll);
		NeoForge.EVENT_BUS.addListener(CreateBallistixClient::hideVanillaHud);
		NeoForge.EVENT_BUS.addListener(CreateBallistixClient::hideHand);
		NeoForge.EVENT_BUS.addListener(CreateBallistixClient::frame);
	}

	private static KeyMapping droneKey(String name, int key) {
		return new KeyMapping("key.create_ballistix." + name, InputConstants.Type.KEYSYM, key,
			"key.categories.create_ballistix");
	}

	private static void setup(FMLClientSetupEvent event) {
		PonderIndex.addPlugin(new CBPonderPlugin());
		// solid motor item model switches on its fill stage: 0 empty, 0.5 uncured, 1 cured
		event.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(
			com.scarrymany.createballistix.registry.CBBlocks.SOLID_ROCKET_MOTOR.asItem(),
			CreateBallistix.asResource("fill"),
			(stack, level, entity, seed) -> com.scarrymany.createballistix.content.rocket.SolidRocketMotorBlock
				.getFill(stack).ordinal() / 2f));
	}

	private static void particles(RegisterParticleProvidersEvent event) {
		// smoke, dust and blast particles use the soft vanilla sprites by id, tinted here (tools/res_misc.py)
		event.registerSpriteSet(CBParticles.PLUME_FIRE.get(), s -> new CBParticle.Provider(s, Style.fire(9, 1.0f), 0xFFF0C8));
		event.registerSpriteSet(CBParticles.PLUME_SMOKE.get(),
			s -> new CBParticle.Provider(s, Style.smoke(600, 1.7f, 1.005f), 0xDAD7D2));
		event.registerSpriteSet(CBParticles.SHOCK_DIAMOND.get(),
			s -> new CBParticle.Provider(s, new Style(2, 3, 0.35f, 0.45f, 1, 0, 1, true, true, false)));
		event.registerSpriteSet(CBParticles.IGNITION_SMOKE.get(),
			s -> new CBParticle.Provider(s, new Style(120, 220, 2.2f, 3.2f, 1.012f, -0.003f, 0.93f, false, true, true), 0xD2CEC7));
		event.registerSpriteSet(CBParticles.SPARK.get(),
			s -> new CBParticle.Provider(s, new Style(10, 25, 0.06f, 0.12f, 0.97f, 0.04f, 0.96f, true, false, false)));
		event.registerSpriteSet(CBParticles.FIREBALL.get(), s -> new CBParticle.Provider(s, Style.fire(26, 2.8f), 0xFFE6B0));
		event.registerSpriteSet(CBParticles.MUSHROOM_SMOKE.get(),
			s -> new CBParticle.Provider(s, Style.smoke(400, 3.0f, 1.006f), 0x55504A));
		event.registerSpriteSet(CBParticles.DUST_CLOUD.get(),
			s -> new CBParticle.Provider(s, new Style(80, 160, 1.6f, 2.6f, 1.01f, 0, 0.92f, false, true, false), 0xA8997E));
		event.registerSpriteSet(CBParticles.EMBER.get(),
			s -> new CBParticle.Provider(s, new Style(40, 90, 0.08f, 0.16f, 0.99f, 0.02f, 0.97f, true, false, false)));
		event.registerSpriteSet(CBParticles.CURING_GLOW.get(),
			s -> new CBParticle.Provider(s, new Style(20, 40, 0.1f, 0.18f, 0.98f, -0.005f, 0.95f, true, true, false)));
		event.registerSpriteSet(CBParticles.IGNITION_FLASH.get(),
			s -> new CBParticle.Provider(s, new Style(3, 5, 5f, 8f, 1.15f, 0, 1, true, true, false), 0xFFF2D8));
		// the fast ring of the shock front: high drag, so it shoots out and stops
		event.registerSpriteSet(CBParticles.SHOCK_DUST.get(),
			s -> new CBParticle.Provider(s, new Style(30, 55, 1.8f, 2.8f, 1.03f, 0, 0.8f, false, true, false), 0xB8A88A));
		event.registerSpriteSet(CBParticles.COLUMN_SMOKE.get(),
			s -> new CBParticle.Provider(s, Style.smoke(500, 3.4f, 1.005f), 0x3E3A36));
		event.registerSpriteSet(CBParticles.GROUND_FIRE.get(),
			s -> new CBParticle.Provider(s, new Style(12, 24, 0.8f, 1.5f, 1.02f, -0.02f, 0.9f, true, true, false), 0xFFC060));
		// the hot exhaust behind the flame, seen at night as a glowing tail
		event.registerSpriteSet(CBParticles.TRAIL_GLOW.get(),
			s -> new CBParticle.Provider(s, new Style(30, 60, 0.9f, 1.3f, 0.985f, 0, 0.9f, true, true, false), 0xFF8A3C));
	}

	private static void itemExtensions(RegisterClientExtensionsEvent event) {
		// the packed rocket is drawn from its own segment models and carried over the head with both arms up
		event.registerItem(new IClientItemExtensions() {
			private BlockEntityWithoutLevelRenderer renderer;

			@Override
			public BlockEntityWithoutLevelRenderer getCustomRenderer() {
				if (renderer == null)
					renderer = new PackedRocketItemRenderer();
				return renderer;
			}

			@Override
			public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
				return OverheadCarry.pose();
			}
		}, CBItems.PACKED_ROCKET.get());
	}

	private static void keys(RegisterKeyMappingsEvent event) {
		event.register(ROCKET_CAM);
		event.register(DRONE_ORBIT_HERE);
		event.register(DRONE_STRIKE_HERE);
		event.register(DRONE_DISCONNECT);
		event.register(DRONE_MANUAL);
		event.register(DRONE_VISION);
		event.register(DRONE_PHOTO);
	}

	/** Watching a drone runs the world through the analogue-video shader (DroneFeed sets its uniforms). */
	private static void spectatorShaders(RegisterEntitySpectatorShadersEvent event) {
		event.register(CBEntities.DRONE.get(), DroneFeed.SHADER);
	}

	private static void guiLayers(RegisterGuiLayersEvent event) {
		event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, CreateBallistix.asResource("drone_osd"), DroneOsd::render);
		event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, CreateBallistix.asResource("designator"),
			(g, delta) -> renderDesignator(g));
		event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, CreateBallistix.asResource("flash"),
			(g, delta) -> {
				float a = ClientFx.flash(delta.getGameTimeDeltaPartialTick(false));
				if (a > 0.01f)
					g.fill(0, 0, g.guiWidth(), g.guiHeight(), ((int) (Mth.clamp(a, 0, 1) * 230) << 24) | 0xFFF4E0);
			});
	}

	private static boolean usingDesignator(LocalPlayer player) {
		return player != null && player.isUsingItem() && CBItems.TARGET_DESIGNATOR.isIn(player.getUseItem());
	}

	private static void renderDesignator(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (!usingDesignator(mc.player) || !mc.options.getCameraType().isFirstPerson())
			return;
		int w = g.guiWidth(), h = g.guiHeight();
		int size = Math.min(w, h);
		int x = (w - size) / 2, y = (h - size) / 2;
		g.blit(SCOPE, x, y, -90, 0, 0, size, size, size, size);
		g.fill(0, 0, w, y, 0xFF000000);
		g.fill(0, y + size, w, h, 0xFF000000);
		g.fill(0, y, x, y + size, 0xFF000000);
		g.fill(x + size, y, w, y + size, 0xFF000000);
		BlockPos hit = TargetDesignatorItem.raycast(mc.level, mc.player.getEyePosition(), mc.player.getLookAngle(), 2048);
		Component text = hit == null
			? CreateBallistix.lang().translate("designator.hud.no_hit").component()
			: CreateBallistix.lang().translate("designator.hud.range",
				(int) Math.round(Math.sqrt(hit.distToCenterSqr(mc.player.position()))), hit.getX(), hit.getY(), hit.getZ())
				.component();
		g.drawCenteredString(mc.font, text, w / 2, h / 2 + 24, hit == null ? 0xFFFF6060 : 0xFFFF4040);
	}

	private static void fov(ComputeFovModifierEvent event) {
		if (event.getPlayer() instanceof LocalPlayer player && usingDesignator(player))
			event.setNewFovModifier(0.12f);
	}

	private static void cameraAngles(ViewportEvent.ComputeCameraAngles event) {
		DroneFeed.absorbMouse();
		if (DroneFeed.active() && !DroneFeed.lost()) {
			float partial = (float) event.getPartialTick();
			event.setYaw(DroneFeed.cameraYaw(partial));
			event.setPitch(DroneFeed.cameraPitch(partial));
			event.setRoll(0);
		}
		float shake = ClientFx.shake() + DroneFeed.tear() * DRONE_JOLT;
		if (shake <= 0)
			return;
		Minecraft mc = Minecraft.getInstance();
		float t = (mc.level == null ? 0 : mc.level.getGameTime()) + (float) event.getPartialTick();
		event.setPitch(event.getPitch() + Mth.sin(t * 1.7f) * shake);
		event.setYaw(event.getYaw() + Mth.cos(t * 2.3f) * shake * 0.7f);
		event.setRoll(event.getRoll() + Mth.sin(t * 3.1f) * shake * 0.5f);
	}

	private static void droneFov(ViewportEvent.ComputeFov event) {
		if (DroneFeed.active() && !DroneFeed.lost() && event.usedConfiguredFov())
			event.setFOV(event.getFOV() / DroneFeed.zoom());
	}

	private static void droneInput(MovementInputUpdateEvent event) {
		DroneFeed.captureInput(event.getInput());
	}

	private static void droneScroll(InputEvent.MouseScrollingEvent event) {
		if (!DroneFeed.active() || Minecraft.getInstance().screen != null)
			return;
		DroneFeed.scroll(event.getScrollDeltaY());
		event.setCanceled(true);
	}

	/** In the drone view only the OSD, chat and action-bar messages stay on screen. */
	private static void hideVanillaHud(RenderGuiLayerEvent.Pre event) {
		if (!DroneFeed.active())
			return;
		ResourceLocation layer = event.getName();
		if (layer.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) && !layer.equals(VanillaGuiLayers.CHAT)
			&& !layer.equals(VanillaGuiLayers.OVERLAY_MESSAGE))
			event.setCanceled(true);
	}

	private static void hideHand(RenderHandEvent event) {
		if (DroneFeed.active())
			event.setCanceled(true);
	}

	private static void frame(RenderFrameEvent.Pre event) {
		DroneFeed.absorbMouse();
		DroneFeed.updateShader(event.getPartialTick().getGameTimeDeltaPartialTick(false));
	}

	private static void droneKeys() {
		while (DRONE_ORBIT_HERE.consumeClick())
			if (DroneFeed.active())
				DroneFeed.orbitHere();
		while (DRONE_STRIKE_HERE.consumeClick())
			if (DroneFeed.active())
				DroneFeed.strikeHere();
		while (DRONE_DISCONNECT.consumeClick())
			if (DroneFeed.active())
				DroneFeed.disconnect();
		while (DRONE_MANUAL.consumeClick())
			if (DroneFeed.active())
				DroneFeed.toggleManual();
		while (DRONE_VISION.consumeClick())
			if (DroneFeed.active())
				DroneFeed.cycleVision();
		while (DRONE_PHOTO.consumeClick())
			if (DroneFeed.active())
				DroneFeed.requestPhoto();
	}

	/**
	 * While the view is on a drone, the pilot's own hands and keys do nothing: no hotbar switching, dropping, swapping,
	 * inventory or third-person view. The keys are emptied before vanilla reads them this tick.
	 */
	private static void clientTickPre(ClientTickEvent.Pre event) {
		DroneFeed.absorbMouse();
		if (!DroneFeed.active())
			return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen != null)
			return;
		var o = mc.options;
		drain(o.keyTogglePerspective, o.keyDrop, o.keySwapOffhand, o.keyInventory, o.keyPickItem, o.keyAttack,
			o.keyUse, o.keyAdvancements, o.keySocialInteractions);
		drain(o.keyHotbarSlots);
	}

	private static void drain(KeyMapping... keys) {
		for (KeyMapping key : keys)
			while (key.consumeClick()) {
			}
	}

	/** Clicking while flying the drone must not hit, place or use anything with the pilot's body. */
	private static void droneInteraction(InputEvent.InteractionKeyMappingTriggered event) {
		if (DroneFeed.active()) {
			event.setSwingHand(false);
			event.setCanceled(true);
		}
	}

	private static void clientTick(ClientTickEvent.Post event) {
		ClientFx.tick();
		DroneFeed.tick();
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null)
			return;
		droneKeys();
		if (DroneFeed.active())
			return;
		Entity camera = mc.getCameraEntity();
		if (camera instanceof RocketEntity rocket && rocket.isRemoved())
			mc.setCameraEntity(mc.player);
		while (ROCKET_CAM.consumeClick()) {
			if (camera instanceof RocketEntity) {
				mc.setCameraEntity(mc.player);
				continue;
			}
			if (!CBConfigs.client().rocketCam.get())
				continue;
			RocketEntity nearest = null;
			double best = Double.MAX_VALUE;
			for (Entity e : mc.level.entitiesForRendering())
				if (e instanceof RocketEntity r && r.distanceToSqr(mc.player) < best) {
					best = r.distanceToSqr(mc.player);
					nearest = r;
				}
			if (nearest != null)
				mc.setCameraEntity(nearest);
			else
				mc.player.displayClientMessage(CreateBallistix.lang().translate("rocket_cam.none").component(), true);
		}
	}
}
