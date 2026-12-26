/*
 * Copyright (c) 2024 - 2027 by Paul Hertz <ignotus@gmail.com>
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package net.paulhertz.pixelaudio.curves;

import net.paulhertz.pixelaudio.granular.GestureGranularConfig.Builder;

/**
 * AudioBrush subclass for PAGranularInstrument.
 */
public class GranularBrush extends AudioBrush {

	public GranularBrush(PACurveMaker curve, Builder cfg) {
		super(curve, cfg);
	}

}
