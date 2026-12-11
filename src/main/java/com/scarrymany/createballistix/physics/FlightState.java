package com.scarrymany.createballistix.physics;

/**
 * Mutable state of one rocket in flight. Serialised by the rocket entity so flights survive save and reload.
 */
public final class FlightState {
	public DVec pos;
	public DVec vel = DVec.ZERO;
	public DVec heading = DVec.UP;
	public DVec start;
	public FlightPhase phase = FlightPhase.HOLD;
	public int tick;
	public int phaseTicks;
	public int stageIndex;
	public StageBurn burn;
	public double distanceFlown;
	public double throttle = 1;
	public boolean tumbling;
	/** Random tumble axis, re-rolled now and then so the tumble looks chaotic. */
	public DVec tumbleAxis = new DVec(1, 0, 0);
	/** Ticks of propellant actually burned since liftoff, compared with {@link FlightPlan#cutoffTicks()}. */
	public int burnTicks;
	/** Thrust was terminated by the plan: no more liquid burn and no further staging. */
	public boolean cutOff;
	public boolean hit;
	public DVec hitPos;

	public FlightState(DVec start, RocketSpec spec, FlightConstants c) {
		this.pos = start;
		this.start = start;
		this.burn = spec.stages().isEmpty() ? null : new StageBurn(spec.stages().get(0), c);
		if (burn != null)
			burn.ignite();
	}

	/** Mass of everything still attached: the current stage, all upper stages and the payload. */
	public double mass(RocketSpec spec, FlightConstants c) {
		double m = spec.payloadMass();
		for (int i = stageIndex + 1; i < spec.stages().size(); i++)
			m += spec.stages().get(i).totalMass(c);
		if (burn != null)
			m += burn.currentMass();
		return m;
	}

	public boolean lastStage(RocketSpec spec) {
		return stageIndex >= spec.stages().size() - 1;
	}

	public double horizontalDistanceFromStart() {
		return pos.sub(start).horizontalLength();
	}

	public void setPhase(FlightPhase phase) {
		if (this.phase != phase) {
			this.phase = phase;
			phaseTicks = 0;
		}
	}
}
