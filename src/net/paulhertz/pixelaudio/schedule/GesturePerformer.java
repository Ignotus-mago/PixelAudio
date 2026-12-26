/*
 * Copyright (c) 2024 - 2027 by Paul Hertz <ignotus@gmail.com>
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package net.paulhertz.pixelaudio.schedule;

import net.paulhertz.pixelaudio.curves.PACurveMaker;
import net.paulhertz.pixelaudio.granular.GestureGranularConfig;

// future GranularPerformer wraps granular gesture parameters
// future SamplerPerformer wraps your TimedLocation-based playback
// TODO delete, unused ... but maybe the concept is valuable? 

@Deprecated
interface GesturePerformer {
		
    void play(PACurveMaker curve, GestureGranularConfig config);
}
