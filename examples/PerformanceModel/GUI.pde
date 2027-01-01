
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
    HOP_LENGTH(      64, 4096, 1.0, 16),
    PLAYBACK_GAP(Integer.MIN_VALUE, Integer.MAX_VALUE, 1.0, 1);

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
    long value = (long) base + (long) steps * step;
    return (int) Math.max(min, Math.min(max, value));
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

/** Quantize an integer to the nearest multiple of step. */
public static int quantizeToStep(int value, int step) {
  int half = step / 2;
  return ((value + half) / step) * step;
}

/** Clamp an integer to low and high limiting values. */
static int clampInt(int v, int lo, int hi) {
  return (v < lo) ? lo : (v > hi ? hi : v);
}

/** number of pixels away from mousePressed location before we track drag distance */
private static final int TIMING_DRAG_PIXELS = 4;

private TimingScale timingDragScale;
private int timingDragStartY, timingDragStartValue;
private int playbackGapDragStep;


// -------- GUI variable declarations, Brush Settings -------- //

GWindow controlWindow;
GPanel brushPanel;
GPanel performancePanel;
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

GLabel mapperLabel;
GDropList mapperMenu;


GTextArea commentsField;    // testing

// -------- GUI variable declarations, Performance Settings -------- //

GLabel drawingLabel;
GCheckbox playNewBrushCheck;
GCheckbox playWhileDrawingCheck;
GCheckbox autoOptimizeCheck;
GLabel playbackLabel;
GCheckbox applyDynamicsCheck;
GCheckbox jitterPitchCheck;
GCheckbox magicClickCheck;
GCheckbox rainCheck;
GLabel interactionLabel;
GCheckbox dragBrushesCheck;
GCheckbox reorderBrushesCheck;
GCheckbox pixelShiftCheck;
GLabel fileHandlingLabel;
GCheckbox loadToBothCheck;
GCheckbox blendNewFilesCheck;
GCheckbox colorPathCheck;
GCheckbox replaceBrushesOnLoadCheck;
GCheckbox saveSessionCheck;
GLabel displayLabel;
GCheckbox showStatusCheck;
GButton propagateBrushConfigButton;
GButton restoreDefaultsButton;
GButton stopAudioButton;
GButton playBrushesButton;
GCheckbox withGapCheck;
GLabel playbackGapField;

int guiW = 750;
int guiH = 720;
int brushPalW = 470;
int perfPalW = 280;

/**
 * Create all the GUI controls.
 */
public void createGUI() {
  createControlWindow();
  createPerformancePanel();
  createBrushPanel();
  createBrushControls();
  createPerformanceControls();
  addControlsToBrushPanel();
  addControlsToPerformancePanel();
  syncPerformanceControls();
}

/**
 * Create a separate window for the GUI control palette.
 */
public void createControlWindow() {
  G4P.messagesEnabled(false);
  G4P.setGlobalColorScheme(GCScheme.BLUE_SCHEME);
  G4P.setMouseOverEnabled(false);
  controlWindow = GWindow.getWindow(this, "Granular Synth", 960, 420, guiW, guiH, JAVA2D);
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
public void createBrushPanel() {
  brushPanel = new GPanel(controlWindow, 5, 5, brushPalW, guiH, "Settings");
  brushPanel.setCollapsible(false);
  brushPanel.setCollapsed(false);
  brushPanel.setDraggable(false);
  brushPanel.setText("Brush Settings");
  brushPanel.setTextBold();
  // http://lagers.org.uk/g4p/guides/g04-colorschemes.html
  brushPanel.setLocalColor(2, color(254, 246, 233));
  brushPanel.setOpaque(true);
  brushPanel.addEventHandler(this, "controlPanel_hit");
}

/**
 * Create the GUI control palette.
 */
public void createPerformancePanel() {
  performancePanel = new GPanel(controlWindow, brushPalW, 5, perfPalW, guiH, "Performance");
  performancePanel.setCollapsible(false);
  performancePanel.setCollapsed(false);
  performancePanel.setDraggable(false);
  performancePanel.setText("Performance Settings");
  performancePanel.setTextBold();
  // http://lagers.org.uk/g4p/guides/g04-colorschemes.html
  performancePanel.setLocalColor(2, color(254, 246, 233));
  performancePanel.setLocalColor(5, color(220, 212, 199));
  performancePanel.setOpaque(true);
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
public void createBrushControls() {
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
  grainLengthField.setText("" + TimingScale.GRAIN_LENGTH.clamp(gConfig.grainLengthSamples));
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
  hopLengthField.setText("" + TimingScale.HOP_LENGTH.clamp(gConfig.hopLengthSamples));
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
  envelopeMenu = new GDropList(controlWindow, 100, yPos, 120, 80, 4, 16);
  envelopeMenu.setItems(envPresetItems, 0);
  envelopeMenu.addEventHandler(this, "envelopeMenu_clicked");
  // ADSR label
  envelopeValuesLabel = new GLabel(controlWindow, 230, yPos, 210, 40);
  envelopeValuesLabel.setTextAlign(GAlign.LEFT, GAlign.TOP);
  envelopeValuesLabel.setOpaque(false);
  envelopeValuesLabel.setText("");
  // sampler envelope fit duration to gesture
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
  // mapper menu
  yPos += yInc + yInc;
  mapperLabel = new GLabel(controlWindow, 10, yPos, 80, 20);
  mapperLabel.setTextAlign(GAlign.RIGHT, GAlign.MIDDLE);
  mapperLabel.setText("Mapping");
  mapperLabel.setOpaque(true);
  mapperMenu = new GDropList(controlWindow, 100, yPos, 240, 80, 4, 16);
  mapperMenu.setItems(patternNames, genSelector);
  mapperMenu.addEventHandler(this, "mapperMenu_clicked");

  // arc length time option3, not used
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
public void addControlsToBrushPanel() {
  brushPanel.setVisible(true);
  brushPanel.addControl(pathSourceLabel);
  // add path source controls
  pathSourceGroup.addControl(allOption);
  allOption.setSelected(true);
  brushPanel.addControl(allOption);
  pathSourceGroup.addControl(rdpOption);
  brushPanel.addControl(rdpOption);
  pathSourceGroup.addControl(curveOption);
  brushPanel.addControl(curveOption);
  // epsilon
  brushPanel.addControl(epsilonSliderLabel);
  brushPanel.addControl(rdpEpsilonSlider);
  brushPanel.addControl(curvePointsLabel);
  brushPanel.addControl(curvePointsSlider);
  // hpp mode
  brushPanel.addControl(hopModeLabel);
  hopModeGroup.addControl(gestureOption);
  gestureOption.setSelected(true);
  brushPanel.addControl(gestureOption);
  hopModeGroup.addControl(fixedOption);
  brushPanel.addControl(fixedOption);
  // burst count
  brushPanel.addControl(burstLabel);
  brushPanel.addControl(burstSlider);
  // grain length
  brushPanel.addControl(grainLengthLabel);
  brushPanel.addControl(grainLengthSlider);
  brushPanel.addControl(grainLengthField);
  // hop length
  brushPanel.addControl(hopLengthLabel);
  brushPanel.addControl(hopLengthSlider);
  brushPanel.addControl(hopLengthField);
  // pitch shift
  brushPanel.addControl(pitchLabel);
  brushPanel.addControl(pitchShiftText);
  // gain
  brushPanel.addControl(gainLabel);
  brushPanel.addControl(gainSlider);
  // resample
  brushPanel.addControl(resampleLabel);
  brushPanel.addControl(resampleSlider);
  brushPanel.addControl(resampleField);
  // change duration
  brushPanel.addControl(durationLabel);
  brushPanel.addControl(durationSlider);
  brushPanel.addControl(durationField);
  // warp
  brushPanel.addControl(warpLabel);
  warpGroup.addControl(linearWarpOption);
  warpGroup.addControl(expWarpOption);
  warpGroup.addControl(squareRootOption);
  warpGroup.addControl(customWarpOption);
  linearWarpOption.setSelected(true);
  brushPanel.addControl(linearWarpOption);
  brushPanel.addControl(expWarpOption);
  brushPanel.addControl(squareRootOption);
  brushPanel.addControl(customWarpOption);
  brushPanel.addControl(warpSlider);
  // envelope
  brushPanel.addControl(envelopeLabel);
  brushPanel.addControl(envelopeMenu);
  brushPanel.addControl(envelopeValuesLabel);
  brushPanel.setCollapsed(false);
  // envelope duration
  brushPanel.addControl(envDurationLabel);
  brushPanel.addControl(envDurationSlider);
  brushPanel.addControl(envDurationField);
  brushPanel.addControl(envFitToBrushCheck);
  // granular point event duration
  brushPanel.addControl(granDurationLabel);
  brushPanel.addControl(granDurationSlider);
  brushPanel.addControl(granDurationField);
  // mapper menu
  brushPanel.addControl(mapperLabel);
  brushPanel.addControl(mapperMenu);

  // arcLengthTime, not used
  brushPanel.addControl(arcLengthTimeOption);
}

public void createPerformanceControls() {
  // ---- PERFORMANCE PANEL ---- //
  int yPos = 30;
  int yInc = 24;
  int labelLeft = 16;
  int checkLeft = 24;
  drawingLabel = new GLabel(controlWindow, labelLeft, yPos, 120, 20);
  drawingLabel.setTextAlign(GAlign.LEFT, GAlign.MIDDLE);
  drawingLabel.setText("DRAWING");
  drawingLabel.setOpaque(true);
  // Performance panel checkboxes
  yPos += yInc/2;
  playNewBrushCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Play new brush (d)");
  playNewBrushCheck.setVisible(true);   // visible
  playNewBrushCheck.addEventHandler(this, "playNewBrush_clicked");
  yPos += yInc;
  playWhileDrawingCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Play while drawing (D)");
  playWhileDrawingCheck.setVisible(true);   // visible
  playWhileDrawingCheck.addEventHandler(this, "playWhileDrawing_clicked");
  yPos += yInc;
  autoOptimizeCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Optimize granular brush (u)");
  autoOptimizeCheck.setVisible(true);   // visible
  autoOptimizeCheck.addEventHandler(this, "autoOptimize_clicked");
  yPos += yInc + yInc;
  playbackLabel = new GLabel(controlWindow, labelLeft, yPos, 120, 20);
  playbackLabel.setTextAlign(GAlign.LEFT, GAlign.MIDDLE);
  playbackLabel.setText("PLAYBACK");
  playbackLabel.setOpaque(true);
  yPos += yInc/2;
  applyDynamicsCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Apply dynamics (g)");
  applyDynamicsCheck.setVisible(true);   // visible
  applyDynamicsCheck.addEventHandler(this, "applyDynamics_clicked");
  yPos += yInc;
  jitterPitchCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Jitter grain pitch (p)");
  jitterPitchCheck.setVisible(true);   // visible
  jitterPitchCheck.addEventHandler(this, "jitterPitch_clicked");
  yPos += yInc;
  magicClickCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Click in rectangle (m)");
  magicClickCheck.setVisible(true);   // visible
  magicClickCheck.addEventHandler(this, "magicClick_clicked");
  yPos += yInc;
  rainCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Play raindrops (.)");
  rainCheck.setVisible(true);   // visible
  rainCheck.addEventHandler(this, "rain_clicked");
  yPos += yInc + yInc;
  interactionLabel = new GLabel(controlWindow, labelLeft, yPos, 120, 20);
  interactionLabel.setTextAlign(GAlign.LEFT, GAlign.MIDDLE);
  interactionLabel.setText("INTERACTION");
  interactionLabel.setOpaque(true);
  yPos += yInc/2;
  dragBrushesCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Drag brushes (y)");
  dragBrushesCheck.setVisible(true);   // visible
  dragBrushesCheck.addEventHandler(this, "dragBrushes_clicked");
  yPos += yInc;
  reorderBrushesCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Reorder brushes (O)");
  reorderBrushesCheck.setVisible(true);   // visible
  reorderBrushesCheck.addEventHandler(this, "reorderBrushes_clicked");
  yPos += yInc;
  pixelShiftCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Animate pixels (a)");
  pixelShiftCheck.setVisible(true);
  pixelShiftCheck.addEventHandler(this, "pixelShift_clicked");
  yPos += yInc + yInc;
  fileHandlingLabel = new GLabel(controlWindow, labelLeft, yPos, 120, 20);
  fileHandlingLabel.setTextAlign(GAlign.LEFT, GAlign.MIDDLE);
  fileHandlingLabel.setText("FILE HANDLING");
  fileHandlingLabel.setOpaque(true);
  yPos += yInc/2;
  loadToBothCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Load to audio and image (b)");
  loadToBothCheck.setVisible(true);   // visible
  loadToBothCheck.addEventHandler(this, "loadToBoth_clicked");
  yPos += yInc;
  blendNewFilesCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Blend new files (B)");
  blendNewFilesCheck.setVisible(true);   // visible
  blendNewFilesCheck.addEventHandler(this, "blendNewFiles_clicked");
  yPos += yInc;
  colorPathCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Color Path (k)");
  colorPathCheck.setVisible(true);   // visible
  colorPathCheck.addEventHandler(this, "colorPath_clicked");
  yPos += yInc;
  replaceBrushesOnLoadCheck = new GCheckbox(controlWindow, checkLeft, yPos, 200, 40, "Replace brushes on load");
  replaceBrushesOnLoadCheck.setVisible(true);   // visible
  replaceBrushesOnLoadCheck.addEventHandler(this, "replaceBrushes_clicked");
  yPos += yInc + yInc;
  int buttonColor = color(199, 199, 254);
  int buttonW = 144;
  restoreDefaultsButton = new GButton(controlWindow, checkLeft, yPos, buttonW, 28, "Brush Defaults (R)");
  restoreDefaultsButton.setVisible(true);
  restoreDefaultsButton.addEventHandler(this, "handleButtonEvents");
  restoreDefaultsButton.setLocalColor(4, buttonColor);
  yPos += yInc + yInc/2;
  playBrushesButton = new GButton(controlWindow, checkLeft, yPos, buttonW, 28, "Play Brushes");
  playBrushesButton.setVisible(true);
  playBrushesButton.addEventHandler(this, "handleButtonEvents");
  playBrushesButton.setLocalColor(4, buttonColor);
  yPos += yInc + yInc/2;
  withGapCheck = new GCheckbox(controlWindow, checkLeft, yPos, buttonW, 28, "Play Brushes with Gap:");
  withGapCheck.setVisible(true);
  withGapCheck.addEventHandler(this, "withGap_clicked");
  int gapLeft = checkLeft + buttonW + 8;
  playbackGapField = new GLabel(controlWindow, gapLeft, yPos + 2, 62, 24,
    Integer.toString(playbackGapTime));
  playbackGapField.setTextAlign(GAlign.CENTER, GAlign.MIDDLE);
  playbackGapField.setOpaque(true);
  GLabel gapUnits = new GLabel(controlWindow, gapLeft + 66, yPos, 36, 28, "ms ↕");
  performancePanel.addControl(gapUnits);
  yPos += yInc + yInc/2;
  stopAudioButton = new GButton(controlWindow, checkLeft, yPos, buttonW, 28, "Stop Audio (`)");
  stopAudioButton.setVisible(true);
  stopAudioButton.addEventHandler(this, "handleButtonEvents");
  stopAudioButton.setLocalColor(4, buttonColor);
}

public void addControlsToPerformancePanel() {
  // ---- PERFORMANCE PANEL ---- //
  performancePanel.addControl(drawingLabel);
  performancePanel.addControl(playNewBrushCheck);
  performancePanel.addControl(playWhileDrawingCheck);
  performancePanel.addControl(autoOptimizeCheck);
  performancePanel.addControl(playbackLabel);
  performancePanel.addControl(applyDynamicsCheck);
  performancePanel.addControl(jitterPitchCheck);
  performancePanel.addControl(magicClickCheck);
  performancePanel.addControl(rainCheck);
  performancePanel.addControl(interactionLabel);
  performancePanel.addControl(dragBrushesCheck);
  performancePanel.addControl(reorderBrushesCheck);
  performancePanel.addControl(pixelShiftCheck);
  performancePanel.addControl(fileHandlingLabel);
  performancePanel.addControl(loadToBothCheck);
  performancePanel.addControl(blendNewFilesCheck);
  performancePanel.addControl(colorPathCheck);
  performancePanel.addControl(replaceBrushesOnLoadCheck);
  performancePanel.addControl(restoreDefaultsButton);
  performancePanel.addControl(playBrushesButton);
  performancePanel.addControl(withGapCheck);
  performancePanel.addControl(playbackGapField);
  performancePanel.addControl(stopAudioButton);
}


// -------- GUI HANDLERS -------- //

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
