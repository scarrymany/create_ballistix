package com.scarrymany.createballistix.content.rocket;

import java.util.ArrayList;
import java.util.List;

import com.scarrymany.createballistix.config.CBServerConfig;
import com.scarrymany.createballistix.physics.FlightConstants;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Scans a rocket stack upward from its bottom segment and checks it against the grammar, bottom to top:
 * <pre>
 *   stage    := PROPULSION+ TANK*
 *   rocket   := stage (SEPARATOR stage){0,2} (FINS|DECOY)* WARHEAD GUIDANCE? NOSE?
 * </pre>
 * Fins and decoy dispensers may also sit inside a stage, between tanks. Motors must be cured, liquid stages need fuel, and liftoff TWR must
 * beat the configured minimum.
 */
public final class RocketValidator {
	private RocketValidator() {}

	public static RocketBlueprint scan(Level level, BlockPos bottom, int maxHeight) {
		List<BlockState> states = new ArrayList<>();
		List<Integer> fuel = new ArrayList<>();
		BlockPos p = bottom;
		for (int i = 0; i < maxHeight + 1; i++) {
			BlockState s = level.getBlockState(p);
			if (!(s.getBlock() instanceof IRocketSegment))
				break;
			states.add(s);
			fuel.add(level.getBlockEntity(p) instanceof LiquidFuelTankBlockEntity tank ? tank.getFuel() : 0);
			p = p.above();
		}
		return validate(new RocketBlueprint(states, fuel.stream().mapToInt(Integer::intValue).toArray()));
	}

	public static RocketBlueprint validate(RocketBlueprint bp) {
		CBServerConfig cfg = com.scarrymany.createballistix.config.CBConfigs.serverLoaded()
			? com.scarrymany.createballistix.config.CBConfigs.server() : null;
		int minH = cfg == null ? 3 : cfg.minHeight.get();
		int maxH = cfg == null ? 24 : cfg.maxHeight.get();
		int maxStages = cfg == null ? 3 : cfg.maxStages.get();
		double minTwr = cfg == null ? 1.15 : cfg.minTwr.get();

		int n = bp.height();
		if (n == 0) {
			bp.errors.add(RocketError.NO_ROCKET);
			return bp;
		}
		if (n < minH)
			bp.errors.add(RocketError.TOO_SHORT);
		if (n > maxH)
			bp.errors.add(RocketError.TOO_TALL);

		int i = 0;
		int stages = 0;
		boolean expectStage = true;
		while (i < n && expectStage) {
			expectStage = false;
			if (!bp.role(i).isPropulsion()) {
				bp.errors.add(stages == 0 ? RocketError.NO_PROPULSION : RocketError.EMPTY_STAGE);
				break;
			}
			bp.stageStarts.add(i);
			stages++;
			boolean liquid = false;
			int stageFuel = 0;
			while (i < n && bp.role(i).isPropulsion()) {
				SegmentRole r = bp.role(i);
				if (r == SegmentRole.LIQUID_ENGINE)
					liquid = true;
				if (r == SegmentRole.SOLID_MOTOR
					&& bp.states.get(i).getValue(SolidRocketMotorBlock.FILL) != SolidRocketMotorBlock.Fill.CURED
					&& !bp.errors.contains(RocketError.UNCURED_MOTOR))
					bp.errors.add(RocketError.UNCURED_MOTOR);
				i++;
			}
			while (i < n && (bp.role(i) == SegmentRole.TANK || bp.role(i) == SegmentRole.FINS
				|| bp.role(i) == SegmentRole.DECOY)) {
				if (bp.role(i) == SegmentRole.FINS)
					bp.hasFins = true;
				stageFuel += bp.fuel[i];
				i++;
			}
			if (liquid && stageFuel <= 0 && !bp.errors.contains(RocketError.NO_FUEL))
				bp.errors.add(RocketError.NO_FUEL);
			if (i < n && bp.role(i) == SegmentRole.SEPARATOR) {
				i++;
				expectStage = true;
			}
		}
		if (stages > maxStages)
			bp.errors.add(RocketError.TOO_MANY_STAGES);

		while (i < n && (bp.role(i) == SegmentRole.FINS || bp.role(i) == SegmentRole.DECOY)) {
			if (bp.role(i) == SegmentRole.FINS)
				bp.hasFins = true;
			i++;
		}
		int warheads = 0;
		for (int k = 0; k < n; k++)
			if (bp.role(k) == SegmentRole.WARHEAD)
				warheads++;
		if (warheads == 0)
			bp.errors.add(RocketError.NO_WARHEAD);
		else if (warheads > 1)
			bp.errors.add(RocketError.MULTIPLE_WARHEADS);

		if (i < n && bp.role(i) == SegmentRole.WARHEAD) {
			bp.warheadIndex = i;
			i++;
			if (i < n && bp.role(i) == SegmentRole.GUIDANCE) {
				bp.hasGuidance = true;
				i++;
			}
			if (i < n && bp.role(i) == SegmentRole.NOSE) {
				bp.hasNose = true;
				i++;
			}
		}
		if (i < n && !bp.errors.contains(RocketError.BAD_ORDER) && warheads == 1)
			bp.errors.add(RocketError.BAD_ORDER);

		if (bp.errors.isEmpty()) {
			FlightConstants c = com.scarrymany.createballistix.config.CBConfigs.serverLoaded()
				? com.scarrymany.createballistix.config.CBConfigs.server().flightConstants() : FlightConstants.defaults();
			if (bp.toSpec(c).thrustToWeight(c) <= minTwr)
				bp.errors.add(RocketError.LOW_TWR);
		}
		return bp;
	}
}
