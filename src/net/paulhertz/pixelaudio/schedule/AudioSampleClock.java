/*
 * Copyright (c) 2024 - 2027 by Paul Hertz <ignotus@gmail.com>
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package net.paulhertz.pixelaudio.schedule;

/**
 * Minimal contract for an audio-rate sample clock.
 *
 * <p>{@code AudioSampleClock} lets application code schedule multiple synth engines against
 * one shared notion of audio time without depending on the implementation that owns the clock.
 * A sampler, granular instrument, dedicated transport UGen, or future external-sync adapter
 * can implement this interface as long as it can report an absolute sample cursor and the
 * sample rate used to interpret that cursor.</p>
 */
public interface AudioSampleClock {

    /**
     * Returns the current absolute sample time for this clock.
     *
     * @return current sample cursor
     */
    long getCurrentSampleTime();

    /**
     * Returns the sample rate used by this clock.
     *
     * @return sample rate in Hz
     */
    float getSampleRate();
}
