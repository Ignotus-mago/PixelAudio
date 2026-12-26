/*
 * Copyright (c) 2024 - 2027 by Paul Hertz <ignotus@gmail.com>
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package net.paulhertz.pixelaudio.curves;

/**
 * Minimal interface for interpolated curves.
 */
public interface PAControlCurve {
    float sample(float u);   // canonical form
}
