package com.scarrymany.createballistix.content.defence;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.content.flight.RocketTracker;
import com.scarrymany.createballistix.content.launch.RadarDishBlockEntity;
import com.scarrymany.createballistix.registry.CBSounds;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The brain of an air defence post. It finds the radar dishes and interceptor launchers within its link range,
 * sorts every rocket its radars see into friendly (launched from a controller near the post), passing and threat
 * (on a course that comes down inside the protected zone), and hands each threat to a free launcher. Tracks are
 * synced to clients for the scope on its face and its screen. While a threat is tracked it gives a full redstone
 * signal, for sirens.
 */
public class AirDefenceConsoleBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** What a scope mark stands for. */
	public enum Kind {
		THREAT, FRIENDLY, PASSING, INTERCEPTOR, FALLING
	}

	/**
	 * One mark on the scope, relative to the console: position, altitude, velocity (blocks per tick) and, for a
	 * threat, where it would come down.
	 */
	public record Track(float dx, float dz, int altitude, Kind kind, float vx, float vz, float impactX, float impactZ,
						int eta) {
		public CompoundTag write() {
			CompoundTag t = new CompoundTag();
			t.putFloat("X", dx);
			t.putFloat("Z", dz);
			t.putInt("A", altitude);
			t.putByte("K", (byte) kind.ordinal());
			t.putFloat("VX", vx);
			t.putFloat("VZ", vz);
			t.putFloat("IX", impactX);
			t.putFloat("IZ", impactZ);
			t.putInt("E", eta);
			return t;
		}

		static Track read(CompoundTag t) {
			Kind[] kinds = Kind.values();
			return new Track(t.getFloat("X"), t.getFloat("Z"), t.getInt("A"), kinds[Mth.clamp(t.getByte("K"), 0,
				kinds.length - 1)], t.getFloat("VX"), t.getFloat("VZ"), t.getFloat("IX"), t.getFloat("IZ"),
				t.getInt("E"));
		}
	}

	public static final int MAX_TRACKS = 16;
	/** Controllers this close to the console launch friendly rockets. */
	public static final int FRIENDLY_RADIUS = 64;
	private static final int SCAN_INTERVAL = 4;
	private static final int LINK_INTERVAL = 40;
	public static final int MIN_ZONE = 16, MAX_ZONE = 1024;

	private final List<BlockPos> radars = new ArrayList<>();
	private final List<BlockPos> launchers = new ArrayList<>();
	private final List<Track> tracks = new ArrayList<>();
	private int range;
	private int zone = -1;
	private boolean armed = true;
	private int threats;
	private int loadedTotal;
	private int timer;

	public AirDefenceConsoleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	public List<Track> getTracks() {
		return tracks;
	}

	public int getRange() {
		return range;
	}

	public int getZone() {
		if (zone >= 0)
			return zone;
		// the server config is not there on the main menu (Ponder)
		return CBConfigs.serverLoaded() ? CBConfigs.server().defenceZoneDefault.get() : 96;
	}

	public boolean isArmed() {
		return armed;
	}

	public int getThreats() {
		return threats;
	}

	public int radarCount() {
		return radars.size();
	}

	public int launcherCount() {
		return launchers.size();
	}

	public int loadedTotal() {
		return loadedTotal;
	}

	public int getSignal() {
		return threats > 0 ? 15 : 0;
	}

	public void applySettings(int zone, boolean armed) {
		this.zone = Mth.clamp(zone, MIN_ZONE, MAX_ZONE);
		this.armed = armed;
		setChanged();
		sendData();
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		if (timer++ % LINK_INTERVAL == 0)
			relink();
		if (timer % SCAN_INTERVAL == 0)
			scan((ServerLevel) level);
	}

	/** Looks through the block entities of the chunks around the console for radars and launchers. */
	private void relink() {
		int r = CBConfigs.server().defenceLinkRange.get();
		int radarsBefore = radars.size(), launchersBefore = launchers.size();
		radars.clear();
		launchers.clear();
		ChunkPos min = new ChunkPos(worldPosition.offset(-r, 0, -r));
		ChunkPos max = new ChunkPos(worldPosition.offset(r, 0, r));
		for (int cx = min.x; cx <= max.x; cx++)
			for (int cz = min.z; cz <= max.z; cz++) {
				if (!level.hasChunk(cx, cz))
					continue;
				for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
					BlockPos p = be.getBlockPos();
					if (Math.abs(p.getX() - worldPosition.getX()) > r || Math.abs(p.getY() - worldPosition.getY()) > r
						|| Math.abs(p.getZ() - worldPosition.getZ()) > r)
						continue;
					if (be instanceof RadarDishBlockEntity)
						radars.add(p.immutable());
					else if (be instanceof InterceptorLauncherBlockEntity)
						launchers.add(p.immutable());
				}
			}
		// the goggles and the screen show how many are linked
		if (radars.size() != radarsBefore || launchers.size() != launchersBefore)
			sendData();
	}

	private void scan(ServerLevel server) {
		int newRange = 0;
		for (BlockPos p : radars)
			if (server.getBlockEntity(p) instanceof RadarDishBlockEntity radar)
				newRange = Math.max(newRange, radar.currentRange());
		List<InterceptorLauncherBlockEntity> ready = new ArrayList<>();
		List<UUID> taken = new ArrayList<>();
		int loaded = 0;
		for (BlockPos p : launchers)
			if (server.getBlockEntity(p) instanceof InterceptorLauncherBlockEntity launcher) {
				loaded += launcher.getLoaded();
				if (launcher.getTarget() != null)
					taken.add(launcher.getTarget());
				else if (launcher.ready())
					ready.add(launcher);
			}

		Vec3 here = Vec3.atCenterOf(worldPosition);
		int zoneRadius = getZone();
		List<Track> found = new ArrayList<>();
		List<RocketEntity> threatList = new ArrayList<>();
		if (newRange > 0) {
			for (RocketEntity rocket : RocketTracker.in(server)) {
				Vec3 at = rocket.position();
				if (at.distanceTo(here) > newRange)
					continue;
				Vec3 impact = rocket.isCrippled() ? null : rocket.predictImpact(worldPosition.getY());
				Kind kind;
				if (rocket.isCrippled())
					kind = Kind.FALLING;
				else if (friendly(rocket))
					kind = Kind.FRIENDLY;
				else if (rocket.engageable() && impact != null
					&& horizontal(impact.subtract(here)) <= zoneRadius)
					kind = Kind.THREAT;
				else
					kind = Kind.PASSING;
				if (kind == Kind.THREAT)
					threatList.add(rocket);
				Vec3 v = rocket.getDeltaMovement();
				double closing = horizontal(v);
				int eta = impact == null || closing < 1e-3 ? -1
					: (int) (horizontal(impact.subtract(at)) / closing / 20);
				found.add(new Track((float) (at.x - here.x), (float) (at.z - here.z), (int) at.y, kind, (float) v.x,
					(float) v.z, impact == null ? 0 : (float) (impact.x - here.x),
					impact == null ? 0 : (float) (impact.z - here.z), kind == Kind.THREAT ? eta : -1));
			}
			for (InterceptorEntity interceptor : server.getEntitiesOfClass(InterceptorEntity.class,
				new AABB(worldPosition).inflate(newRange))) {
				Vec3 at = interceptor.position();
				if (interceptor.getTargetId() != null)
					taken.add(interceptor.getTargetId());
				Vec3 v = interceptor.getDeltaMovement();
				found.add(new Track((float) (at.x - here.x), (float) (at.z - here.z), (int) at.y, Kind.INTERCEPTOR,
					(float) v.x, (float) v.z, 0, 0, -1));
			}
		}
		found.sort(Comparator.comparingInt((Track t) -> t.kind().ordinal())
			.thenComparingDouble(t -> t.dx() * t.dx() + t.dz() * t.dz()));
		while (found.size() > MAX_TRACKS)
			found.removeLast();

		// closest threats first, each to the free launcher nearest to it that can reach it
		if (armed) {
			threatList.sort(Comparator.comparingDouble(r -> r.position().distanceToSqr(here)));
			int reach = CBConfigs.server().launcherReach.get();
			for (RocketEntity rocket : threatList) {
				if (ready.isEmpty())
					break;
				if (taken.contains(rocket.getUUID()))
					continue;
				InterceptorLauncherBlockEntity best = null;
				double bestDist = Double.MAX_VALUE;
				for (InterceptorLauncherBlockEntity l : ready) {
					double d = l.pivot().distanceTo(rocket.position());
					if (d <= reach && d < bestDist) {
						bestDist = d;
						best = l;
					}
				}
				if (best != null) {
					best.assign(rocket);
					ready.remove(best);
					taken.add(rocket.getUUID());
				}
			}
		}

		int newThreats = threatList.size();
		int threatsBefore = threats;
		if (newThreats > threats)
			server.playSound(null, worldPosition, CBSounds.RADAR_PING.get(), SoundSource.BLOCKS, 1, 1.6f);
		boolean signalChanged = (newThreats > 0) != (threats > 0);
		boolean changed = signalChanged || newRange != range || newThreats != threats || !found.equals(tracks)
			|| loaded != loadedTotal;
		threats = newThreats;
		range = newRange;
		loadedTotal = loaded;
		tracks.clear();
		tracks.addAll(found);
		if (signalChanged)
			server.updateNeighborsAt(worldPosition, getBlockState().getBlock());
		if (newThreats != threatsBefore)
			server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
		if (changed)
			sendData();
	}

	private boolean friendly(RocketEntity rocket) {
		GlobalPos c = rocket.getController();
		return c != null && c.dimension() == level.dimension()
			&& c.pos().distSqr(worldPosition) < FRIENDLY_RADIUS * FRIENDLY_RADIUS;
	}

	private static double horizontal(Vec3 v) {
		return Math.sqrt(v.x * v.x + v.z * v.z);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CreateBallistix.lang().translate("gui.goggles.air_defence").forGoggles(tooltip);
		if (range == 0)
			CreateBallistix.lang().translate("defence.no_radar").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
		else
			CreateBallistix.lang().translate("defence.range", range).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		CreateBallistix.lang().translate("defence.zone", getZone()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		int linked = linkedLaunchers();
		CreateBallistix.lang().translate("defence.launchers", linked, loadedTotal)
			.style(linked == 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY).forGoggles(tooltip, 1);
		CreateBallistix.lang().translate(armed ? "defence.armed" : "defence.holding")
			.style(armed ? ChatFormatting.GREEN : ChatFormatting.GOLD).forGoggles(tooltip, 1);
		if (threats > 0)
			CreateBallistix.lang().translate("defence.threats", threats).style(ChatFormatting.RED)
				.forGoggles(tooltip, 1);
		return true;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putInt("Zone", zone);
		tag.putBoolean("Armed", armed);
		tag.putInt("Range", range);
		tag.putInt("Threats", threats);
		tag.putInt("Loaded", loadedTotal);
		ListTag list = new ListTag();
		for (Track t : tracks)
			list.add(t.write());
		tag.put("Tracks", list);
		if (clientPacket) {
			tag.putInt("Radars", radars.size());
			tag.putInt("Launchers", launchers.size());
		}
	}

	private int clientRadars, clientLaunchers;

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		zone = tag.contains("Zone") ? tag.getInt("Zone") : -1;
		armed = !tag.contains("Armed") || tag.getBoolean("Armed");
		range = tag.getInt("Range");
		threats = tag.getInt("Threats");
		loadedTotal = tag.getInt("Loaded");
		tracks.clear();
		for (Tag t : tag.getList("Tracks", Tag.TAG_COMPOUND))
			tracks.add(Track.read((CompoundTag) t));
		if (clientPacket) {
			clientRadars = tag.getInt("Radars");
			clientLaunchers = tag.getInt("Launchers");
		}
	}

	/** On the client the linked blocks are known only by count. */
	public int linkedRadars() {
		return level != null && level.isClientSide ? clientRadars : radars.size();
	}

	public int linkedLaunchers() {
		return level != null && level.isClientSide ? clientLaunchers : launchers.size();
	}
}
