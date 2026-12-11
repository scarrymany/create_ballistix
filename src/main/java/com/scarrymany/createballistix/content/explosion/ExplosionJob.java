package com.scarrymany.createballistix.content.explosion;

/** Work an explosion spreads over several ticks. */
public interface ExplosionJob {
	/**
	 * @param budget blocks this job may still change this tick
	 * @return blocks changed (counted against the shared budget)
	 */
	int tick(int budget);

	boolean done();
}
