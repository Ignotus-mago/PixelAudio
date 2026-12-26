/*
 * Copyright (c) 2024 - 2027 by Paul Hertz <ignotus@gmail.com>
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package net.paulhertz.pixelaudio.curves;

/**
 * PAGesture provides a interface for "gesture" defined by:
 * <ol>
 *   <li>a list of points and </li> 
 *   <li>a list of time offsets where</li>
 *   <li>both lists have the same cardinality and</li> 
 *   <li>time offsets are monotonically non-decreasing. In addition,</li> 
 *   <li>the time list is expected (but not required) to start with a first element 0.</li>  
 * </ol>  
 * <p>Absolute time of gesture creation can be returned from getStartTimeMs(), 
 * possibly as millis from application start.</p>
 * 
 * <p>Gestures are often captured from GUI interaction, as is the case with PACurveMaker. 
 * PAGesture opens the way to use many different sources for generating gestures. 
 * "Gesture" is a core concept in the PixelAudio library, implemented by PACurveMaker, in particular.</p>
 * 
 * @see net.paulhertz.pixelaudio.schedule.GestureSchedule
 * 
 */
public interface PAGesture {
	/**
	 * Dense gesture points.
	 *
	 * @return gesture points
	 */
	java.util.List<processing.core.PVector> getAllPoints();

	/**
	 * Time offsets in ms, same length as getAllPoints(), first element typically 0.
	 *
	 * @return gesture time offsets in milliseconds
	 */
	float[] getTimeOffsetsMs();
	
	/**
	 * Absolute start time (e.g. millis() when gesture began).
	 *
	 * @return absolute gesture start time in milliseconds
	 */
	long getStartTimeMs();

	/** Convenience: a schedule over the dense gesture. */
	default net.paulhertz.pixelaudio.schedule.GestureSchedule getAllPointsSchedule() {
		return new net.paulhertz.pixelaudio.schedule.GestureSchedule(getAllPoints(), getTimeOffsetsMs());
	}

	/**
	 * Returns the number of gesture points.
	 *
	 * @return gesture point count
	 */
	default int size() { return getAllPoints().size(); }
	/**
	 * Reports whether the gesture contains no points.
	 *
	 * @return true when the gesture has no points
	 */
	default boolean isEmpty() { return size() == 0; }
}
