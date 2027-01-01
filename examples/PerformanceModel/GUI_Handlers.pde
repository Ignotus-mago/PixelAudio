
/** Draws the control palette background each frame. */
synchronized public void winDraw(PApplet appc, GWinData data) {
  appc.background(color(212, 220, 228));
}

/**
 * @return true if an editable palette field has focus
 */
boolean isGuiTyping() {
  return pitchShiftText != null && pitchShiftText.hasFocus();
}

/** respond to key in window */
public void winKey(PApplet appc, GWinData data, KeyEvent evt) {
  if (evt.getAction() != KeyEvent.RELEASE) return;
  if (isGuiTyping()) return;
  parseKey(evt.getKey(), evt.getKeyCode());
}

/** check for events in control panel, placeholder, not used */
public void controlPanel_hit(GPanel source, GEvent event) {
  // println("controlPanel - GPanel >> GEvent." + event + " @ " + millis());
}

// -------- BRUSH SETTINGS HANDLERS -------- //

/** ALL_POINTS option clicked */
public void allOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  // if (activeBrush == null) return;
  gConfig.pathMode = GestureGranularConfig.PathMode.ALL_POINTS;
  recomputeUIBaselinesFromActiveBrush();
  syncGuiFromConfig();
  if (isVerbose) println("gConfig.pathMode = "+ gConfig.pathMode.toString());
}

/** REDUCED_POINTS option clicked */
public void rdpOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  // if (activeBrush == null) return;
  gConfig.pathMode = GestureGranularConfig.PathMode.REDUCED_POINTS;
  recomputeUIBaselinesFromActiveBrush();
  syncGuiFromConfig();
  if (isVerbose) println("gConfig.pathMode = "+ gConfig.pathMode.toString());
}

/** CURVE_POINTS option clicked */
public void curveOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  // if (activeBrush == null) return;
  gConfig.pathMode = GestureGranularConfig.PathMode.CURVE_POINTS;
  recomputeUIBaselinesFromActiveBrush();
  syncGuiFromConfig();
  if (isVerbose) println("gConfig.pathMode = "+ gConfig.pathMode.toString());
}

public void rdpEpsilonSlider_changed(GSlider source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  // if (activeBrush == null) return;
  gConfig.rdpEpsilon = source.getValueF();
  if (event == GEvent.RELEASED) {
    recomputeUIBaselinesFromActiveBrush();
    syncGuiFromConfig();
    if (isVerbose) println("gConfig.rdpEpsilon = "+ gConfig.rdpEpsilon);
  }
}

public void curvePointsSlider_changed(GSlider source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  // if (activeBrush == null) return;
  gConfig.curveSteps = source.getValueI();
  if (event == GEvent.RELEASED) {
    recomputeUIBaselinesFromActiveBrush();
    syncGuiFromConfig();
    if (isVerbose) println("gConfig.curveSteps = "+ gConfig.curveSteps);
  }
}

public void gestureOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
  if (activeBrush == null) return;
  gConfig.hopMode = GestureGranularConfig.HopMode.GESTURE;
  recomputeUIBaselinesFromActiveBrush();
  syncGuiFromConfig();
  if (isVerbose) println("gConfig.hopMode = "+ gConfig.hopMode);
}

public void fixedOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
  // if (activeBrush == null) return;
  gConfig.hopMode = GestureGranularConfig.HopMode.FIXED;
  recomputeUIBaselinesFromActiveBrush();
  syncGuiFromConfig();
  if (isVerbose) println("gConfig.hopMode = "+ gConfig.hopMode);
}

public void burstSlider_changed(GSlider source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
  // if (activeBrush == null) return;
  int v = source.getValueI();
  gConfig.burstGrains = v;
  if (event == GEvent.RELEASED) {
    if (isVerbose) println("gConfig.burstGrains = " + gConfig.burstGrains + " (slider=" + v + ")");
  }
}

public void resampleSlider_changed(GSlider source, GEvent event) {
  if (!isEditable() || guiSyncing || activeBrush == null) return;
  int v = TimingScale.RESAMPLE.readQuantized(source);
  setResampleCount(v);
  if (event == GEvent.RELEASED && isVerbose) {
    println("gConfig.resampleCount = " + gConfig.resampleCount + " (slider=" + v + ")");
  }
}

public void durationSlider_changed(GSlider source, GEvent event) {
  if (!isEditable() || guiSyncing || activeBrush == null) return;
  int v = TimingScale.DURATION.readQuantized(source);
  setDurationMs(v);
  if (event == GEvent.RELEASED && isVerbose) {
    println("gConfig.targetDurationMs = " + gConfig.targetDurationMs + " (slider=" + v + ")");
  }
}

private void setGrainLengthSamples(int value) {
  gConfig.grainLengthSamples = value;
  grainLengthField.setText("" + value);
}

public void grainLengthSlider_changed(GSlider source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
  int quant = TimingScale.GRAIN_LENGTH.readQuantized(source);
  setGrainLengthSamples(quant);
  if (event == GEvent.RELEASED) if (isVerbose) println("gConfig.grainLengthSamples = "+ gConfig.grainLengthSamples);
}

private void refreshHopTiming() {
  recomputeUIBaselinesFromActiveBrush();
  syncGuiFromConfig();
}

private void setHopLengthSamples(int value) {
  gConfig.hopLengthSamples = value;
  hopLengthField.setText("" + value);
}

public void hopLengthSlider_changed(GSlider source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
  int quant = TimingScale.HOP_LENGTH.readQuantized(source);
  setHopLengthSamples(quant);
  if (event == GEvent.RELEASED) {
    refreshHopTiming();
    if (isVerbose) println("gConfig.hopLengthSamples = "+ gConfig.hopLengthSamples);
  }
}

// this method was not linked to grainLengthField and will not be called
public void grainLengthField_changed(GTextField source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  gConfig.grainLengthSamples = source.getValueI();
  if (isVerbose) println("grainLengthField - GTextField >> GEvent." + event + " @ " + millis());
}

// this method was not linked to hopLengthField and will not be called
public void hopLengthField_changed(GTextField source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  gConfig.hopLengthSamples = source.getValueI();
  if (isVerbose) println("hopLengthField - GTextField >> GEvent." + event + " @ " + millis());
}

public void pitchShiftText_changed(GTextField source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  // if (mode != Mode.DRAW_EDIT_GRANULAR) return;
  float v = source.getValueF();
  if (v != gConfig.pitchSemitones) {
    gConfig.pitchSemitones = source.getValueF();
    if (isVerbose) println("gConfig.pitchSemitones = "+ gConfig.pitchSemitones);
  }
}

public void gainSlider_changed(GSlider source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  // if (mode != Mode.DRAW_EDIT_GRANULAR) return;
  gConfig.gainDb = source.getValueF();
  if (event == GEvent.LOST_FOCUS) if (isVerbose) println("gConfig.gainDb = "+ gConfig.gainDb);
}

public void linearWarpOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
  gConfig.warpShape = GestureGranularConfig.WarpShape.LINEAR;
  warpSlider.setEnabled(gConfig.warpShape != GestureGranularConfig.WarpShape.LINEAR);
  if (isVerbose) println("gConfig.warpShape = "+ gConfig.warpShape.toString());
}

public void expWarpOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
  gConfig.warpShape = GestureGranularConfig.WarpShape.EXP;
  warpSlider.setEnabled(gConfig.warpShape != GestureGranularConfig.WarpShape.LINEAR);
  if (isVerbose) println("gConfig.warpShape = "+ gConfig.warpShape.toString());
}

public void squareRootOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
  gConfig.warpShape = GestureGranularConfig.WarpShape.SQRT;
  warpSlider.setEnabled(gConfig.warpShape != GestureGranularConfig.WarpShape.LINEAR);
  if (isVerbose) println("gConfig.warpShape = "+ gConfig.warpShape.toString());
}

public void customWarpOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
  gConfig.warpShape = GestureGranularConfig.WarpShape.CUSTOM;
  warpSlider.setEnabled(gConfig.warpShape != GestureGranularConfig.WarpShape.LINEAR);
  if (isVerbose) println("gConfig.warpShape = "+ gConfig.warpShape.toString());
}

public void warpSlider_changed(GSlider source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
  gConfig.warpExponent = source.getValueF();
  if (event == GEvent.RELEASED) if (isVerbose) println("gConfig.warpExponent = "+ gConfig.warpExponent);
}

public void arcLengthTimeOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  gConfig.useArcLengthTime = source.isSelected();
  // gConfig.useArcLengthTime = ;
}

public void envelopeMenu_clicked(GDropList source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
    return;
  }
  int itemHit = source.getSelectedIndex();
  if (itemHit < 0 || itemHit >= envPresetItems.length) return;

  String itemName = envPresetItems[itemHit];
  if (ENV_CUSTOM.equals(itemName)) {
    // Read-only sentinel for loaded / non-preset envelopes.
    // Do not overwrite gConfig.env.
    return;
  }
  if (isVerbose) println("-- envelope "+ itemName +" selected");
  ADSRParams env = envPreset(itemName);
  gConfig.env = env;
  if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) samplerEnv = env;
  if (envelopeValuesLabel != null) {
    envelopeValuesLabel.setText(formatEnv(gConfig.env));
  }
}

private void setEnvelopeDurationMs(int value) {
  gConfig.envDurationMs = value;
  envDurationMs = value;
  envDurationField.setText("" + value);
}

private void setGranPointDurationMs(int value) {
  granPointDurationMs = value;
  granDurationField.setText("" + value);
}

public void envDuration_changed(GSlider source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  int raw = TimingScale.ENV_DURATION.read(source);
  // Ignore G4P's delayed echo of a precise field edit before rounding slider input.
  if (raw == envDurationMs) return;
  int quant = TimingScale.ENV_DURATION.quantize(raw);
  if (quant != raw) TimingScale.ENV_DURATION.write(source, quant);
  setEnvelopeDurationMs(quant);
  if (event == GEvent.RELEASED) if (isVerbose) println("gConfig.envDurationMs = "+ gConfig.envDurationMs);
}

public void fitToBrush_clicked(GCheckbox source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
    return;
  }
  gConfig.fitEnvelopeToBrush = source.isSelected();
}

public void granDuration_changed(GSlider source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
  int raw = TimingScale.GRAN_DURATION.read(source);
  // Ignore G4P's delayed echo of a precise field edit before rounding slider input.
  if (raw == granPointDurationMs) return;
  int quant = TimingScale.GRAN_DURATION.quantize(raw);
  if (quant != raw) TimingScale.GRAN_DURATION.write(source, quant);
  setGranPointDurationMs(quant);
  if (event == GEvent.RELEASED) if (isVerbose) println("granPointDurationMs = " + granPointDurationMs);
}

public void mappperMenu_clicked(GDropList source, GEvent event) {
}

public void printGConfigStatus() {
  // GestureGranularConfig has a toString() method, so far GestureGranularConfig.Builder does not
  String status = gConfig.build().toString();
  println(status);
}

// -------- TIMING SCALE SLIDERS & TEXT FIELDS HELPERS -------- //


/** Returns true when mouse is over selected field,
 * as G4P determines child positions relative to the control panel. */
private boolean overTimingField(GTextField field, int x, int y) {
  return overTimingField(brushPanel, field, x, y);
}

private boolean overTimingField(GPanel panel, GAbstractControl field, int x, int y) {
  float left = panel.getX() + field.getX();
  float top = panel.getY() + field.getY();
  return x >= left && x < left + field.getWidth()
    && y >= top && y < top + field.getHeight();
}

/**
 * Track mouse position up and down relative to slider-linked fields.
 * Drag upward to increase a timing value, downward to decrease it.
 */
public void winMouse(PApplet appc, GWinData data, MouseEvent evt) {
  if (guiSyncing) {
    timingDragScale = null;
    return;
  }

  // handle mouse events in sequence
  switch (evt.getAction()) {
  case MouseEvent.PRESS:
    timingDragScale = null;
    if (evt.getButton() != LEFT || brushPanel == null) return;
    int x = evt.getX(), y = evt.getY();
    if (playbackGapField != null && overTimingField(performancePanel, playbackGapField, x, y)) {
      timingDragScale = TimingScale.PLAYBACK_GAP;
      timingDragStartValue = playbackGapTime;
      playbackGapDragStep = evt.isShiftDown() ? 10 : 1;
    } else if (!isEditable()) {
      return;
    } else if (activeBrush != null && resampleSlider.isEnabled() && overTimingField(resampleField, x, y)) {
      timingDragScale = TimingScale.RESAMPLE;
      timingDragStartValue = shownResampleCount();
    } else if (activeBrush != null && durationSlider.isEnabled() && overTimingField(durationField, x, y)) {
      timingDragScale = TimingScale.DURATION;
      timingDragStartValue = shownDurationMs();
    } else if (envDurationField.isVisible() && envDurationSlider.isEnabled()
      && overTimingField(envDurationField, x, y)) {
      timingDragScale = TimingScale.ENV_DURATION;
      timingDragStartValue = envDurationMs;
    } else if (granDurationField.isVisible() && granDurationSlider.isEnabled()
      && overTimingField(granDurationField, x, y)) {
      timingDragScale = TimingScale.GRAN_DURATION;
      timingDragStartValue = granPointDurationMs;
    } else if (grainLengthField.isVisible() && grainLengthSlider.isEnabled()
      && overTimingField(grainLengthField, x, y)) {
      timingDragScale = TimingScale.GRAIN_LENGTH;
      timingDragStartValue = gConfig.grainLengthSamples;
    } else if (hopLengthField.isVisible() && hopLengthSlider.isEnabled()
      && overTimingField(hopLengthField, x, y)) {
      timingDragScale = TimingScale.HOP_LENGTH;
      timingDragStartValue = gConfig.hopLengthSamples;
    }
    timingDragStartY = y;
    break;

  case MouseEvent.DRAG:
    if (timingDragScale == null) return;
    if (timingDragScale != TimingScale.PLAYBACK_GAP && !isEditable()) return;
    int steps = (timingDragStartY - evt.getY()) / TIMING_DRAG_PIXELS;
    if (timingDragScale == TimingScale.PLAYBACK_GAP) steps *= playbackGapDragStep;
    int value = timingDragScale.dragValue(timingDragStartValue, steps);
    applyTimingDrag(timingDragScale, value);
    break;

  case MouseEvent.RELEASE:
    // Changing hop length can change the baseline duration in HopMode.FIXED.
    // In HopMode.GESTURE, the recorded gesture supplies the baseline duration.
    // applyTimingDrag() updates the value immediately. Defer the GUI refresh
    // until release because syncGuiFromConfig() clears the drag state.
    if (timingDragScale == TimingScale.HOP_LENGTH
      && gConfig.hopLengthSamples != timingDragStartValue) {
      refreshHopTiming();
    }
    timingDragScale = null;
    break;
  }
}

// Apply directly because a single step can be smaller than G4P's slider update threshold.
private void applyTimingDrag(TimingScale scale, int value) {
  switch (scale) {
  case PLAYBACK_GAP:
    if (value == playbackGapTime) return;
    playbackGapTime = value;
    playbackGapField.setText(Integer.toString(value));
    break;
  case RESAMPLE:
    if (activeBrush == null || value == shownResampleCount()) return;
    setResampleCount(value);
    scale.write(resampleSlider, value);
    break;
  case DURATION:
    if (activeBrush == null || value == shownDurationMs()) return;
    setDurationMs(value);
    scale.write(durationSlider, value);
    break;
  case ENV_DURATION:
    if (value == envDurationMs) return;
    setEnvelopeDurationMs(value);
    scale.write(envDurationSlider, value);
    break;
  case GRAN_DURATION:
    if (value == granPointDurationMs) return;
    setGranPointDurationMs(value);
    scale.write(granDurationSlider, value);
    break;
  case GRAIN_LENGTH:
    if (value == gConfig.grainLengthSamples) return;
    setGrainLengthSamples(value);
    scale.write(grainLengthSlider, value);
    break;
  case HOP_LENGTH:
    if (value == gConfig.hopLengthSamples) return;
    setHopLengthSamples(value);
    scale.write(hopLengthSlider, value);
    break;
  }
}

private int shownResampleCount() {
  return TimingScale.RESAMPLE.clamp(gConfig.resampleCount == 0 ? baselineCount : gConfig.resampleCount);
}

private int shownDurationMs() {
  return TimingScale.DURATION.clamp(gConfig.targetDurationMs == 0 ? baselineDurationMs : gConfig.targetDurationMs);
}

private void setResampleCount(int v) {
  gConfig.resampleCount = (v == baselineCount) ? 0 : v;
  resampleField.setText("" + v);
}

private void setDurationMs(int v) {
  gConfig.targetDurationMs = (v == baselineDurationMs) ? 0 : v;
  durationField.setText("" + v);
}


// -------- PERFORMANCE HANDLERS -------- //

private void queuePerformanceToggle(GCheckbox source, GEvent event,
  java.util.function.BooleanSupplier currentValue, Runnable toggle) {
  if (event != GEvent.SELECTED && event != GEvent.DESELECTED) return;
  boolean selected = source.isSelected();
  fileActions.add(() -> {
    if (selected != currentValue.getAsBoolean()) toggle.run();
  }
  );
}

public void playNewBrush_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> doPlayOnNewBrush, this::togglePlayOnNewBrush);
}

public void playWhileDrawing_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> doPlayWhileDrawing, this::togglePlayWhileDrawing);
}

public void autoOptimize_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> isAutoOptimize, this::toggleAutoOptimize);
}

public void applyDynamics_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> isAddDynamics, this::toggleAddDynamics);
}

public void jitterPitch_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> usePitchedGrains, this::togglePitchedGrains);
}

public void magicClick_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> doMagicClick, this::toggleMagicClick);
}

public void rain_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> isRaining, this::toggleRain);
}

public void dragBrushes_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> dragBrushMode, this::toggleDragBrushMode);
}

public void reorderBrushes_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> brushReorderMode, this::toggleBrushReorderMode);
}

public void pixelShift_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> isAnimating, this::toggleAnimation);
}

public void loadToBoth_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> isLoadToBoth, this::toggleLoadToBoth);
}

public void blendNewFiles_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> isBlending, this::toggleBlending);
}

public void colorPath_clicked(GCheckbox source, GEvent event) {
  queuePerformanceToggle(source, event, () -> colorPath, this::toggleColorPath);
}

public void replaceBrushes_clicked(GCheckbox source, GEvent event) {
  if (event != GEvent.SELECTED && event != GEvent.DESELECTED) return;
  boolean selected = source.isSelected();
  fileActions.add(() -> isReplaceBrushes = selected);
}

public void mapperMenu_clicked(GDropList source, GEvent event) {
  if (event != GEvent.SELECTED) return;
  int selector = source.getSelectedIndex();
  if (selector >= 0 && selector < patternNames.length) selectGenerator(selector);
}

public void withGap_clicked(GCheckbox source, GEvent event) {
  if (event != GEvent.SELECTED && event != GEvent.DESELECTED) return;
  boolean selected = source.isSelected();
  fileActions.add(() -> playBrushesWithGap = selected);
}

public void handleButtonEvents(GButton button, GEvent event) {
  if (event != GEvent.CLICKED) return;
  if (button == stopAudioButton) {
    fileActions.add(this::stopAllAudio);
  } else if (button == playBrushesButton) {
    fileActions.add(() -> {
      if (playBrushesWithGap) {
        playBrushstrokes(BrushPlaybackMode.BOTH, playbackGapTime);
      } else {
        playBrushstrokes(BrushPlaybackMode.BOTH);
      }
    });
  } else if (button == restoreDefaultsButton) {
    fileActions.add(this::resetConfigToDefaults);
  }
}

private void syncPerformanceControls() {
  if (stopAudioButton == null) return;
  playNewBrushCheck.setSelected(doPlayOnNewBrush);
  playWhileDrawingCheck.setSelected(doPlayWhileDrawing);
  autoOptimizeCheck.setSelected(isAutoOptimize);
  applyDynamicsCheck.setSelected(isAddDynamics);
  jitterPitchCheck.setSelected(usePitchedGrains);
  magicClickCheck.setSelected(doMagicClick);
  rainCheck.setSelected(isRaining);
  dragBrushesCheck.setSelected(dragBrushMode);
  reorderBrushesCheck.setSelected(brushReorderMode);
  pixelShiftCheck.setSelected(isAnimating);
  loadToBothCheck.setSelected(isLoadToBoth);
  blendNewFilesCheck.setSelected(isBlending);
  colorPathCheck.setSelected(colorPath);
  replaceBrushesOnLoadCheck.setSelected(isReplaceBrushes);
  withGapCheck.setSelected(playBrushesWithGap);
  if (mapperMenu.getSelectedIndex() != genSelector) mapperMenu.setSelected(genSelector);
}


// -------- GUI HELPERS -------- //

/**
 * @param name   the name of the ADSRParams envelope to return
 * @return the specified ADSRParams envelope
 */
static ADSRParams envPreset(String name) {
  switch (name) {
    // sharp attack, fast decay to 0
  case "Pluck"      :
    return new ADSRParams(1.0f, 0.005f, 0.18f, 0.0f, 0.12f);
    // medium fast attack, medium decay to 0.15, short tail
  case "Soft"       :
    return new ADSRParams(1.0f, 0.020f, 0.60f, 0.15f, 0.25f);
    // sharp attack, fast decay to 0.1, short tail
  case "Percussion" :
    return new ADSRParams(1.0f, 0.002f, 0.20f, 0.10f, 0.18f);
    // trapezoid, medium tail
  case "Fade"       :
    return new ADSRParams(1.0f, 0.05f, 0.0f, 1.0f, 0.50f);
    // soft attack, medium decay, medium long tail
  case "Swell"      :
    return new ADSRParams(1.0f, 0.90f, 0.40f, 0.70f, 0.90f);
    // long attack, slight decay, long tail
  case "Pad"        :
    return new ADSRParams(1.0f, 1.40f, 0.60f, 0.85f, 1.80f);
    // fast attack, fast decay to 0.75, medium tail
  default           :
    return new ADSRParams(1.0f, 0.01f, 0.15f, 0.75f, 0.25f);
  }
}

static boolean nearlyEqual(float a, float b) {
  return Math.abs(a - b) < 0.0001f;
}

static boolean envEquals(ADSRParams a, ADSRParams b) {
  if (a == b) return true;
  if (a == null || b == null) return false;
  return nearlyEqual(a.getMaxAmp(), b.getMaxAmp())
    && nearlyEqual(a.getAttack(), b.getAttack())
    && nearlyEqual(a.getDecay(), b.getDecay())
    && nearlyEqual(a.getSustain(), b.getSustain())
    && nearlyEqual(a.getRelease(), b.getRelease());
}

String envNameFor(ADSRParams env) {
  if (env == null) return ENV_CUSTOM;
  for (int i = 0; i < envPresetItems.length; i++) {
    String name = envPresetItems[i];
    if (ENV_CUSTOM.equals(name)) continue;
    if (envEquals(env, envPreset(name))) return name;
  }
  return ENV_CUSTOM;
}

int envMenuIndex(String name) {
  for (int i = 0; i < envPresetItems.length; i++) {
    if (envPresetItems[i].equals(name)) return i;
  }
  return envPresetItems.length - 1; // Custom
}

String formatEnv(ADSRParams env) {
  if (env == null) return "A --   D --   S --   R --";
  return "A " + nf(env.getAttack(), 0, 3)
    + "  D " + nf(env.getDecay(), 0, 3)
    + "  S " + nf(env.getSustain(), 0, 3)
    + "  R " + nf(env.getRelease(), 0, 3);
}

/**
 * Synchronize the control palette knobs to the current gConfig, probably
 * because a brush was selected and made active.
 */
void syncGuiFromConfig() {
  timingDragScale = null;
  guiSyncing = true;
  try {
    boolean hasStroke = (activeBrush != null);
    boolean canEdit = hasStroke && (isEditable());
    setControlsEnabled();

    // PathMode radio
    allOption.setSelected(gConfig.pathMode == GestureGranularConfig.PathMode.ALL_POINTS);
    rdpOption.setSelected(gConfig.pathMode == GestureGranularConfig.PathMode.REDUCED_POINTS);
    curveOption.setSelected(gConfig.pathMode == GestureGranularConfig.PathMode.CURVE_POINTS);

    // epsilon / curveSteps
    rdpEpsilonSlider.setValue(gConfig.rdpEpsilon);
    curvePointsSlider.setValue(gConfig.curveSteps);

    // hop mode radio
    gestureOption.setSelected(gConfig.hopMode == GestureGranularConfig.HopMode.GESTURE);
    fixedOption.setSelected(gConfig.hopMode == GestureGranularConfig.HopMode.FIXED);

    // burst count slider
    burstSlider.setValue(gConfig.burstGrains);

    // grain/hop length sliders + fields
    int grainShown = TimingScale.GRAIN_LENGTH.clamp(gConfig.grainLengthSamples);
    TimingScale.GRAIN_LENGTH.write(grainLengthSlider, grainShown);
    grainLengthField.setText("" + grainShown);

    int hopShown = TimingScale.HOP_LENGTH.clamp(gConfig.hopLengthSamples);
    TimingScale.HOP_LENGTH.write(hopLengthSlider, hopShown);
    hopLengthField.setText("" + hopShown);

    // gain/pitch
    gainSlider.setValue(gConfig.gainDb);
    pitchShiftText.setText(String.format("%.2f", gConfig.pitchSemitones));

    // ---- Resample & Duration: show baseline unless overridden ----
    int shownCount = shownResampleCount();
    TimingScale.RESAMPLE.write(resampleSlider, shownCount);
    resampleField.setText("" + shownCount);

    int shownDur = shownDurationMs();
    TimingScale.DURATION.write(durationSlider, shownDur);
    durationField.setText("" + shownDur);

    // envelope settings
    ADSRParams envToShow = gConfig.env;
    String envName = envNameFor(envToShow);
    envelopeMenu.setSelected(envMenuIndex(envName));
    if (envelopeValuesLabel != null) {
      envelopeValuesLabel.setText(formatEnv(envToShow));
    }

    // envelope durations (sampler)
    int envDurSafe = TimingScale.ENV_DURATION.clamp(envDurationMs);
    boolean isSamplerDefaultContext = activeBrush == null
      && drawingMode == DrawingMode.DRAW_EDIT_SAMPLER;
    int envDurShown = isSamplerDefaultContext
      ? envDurSafe
      : ((gConfig.envDurationMs == 0) ? envDurSafe : gConfig.envDurationMs);
    envDurShown = TimingScale.ENV_DURATION.clamp(envDurShown);
    boolean isSamplerContext = activeBrush instanceof SamplerBrush
      || isSamplerDefaultContext;
    if (isSamplerContext) {
      envDurationMs = envDurShown;
      gConfig.envDurationMs = envDurShown;
    }
    TimingScale.ENV_DURATION.write(envDurationSlider, envDurShown);
    envDurationField.setText(""+ envDurShown);
    envFitToBrushCheck.setSelected(gConfig.fitEnvelopeToBrush);

    // granular point event duration
    int granDurShown = TimingScale.GRAN_DURATION.clamp(granPointDurationMs);
    granPointDurationMs = granDurShown;
    TimingScale.GRAN_DURATION.write(granDurationSlider, granDurShown);
    granDurationField.setText("" + granDurShown);


    // warp radio + exponent
    linearWarpOption.setSelected(gConfig.warpShape == GestureGranularConfig.WarpShape.LINEAR);
    expWarpOption.setSelected(gConfig.warpShape == GestureGranularConfig.WarpShape.EXP);
    squareRootOption.setSelected(gConfig.warpShape == GestureGranularConfig.WarpShape.SQRT);
    customWarpOption.setSelected(gConfig.warpShape == GestureGranularConfig.WarpShape.CUSTOM);

    warpSlider.setValue(gConfig.warpExponent);

    // warp slider only editable when editEnabled AND warp is active
    warpSlider.setEnabled(canEdit && gConfig.warpShape != GestureGranularConfig.WarpShape.LINEAR);

    // (Optional) also disable warp radio buttons outside edit mode:
    linearWarpOption.setEnabled(canEdit);
    expWarpOption.setEnabled(canEdit);
    squareRootOption.setEnabled(canEdit);
    customWarpOption.setEnabled(canEdit);
  }
  finally {
    guiSyncing = false;
  }
}

void syncEnvelopeMenu(ADSRParams env) {
  if (env == null || envelopeMenu == null) return;
  for (int i = 0; i < envPresetItems.length; i++) {
    String name = envPresetItems[i];
    if (ENV_CUSTOM.equals(name)) continue;
    ADSRParams preset = envPreset(name);
    if (preset.equals(env)) {
      envelopeMenu.setSelected(i);
      envelopeValuesLabel.setText(formatEnv(env));
      return;
    }
  }
  // no preset match → custom
  int customIndex = findCustomIndex();
  if (customIndex >= 0) envelopeMenu.setSelected(customIndex);
  envelopeValuesLabel.setText(formatEnv(env));
}

int findCustomIndex() {
  for (int i = 0; i < envPresetItems.length; i++) {
    if (ENV_CUSTOM.equals(envPresetItems[i])) return i;
  }
  return -1;
}

/**
 * Determine which controls to enable, based on the drawing mode.
 */
void setControlsEnabled() {
  // ---- Mode flags ----
  final boolean inGranularEdit = (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR);
  final boolean inSamplerEdit  = (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER);
  final boolean inPlayOnly     = (drawingMode == DrawingMode.PLAY_ONLY);
  // Editable only in the two DRAW_EDIT modes
  final boolean canEdit = inGranularEdit || inSamplerEdit;
  // Brush selection
  final boolean hasBrush = (activeBrush != null);
  final boolean brushIsGranular = hasBrush && (activeBrush instanceof GranularBrush);
  final boolean brushIsSampler  = hasBrush && (activeBrush instanceof SamplerBrush);
  // PLAY_ONLY visibility rule:
  // - if no brush selected: show everything (disabled)
  // - if brush selected: show only relevant controls (disabled)
  final boolean showGranular = inGranularEdit || (inPlayOnly && (!hasBrush || brushIsGranular));
  final boolean showSampler  = inSamplerEdit  || (inPlayOnly && (!hasBrush || brushIsSampler));
  // Stroke-dependent controls: only enabled when editing AND a brush is selected
  final boolean strokeEditable = canEdit && hasBrush;

  // ---------- Stroke-dependent controls (shared) ----------
  allOption.setEnabled(strokeEditable);
  rdpOption.setEnabled(strokeEditable);
  curveOption.setEnabled(strokeEditable);
  rdpEpsilonSlider.setEnabled(strokeEditable);
  curvePointsSlider.setEnabled(strokeEditable);
  // Gesture timing option is relevant for both brush types, but only editable with a selected brush
  gestureOption.setEnabled(strokeEditable);
  // Fixed timing is Granular-only *global* default (carried to next GranularBrush)
  fixedOption.setVisible(showGranular);
  fixedOption.setEnabled(inGranularEdit);
  // If we're in Sampler context, ensure gesture timing is selected (sampler never uses fixed)
  if (inSamplerEdit || (inPlayOnly && brushIsSampler)) {
    gestureOption.setSelected(true);
  }
  // Schedule controls (shared)
  resampleSlider.setEnabled(strokeEditable);
  durationSlider.setEnabled(strokeEditable);
  // Keep fields legible in playback mode. Only editable brushes accept drags.
  resampleField.setEnabled(true);
  durationField.setEnabled(true);

  // ---------- Granular-only synth controls ----------
  burstSlider.setVisible(showGranular);
  burstSlider.setEnabled(inGranularEdit);
  grainLengthSlider.setVisible(showGranular);
  grainLengthSlider.setEnabled(inGranularEdit);
  hopLengthSlider.setVisible(showGranular);
  hopLengthSlider.setEnabled(inGranularEdit);
  grainLengthField.setVisible(showGranular);
  grainLengthField.setEnabled(true);
  hopLengthField.setVisible(showGranular);
  hopLengthField.setEnabled(true);
  // Warp options
  linearWarpOption.setVisible(showGranular);
  linearWarpOption.setEnabled(inGranularEdit);
  expWarpOption.setVisible(showGranular);
  expWarpOption.setEnabled(inGranularEdit);
  squareRootOption.setVisible(showGranular);
  squareRootOption.setEnabled(inGranularEdit);
  customWarpOption.setVisible(showGranular);
  customWarpOption.setEnabled(inGranularEdit);
  warpSlider.setVisible(showGranular);
  final boolean warpActive =
    (gConfig != null && gConfig.warpShape != GestureGranularConfig.WarpShape.LINEAR);
  warpSlider.setEnabled(inGranularEdit && warpActive);

  // ---------- Sampler-only synth controls ----------
  // Envelope menu is sampler-only in your current UX (visible in sampler edit and play-only sampler context).
  envelopeMenu.setVisible(showSampler);
  envelopeMenu.setEnabled(inSamplerEdit && canEdit);
  envDurationSlider.setVisible(showSampler);
  envDurationSlider.setEnabled(inSamplerEdit && canEdit);
  envDurationField.setVisible(showSampler);
  envDurationLabel.setVisible(showSampler);
  envFitToBrushCheck.setVisible(showSampler);
  envFitToBrushCheck.setEnabled(inSamplerEdit);

  // Granular point duration shares the same row, so show it only in Granular edit mode.
  granDurationSlider.setVisible(inGranularEdit);
  granDurationSlider.setEnabled(inGranularEdit);
  granDurationField.setVisible(inGranularEdit);
  granDurationField.setEnabled(true);
  granDurationLabel.setVisible(inGranularEdit);

  // ---------- Global synth controls (shared) ----------
  // Gain/pitch are editable in either edit mode, read-only in play-only.
  gainSlider.setEnabled(canEdit);
  pitchShiftText.setEnabled(canEdit);

  // If you have any other always-visible labels, they are intentionally not handled here.
}

boolean isEditable() {
  return (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) || (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER);
}

void resetConfigToDefaults() {
  if (!isEditable()) return;
  baselineCount = 0;
  baselineDurationMs = 0;
  if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
    samplerEnv = defaultSampConfig.env.copy();
  }
  deselectActiveBrush();
}

void resetBrushPathAndTiming(AudioBrush brush) {
  if (brush == null) return;
  boolean isSampler = brush instanceof SamplerBrush;
  GestureGranularConfig.Builder defaults = isSampler ? defaultSampConfig : defaultGranConfig;
  GestureGranularConfig.Builder cfg = brush.cfg();
  cfg.resampleCount = 0;
  cfg.targetDurationMs = 0;
  cfg.pathMode = defaults.pathMode;
  cfg.rdpEpsilon = defaults.rdpEpsilon;
  brush.curve().setEpsilon(cfg.rdpEpsilon);
  if (isSampler) {
    cfg.fitEnvelopeToBrush = defaults.fitEnvelopeToBrush;
    cfg.samplerEnvelope(defaults.env.copy());
  } else {
    cfg.warpShape = GestureGranularConfig.WarpShape.LINEAR;
  }
  if (brush == hoverBrush && isEditable()) {
    openBrushEditor(brush);
  } else if (brush == activeBrush) {
    if (isSampler) samplerEnv = cfg.env;
    recomputeUIBaselinesFromActiveBrush();
    syncGuiFromConfig();
  }
}
