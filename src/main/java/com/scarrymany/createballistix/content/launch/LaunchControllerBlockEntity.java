package com.scarrymany.createballistix.content.launch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.config.CBServerConfig;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.content.flight.RocketTracker;
import com.scarrymany.createballistix.content.flight.Telemetry;
import com.scarrymany.createballistix.content.rocket.RocketBlueprint;
import com.scarrymany.createballistix.content.rocket.RocketError;
import com.scarrymany.createballistix.content.rocket.RocketValidator;
import com.scarrymany.createballistix.content.rocket.WarheadType;
import com.scarrymany.createballistix.physics.BallisticSolver;
import com.scarrymany.createballistix.physics.BallisticSolver.Solution;
import com.scarrymany.createballistix.physics.BallisticSolver.Status;
import com.scarrymany.createballistix.physics.DVec;
import com.scarrymany.createballistix.physics.FlightConstants;
import com.scarrymany.createballistix.physics.FlightPhase;
import com.scarrymany.createballistix.physics.FlightPlan;
import com.scarrymany.createballistix.physics.RocketSpec;
import com.scarrymany.createballistix.registry.CBSounds;
import com.scarrymany.createballistix.util.DVecs;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class LaunchControllerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	public enum State {
		IDLE, COUNTDOWN, LAUNCHED
	}

	/** What the screen, the goggles and the display link show about the rocket on the pad. */
	public record Summary(List<RocketError> errors, double mass, double twr, double deltaV, int height, int stages,
						  int fuelMb, @Nullable WarheadType warhead, boolean guided, int railBlocks, int clamps,
						  int masts, boolean deflector) {
		static final Summary NONE = new Summary(List.of(RocketError.NO_PAD), 0, 0, 0, 0, 0, 0, null, false, 0, 0, 0,
			false);

		public boolean ready() {
			return errors.isEmpty();
		}
	}

	private static final int COMPUTER_TIMEOUT = 60;
	/** Seconds before T-0 at which the umbilical arms swing away. */
	private static final int MAST_RETRACT_TICKS = 60;

	// ------------------------------------------------------------------ synced state
	private State state = State.IDLE;
	private Summary summary = Summary.NONE;
	@Nullable
	private Solution solution;
	@Nullable
	private BlockPos padCenter;
	@Nullable
	private BlockPos target;
	private String targetName = "";
	private int countdownSeconds = -1;
	private int countdown = -1;
	private int rocketEntityId = -1;
	@Nullable
	private String lastMessage;

	// ------------------------------------------------------------------ server state
	@Nullable
	private BlockPos linkedComputer;
	private int computerTimer;
	@Nullable
	private BlockPos remoteTarget;
	@Nullable
	private CompletableFuture<Solution> pending;
	private long pendingKey;
	private long solvedKey;
	@Nullable
	private DVec aimTarget;
	@Nullable
	private DVec guidanceTarget;
	private int launchedTicks;

	public LaunchControllerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		setLazyTickRate(10);
	}

	// ================================================================== queries

	public State getState() {
		return state;
	}

	public boolean isCountingDown() {
		return state == State.COUNTDOWN;
	}

	public Summary getSummary() {
		return summary;
	}

	@Nullable
	public Solution getSolution() {
		return solution;
	}

	@Nullable
	public BlockPos getTarget() {
		return target;
	}

	public String getTargetName() {
		return targetName;
	}

	public int getCountdownSeconds() {
		return countdownSeconds < 0 ? CBConfigs.server().countdownDefault.get() : countdownSeconds;
	}

	public int getCountdownTicks() {
		return countdown;
	}

	public int getRocketEntityId() {
		return rocketEntityId;
	}

	@Nullable
	public String getLastMessage() {
		return lastMessage;
	}

	@Nullable
	public BlockPos getPadCenter() {
		return padCenter;
	}

	public int comparatorOutput() {
		return switch (state) {
			case COUNTDOWN -> 15;
			case LAUNCHED -> 10;
			case IDLE -> summary.ready() && solution != null && solution.ok() ? 5 : 0;
		};
	}

	/** Errors that block a launch right now (rocket checks, target and trajectory). */
	public List<RocketError> blockingErrors() {
		List<RocketError> errors = new ArrayList<>(summary.errors());
		if (target == null)
			errors.add(RocketError.NO_TARGET);
		else if (solution != null && !solution.ok() && errors.isEmpty())
			errors.add(solution.status() == Status.TOO_CLOSE ? RocketError.TOO_CLOSE : RocketError.OUT_OF_RANGE);
		return errors;
	}

	// ================================================================== links

	public void attachComputer(BlockPos computer) {
		linkedComputer = computer.immutable();
		computerTimer = COMPUTER_TIMEOUT;
	}

	@Nullable
	private TargetingComputerBlockEntity findComputer() {
		if (level == null)
			return null;
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values())
			if (level.getBlockEntity(worldPosition.relative(d)) instanceof TargetingComputerBlockEntity be)
				return be;
		if (linkedComputer != null && computerTimer > 0
			&& level.getBlockEntity(linkedComputer) instanceof TargetingComputerBlockEntity be)
			return be;
		return null;
	}

	/** Target set by a computer peripheral; overrides the targeting computer until cleared. */
	public void setRemoteTarget(@Nullable BlockPos pos) {
		remoteTarget = pos == null ? null : pos.immutable();
		refresh();
	}

	// ================================================================== ticking

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		if (computerTimer > 0)
			computerTimer--;

		if (pending != null && pending.isDone()) {
			Solution result = pending.getNow(null);
			pending = null;
			if (result != null) {
				solution = result;
				solvedKey = pendingKey;
				sendData();
			}
		}

		switch (state) {
			case COUNTDOWN -> tickCountdown();
			case LAUNCHED -> {
				if (++launchedTicks > 40) {
					state = State.IDLE;
					notifyUpdate();
				}
			}
			default -> {}
		}
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		if (level == null || level.isClientSide || state == State.COUNTDOWN)
			return;
		refresh();
	}

	/** Re-reads the pad, the rocket and the target, and starts a new trajectory solution if anything changed. */
	public void refresh() {
		if (level == null || level.isClientSide)
			return;
		CBServerConfig cfg = CBConfigs.server();
		FlightConstants c = cfg.flightConstants();

		BlockPos pad = LaunchSite.findPad(level, worldPosition);
		Summary nextSummary;
		RocketBlueprint bp = null;
		LaunchSite site = null;
		if (pad == null) {
			nextSummary = Summary.NONE;
		} else {
			bp = RocketValidator.scan(level, pad.above(), cfg.maxHeight.get());
			site = LaunchSite.scan(level, pad, bp.height());
			List<RocketError> errors = new ArrayList<>(bp.errors);
			if (bp.height() > 0) {
				RocketError sky = LaunchSite.checkSky(level, pad, bp.height());
				if (sky != null)
					errors.add(sky);
			}
			RocketSpec spec = bp.height() == 0 ? null : bp.toSpec(c);
			nextSummary = new Summary(List.copyOf(errors), spec == null ? 0 : spec.totalMass(c),
				spec == null ? 0 : spec.thrustToWeight(c), spec == null ? 0 : spec.deltaV(c), bp.height(),
				bp.stageStarts.size(), bp.totalFuel(), bp.warheadIndex >= 0 ? bp.warhead() : null, bp.hasGuidance,
				site.railBlocks(), site.clamps().size(), site.masts().size(), site.deflector() != null);
		}

		BlockPos nextTarget = remoteTarget;
		String nextName = "";
		if (nextTarget == null) {
			TargetingComputerBlockEntity computer = findComputer();
			if (computer != null) {
				nextTarget = computer.getActiveTarget();
				nextName = computer.getName(computer.getSelected());
			}
		}

		boolean changed = !Objects.equals(pad, padCenter) || !nextSummary.equals(summary)
			|| !Objects.equals(nextTarget, target) || !nextName.equals(targetName);
		padCenter = pad;
		summary = nextSummary;
		target = nextTarget;
		targetName = nextName;

		if (bp != null && target != null && bp.height() > 0 && bp.errors.isEmpty()) {
			long key = solveKey(bp, site, target);
			if (key != solvedKey && key != pendingKey) {
				RocketSpec spec = bp.toSpec(c);
				DVec start = bottomCenter(pad);
				DVec goal = DVecs.of(target);
				double rail = railBlocks(site);
				pendingKey = key;
				pending = CompletableFuture.supplyAsync(() -> BallisticSolver.solve(spec, c, start, goal, rail),
					Util.backgroundExecutor());
			}
		} else if (solution != null) {
			solution = null;
			solvedKey = 0;
			changed = true;
		}
		if (changed)
			notifyUpdate();
	}

	private static long solveKey(RocketBlueprint bp, LaunchSite site, BlockPos target) {
		int[] fuelSteps = Arrays.stream(bp.fuel).map(f -> f / 250).toArray();
		return Objects.hash(bp.states, Arrays.hashCode(fuelSteps), site.padCenter(), site.railBlocks(), target);
	}

	private static DVec bottomCenter(BlockPos pad) {
		return new DVec(pad.getX() + 0.5, pad.getY() + 1, pad.getZ() + 0.5);
	}

	private static double railBlocks(LaunchSite site) {
		return Math.max(2, site.railBlocks() * CBConfigs.server().railStraightBlocks.get());
	}

	// ================================================================== countdown and launch

	public void setCountdownSeconds(int seconds) {
		countdownSeconds = Mth.clamp(seconds, 0, 60);
		notifyUpdate();
	}

	/** Starts the countdown if everything checks out. Returns the message key of the reason it did not. */
	@Nullable
	public String startCountdown(@Nullable Player player) {
		if (level == null || level.isClientSide)
			return null;
		if (state != State.IDLE)
			return "controller.busy";
		refresh();
		if (pending != null) {
			Solution result = pending.join();
			pending = null;
			solution = result;
			solvedKey = pendingKey;
		}
		List<RocketError> errors = blockingErrors();
		if (RocketTracker.count() >= CBConfigs.server().maxActiveRockets.get())
			errors.add(RocketError.TOO_MANY_ROCKETS);
		if (target != null && solution != null && solution.ok()
			&& solution.range() > CBConfigs.server().maxRange.get())
			errors.add(RocketError.OUT_OF_RANGE);
		if (!errors.isEmpty()) {
			setMessage(errors.getFirst().key());
			return errors.getFirst().key();
		}

		state = State.COUNTDOWN;
		countdown = getCountdownSeconds() * 20;
		pickAimPoint();
		forSite(site -> {
			for (BlockPos p : site.clamps())
				if (level.getBlockEntity(p) instanceof LaunchClampBlockEntity clamp)
					clamp.engage();
		});
		setMessage("controller.countdown_started");
		notifyUpdate();
		return null;
	}

	public void abort() {
		if (state != State.COUNTDOWN)
			return;
		state = State.IDLE;
		countdown = -1;
		forSite(site -> {
			for (BlockPos p : site.masts())
				if (level.getBlockEntity(p) instanceof UmbilicalMastBlockEntity mast)
					mast.setRetracted(false);
		});
		setMessage("controller.aborted");
		notifyUpdate();
	}

	private void pickAimPoint() {
		if (target == null || solution == null)
			return;
		CBServerConfig cfg = CBConfigs.server();
		RandomSource random = level.getRandom();
		DVec goal = DVecs.of(target);
		guidanceTarget = null;
		double sigma;
		if (summary.guided()) {
			sigma = cfg.guidedCep.get();
			guidanceTarget = goal.add(new DVec(random.nextGaussian() * sigma, 0, random.nextGaussian() * sigma));
			aimTarget = goal;
		} else {
			sigma = cfg.unguidedSpread.get() * solution.range() * 0.5;
			aimTarget = goal.add(new DVec(random.nextGaussian() * sigma, 0, random.nextGaussian() * sigma));
		}
	}

	private void tickCountdown() {
		countdown--;
		if (countdown > 0 && countdown % 20 == 0) {
			float pitch = countdown <= 60 ? 1.4f : 1.0f;
			level.playSound(null, worldPosition, CBSounds.COUNTDOWN_BEEP.get(), SoundSource.BLOCKS, 1.5f, pitch);
		}
		if (countdown == MAST_RETRACT_TICKS)
			forSite(site -> {
				for (BlockPos p : site.masts())
					if (level.getBlockEntity(p) instanceof UmbilicalMastBlockEntity mast)
						mast.setRetracted(true);
			});
		if (countdown % 20 == 0)
			sendData();
		if (countdown <= 0)
			launch();
	}

	private void launch() {
		state = State.IDLE;
		countdown = -1;
		if (!(level instanceof ServerLevel server) || padCenter == null) {
			setMessage(RocketError.NO_PAD.key());
			notifyUpdate();
			return;
		}
		CBServerConfig cfg = CBConfigs.server();
		FlightConstants c = cfg.flightConstants();
		RocketBlueprint bp = RocketValidator.scan(level, padCenter.above(), cfg.maxHeight.get());
		LaunchSite site = LaunchSite.scan(level, padCenter, bp.height());
		List<RocketError> errors = new ArrayList<>(bp.errors);
		RocketError sky = bp.height() == 0 ? null : LaunchSite.checkSky(level, padCenter, bp.height());
		if (sky != null)
			errors.add(sky);
		if (target == null)
			errors.add(RocketError.NO_TARGET);
		if (!errors.isEmpty()) {
			setMessage(errors.getFirst().key());
			notifyUpdate();
			return;
		}

		RocketSpec spec = bp.toSpec(c);
		DVec start = bottomCenter(padCenter);
		double rail = railBlocks(site);
		DVec aim = aimTarget == null ? DVecs.of(target) : aimTarget;
		Solution aimed = BallisticSolver.solve(spec, c, start, aim, rail);
		if (!aimed.ok()) {
			aimed = BallisticSolver.solve(spec, c, start, DVecs.of(target), rail);
			if (!aimed.ok()) {
				setMessage(aimed.status() == Status.TOO_CLOSE ? RocketError.TOO_CLOSE.key() : RocketError.OUT_OF_RANGE.key());
				notifyUpdate();
				return;
			}
		}
		int hold = site.clamps().isEmpty() ? 0 : cfg.clampHoldTicks.get();
		DVec guidance = bp.hasGuidance ? (guidanceTarget != null ? guidanceTarget : DVecs.of(target)) : null;
		FlightPlan plan = new FlightPlan(aimed.pitch(), aimed.azimuth(), guidance, rail, hold, aimed.cutoffTicks());

		// lift the rocket off the pad
		for (int i = bp.height() - 1; i >= 0; i--)
			level.setBlock(padCenter.above(1 + i), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);

		RocketEntity rocket = RocketEntity.launch(server, bp, plan, start, GlobalPos.of(level.dimension(), worldPosition),
			site.deflector(), site.clamps(), DVecs.of(target));
		rocketEntityId = rocket.getId();
		state = State.LAUNCHED;
		launchedTicks = 0;
		solution = null;
		solvedKey = 0;
		setMessage("controller.launched");
		notifyUpdate();
	}

	private void forSite(java.util.function.Consumer<LaunchSite> action) {
		if (level == null || padCenter == null)
			return;
		action.accept(LaunchSite.scan(level, padCenter, Math.max(summary.height(), 1)));
	}

	private void setMessage(@Nullable String key) {
		lastMessage = key;
	}

	/** Pre-launch telemetry ("T-10") shown by receivers while the countdown runs. */
	public Telemetry countdownTelemetry() {
		return new Telemetry(0, 0, 100, FlightPhase.HOLD, countdown, Telemetry.Result.IN_FLIGHT,
			padCenter == null ? worldPosition : padCenter, level == null ? 0 : level.getGameTime());
	}

	// ================================================================== display

	public List<Component> describe() {
		List<Component> lines = new ArrayList<>();
		if (state == State.COUNTDOWN)
			lines.add(CreateBallistix.lang().translate("controller.status.countdown", Mth.ceil(countdown / 20f)).component());
		else if (blockingErrors().isEmpty())
			lines.add(CreateBallistix.lang().translate("controller.status.ready").component());
		else
			lines.add(CreateBallistix.lang().translate(blockingErrors().getFirst().key()).component());
		if (target != null)
			lines.add(CreateBallistix.lang().translate("controller.target", target.getX(), target.getY(), target.getZ())
				.component());
		if (solution != null && solution.ok())
			lines.add(CreateBallistix.lang().translate("controller.range", Math.round(solution.range()),
				Math.round(solution.maxRange())).component());
		return lines;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CreateBallistix.lang().translate("gui.goggles.launch_controller").forGoggles(tooltip);
		List<RocketError> errors = blockingErrors();
		if (state == State.COUNTDOWN)
			CreateBallistix.lang().translate("controller.status.countdown", Mth.ceil(countdown / 20f))
				.style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
		else if (errors.isEmpty())
			CreateBallistix.lang().translate("controller.status.ready").style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
		for (RocketError e : errors)
			CreateBallistix.lang().translate(e.key()).style(ChatFormatting.RED).forGoggles(tooltip, 1);
		if (summary.height() > 0) {
			CreateBallistix.lang().translate("controller.mass", String.format(Locale.ROOT, "%.1f", summary.mass()))
				.style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
			CreateBallistix.lang().translate("controller.twr", String.format(Locale.ROOT, "%.2f", summary.twr()))
				.style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		}
		if (solution != null && solution.ok())
			CreateBallistix.lang().translate("controller.range", Math.round(solution.range()),
				Math.round(solution.maxRange())).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
		return true;
	}

	// ================================================================== persistence

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putString("State", state.name());
		tag.putInt("Countdown", countdown);
		tag.putInt("CountdownSeconds", countdownSeconds);
		if (padCenter != null)
			tag.put("Pad", NbtUtils.writeBlockPos(padCenter));
		if (target != null)
			tag.put("Target", NbtUtils.writeBlockPos(target));
		tag.putString("TargetName", targetName);
		if (remoteTarget != null)
			tag.put("RemoteTarget", NbtUtils.writeBlockPos(remoteTarget));
		if (lastMessage != null)
			tag.putString("Message", lastMessage);
		tag.putInt("RocketId", rocketEntityId);
		if (aimTarget != null)
			tag.put("Aim", DVecs.write(aimTarget));
		if (guidanceTarget != null)
			tag.put("Guidance", DVecs.write(guidanceTarget));
		writeSummary(tag);
		if (solution != null) {
			CompoundTag s = new CompoundTag();
			s.putString("Status", solution.status().name());
			s.putDouble("Pitch", solution.pitch());
			s.putDouble("Azimuth", solution.azimuth());
			s.putDouble("Cutoff", solution.cutoffTicks());
			s.putDouble("Range", solution.range());
			s.putDouble("MaxRange", solution.maxRange());
			s.putInt("Ticks", solution.flightTicks());
			s.putDouble("Apex", solution.apex());
			tag.put("Solution", s);
		}
	}

	private void writeSummary(CompoundTag tag) {
		CompoundTag s = new CompoundTag();
		s.putString("Errors", String.join(",", summary.errors().stream().map(Enum::name).toList()));
		s.putDouble("Mass", summary.mass());
		s.putDouble("Twr", summary.twr());
		s.putDouble("Dv", summary.deltaV());
		s.putInt("Height", summary.height());
		s.putInt("Stages", summary.stages());
		s.putInt("Fuel", summary.fuelMb());
		if (summary.warhead() != null)
			s.putString("Warhead", summary.warhead().name());
		s.putBoolean("Guided", summary.guided());
		s.putInt("Rails", summary.railBlocks());
		s.putInt("Clamps", summary.clamps());
		s.putInt("Masts", summary.masts());
		s.putBoolean("Deflector", summary.deflector());
		tag.put("Summary", s);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		try {
			state = State.valueOf(tag.getString("State"));
		} catch (IllegalArgumentException e) {
			state = State.IDLE;
		}
		countdown = tag.getInt("Countdown");
		countdownSeconds = tag.contains("CountdownSeconds") ? tag.getInt("CountdownSeconds") : -1;
		padCenter = NbtUtils.readBlockPos(tag, "Pad").orElse(null);
		target = NbtUtils.readBlockPos(tag, "Target").orElse(null);
		targetName = tag.getString("TargetName");
		remoteTarget = NbtUtils.readBlockPos(tag, "RemoteTarget").orElse(null);
		lastMessage = tag.contains("Message") ? tag.getString("Message") : null;
		rocketEntityId = tag.contains("RocketId") ? tag.getInt("RocketId") : -1;
		aimTarget = tag.contains("Aim") ? DVecs.read(tag.getCompound("Aim")) : null;
		guidanceTarget = tag.contains("Guidance") ? DVecs.read(tag.getCompound("Guidance")) : null;
		readSummary(tag.getCompound("Summary"));
		if (tag.contains("Solution")) {
			CompoundTag s = tag.getCompound("Solution");
			Status status;
			try {
				status = Status.valueOf(s.getString("Status"));
			} catch (IllegalArgumentException e) {
				status = Status.NO_THRUST;
			}
			solution = new Solution(status, s.getDouble("Pitch"), s.getDouble("Azimuth"), s.getDouble("Cutoff"),
				s.getDouble("Range"), s.getDouble("MaxRange"), s.getInt("Ticks"), s.getDouble("Apex"));
		} else {
			solution = null;
		}
		if (!clientPacket && state != State.COUNTDOWN)
			state = State.IDLE;
	}

	private void readSummary(CompoundTag s) {
		if (s.isEmpty()) {
			summary = Summary.NONE;
			return;
		}
		List<RocketError> errors = new ArrayList<>();
		for (String name : s.getString("Errors").split(","))
			if (!name.isEmpty())
				try {
					errors.add(RocketError.valueOf(name));
				} catch (IllegalArgumentException ignored) {}
		WarheadType warhead = null;
		if (s.contains("Warhead"))
			try {
				warhead = WarheadType.valueOf(s.getString("Warhead"));
			} catch (IllegalArgumentException ignored) {}
		summary = new Summary(List.copyOf(errors), s.getDouble("Mass"), s.getDouble("Twr"), s.getDouble("Dv"),
			s.getInt("Height"), s.getInt("Stages"), s.getInt("Fuel"), warhead, s.getBoolean("Guided"),
			s.getInt("Rails"), s.getInt("Clamps"), s.getInt("Masts"), s.getBoolean("Deflector"));
	}
}
