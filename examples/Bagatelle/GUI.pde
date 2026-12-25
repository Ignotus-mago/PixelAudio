
/**
 * Timing ranges in points, milliseconds or samples. Linear sliders use those
 * units directly. Curved sliders use normalized positions internally.
 */
private enum TimingScale {
  //              min    max    exponent  step
  RESAMPLE(         2, 2048, 3.0, 1),
    DURATION(        50, 16000, 1.5, 1),
    ENV_DURATION(   125, 5000, 1.0, 5),
    GRAN_DURATION(  125, 5000, 1.0, 5),
    GRAIN_LENGTH(    64, 4096, 1.0, 16),
    HOP_LENGTH(      64, 4096, 1.0, 16);

  final int min, max, step;
  final double exponent;

  TimingScale(int min, int max, double exponent, int step) {
    this.min = min;
    this.max = max;
    this.exponent = exponent;
    this.step = step;
  }

  int quantize(int value) {
    return clamp(quantizeToStep(value, step));
  }

  // The first step from an off-grid preset lands on the next multiple
  // in the drag direction. Returning to the press position restores it.
  int dragValue(int startValue, int steps) {
    if (steps == 0) return clamp(startValue);
    int remainder = startValue % step;
    int base = startValue - remainder;
    if (steps < 0 && remainder != 0) base += step;
    return clamp(base + steps * step);
  }

  int clamp(int value) {
    return clampInt(value, min, max);
  }

  void configure(GSlider slider, int value) {
    if (exponent == 1.0) {
      slider.setLimits(clamp(value), min, max);
      slider.setNumberFormat(G4P.INTEGER, 0);
    } else {
      slider.setShowValue(false);
      slider.setShowLimits(false);
      slider.setLimits(positionOf(value), 0f, 1f);
    }
  }

  int read(GSlider slider) {
    return exponent == 1.0 ? slider.getValueI() : valueAt(slider.getValueF());
  }

  int readQuantized(GSlider slider) {
    int raw = read(slider);
    int value = quantize(raw);
    if (value != raw) write(slider, value);
    return value;
  }

  void write(GSlider slider, int value) {
    slider.setValue(exponent == 1.0 ? clamp(value) : positionOf(value));
  }

  int valueAt(float position) {
    return min + (int) Math.round((max - min) * Math.pow(position, exponent));
  }

  float positionOf(int value) {
    double fraction = (clamp(value) - min) / (double) (max - min);
    return (float) Math.pow(fraction, 1.0 / exponent);
  }
}

/** number of pixels away from mousePressed location before we track drag distance */
private static final int TIMING_DRAG_PIXELS = 4;

private TimingScale timingDragScale;
private int timingDragStartY, timingDragStartValue;


// GUI Variable declarations
GWindow controlWindow;
GPanel controlPanel;
GLabel pathSourceLabel;
GToggleGroup pathSourceGroup;
GOption allOption;
GOption rdpOption;
GOption curveOption;
GSlider rdpEpsilonSlider;
GSlider curvePointsSlider;
GLabel pitchLabel;
GTextField pitchShiftText;
// GLabel timingLabel;
GLabel resampleLabel;
GSlider resampleSlider;
GTextField resampleField;
GLabel durationLabel;
GSlider durationSlider;
GTextField durationField;
GLabel burstLabel;
GSlider burstSlider;
GLabel hopModeLabel;
GToggleGroup hopModeGroup;
GOption gestureOption;
GLabel grainLengthLabel;
GSlider grainLengthSlider;
GLabel hopLengthLabel;
GSlider hopLengthSlider;
GOption fixedOption;
GLabel warpLabel;
GSlider warpSlider;
GLabel epsilonSliderLabel;
GLabel curvePointsLabel;
GLabel gainLabel;
GSlider gainSlider;
GTextField grainLengthField;
GTextField hopLengthField;
GToggleGroup warpGroup;
GOption linearWarpOption;
GOption expWarpOption;
GOption squareRootOption;
GOption customWarpOption;
GOption arcLengthTimeOption;
GLabel envelopeLabel;
GDropList envelopeMenu;
GLabel envDurationLabel;
GSlider envDurationSlider;
GTextField envDurationField;
GLabel granDurationLabel;
GSlider granDurationSlider;
GTextField granDurationField;
GCheckbox envFitToBrushCheck;



static final String ENV_CUSTOM = "Custom";
String[] envPresetItems = {"Pluck", "Soft", "Percussion", "Fade", "Swell", "Pad", ENV_CUSTOM};
int presetIndex = envPresetItems.length - 1;    // preset index
GLabel envelopeValuesLabel;

GTextArea commentsField;    // testing


/**
 * Create all the GUI controls.
 */
public void createGUI() {
  createControlWindow();
  createControlPanel();
  createControls();
  addControlsToPanel();
}

/**
 * Create a separate window for the GUI control palette.
 */
public void createControlWindow() {
  G4P.messagesEnabled(false);
  G4P.setGlobalColorScheme(GCScheme.BLUE_SCHEME);
  G4P.setMouseOverEnabled(false);
  controlWindow = GWindow.getWindow(this, "Granular Synth", 960, 420, 460, 620, JAVA2D);
  controlWindow.noLoop();
  controlWindow.setActionOnClose(G4P.EXIT_APP);
  controlWindow.addDrawHandler(this, "winDraw");
  controlWindow.addKeyHandler(this, "winKey");
  controlWindow.addMouseHandler(this, "winMouse");
  controlWindow.setAlwaysOnTop(true);
}

/**
 * Create the GUI control palette.
 */
public void createControlPanel() {
  controlPanel = new GPanel(controlWindow, 5, 5, 470, 620, "Settings");
  controlPanel.setCollapsible(false);
  controlPanel.setCollapsed(false);
  controlPanel.setDraggable(false);
  controlPanel.setText("Settings");
  controlPanel.setTextBold();
  // http://lagers.org.uk/g4p/guides/g04-colorschemes.html
  controlPanel.setLocalColor(2, color(254, 246, 233));
  controlPanel.setOpaque(true);
  controlPanel.addEventHandler(this, "controlPanel_hit");
}

// a test
public void createCommentsField() {
  commentsField = new GTextArea(controlWindow, 5, 480, 470, 70, G4P.SCROLLBARS_NONE);
  commentsField.setOpaque(true);
  commentsField.setWrapWidth(460);
  commentsField.setText("blah blah blah");
}

/**
 * Create all the controls in the control palette.
 */
public void createControls() {
  int yPos = 30;
  int yInc = 30;
  pathSourceLabel = new GLabel(controlWindow, 10, yPos, 80, 20);
  pathSourceLabel.setText("Path Source");
  pathSourceLabel.setOpaque(true);
  pathSourceGroup = new GToggleGroup();
  allOption = new GOption(controlWindow, 100, yPos, 100, 20);
  allOption.setIconAlign(GAlign.LEFT, GAlign.MIDDLE);
  allOption.setText("All Points");
  allOption.setOpaque(false);
  allOption.addEventHandler(this, "allOption_clicked");
  rdpOption = new GOption(controlWindow, 210, yPos, 120, 20);
  rdpOption.setIconAlign(GAlign.LEFT, GAlign.MIDDLE);
  rdpOption.setText("Reduced Points");
  rdpOption.setOpaque(false);
  rdpOption.addEventHandler(this, "rdpOption_clicked");
  curveOption = new GOption(controlWindow, 340, yPos, 100, 20);
  curveOption.setIconAlign(GAlign.LEFT, GAlign.MIDDLE);
  curveOption.setText("Curve Points");
  curveOption.setOpaque(false);
  curveOption.addEventHandler(this, "curveOption_clicked");
  // epsilon and curvePoints
  yPos += yInc;
  rdpEpsilonSlider = new GSlider(controlWindow, 10, yPos, 200, 40, 10.0f);
  rdpEpsilonSlider.setShowValue(true);
  rdpEpsilonSlider.setShowLimits(true);
  rdpEpsilonSlider.setLimits(2, 1, 50);
  rdpEpsilonSlider.setNbrTicks(8);
  rdpEpsilonSlider.setNumberFormat(G4P.INTEGER, 1);
  rdpEpsilonSlider.setOpaque(false);
  rdpEpsilonSlider.addEventHandler(this, "rdpEpsilonSlider_changed");
  curvePointsSlider = new GSlider(controlWindow, 230, yPos, 200, 40, 10.0f);
  curvePointsSlider.setShowValue(true);
  curvePointsSlider.setShowLimits(true);
  curvePointsSlider.setLimits(2, 2, 128);
  curvePointsSlider.setNumberFormat(G4P.INTEGER, 0);
  curvePointsSlider.setOpaque(false);
  curvePointsSlider.addEventHandler(this, "curvePointsSlider_changed");
  // epsilon and curve labels
  yPos += (yInc + 10);
  epsilonSliderLabel = new GLabel(controlWindow, 10, yPos, 80, 20);
  epsilonSliderLabel.setText("RDP epsilon");
  epsilonSliderLabel.setOpaque(true);
  curvePointsLabel = new GLabel(controlWindow, 230, yPos, 80, 20);
  curvePointsLabel.setTextAlign(GAlign.CENTER, GAlign.MIDDLE);
  curvePointsLabel.setText("Curve Points");
  curvePointsLabel.setOpaque(true);
  // pitch
  yPos += yInc + 10;
  pitchLabel = new GLabel(controlWindow, 10, yPos, 140, 20);
  pitchLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  pitchLabel.setText("Pitch shift (semitones)");
  pitchLabel.setOpaque(true);
  pitchShiftText = new GTextField(controlWindow, 160, yPos, 90, 24, G4P.SCROLLBARS_NONE);
  pitchShiftText.setNumeric(-24.0f, 24.0f, 0.0f);
  pitchShiftText.setText("0.0");
  pitchShiftText.setPromptText("0.0");
  pitchShiftText.setOpaque(true);
  pitchShiftText.addEventHandler(this, "pitchShiftText_changed");
  // gain
  yPos += yInc;
  gainLabel = new GLabel(controlWindow, 10, yPos + 10, 80, 20);
  gainLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  gainLabel.setText("Gain (dB)");
  gainLabel.setOpaque(true);
  gainSlider = new GSlider(controlWindow, 100, yPos, 210, 40, 10.0f);
  gainSlider.setShowValue(true);
  gainSlider.setShowLimits(true);
  gainSlider.setLimits(1, -60, 6);
  gainSlider.setNbrTicks(24);
  gainSlider.setNumberFormat(G4P.INTEGER, 0);
  gainSlider.setOpaque(false);
  gainSlider.addEventHandler(this, "gainSlider_changed");
  // resampling
  yPos += yInc + 10;
  resampleLabel = new GLabel(controlWindow, 10, yPos + 10, 80, 20);
  resampleLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  resampleLabel.setText("Resample");
  resampleLabel.setOpaque(true);
  resampleSlider = new GSlider(controlWindow, 100, yPos, 256, 40, 10.0f);
  resampleSlider.setShowValue(false);
  TimingScale.RESAMPLE.configure(resampleSlider, shownResampleCount());
  resampleSlider.setOpaque(false);
  resampleSlider.addEventHandler(this, "resampleSlider_changed");
  resampleField = new GTextField(controlWindow, 366, yPos + 10, 70, 24, G4P.SCROLLBARS_NONE);
  resampleField.setText("" + shownResampleCount());
  resampleField.setTextEditEnabled(false);
  // duration
  yPos += yInc;
  durationLabel = new GLabel(controlWindow, 10, yPos + 10, 80, 20);
  durationLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  durationLabel.setText("Duration (ms)");
  durationLabel.setOpaque(true);
  durationSlider = new GSlider(controlWindow, 100, yPos, 256, 40, 10.0f);
  durationSlider.setShowValue(false);
  TimingScale.DURATION.configure(durationSlider, shownDurationMs());
  durationSlider.setOpaque(false);
  durationSlider.addEventHandler(this, "durationSlider_changed");
  durationField = new GTextField(controlWindow, 366, yPos + 10, 70, 24, G4P.SCROLLBARS_NONE);
  durationField.setText("" + shownDurationMs());
  durationField.setTextEditEnabled(false);
  // hop mode
  yPos += yInc + 20;
  hopModeLabel = new GLabel(controlWindow, 10, yPos, 80, 20);
  hopModeLabel.setText("Hop Mode");
  hopModeLabel.setOpaque(true);
  hopModeGroup = new GToggleGroup();
  gestureOption = new GOption(controlWindow, 100, yPos, 100, 20);
  gestureOption.setIconAlign(GAlign.LEFT, GAlign.MIDDLE);
  gestureOption.setText("Gesture");
  gestureOption.setOpaque(false);
  gestureOption.addEventHandler(this, "gestureOption_clicked");
  fixedOption = new GOption(controlWindow, 210, yPos, 100, 20);
  fixedOption.setIconAlign(GAlign.LEFT, GAlign.MIDDLE);
  fixedOption.setText("Fixed");
  fixedOption.setOpaque(false);
  fixedOption.addEventHandler(this, "fixedOption_clicked");
  // burst grain count
  yPos += yInc;
  burstLabel = new GLabel(controlWindow, 10, yPos + 10, 80, 20);
  burstLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  burstLabel.setText("Burst count");
  burstLabel.setOpaque(true);
  burstSlider = new GSlider(controlWindow, 100, yPos, 256, 40, 10.0f);
  burstSlider.setShowValue(true);
  burstSlider.setShowLimits(true);
  burstSlider.setLimits(1, 1, 16);
  burstSlider.setNumberFormat(G4P.INTEGER, 0);
  burstSlider.setOpaque(false);
  //burstSlider.setNbrTicks(16);
  //burstSlider.setShowTicks(true);
  //burstSlider.setStickToTicks(true);
  burstSlider.addEventHandler(this, "burstSlider_changed");
  // grain length
  yPos += yInc + 8;
  grainLengthLabel = new GLabel(controlWindow, 10, yPos + 10, 80, 20);
  grainLengthLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  grainLengthLabel.setText("Grain length");
  grainLengthLabel.setOpaque(true);
  grainLengthSlider = new GSlider(controlWindow, 100, yPos, 256, 40, 10.0f);
  grainLengthSlider.setShowValue(false);
  grainLengthSlider.setShowLimits(true);
  TimingScale.GRAIN_LENGTH.configure(grainLengthSlider, gConfig.grainLengthSamples);
  grainLengthSlider.setOpaque(false);
  grainLengthSlider.addEventHandler(this, "grainLengthSlider_changed");
  grainLengthField = new GTextField(controlWindow, 366, yPos + 10, 70, 24, G4P.SCROLLBARS_NONE);
  grainLengthField.setOpaque(true);
  grainLengthField.setTextEditEnabled(false);
  grainLengthField.setText(""+ gConfig.grainLengthSamples);
  // hop length
  yPos += yInc;
  hopLengthLabel = new GLabel(controlWindow, 10, yPos + 10, 80, 20);
  hopLengthLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  hopLengthLabel.setText("Hop length");
  hopLengthLabel.setOpaque(true);
  hopLengthSlider = new GSlider(controlWindow, 100, yPos, 256, 40, 10.0f);
  hopLengthSlider.setShowValue(false);
  hopLengthSlider.setShowLimits(true);
  TimingScale.HOP_LENGTH.configure(hopLengthSlider, gConfig.hopLengthSamples);
  hopLengthSlider.setOpaque(false);
  hopLengthSlider.addEventHandler(this, "hopLengthSlider_changed");
  hopLengthField = new GTextField(controlWindow, 366, yPos + 10, 70, 24, G4P.SCROLLBARS_NONE);
  hopLengthField.setOpaque(true);
  hopLengthField.setTextEditEnabled(false);
  hopLengthField.setText(""+ gConfig.hopLengthSamples);
  // warp
  yPos += yInc + 10;
  warpLabel = new GLabel(controlWindow, 10, yPos + 10, 80, 20);
  warpLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  warpLabel.setText("Warp");
  warpLabel.setOpaque(true);
  // warp options
  yPos += 10;
  warpGroup = new GToggleGroup();
  linearWarpOption = new GOption(controlWindow, 100, yPos, 80, 20);
  linearWarpOption.setIconAlign(GAlign.LEFT, GAlign.MIDDLE);
  linearWarpOption.setText("Linear");
  linearWarpOption.setOpaque(false);
  linearWarpOption.setSelected(true);
  linearWarpOption.addEventHandler(this, "linearWarpOption_clicked");
  expWarpOption = new GOption(controlWindow, 190, yPos, 80, 20);
  expWarpOption.setIconAlign(GAlign.LEFT, GAlign.MIDDLE);
  expWarpOption.setText("Exp");
  expWarpOption.setOpaque(false);
  expWarpOption.addEventHandler(this, "expWarpOption_clicked");
  squareRootOption = new GOption(controlWindow, 280, yPos, 80, 20);
  squareRootOption.setIconAlign(GAlign.LEFT, GAlign.MIDDLE);
  squareRootOption.setText("Root");
  squareRootOption.setOpaque(false);
  squareRootOption.addEventHandler(this, "squareRootOption_clicked");
  customWarpOption = new GOption(controlWindow, 370, yPos, 80, 20);
  customWarpOption.setIconAlign(GAlign.LEFT, GAlign.MIDDLE);
  customWarpOption.setText("Custom");
  customWarpOption.setOpaque(false);
  customWarpOption.addEventHandler(this, "customWarpOption_clicked");
  // warp exponent
  yPos += yInc;
  warpSlider = new GSlider(controlWindow, 100, yPos - 10, 256, 40, 10.0f);
  warpSlider.setShowValue(true);
  warpSlider.setLimits(1f, 0.25f, 4f);
  warpSlider.setNumberFormat(G4P.DECIMAL, 2);
  warpSlider.setOpaque(false);
  warpSlider.addEventHandler(this, "warpSlider_changed");
  warpSlider.setVisible(true);
  warpSlider.setEnabled(false); // only if LINEAR is selected option
  // envelope menu
  yPos += yInc;
  envelopeLabel = new GLabel(controlWindow, 10, yPos, 80, 40);
  envelopeLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  envelopeLabel.setText("Sampler\nEnvelope");
  envelopeLabel.setOpaque(true);
  envelopeMenu = new GDropList(controlWindow, 100, yPos, 120, 80, 4, 10);
  envelopeMenu.setItems(envPresetItems, 0);
  envelopeMenu.addEventHandler(this, "envelopeMenu_clicked");
  // ADSR label
  envelopeValuesLabel = new GLabel(controlWindow, 230, yPos, 210, 40);
  envelopeValuesLabel.setTextAlign(GAlign.LEFT, GAlign.TOP);
  envelopeValuesLabel.setOpaque(false);
  envelopeValuesLabel.setText("");
  envFitToBrushCheck = new GCheckbox(controlWindow, 230, yPos + 16, 160, 40, "Fit to brush");
  envFitToBrushCheck.setVisible(false);   // visible in Sampler editing
  envFitToBrushCheck.addEventHandler(this, "fitToBrush_clicked");
  // envelope duration
  yPos += yInc + yInc/2;
  envDurationLabel = new GLabel(controlWindow, 10, yPos + 10, 80, 40);
  envDurationLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  envDurationLabel.setText("Envelope Duration (ms)");
  envDurationLabel.setOpaque(true);
  envDurationSlider = new GSlider(controlWindow, 100, yPos, 256, 40, 10.0f);
  envDurationSlider.setShowValue(true);
  TimingScale.ENV_DURATION.configure(envDurationSlider, gConfig.envDurationMs);
  envDurationSlider.setOpaque(false);
  envDurationSlider.addEventHandler(this, "envDuration_changed");
  envDurationField = new GTextField(controlWindow, 366, yPos + 10, 70, 24, G4P.SCROLLBARS_NONE);
  envDurationField.setText("" + TimingScale.ENV_DURATION.clamp(gConfig.envDurationMs));
  envDurationField.setTextEditEnabled(false);
  // granular point event duration (shares the sampler duration row)
  granDurationLabel = new GLabel(controlWindow, 10, yPos + 10, 80, 40);
  granDurationLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  granDurationLabel.setText("Point Duration (ms)");
  granDurationLabel.setOpaque(true);
  granDurationSlider = new GSlider(controlWindow, 100, yPos, 256, 40, 10.0f);
  granDurationSlider.setShowValue(true);
  TimingScale.GRAN_DURATION.configure(granDurationSlider, granPointDurationMs);
  granDurationSlider.setOpaque(false);
  granDurationSlider.addEventHandler(this, "granDuration_changed");
  granDurationField = new GTextField(controlWindow, 366, yPos + 10, 70, 24, G4P.SCROLLBARS_NONE);
  granDurationField.setText("" + TimingScale.GRAN_DURATION.clamp(granPointDurationMs));
  granDurationField.setTextEditEnabled(false);
  // sampler envelope fit duration to gesture


  // arc length time option3
  arcLengthTimeOption = new GOption(controlWindow, 280, yPos, 120, 20);
  arcLengthTimeOption.setIconAlign(GAlign.LEFT, GAlign.MIDDLE);
  arcLengthTimeOption.setText("Arc Length Time");
  arcLengthTimeOption.setOpaque(false);
  arcLengthTimeOption.setSelected(false);
  arcLengthTimeOption.addEventHandler(this, "arcLengthTimeOption_clicked");
  // not showing this option, which only applies to curves and has minimal effect
  arcLengthTimeOption.setVisible(false);
}

/**
 * Add the controls to the control palette.
 */
public void addControlsToPanel() {
  controlPanel.setVisible(true);
  controlPanel.addControl(pathSourceLabel);
  // add path source controls
  pathSourceGroup.addControl(allOption);
  allOption.setSelected(true);
  controlPanel.addControl(allOption);
  pathSourceGroup.addControl(rdpOption);
  controlPanel.addControl(rdpOption);
  pathSourceGroup.addControl(curveOption);
  controlPanel.addControl(curveOption);
  // epsilon
  controlPanel.addControl(epsilonSliderLabel);
  controlPanel.addControl(rdpEpsilonSlider);
  controlPanel.addControl(curvePointsLabel);
  controlPanel.addControl(curvePointsSlider);
  // hpp mode
  controlPanel.addControl(hopModeLabel);
  hopModeGroup.addControl(gestureOption);
  gestureOption.setSelected(true);
  controlPanel.addControl(gestureOption);
  hopModeGroup.addControl(fixedOption);
  controlPanel.addControl(fixedOption);
  // burst count
  controlPanel.addControl(burstLabel);
  controlPanel.addControl(burstSlider);
  // grain length
  controlPanel.addControl(grainLengthLabel);
  controlPanel.addControl(grainLengthSlider);
  controlPanel.addControl(grainLengthField);
  // hop length
  controlPanel.addControl(hopLengthLabel);
  controlPanel.addControl(hopLengthSlider);
  controlPanel.addControl(hopLengthField);
  // pitch shift
  controlPanel.addControl(pitchLabel);
  controlPanel.addControl(pitchShiftText);
  // gain
  controlPanel.addControl(gainLabel);
  controlPanel.addControl(gainSlider);
  // resample
  controlPanel.addControl(resampleLabel);
  controlPanel.addControl(resampleSlider);
  controlPanel.addControl(resampleField);
  // change duration
  controlPanel.addControl(durationLabel);
  controlPanel.addControl(durationSlider);
  controlPanel.addControl(durationField);
  // warp
  controlPanel.addControl(warpLabel);
  warpGroup.addControl(linearWarpOption);
  warpGroup.addControl(expWarpOption);
  warpGroup.addControl(squareRootOption);
  warpGroup.addControl(customWarpOption);
  linearWarpOption.setSelected(true);
  controlPanel.addControl(linearWarpOption);
  controlPanel.addControl(expWarpOption);
  controlPanel.addControl(squareRootOption);
  controlPanel.addControl(customWarpOption);
  controlPanel.addControl(warpSlider);
  // envelope
  controlPanel.addControl(envelopeLabel);
  controlPanel.addControl(envelopeMenu);
  controlPanel.addControl(envelopeValuesLabel);
  controlPanel.setCollapsed(false);
  // envelope duration
  controlPanel.addControl(envDurationLabel);
  controlPanel.addControl(envDurationSlider);
  controlPanel.addControl(envDurationField);
  controlPanel.addControl(envFitToBrushCheck);
  // granular point event duration
  controlPanel.addControl(granDurationLabel);
  controlPanel.addControl(granDurationSlider);
  controlPanel.addControl(granDurationField);
  // arcLengthTime
  controlPanel.addControl(arcLengthTimeOption);
}


// GUI Handlers
/*
 * Conditional enabling of handlers
 *
 * Every handler gets: "if (!isEditable()) return;" -- mode == Mode.PLAY_ONLY
 * Every handler gets: "if (guiSyncing) return;"    -- sync is active
 *
 * Global granular defaults include: "if (mode != Mode.DRAW_EDIT_GRANULAR) return;"
 *   grainLengthSlider_changed, hopLengthSlider_changed
 *   gainSlider_changed
 *   pitchShiftText_changed
 *   linearWarpOption_clicked, expWarpOption_clicked, squareRootOption_clicked, customWarpOption_clicked
 *   warpSlider_changed
 *   envelopeMenu_clicked
 *
 * Handlers for brushstroke parameters include: "if (activeGranularBrush == null) return;"
 *   Path mode options: allOption_clicked, rdpOption_clicked, curveOption_clicked
 *   Path params: rdpEpsilonSlider_changed, curvePointsSlider_changed
 *   Hop mode options: gestureOption_clicked, fixedOption_clicked
 *   Timing overrides: resampleSlider_changed, durationSlider_changed
 *
 */

// our draw method, call each time through the event loop
synchronized public void winDraw(PApplet appc, GWinData data) {
  appc.background(color(212, 220, 228));
}

boolean isGuiTyping() {
  if (pitchShiftText != null && pitchShiftText.hasFocus()) {
    return true;
  }
  return false;
}

// respond to key in window
public void winKey(PApplet appc, GWinData data, KeyEvent evt) {
  if (evt.getAction() != KeyEvent.RELEASE) return;
  if (isGuiTyping()) return;
  parseKey(evt.getKey(), evt.getKeyCode());
}

public void controlPanel_hit(GPanel source, GEvent event) {
  // println("controlPanel - GPanel >> GEvent." + event + " @ " + millis());
}

public void allOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  // if (activeBrush == null) return;
  gConfig.pathMode = GestureGranularConfig.PathMode.ALL_POINTS;
  recomputeUIBaselinesFromActiveBrush();
  syncGuiFromConfig();
  if (isVerbose) println("gConfig.pathMode = "+ gConfig.pathMode.toString());
}

public void rdpOption_clicked(GOption source, GEvent event) {
  if (!isEditable()) return;
  if (guiSyncing) return;
  // if (activeBrush == null) return;
  gConfig.pathMode = GestureGranularConfig.PathMode.REDUCED_POINTS;
  recomputeUIBaselinesFromActiveBrush();
  syncGuiFromConfig();
  if (isVerbose) println("gConfig.pathMode = "+ gConfig.pathMode.toString());
}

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

/** Returns true when mouse is over selected field,
 * as G4P determines child positions relative to the control panel. */
private boolean overTimingField(GTextField field, int x, int y) {
  float left = controlPanel.getX() + field.getX();
  float top = controlPanel.getY() + field.getY();
  return x >= left && x < left + field.getWidth()
    && y >= top && y < top + field.getHeight();
}

/**
 * Track mouse position up and down relative to slider-linked fields.
 * Drag upward to increase a timing value, downward to decrease it.
 */
public void winMouse(PApplet appc, GWinData data, MouseEvent evt) {
  if (guiSyncing || !isEditable()) {
    timingDragScale = null;
    return;
  }

  // handle mouse events in sequence
  switch (evt.getAction()) {
  case MouseEvent.PRESS:
    timingDragScale = null;
    if (evt.getButton() != LEFT || controlPanel == null) return;
    int x = evt.getX(), y = evt.getY();
    if (activeBrush != null && resampleSlider.isEnabled() && overTimingField(resampleField, x, y)) {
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
    int steps = (timingDragStartY - evt.getY()) / TIMING_DRAG_PIXELS;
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
  // println("envelopeMenu - GDropList >> GEvent." + event + " @ " + millis());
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

public void printGConfigStatus() {
  // GestureGranularConfig has a toString() method, so far GestureGranularConfig.Builder does not
  String status = gConfig.build().toString();
  println(status);
}


// GUI Helpers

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

/** Quantize an integer to the nearest multiple of step. */
public static int quantizeToStep(int value, int step) {
  int half = step / 2;
  return ((value + half) / step) * step;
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

static int clampInt(int v, int lo, int hi) {
  return (v < lo) ? lo : (v > hi ? hi : v);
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
  // Fields are display-only (non-editable). Keep enabled for legibility/select/select.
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
  if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR)
    gConfig.copyFrom(defaultGranConfig);
  else
    gConfig.copyFrom(defaultSampConfig);
  // If a stroke is active, reset its per-stroke cfg too
  if (activeBrush != null) {
    activeBrush.cfg().copyFrom(gConfig);
    recomputeUIBaselinesFromActiveBrush();
  } else {
    // no stroke: baselines don't apply
    baselineCount = 0;
    baselineDurationMs = 0;
  }
  syncGuiFromConfig();
}

void resetEditPanelDefaults() {
  if (!isEditable()) return;
  activeBrush = null;
  activeGranularBrush = null;
  activeGranularIndex = -1;
  activeSamplerBrush = null;
  activeSamplerIndex = -1;
  baselineCount = 0;
  baselineDurationMs = 0;
  if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
    samplerEnv = defaultSampConfig.env.copy();
  }
  resetConfigForMode();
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
