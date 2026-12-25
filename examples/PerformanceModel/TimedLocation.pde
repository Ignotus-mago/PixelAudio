/*----------------------------------------------------------------*/
/*                                                                */
/*                 TIME/LOCATION/ACTION METHODS                   */
/*                                                                */
/*----------------------------------------------------------------*/


// ------------- STANDARD SAMPLER AND GRANULAR BRUSH SCHEDULING ------------- //

/**
 	 * Schedule a simple animation to mark the activation of Sampler audio events at display locations.
 	 * @param sb       a SamplerBrush instance
 	 * @param clickX   x-coordinate
 	 * @param clickY   y-coordinate
 	 */
void scheduleSamplerBrushClick(SamplerBrush sb, int clickX, int clickY) {
  scheduleSamplerBrushClick(sb, clickX, clickY, null);
}

/**
 	 * Schedule a simple animation to mark the activation of Sampler audio events at a display locations.
 	 * @param sb          a SamplerBrush instance
 	 * @param clickX      x-coordinate
 	 * @param clickY      y-coordinate
 	 * @param gainCurve   PAControlCurve for gain dynamics
 	 */
void scheduleSamplerBrushClick(SamplerBrush sb, int clickX, int clickY, PAControlCurve gainCurve) {
  if (sb == null) return;
  ArrayList<PVector> pts = getPathPoints(sb);
  if (pts == null || pts.size() < 2) return;
  ensureSamplerReady();
  GestureGranularConfig snap = sb.snapshot();
  GestureSchedule sched = scheduleBuilder.build(sb.curve(), snap, audioOut.sampleRate());
  // ***** LIMIT SCHED TO IN-BOUNDS POINTS ***** TODO cache GestureSchedule
  sched = boundsPolicy.applySchedule(sched);
  if (sched == null || sched.isEmpty()) return;
  storeSamplerBrushEvents(sched, snap, millis() + 10, gainCurve);
  // *****]]] NETWORKING [[[***** //
  if (nd != null && isNetSendBrushTriggers) nd.oscSendTrig(samplerBrushes.indexOf(sb));
  if (isDebugging) {  // debugging signal position with window and possible animation shift
    PVector startPoint = sched.points.get(0);
    int clickPos = backingIndexFromLocal(
      mapper.lookupSignalPosShifted(clickX, clickY, totalShift)
      );
    int signalPos = backingIndexFromLocal(
      mapper.lookupSignalPosShifted((int) startPoint.x, (int) startPoint.y, totalShift)
      );
    println("-- sampler brush event, signalPos = "+ signalPos +", clickPos = "+ clickPos);
  }
}

/**
 	 * Adds audio/animation events to {@code samplerBrushEvents}
 	 * @param sched       schedule of audio/animation events
 	 * @param snap        snapshot of audio and curve configuration settings
 	 * @param startTime   time to start events, milliseconds
 	 * @param gainCurve   optional control curve for gain dynamics
 	 */
public void storeSamplerBrushEvents(GestureSchedule sched, GestureGranularConfig snap, int startTime, PAControlCurve gainCurve) {
  if (sched == null || sched.points == null || sched.timesMs == null) return;
  if (samplerBrushEvents == null) samplerBrushEvents = new ArrayList<>();
  // check sizes
  final int pointCount = sched.points.size();
  final int timeCount = sched.timesMs.length;
  final int n = Math.min(pointCount, timeCount);
  if (n == 0) return;
  if (pointCount != timeCount) {
    System.err.println("storeSamplerBrushEvents(): point/time mismatch: points="
      + pointCount + ", times=" + timeCount + ", using n=" + n);
  }
  // good to go
  final float baseGain = snap.gainLinear();
  final float[] gainPerEvent =
    (gainCurve != null) ? PAKeyframeControlCurve.expandToSchedule(gainCurve, sched) : null;
  final float pitch = snap.pitchRatio();
  final ADSRParams baseEnv = (snap.env != null) ? snap.env.copy() : samplerEnv;
  float lenSum = 0;
  synchronized (samplerBrushEventsLock) {
    for (int i = 0; i < n; i++) {
      PVector loc = sched.points.get(i);
      int x = Math.round(loc.x);
      int y = Math.round(loc.y);
      int pos = backingIndexFromLocal(mapper.lookupSignalPosShifted(x, y, totalShift));
      int eventDuration = snap.fitEnvelopeToBrush
        ? computeEnvDurationMs(sched, envNameFor(baseEnv), noteDuration)
        : snap.envDurationMs;
      int len = calcSampleLen(eventDuration, 1.0f, 0.0625f);
      int t = startTime + Math.round(sched.timesMs[i]);
      float pan = map(x, 0, width - 1, -0.875f, 0.875f);
      float gain = baseGain;
      if (gainPerEvent != null && i < gainPerEvent.length) {
        gain *= gainPerEvent[i];
      }
      samplerBrushEvents.add(
        new SamplerBrushEvent(x, y, t, pos, len, gain, pitch, baseEnv.copy(), pan)
        );
    }
    samplerBrushEvents.sort((a, b) -> Integer.compare(a.eventTimeMs, b.eventTimeMs));
  }
}

/**
 	 * Runs sampler brush events in the samplerTimeLocs list.
 	 */
public void runSamplerBrushEvents() {
  if (samplerBrushEvents == null || samplerBrushEvents.isEmpty()) return;
  int currentTime = millis();
  synchronized (samplerBrushEventsLock) {
    Iterator<SamplerBrushEvent> it = samplerBrushEvents.iterator();
    while (it.hasNext()) {
      SamplerBrushEvent evt = it.next();
      if (evt.eventTimeMs > currentTime) {
        // list is sorted, so we can stop early
        break;
      }
      playSample(evt.samplePos, evt.durationSamples, evt.gain, evt.env, evt.pitchRatio, evt.pan);
      int sampleX = PixelAudio.constrain(evt.x, 0, width - 1);
      int sampleY = PixelAudio.constrain(evt.y, 0, height - 1);
      pointTimeLocsAddPoint(new TimedLocation(sampleX, sampleY, 200 + millis()));
      it.remove();
    }
  }
}

/**
 	 * Convenience method when gain dynamics are not applied to a brush.
 	 *
 	 * @param gb        a GranularBrush
 	 * @param clickX    x-coordinate of point of activation
 	 * @param clickY    y-coordinate of point of activation
 	 */
public void scheduleGranularBrushClick(GranularBrush gb, int clickX, int clickY) {
  scheduleGranularBrushClick(gb, clickX, clickY, null);
}


/**
 	 * Schedules a response to a mouse click or hover + spacebar on a granular brush.
 	 *
 	 * @param gb          a GranularBrush
 	 * @param clickX      x-coordinate of point of activation
 	 * @param clickY      y-coordinate of point of activation
 	 * @param gainCurve   a control curve for gain dynamics
 	 */
public void scheduleGranularBrushClick(GranularBrush gb, int clickX, int clickY, PAControlCurve gainCurve) {
  if (gb == null) return;
  ArrayList<PVector> pts = getPathPoints(gb);
  if (pts == null || pts.size() < 2) return;
  ensureGranularReady();
  float[] buf = (granSignal != null) ? granSignal : audioSignal;
  // Snapshot config ONCE so schedule + params are consistent
  GestureGranularConfig snap = gb.snapshot();
  // TODO:
  // Define explicit semantics for cfg.resampleCount <= 0 and cfg.targetDurationMs <= 0.
  // Current assumption:
  //   resampleCount <= 0 → keep original gesture timing
  //   targetDurationMs <= 0 → keep natural duration
  // apply resample/duration/warp via scheduleBuilder
  GestureSchedule sched = scheduleBuilder.build(gb.curve(), snap, audioOut.sampleRate());
  if (sched == null || sched.isEmpty()) return;
  // ***** LIMIT SCHED TO IN-BOUNDS POINTS ***** TODO cache GestureSchedule
  sched = boundsPolicy.applySchedule(sched);
  if (isDebugging) {
    println("sched.size=" + sched.size()
      + " durationMs=" + sched.durationMs()
      + " cfg.resampleCount=" + snap.resampleCount
      + " cfg.targetDurationMs=" + snap.targetDurationMs
      + " cfg.pathMode=" + snap.pathMode
      + " warp=" + snap.warpShape);
  }
  boolean isGesture = gb.cfg().hopMode == HopMode.GESTURE;
  GestureGranularParams gParams = gb.cfg().build().toParams();
  GestureEventParams eventParams = prepareGranularGesture(buf, sched, gParams, gainCurve);
  playGranularGesture(buf, sched, gParams, eventParams);
  storeGranularCurveTL(sched, millis() + 10, isGesture);
  // *****]]] NETWORKING [[[***** //
  if (nd != null && isNetSendBrushTriggers) nd.oscSendTrig(granularBrushes.indexOf(gb));
  if (isDebugging) {
    PVector startPoint = sched.points.get(0);
    int clickPos = mapper.lookupSignalPos(clickX, clickY);
    int signalPos = mapper.lookupSignalPos((int)startPoint.x, (int)startPoint.y);
    println("-- granular brush event, signalPos = "+ signalPos +", clickPos = "+ clickPos);
  }
}

/**
 	 * Stores granular gesture time/location events in grainTimeLocs.
 	 *
 	 * @param sched        a GestureSchedule, the times when things happen and where they happen
 	 * @param startTime    time when a gesture starts
 	 * @param isGesture    is the timing gesture-based or fixed? ignored, for now
 	 */
public void storeGranularCurveTL(GestureSchedule sched, int startTime, boolean isGesture) {
  if (sched == null || sched.points == null || sched.timesMs == null) return;
  if (this.grainTimeLocs == null) grainTimeLocs = new ArrayList<>();
  int pointCount = sched.points.size();
  int timeCount = sched.timesMs.length;
  int n = Math.min(pointCount, timeCount);
  if (n == 0) return;
  if (pointCount != timeCount) {
    System.err.println("storeGranularCurveTL(): point/time mismatch: points="
      + pointCount + ", times=" + timeCount + ", using n=" + n);
  }
  synchronized (grainTimeLocsLock) {
    for (int i = 0; i < n; i++) {
      PVector loc = sched.points.get(i);
      int x = Math.round(loc.x);
      int y = Math.round(loc.y);
      int t = startTime + Math.round(sched.timesMs[i]);
      int d = 200;
      this.grainTimeLocs.add(new TimedLocation(x, y, t, d));
    }
    Collections.sort(grainTimeLocs);
  }
}

/**
 	 * Tracks and runs TimedLocation events in the grainLocsArray list, which is
 	 * associated with granular synthesis gestures.
 	 */
public void runGrainEvents() {
  if (grainTimeLocs == null || grainTimeLocs.isEmpty()) return;
  int t = millis();
  synchronized (grainTimeLocsLock) {
    for (Iterator<TimedLocation> iter = grainTimeLocs.iterator(); iter.hasNext(); ) {
      TimedLocation tl = iter.next();
      int low = tl.eventTime();
      int high = (tl.eventTime() + tl.getDurationMs());
      if (t >= low && t < high) { // event in the interval between low and high
        drawCircle(tl.getX(), tl.getY());
      } else {
        if (t >= high) {        // event in the past
          tl.setStale(true);
          iter.remove();
        }
        if (t < low) {          // event in the future
          break;
        }
      }
    }
  }
  // grainTimeLocs.removeIf(TimedLocation::isStale);		// necessary on fade-out, otherwise iteration does pruning
}

/**
 	 * Tracks and runs TimedLocation events in the timeLocsArray list, which is
 	 * associated with mouse clicks that trigger audio a the click point.
 	 */
public void runPointEvents() {
  int currentTime = millis();
  synchronized (pointTimeLocsLock) {
    for (Iterator<TimedLocation> iter = pointTimeLocs.iterator(); iter.hasNext(); ) {
      TimedLocation tl = iter.next();
      tl.setStale(tl.eventTime() < currentTime);
      if (!tl.isStale()) {
        drawCircle(tl.getX(), tl.getY());
      }
    }
    pointTimeLocs.removeIf(TimedLocation::isStale);
  }
}

/**
 	 * Adds a TimedLocation to the pointTimeLocs list.
 	 * @param tl    a TimedLocation
 	 */
public void pointTimeLocsAddPoint(TimedLocation tl) {
  synchronized (pointTimeLocsLock) {
    if (pointTimeLocs == null) pointTimeLocs = new ArrayList<>();
    pointTimeLocs.add(tl);
  }
}

/**
 	 * Draws a circle at the location of an audio trigger (mouseDown event).
 	 * @param x		x coordinate of circle
 	 * @param y		y coordinate of circle
 	 */
public void drawCircle(int x, int y) {
  //float size = isRaining? random(10, 30) : 60;
  fill(circleColor);
  noStroke();
  circle(x, y, circleWidth);
}

// ------------- PLAYBACK CURRENT BRUSHES IN CREATION ORDER AND TIME ------------- //

/*
	 * TODO Future development: Treat brush playback timing as editable musical data.
 	 * A generated playback schedule could optionally be written back to each brush's
 	 * timestamp and saved. Longer term, brushes could be organized into independent
 	 * "flocks," each with its own local timing/rhythm, launch time, and potentially
 	 * migratory behavior.
 	 */

/**
 	 * Replays brushstrokes in creation order, preserving the relative delay
 	 * between their {@link PACurveMaker#timeStamp} values. Calling this method
 	 * replaces any brush timeline replay already in progress; audio events that
 	 * have already been emitted by a brush are not cancelled.
 	 *
 	 * @param mode which brush instruments to include
 	 */
public void playBrushstrokes(BrushPlaybackMode mode) {
  if (mode == null) throw new IllegalArgumentException("mode must not be null");
  // get the brushes and sort them by time stamp
  ArrayList<AudioBrush> selected = new ArrayList<>();
  if (mode == BrushPlaybackMode.GRANULAR || mode == BrushPlaybackMode.BOTH) {
    selected.addAll(granularBrushes);
  }
  if (mode == BrushPlaybackMode.SAMPLER || mode == BrushPlaybackMode.BOTH) {
    selected.addAll(samplerBrushes);
  }
  selected.sort((a, b) -> Integer.compare(a.curve().timeStamp, b.curve().timeStamp));
  // thread safe set up of brush playback events
  synchronized (brushPlaybackEvents) {
    brushPlaybackEvents.clear();
    if (selected.isEmpty()) return;
    int firstTimeStamp = selected.get(0).curve().timeStamp;
    int playbackStart = millis() + 10;
    for (AudioBrush brush : selected) {
      int relativeTime = Math.max(0, brush.curve().timeStamp - firstTimeStamp);
      brushPlaybackEvents.add(
        new ScheduledBrushPlayback(brush, playbackStart + relativeTime));
    }
  }
}

/**
 	 * Replays brushstrokes in creation order, spacing each brush relative to the
 	 * last scheduled point of the previous brush. Notes and release tails can
 	 * continue through a positive offset. A negative offset overlaps schedules,
 	 * but never schedules a brush before the preceding brush's start time.
 	 *
 	 * @param mode        which brush instruments to include
 	 * @param offsetMs    milliseconds from the last point onset to the next brush start
 	 * @param rewriteTiming
 	 */
public void playBrushstrokes(BrushPlaybackMode mode, int offsetMs, boolean rewriteTiming) {
  if (mode == null) throw new IllegalArgumentException("mode must not be null");
  // get the brushes and sort them by time stamp
  ArrayList<AudioBrush> selected = new ArrayList<>();
  if (mode == BrushPlaybackMode.GRANULAR || mode == BrushPlaybackMode.BOTH) {
    selected.addAll(granularBrushes);
  }
  if (mode == BrushPlaybackMode.SAMPLER || mode == BrushPlaybackMode.BOTH) {
    selected.addAll(samplerBrushes);
  }
  // List.sort is stable, so equal timestamps retain their existing order.
  selected.sort((a, b) -> Integer.compare(a.curve().timeStamp, b.curve().timeStamp));
  // thread safe set up of brush playback events
  synchronized (brushPlaybackEvents) {
    brushPlaybackEvents.clear();
    if (selected.isEmpty()) return;
    int eventStart = millis() + 10;
    for (AudioBrush brush : selected) {
      brushPlaybackEvents.add(new ScheduledBrushPlayback(brush, eventStart));
      if (rewriteTiming) brush.curve().setTimeStamp(eventStart);
      int durationMs = getBrushPlaybackDurationMs(brush);
      long proposedStart = (long) eventStart + durationMs + offsetMs;
      // Negative offsets may overlap events, but may not reverse their
      // creation order by starting this event before the previous one.
      eventStart = (int) Math.min(Integer.MAX_VALUE, Math.max(eventStart, proposedStart));
    }
  }
}

public void playBrushstrokes(BrushPlaybackMode mode, int offsetMs) {
  playBrushstrokes(mode, offsetMs, false);
}

/** Dispatches brushstrokes whose replay deadlines have arrived. */
void runBrushPlaybackEvents() {
  int now = millis();
  synchronized (brushPlaybackEvents) {
    Iterator<ScheduledBrushPlayback> iter = brushPlaybackEvents.iterator();
    while (iter.hasNext()) {
      ScheduledBrushPlayback event = iter.next();
      if (event.eventTimeMs > now) break;
      AudioBrush brush = event.brush;
      ArrayList<PVector> points = getPathPoints(brush);
      if (points != null && !points.isEmpty()) {
        PVector start = points.get(0);
        int x = clipToWidth(Math.round(start.x));
        int y = clipToHeight(Math.round(start.y));
        if (brush instanceof GranularBrush) {
          GranularBrush gb = (GranularBrush) brush;
          scheduleGranularBrushClick(gb, x, y);
        } else if (brush instanceof SamplerBrush) {
          SamplerBrush sb = (SamplerBrush) brush;
          scheduleSamplerBrushClick(sb, x, y);
        }
      }
      iter.remove();
    }
  }
}

void toggleBrushReorderMode() {
  if (mousePressed || dragBrushMode) {
    println("-- Release the mouse and exit brush drag mode before reordering.");
    return;
  }
  if (brushReorderMode) {
    commitBrushOrder();
    brushOrderPicks.clear();
    brushReorderMode = false;
  } else {
    brushOrderPicks.clear();
    brushReorderMode = true;
    println("-- Click brushes in playback order, then press O to commit.");
  }
}

void pickBrushForReorder() {
  for (int i = samplerBrushes.size() - 1; i >= 0; i--) {
    AudioBrush brush = samplerBrushes.get(i);
    if (pickUnselectedBrush(brush)) return;
  }
  for (int i = granularBrushes.size() - 1; i >= 0; i--) {
    AudioBrush brush = granularBrushes.get(i);
    if (pickUnselectedBrush(brush)) return;
  }
}

boolean pickUnselectedBrush(AudioBrush brush) {
  if (brushOrderPicks.contains(brush) || !mouseInPoly(brush.curve().getBrushPoly())) return false;
  brushOrderPicks.add(brush);
  return true;
}

void drawBrushReorderHighlights() {
  pushStyle();
  noFill();
  stroke(255, 230, 80);
  strokeWeight(2);
  for (AudioBrush brush : granularBrushes) drawBrushReorderOutline(brush);
  for (AudioBrush brush : samplerBrushes) drawBrushReorderOutline(brush);
  popStyle();
}

void drawBrushReorderOutline(AudioBrush brush) {
  if (brushOrderPicks.contains(brush)) return;
  beginShape();
  for (PVector point : brush.curve().getBrushPoly()) {
    vertex(point.x, point.y);
  }
  endShape(CLOSE);
}

void commitBrushOrder() {
  if (brushOrderPicks.isEmpty()) return;

  // Match playback's stable timestamp sort, including ties.
  ArrayList<AudioBrush> ordered = new ArrayList<>(granularBrushes);
  ordered.addAll(samplerBrushes);
  ordered.sort((a, b) -> Integer.compare(
    a.curve().getTimeStamp(), b.curve().getTimeStamp()));
  int pickedCount = 0;
  for (AudioBrush brush : brushOrderPicks) {
    // A brush removed elsewhere while reordering stays removed.
    if (ordered.remove(brush)) ordered.add(pickedCount++, brush);
  }
  if (pickedCount == 0) return;

  int[] startTimes = new int[ordered.size()];
  long startMs = 0;
  for (int i = 1; i < ordered.size(); i++) {
    AudioBrush previous = ordered.get(i - 1);
    AudioBrush next = ordered.get(i);
    long advanceMs = (long) getBrushPlaybackDurationMs(previous)
      + getPlaybackGapTime(previous, next);
    startMs += Math.max(1L, advanceMs);
    if (startMs > Integer.MAX_VALUE) {
      println("-- Brush order unchanged. The timeline exceeds the timestamp range.");
      return;
    }
    startTimes[i] = (int) startMs;
  }
  for (int i = 0; i < ordered.size(); i++) {
    ordered.get(i).curve().setTimeStamp(startTimes[i]);
  }
  println("-- Set playback order for " + ordered.size() + " brushes.");
}

protected int getPlaybackGapTime(AudioBrush previous, AudioBrush next) {
  return playbackGapTime;
}

AudioBrush duplicateBrushForDrag(AudioBrush source) {
  PACurveMaker curve = new PACurveMaker(source.curve());
  GestureGranularConfig.Builder config = source.cfg().copy();
  AudioBrush duplicate = (source instanceof SamplerBrush)
    ? new SamplerBrush(curve, config)
    : new GranularBrush(curve, config);
  if (source.hasTransform()) {
    duplicate.setTransform(source.transform().copy());
  }

  // Match the stable playback sort: granular first, then sampler on ties.
  AudioBrush last = source;
  for (AudioBrush brush : granularBrushes) {
    if (brush.curve().getTimeStamp() >= last.curve().getTimeStamp()) last = brush;
  }
  for (AudioBrush brush : samplerBrushes) {
    if (brush.curve().getTimeStamp() >= last.curve().getTimeStamp()) last = brush;
  }
  long advanceMs = (long) getBrushPlaybackDurationMs(last)
    + getPlaybackGapTime(last, duplicate);
  long startMs = (long) last.curve().getTimeStamp() + Math.max(1L, advanceMs);
  if (startMs > Integer.MAX_VALUE) {
    println("-- Could not duplicate brush. The timeline exceeds the timestamp range.");
    return null;
  }
  curve.setTimeStamp((int) startMs);

  if (duplicate instanceof SamplerBrush) {
    SamplerBrush sampler = (SamplerBrush) duplicate;
    samplerBrushes.add(sampler);
  } else if (duplicate instanceof GranularBrush) {
    GranularBrush granular = (GranularBrush) duplicate;
    granularBrushes.add(granular);
  }
  return duplicate;
}

int getBrushPlaybackDurationMs(AudioBrush brush) {
  GestureSchedule schedule = scheduleBuilder.build(
    brush.curve(), brush.snapshot(), audioOut.sampleRate());
  schedule = boundsPolicy.applySchedule(schedule);
  return (schedule == null || schedule.isEmpty())
    ? 0 : Math.max(0, Math.round(schedule.durationMs()));
}
