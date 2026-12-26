/*
 * Copyright (c) 2024 - 2027 by Paul Hertz <ignotus@gmail.com>
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package net.paulhertz.pixelaudio.schedule;

// TODO extended classes for different types of time-based events, as in AudioScheduler

/**
 * Used to schedule or track events that take place at specific coordinate locations.
 * Used in multiple example sketches. 
 */
public class TimedLocation implements Comparable<TimedLocation> {
	private int x;
	private int y;
	private int eventTime;
	private boolean isStale;
	private int durationMs = 0;

	/**
	 * Creates a timed location with a duration.
	 *
	 * @param x x-coordinate
	 * @param y y-coordinate
	 * @param eventTime event time in milliseconds
	 * @param durationMs duration in milliseconds
	 */
	public TimedLocation(int x, int y, int eventTime, int durationMs) {
		this.x = x;
		this.y = y;
		this.eventTime = eventTime;
		this.durationMs = durationMs;
		this.isStale = false;
	}

	/**
	 * Creates a timed location with no duration.
	 *
	 * @param x x-coordinate
	 * @param y y-coordinate
	 * @param eventTime event time in milliseconds
	 */
	public TimedLocation(int x, int y, int eventTime) {
		this(x, y, eventTime, 0);
	}

	/** @return x-coordinate */
	public int getX() {
		return this.x;
	}

	/** @return y-coordinate */
	public int getY() {
		return this.y;
	}

	/** @return event time in milliseconds */
	public int eventTime() {
		return this.eventTime;
	}

	/** @return true when this location should be ignored by consumers */
	public boolean isStale() {
		return this.isStale;
	}

	/** @param stale true to mark this location stale */
	public void setStale(boolean stale) {
		this.isStale = stale;
	}
		
	/** @return duration in milliseconds */
	public int getDurationMs() {
		return durationMs;
	}

	/** @param durationMs duration in milliseconds */
	public void setDurationMs(int durationMs) {
		this.durationMs = durationMs;
	}

	public int compareTo(TimedLocation tl) {
		if (eventTime() > tl.eventTime()) return 1;
		else {
			if (eventTime() == tl.eventTime) return 0;
			else return -1;
		}
	}
	
	
}
