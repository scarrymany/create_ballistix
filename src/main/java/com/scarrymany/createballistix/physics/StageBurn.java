package com.scarrymany.createballistix.physics;

/**
 * Mutable burn state of one stage: liquid fuel left and solid motor burn time. Shared by the flight and the solver.
 */
public final class StageBurn {
	private final StageSpec spec;
	private final FlightConstants c;
	private int fuelMb;
	private int solidTicks;
	private boolean ignited;

	public StageBurn(StageSpec spec, FlightConstants c) {
		this.spec = spec;
		this.c = c;
		this.fuelMb = spec.liquidFuelMb();
		this.solidTicks = spec.solidMotors() > 0 ? c.solidBurnTicks() : 0;
	}

	public StageBurn(StageSpec spec, FlightConstants c, int fuelMb, int solidTicks, boolean ignited) {
		this(spec, c);
		this.fuelMb = fuelMb;
		this.solidTicks = solidTicks;
		this.ignited = ignited;
	}

	public StageSpec spec() {
		return spec;
	}

	public int fuelMb() {
		return fuelMb;
	}

	public int solidTicks() {
		return solidTicks;
	}

	public boolean ignited() {
		return ignited;
	}

	public void ignite() {
		ignited = true;
	}

	public boolean liquidBurning() {
		return spec.liquidEngines() > 0 && fuelMb > 0;
	}

	public boolean solidBurning() {
		return spec.solidMotors() > 0 && solidTicks > 0;
	}

	public boolean burnedOut() {
		return !liquidBurning() && !solidBurning();
	}

	/** Thrust this tick, before throttle. */
	public double thrust() {
		double t = 0;
		if (liquidBurning())
			t += spec.liquidEngines() * c.liquidThrust() * Math.min(1, fuelMb / (double) liquidUsePerTick());
		if (solidBurning())
			t += spec.solidMotors() * c.solidThrust();
		return t;
	}

	public double liquidThrustFraction() {
		double t = thrust();
		if (t <= 0)
			return 0;
		return liquidBurning() ? spec.liquidEngines() * c.liquidThrust() / t : 0;
	}

	private int liquidUsePerTick() {
		return spec.liquidEngines() * c.liquidBurnMbPerTick();
	}

	public double currentMass() {
		double solidProp = 0;
		if (spec.solidMotors() > 0)
			solidProp = spec.solidMotors() * c.solidPropellantMass() * (solidTicks / (double) c.solidBurnTicks());
		return spec.dryMass() + fuelMb * c.fuelMassPerMb() + solidProp;
	}

	/** Consumes one tick of propellant. Liquid engines may be throttled; solid motors cannot. */
	public void tick(double throttle) {
		if (liquidBurning())
			fuelMb = Math.max(0, fuelMb - (int) Math.ceil(liquidUsePerTick() * throttle));
		if (solidBurning())
			solidTicks--;
	}

	public void tick() {
		tick(1);
	}

	public void cutLiquid() {
		fuelMb = 0;
	}
}
