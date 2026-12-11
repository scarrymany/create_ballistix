package com.scarrymany.createballistix.client.drone;

import java.util.Locale;
import java.util.Optional;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.drone.DroneEntity;
import com.scarrymany.createballistix.content.drone.DroneLink;
import com.scarrymany.createballistix.content.drone.DroneMode;
import com.scarrymany.createballistix.content.drone.DroneTabletItem;
import com.scarrymany.createballistix.content.equipment.TargetDesignatorItem;
import com.scarrymany.createballistix.network.DroneCommandPacket;
import com.scarrymany.createballistix.network.DroneInputPacket;
import com.scarrymany.createballistix.registry.CBSounds;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The pilot's side of the video link: which drone the camera is on, how good the picture is and what spoils it.
 * Everything here is client-only and cheap enough to run every tick; the picture itself is the normal world render
 * from the drone, distorted by the post shader {@link #SHADER}, so it runs at the game's own frame rate.
 */
public final class DroneFeed {
	public static final ResourceLocation SHADER = CreateBallistix.asResource("shaders/post/drone_feed.json");

	/** Below this link quality the picture breaks up into snow. */
	private static final float SNOW_BELOW = 0.1f;
	private static final float SIGNAL_SMOOTHING = 0.25f;
	private static final float INTERFERENCE_WEIGHT = 2;
	private static final float SPIKE_DECAY = 0.85f;
	private static final float HIT_SPIKE = 0.9f;
	private static final float EXPLOSION_SPIKE_PER_POWER = 6;
	private static final float LOW_BATTERY = 0.2f;
	private static final int BATTERY_BEEP_INTERVAL = 30;
	/** How long the snow stays on screen after the drone is gone, before the view returns to the player. */
	private static final int LOST_HOLD_TICKS = 50;
	private static final int STRIKE_CONFIRM_TICKS = 40;
	private static final double POINT_RANGE = 256;
	private static final float MIN_ZOOM = 1, MAX_ZOOM = 6, ZOOM_STEP = 1.25f;

	private static int droneId = -1;
	private static int channel;
	private static float signal;
	private static float spike;
	private static int lastHits;
	private static float zoom = MIN_ZOOM;
	private static int lostTicks;
	private static int connectedTicks;
	private static int strikeArmedUntil;
	private static byte inForward, inStrafe, inVertical;
	private static boolean inBoost;
	@Nullable
	private static FeedStaticSound hiss;
	/** The camera gimbal: turned by the mouse, kept apart from the pilot's body, which stays as it was. */
	private static float camYaw, camPitch;
	/** Where the pilot's body faced when the link came up; the mouse turns the camera, never the body. */
	private static float bodyYaw, bodyPitch;
	@Nullable
	private static CameraType savedCameraType;
	private static int lastHurtTime;
	private static Vision vision = Vision.DAY;
	private static boolean photoRequested;

	/** Picture modes of the camera, cycled with a key. */
	public enum Vision {
		DAY, NIGHT, THERMAL;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static boolean active() {
		return droneId >= 0;
	}

	/** True while the view is on the drone or on the snow after losing it. */
	public static boolean lost() {
		return active() && lostTicks > 0;
	}

	@Nullable
	public static DroneEntity drone() {
		Minecraft mc = Minecraft.getInstance();
		if (droneId < 0 || mc.level == null)
			return null;
		return mc.level.getEntity(droneId) instanceof DroneEntity d && !d.isRemoved() ? d : null;
	}

	public static float signal() {
		return lost() ? 0 : signal;
	}

	public static float zoom() {
		return zoom;
	}

	public static int connectedTicks() {
		return connectedTicks;
	}

	public static Vision vision() {
		return active() ? vision : Vision.DAY;
	}

	/** True while the thermal camera is on: living things show up as white-hot outlines. */
	public static boolean thermal() {
		return active() && !lost() && vision == Vision.THERMAL;
	}

	/** Overall picture degradation, 0 clean to 1 unwatchable. */
	public static float noise() {
		if (!active())
			return 0;
		if (lost())
			return 1;
		float scale = CBConfigs.client().droneFeedNoise.get().floatValue();
		float weak = (float) Math.pow(1 - signal, 1.5);
		return Mth.clamp((weak * 0.9f + batteryFlicker() * 0.35f) * scale + spike, 0, 1);
	}

	/** Short jolts from hits and blasts; drives tearing and frame roll. Nothing once the link is closed. */
	public static float tear() {
		return !active() || lost() ? 0 : Mth.clamp(spike, 0, 1);
	}

	/** How far the picture has given way to snow: 1 is no picture at all. */
	public static float snow() {
		if (lost())
			return 1;
		return Mth.clamp(1 - signal / SNOW_BELOW, 0, 1);
	}

	private static float batteryFlicker() {
		DroneEntity d = drone();
		if (d == null || d.getBattery() >= LOW_BATTERY)
			return 0;
		float depth = 1 - d.getBattery() / LOW_BATTERY;
		return (connectedTicks / 3 % 5 == 0 ? 1 : 0.2f) * depth;
	}

	/** Puts the view on {@code drone}; the spectator shader registered for drones takes over the picture. */
	public static void connect(DroneEntity drone, int tunedChannel) {
		Minecraft mc = Minecraft.getInstance();
		droneId = drone.getId();
		channel = tunedChannel;
		signal = 1;
		spike = 0.6f;
		lastHits = drone.getHits();
		zoom = MIN_ZOOM;
		lostTicks = 0;
		connectedTicks = 0;
		strikeArmedUntil = 0;
		photoRequested = false;
		inForward = inStrafe = inVertical = 0;
		camYaw = drone.getYRot();
		camPitch = 15;
		if (mc.player != null) {
			bodyYaw = mc.player.getYRot();
			bodyPitch = mc.player.getXRot();
			lastHurtTime = mc.player.hurtTime;
		}
		// the feed is always first person: no third-person view of the drone while flying it
		if (savedCameraType == null)
			savedCameraType = mc.options.getCameraType();
		mc.options.setCameraType(CameraType.FIRST_PERSON);
		mc.setCameraEntity(drone);
		if (hiss == null || hiss.isStopped()) {
			hiss = new FeedStaticSound();
			mc.getSoundManager().play(hiss);
		}
	}

	public static void disconnect() {
		Minecraft mc = Minecraft.getInstance();
		holdBody(mc.player);
		droneId = -1;
		lostTicks = 0;
		spike = 0;
		photoRequested = false;
		if (savedCameraType != null) {
			mc.options.setCameraType(savedCameraType);
			savedCameraType = null;
		}
		if (hiss != null) {
			hiss.finish();
			hiss = null;
		}
		if (mc.player != null && mc.getCameraEntity() != mc.player)
			mc.setCameraEntity(mc.player);
		else
			mc.gameRenderer.checkEntityPostEffect(mc.getCameraEntity());
	}

	/** The drone transmitting strongest on {@code channel} as seen from {@code player}, if any gets through. */
	public static Optional<DroneEntity> strongest(LocalPlayer player, int channel) {
		double range = linkRange();
		DroneEntity best = null;
		float bestSignal = 0;
		for (DroneEntity d : player.level().getEntitiesOfClass(DroneEntity.class,
			player.getBoundingBox().inflate(range))) {
			if (d.getChannel() != channel || !d.getMode().powered() && d.getMode() != DroneMode.LANDED)
				continue;
			float s = DroneLink.signal(player.level(), player.getEyePosition(), d.position(), range);
			if (s > bestSignal) {
				bestSignal = s;
				best = d;
			}
		}
		return Optional.ofNullable(best);
	}

	public static double linkRange() {
		return CBConfigs.serverLoaded() ? CBConfigs.server().droneLinkRange.get() : 192;
	}

	public static void tick() {
		if (!active())
			return;
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || !player.isAlive()) {
			disconnect();
			return;
		}
		if (lostTicks > 0) {
			if (--lostTicks == 0)
				disconnect();
			return;
		}
		DroneEntity drone = drone();
		if (drone == null) {
			lose(mc);
			return;
		}
		if (!DroneTabletItem.tunedTo(player, channel) || mc.getCameraEntity() != drone) {
			disconnect();
			return;
		}
		if (player.hurtTime > lastHurtTime) {
			// the pilot's own body took a hit: the goggles come off and the view snaps back
			disconnect();
			message(Component.translatable("create_ballistix.osd.body_hit"));
			return;
		}
		lastHurtTime = player.hurtTime;
		if (mc.options.getCameraType() != CameraType.FIRST_PERSON)
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		if (drone.getMode() == DroneMode.STRIKE) {
			camYaw = drone.getYRot();
			camPitch = drone.getXRot();
		}
		connectedTicks++;

		double range = linkRange();
		float link = DroneLink.signal(mc.level, player.getEyePosition(), drone.position(), range);
		float interference = DroneLink.interference(mc.level, player.getEyePosition(), channel, drone, range);
		float quality = link / (1 + INTERFERENCE_WEIGHT * interference);
		signal += (quality - signal) * SIGNAL_SMOOTHING;

		spike *= SPIKE_DECAY;
		if (drone.getHits() != lastHits) {
			lastHits = drone.getHits();
			spike += HIT_SPIKE;
		}

		if (drone.getBattery() < LOW_BATTERY && connectedTicks % BATTERY_BEEP_INTERVAL == 0)
			mc.getSoundManager().play(SimpleSoundInstance.forUI(CBSounds.DRONE_BATTERY_LOW.get(), 1, 0.5f));

		boolean manual = drone.getMode() == DroneMode.MANUAL;
		if (manual || drone.getMode() == DroneMode.SURVEIL && (inForward != 0 || inStrafe != 0 || inVertical != 0))
			PacketDistributor.sendToServer(new DroneInputPacket(drone.getId(), inForward, inStrafe, inVertical,
				camYaw, inBoost));
	}

	/**
	 * Takes whatever the mouse turned the pilot's body by since the last call and puts it on the camera gimbal
	 * instead, then sets the body back. Called every tick and every frame, so the body never turns while flying.
	 */
	public static void absorbMouse() {
		if (!active() || lost())
			return;
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null)
			return;
		float dYaw = player.getYRot() - bodyYaw, dPitch = player.getXRot() - bodyPitch;
		if (dYaw != 0 || dPitch != 0) {
			camYaw = Mth.wrapDegrees(camYaw + dYaw);
			camPitch = Mth.clamp(camPitch + dPitch, -90, 90);
		}
		holdBody(player);
	}

	private static void holdBody(@Nullable LocalPlayer player) {
		if (player == null || !active())
			return;
		player.setYRot(bodyYaw);
		player.setXRot(bodyPitch);
		player.yRotO = bodyYaw;
		player.xRotO = bodyPitch;
	}

	/** Switches day, night and thermal picture. */
	public static void cycleVision() {
		if (!active() || lost())
			return;
		vision = Vision.values()[(vision.ordinal() + 1) % Vision.values().length];
		message(Component.translatable("create_ballistix.osd.vision." + vision.key()));
	}

	/** Takes the drone into hand flight, or back out of it into circling. */
	public static void toggleManual() {
		DroneEntity drone = drone();
		if (drone == null || lost())
			return;
		if (!drone.getMode().powered() && drone.getMode() != DroneMode.LANDED)
			return;
		PacketDistributor.sendToServer(new DroneCommandPacket(drone.getId(), DroneEntity.Command.MANUAL,
			Optional.empty()));
		message(Component.translatable(drone.getMode() == DroneMode.MANUAL ? "create_ballistix.osd.manual_off"
			: "create_ballistix.osd.manual_on"));
	}

	/** Asks for a photo of the next frame; the picture is taken once the world has been drawn. */
	public static void requestPhoto() {
		if (drone() != null && !lost() && snow() < 0.5f)
			photoRequested = true;
	}

	/** True once, right after a photo was asked for. */
	public static boolean takePhotoRequest() {
		boolean r = photoRequested && active() && !lost();
		photoRequested = false;
		return r;
	}

	/** The drone is gone (blown up, crashed, out of reach): hold the snow for a moment, then hand the view back. */
	private static void lose(Minecraft mc) {
		holdBody(mc.player);
		lostTicks = LOST_HOLD_TICKS;
		spike = 0;
		if (mc.player != null)
			mc.setCameraEntity(mc.player);
		mc.gameRenderer.loadEffect(SHADER);
	}

	/** Called once per frame before rendering: feeds the current noise into the shader. */
	public static void updateShader(float partialTick) {
		if (!active())
			return;
		PostChain chain = Minecraft.getInstance().gameRenderer.currentEffect();
		if (chain == null || !SHADER.toString().equals(chain.getName()))
			return;
		float seconds = (connectedTicks + partialTick) / 20f;
		chain.setUniform("Noise", noise());
		chain.setUniform("Tear", tear());
		chain.setUniform("Snow", snow());
		chain.setUniform("Clock", seconds % 1000);
		chain.setUniform("Vision", lost() ? 0 : vision.ordinal());
	}

	/** A blast near the drone shakes the picture, more the closer and bigger it is. */
	public static void explosion(Vec3 at, float power) {
		DroneEntity drone = drone();
		if (drone == null)
			return;
		double distance = Math.max(2, drone.position().distanceTo(at));
		spike += Math.min(1.5f, (float) (power * EXPLOSION_SPIKE_PER_POWER / distance));
	}

	/** Takes the movement keys for the drone and keeps the pilot's body still. */
	public static void captureInput(Input input) {
		if (!active() || lost())
			return;
		inForward = (byte) Math.signum(input.forwardImpulse);
		inStrafe = (byte) Math.signum(input.leftImpulse);
		inVertical = (byte) ((input.jumping ? 1 : 0) - (input.shiftKeyDown ? 1 : 0));
		inBoost = Minecraft.getInstance().options.keySprint.isDown();
		input.forwardImpulse = 0;
		input.leftImpulse = 0;
		input.up = input.down = input.left = input.right = false;
		input.jumping = false;
		input.shiftKeyDown = false;
	}

	public static void scroll(double delta) {
		zoom = Mth.clamp(delta > 0 ? zoom * ZOOM_STEP : zoom / ZOOM_STEP, MIN_ZOOM, MAX_ZOOM);
	}

	/** Moves the orbit to the point under the crosshair. */
	public static void orbitHere() {
		pointCommand(DroneEntity.Command.ORBIT_HERE, "create_ballistix.osd.orbit_set");
	}

	/** First press asks for confirmation, a second press within two seconds sends the drone in. */
	public static void strikeHere() {
		DroneEntity drone = drone();
		if (drone == null || lost())
			return;
		if (connectedTicks > strikeArmedUntil) {
			strikeArmedUntil = connectedTicks + STRIKE_CONFIRM_TICKS;
			message(Component.translatable("create_ballistix.osd.strike_confirm"));
			return;
		}
		strikeArmedUntil = 0;
		pointCommand(DroneEntity.Command.STRIKE, "create_ballistix.osd.strike_sent");
	}

	public static boolean strikeAwaitingConfirm() {
		return active() && connectedTicks <= strikeArmedUntil;
	}

	private static void pointCommand(DroneEntity.Command command, String doneKey) {
		Minecraft mc = Minecraft.getInstance();
		DroneEntity drone = drone();
		if (drone == null || lost() || mc.level == null)
			return;
		Entity camera = mc.getCameraEntity();
		float partial = mc.getTimer().getGameTimeDeltaPartialTick(true);
		Vec3 eye = camera == null ? drone.getEyePosition() : camera.getEyePosition(partial);
		BlockPos hit = TargetDesignatorItem.raycast(mc.level, eye, lookDirection(partial), POINT_RANGE);
		if (hit == null) {
			message(Component.translatable("create_ballistix.osd.no_point"));
			return;
		}
		PacketDistributor.sendToServer(new DroneCommandPacket(drone.getId(), command, Optional.of(hit)));
		message(Component.translatable(doneKey, hit.getX(), hit.getY(), hit.getZ()));
	}

	/** Where the camera points: along the flight path in a strike, else wherever the pilot turns the gimbal. */
	public static Vec3 lookDirection(float partial) {
		return Vec3.directionFromRotation(cameraPitch(partial), cameraYaw(partial));
	}

	/** The camera is locked to the flight path in a strike, like a fixed FPV camera; otherwise it is on a gimbal. */
	private static boolean lockedToFlightPath(@Nullable DroneEntity drone) {
		return drone != null && drone.getMode() == DroneMode.STRIKE;
	}

	public static float cameraYaw(float partial) {
		DroneEntity drone = drone();
		if (lockedToFlightPath(drone))
			return drone.getViewYRot(partial);
		return camYaw;
	}

	public static float cameraPitch(float partial) {
		DroneEntity drone = drone();
		if (lockedToFlightPath(drone))
			return drone.getViewXRot(partial);
		return camPitch;
	}

	private static void message(Component text) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null)
			player.displayClientMessage(text, true);
	}

	private DroneFeed() {}
}
