/*
 * Copyright (c) 2024 - 2027 by Paul Hertz <ignotus@gmail.com>
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package net.paulhertz.pixelaudio.granular;

/**
 * Minimal, library-agnostic audio source abstraction for PixelAudio voices.
 *
 * <p>{@code PAFloatSource} deals only with floating-point audio buffers and sample indices.
 * It deliberately avoids Minim and Processing types so sources can be rendered by PixelAudio's
 * voice classes without depending on a particular audio backend.</p>
 *
 * <p>Implementations are expected to be safe for audio-thread use:</p>
 * <ul>
 *   <li>mix into output buffers rather than clearing them;</li>
 *   <li>avoid allocation and blocking work in {@link #renderBlock(long, int, float[], float[])};</li>
 *   <li>treat {@code blockStart} as an absolute sample position in the source's playback domain.</li>
 * </ul>
 *
 * @see PASource
 */
public interface PAFloatSource {

    /**
     * Renders audio into the supplied block buffers.
     *
     * <p>Implementations should assume that {@code outL} and {@code outR} have at least
     * {@code blockSize} elements. Samples should be added to the buffers, not assigned over
     * existing contents, so multiple voices can accumulate into the same output block.</p>
     *
     * @param blockStart absolute output-frame index in the source's playback timeline
     * @param blockSize number of output frames to render
     * @param outL left channel buffer to mix into
     * @param outR right channel buffer to mix into; may be the same array as {@code outL} for mono
     */
    void renderBlock(long blockStart,
                     int blockSize,
                     float[] outL,
                     float[] outR);

    /**
     * Returns the source duration in output frames.
     *
     * @return duration in output frames, or {@link Long#MAX_VALUE} for an effectively infinite or streaming source
     */
    long lengthSamples();
}
