import java.io.ByteArrayInputStream;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import processing.event.MouseEvent;

/*
 *  Copyright (c) 2024 - 2025 by Paul Hertz <ignotus@gmail.com>
 *
 *   This program is free software; you can redistribute it and/or modify
 *   it under the terms of the GNU Library General Public License as published
 *   by the Free Software Foundation; either version 3 of the License, or
 *   (at your option) any later version.
 *
 *   This program is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *   GNU Library General Public License for more details.
 *
 *   You should have received a copy of the GNU Library General Public
 *   License along with this program; if not, write to the Free Software
 *   Foundation, Inc., 675 Mass Ave, Cambridge, MA 02139, USA.
 */


import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;


import processing.core.PApplet;
import processing.core.PImage;
import processing.core.PVector;
import processing.event.KeyEvent;

// video export
import com.hamoid.VideoExport;

// Minim audio library
import ddf.minim.AudioOutput;
import ddf.minim.Minim;
import ddf.minim.MultiChannelBuffer;

//GUI library for Processing
import g4p_controls.*;

// our red leaf lettuce of a library, so crisp and delicious
import net.paulhertz.pixelaudio.*;
import net.paulhertz.pixelaudio.PixelAudioMapper.ChannelNames;
import net.paulhertz.pixelaudio.curves.*;
import net.paulhertz.pixelaudio.schedule.*;
import netP5.NetAddress;
import oscP5.OscMessage;
import oscP5.OscP5;

/* ------------------------------------------------------------------ */
/*                       PIXELAUDIO VARIABLES                         */
/* ------------------------------------------------------------------ */

PixelAudio pixelaudio;     // our shiny new library
PixelMapGen pixmapgen;     // a PixelMapGen or a MultiGen that links together multiple PixelMapGens
int genWidth = 512;        // width of multigen PixelMapGens
int genHeight = 512;       // height of  multigen PixelMapGens
PixelAudioMapper mapper;   // object for reading, writing, and transcoding audio and image data
int mapSize;               // size of the display bitmap, audio signal, wavesynth pixel array, mapper arrays, etc.
// baseImage is a reference image that generally should not be changed except when you load a new file
PImage baseImage;          // unchanging source image
// mapImage can change, and often does so with reference to the stable baseImage, for example when animating
PImage mapImage;           // image for display, may be animated
PixelAudioMapper.ChannelNames chan = ChannelNames.ALL;    // also try ChannelNames.L (HSB brightness channel)
int[] colors;              // array of spectral colors

/* ------------------------------------------------------------------ */
/*                        FILE I/O VARIABLES                          */
/* ------------------------------------------------------------------ */

// audio file
File audioFile;
String audioFilePath;
String audioFileName;
String audioFileTag;
int audioFileLength;

// image file
File imageFile;
String imageFilePath;
String imageFileName;
String imageFileTag;
int imageFileWidth;
int imageFileHeight;

/** If true, load newly opened image or audio files to audioSignal and mapImage. */
boolean isLoadToBoth;
/** Enables blending for mapper-sized audio loads and whole-color image loads. */
boolean isBlending;

/**
 * File chooser callbacks queue enables the draw() loop to run while running file loading.
 * This results in continuing animation and while file dialogs are running.
 * Large files may cause a slowdown.
 */
final java.util.concurrent.ConcurrentLinkedQueue<Runnable> fileActions =
  new java.util.concurrent.ConcurrentLinkedQueue<>();


/* ------------------------------------------------------------------ */
/*                          AUDIO VARIABLES                           */
/* ------------------------------------------------------------------ */

/** Minim audio library */
Minim minim;					  // library that handles audio
AudioOutput audioOut;			  // line out to sound hardware
float sampleRate = 48000;         // target audio engine rate used to configure audioOut
float fileSampleRate;             // sample rate of most recently opened file (before resampling)
float bufferSampleRate;           // sample rate of playBuffer, usually == audioOut.sampleRate()
boolean doResample = true;        // if true, resample audio from files whose sampling rate != audioOut.sampleRate()
float[] audioSignal;			  // the audio signal as an array of floats
MultiChannelBuffer playBuffer;	  // a buffer for playing the audio signal
int samplePos;                    // an index into the audio signal, selected by a mouse click on the display image
int audioLength;				  // length of the audioSignal, same as the number of pixels in the display image

/* ------------------------------------------------------------------ */
/*                  WINDOWED BUFFER SUPPORT                           */
/* ------------------------------------------------------------------ */

/** Full-file mono source; the display shows one mapper-sized window. */
float[] backingSignal;
/** Full-file source buffer used by the Sampler instrument pool. */
MultiChannelBuffer backingBuffer;
/** Moving mapper-sized view onto {@link #backingSignal}. */
WindowedBuffer windowBuff;
/** Number of samples advanced per frame during automatic traversal. */
int windowHopSize = 64;
/** Selects full-file backing or mapper-sized playback in setup(), before initAudio(). */
boolean useWindowedBuffer;
/** Whether draw() automatically advances an installed audio window. */
boolean isWindowing;
/** True when the installed audio source is ready to bind to instruments. */
boolean windowAudioReady = false;
/** Tracks the source currently bound to the Sampler pool. */
MultiChannelBuffer samplerSourceRef;
/** Tracks the sample rate currently bound to the Sampler pool. */
float samplerSourceRateRef = -1;

// ====== Envelopes ====== //

ADSRParams samplerEnv;			  // good old attack, decay, sustain, release for individual Sampler events
ADSRParams granularEnv;           // envelope for a sequence of Granular events
final int noteDuration = 1000;    // average sample synth note duration, milliseconds, for reference
int envDurationMs = noteDuration;   // current envelope duration
float overlapFactor = 3.0f;       // envelope overlap
int envMinDurationMs = 40;        // min envelope duration, milliseconds
int envMaxDurationMs = 1280;      // max envelope duration, milliseconds

// ====== Sampler Synth ====== //

int samplelen;                    // calculated sample synth note length, samples
float samplerGain = 0.5f;         // linear gain setting for Sampler instrument
float samplerPointGain = 0.75f;   // linear gain for Sampler instrument point events
float outputGain = -6.0f;         // gain setting for audio output, decibels
boolean isMuted = false;          // global muting
PASamplerInstrumentPool pool;     // an allocation pool of PASamplerInstruments
// see https://github.com/Ignotus-mago/PixelAudio/issues/45 for information about suggested poolSize and sMaxVoices usage
int poolSize = 4;                 // number of sampler instruments for polyphony
int sMaxVoices = 128;             // number of voices to allocate to pool or synth

// ====== Granular Synth ====== //

public float[] granSignal;
public PAGranularInstrument gSynth;
public int curveSteps = 16;
public int granLength = 4096;
public int granHop = 1024;
public int gMaxVoices = 512;

String currentGranStatus = "";

// anything to do?
public PAGranularInstrumentDirector gDir;   // director of granular events
public float granularGain = 1.0f;           // linear gain for a granular gesture event
public float granularPointGain = 0.9f;      // linear gain for a granular point event ("granular burst")
// parameters for granular synthesis
boolean useShortGrain = true;               // default to short grains, if true
int longSample = 4096;                      // number of samples for a moderately long grain
int shortSample = 512;                      // number of samples for a relatively short grain
int granSamples = useShortGrain ? shortSample : longSample;    // number of samples in a grain window
int hopSamples = granSamples/4;             // number of samples between each grain in a granular burst
GestureGranularParams gParamsFixed;         // granular parameters when hopMode == HopMode.FIXED, for granular point event
GestureGranularParams gParamsDraw;          // granular parameters when drawing
boolean useLinearPointTraversal = false;    // controls grains in a point event or gesture event
int maxBurstGrains = 4;
int burstGrains = 1;
int granPointDurationMs = noteDuration;     // granular point event duration


/* ------------------------------------------------------------------ */
/*                   ANIMATION AND VIDEO VARIABLES                    */
/* ------------------------------------------------------------------ */

// This example concentrates on audio synthesis, we don't do pixel-shift
// animation, but the hooks for handling it are all here

final int defaultShift = 1;
int shift = defaultShift;            // number of pixels to shift the animation
int leap = 65536;                    // a big shift
int totalShift = 0;                  // cumulative shift
boolean isAnimating = false;         // do we run animation or not?
boolean isTrackMouse = false;        // if true, drag the mouse to change shift value
// animation variables
int animSteps = 720;                 // how many steps in an animation loop
boolean isRecordingVideo = false;    // are we recording? (only if we are animating)
int videoFrameRate = 120;             // fps, frames per second
int videoSteps = 720;                // number of frames in video output file
int step;                            // number of current step in animation loop
VideoExport videx;                   // hamoid library class for video export (requires ffmpeg)


/* ------------------------------------------------------------------ */
/*                         DRAWING VARIABLES                          */
/* ------------------------------------------------------------------ */

/*
 * Drawing uses classes in the package net.paulhertz.pixelaudio.curves to store drawing data
 * and draw Bezier curves and lines. It also provides very basic brushstroke modeling code.
 * Unlike most of the code in PixelAudio, which avoids dependencies on Processing, the
 * curves.* classes interface with Processing to draw to PApplets and PGraphics instances.
 * See the CurveMaker class for details of how drawing works.
 *
 */

// curve drawing and interaction
public PACurveMaker curveMaker;                     // class for tracking and storing drawing data
public boolean isDrawMode = false;                  // is drawing on or not?
public float epsilon = 4.0f;						// controls how much reduction is applied to points

public PVector currentPoint = new PVector(-1, -1);  // point to add to brushstroke points
public ArrayList<PVector> allPoints;                // in-progress brushstroke points
public ArrayList<Integer> allTimes;                 // in-progress brushstroke times
public int startTime;                               // in-progress brushstroke start time

public int dragColor = color(220, 178, 152, 128);	    // color for initial drawing
public float dragWeight = 8.0f;						// weight (brush diameter) of initial line drawing

public int polySteps = 5;							// number of steps in polygon representation of a Bezier curve

// ====== Visual styling for brushstrokes ======

// the next series of colors seems to be all we need
int readyGranColor = color(34, 55, 89, 178);		// color for a brushstroke when available to be clicked
int hoverGranColor = color(55, 89, 144, 178);     	// color for brushstroke under the cursor
int activeGranColor = color(199, 123, 55, 233);	    // color for the selected (clicked or currently active for editing) brushstroke
int readySamplerColor = color(55, 34, 89, 178);		// color for a brushstroke when available to be clicked
int hoverSamplerColor = color(89, 55, 144, 178);    // color for brushstroke under the cursor
int activeSamplerColor = color(123, 199, 55, 233);	// color for the selected (clicked or currently active for editing) brushstroke

int dimmedBrushColor = color(55, 55, 55, 178);      // color for a brush that cannot be selected

int circleColor = color(233, 178, 144);             // interior circles in brushstrokes
int dimCircleColor = color(178, 168, 136);
int lineColor = color(233, 220, 178);               // interior lines in brushStrokes
int dimLineColor = color(178, 168, 136);
int animatedCircleColor = color(233, 220, 199);     // color for animated circles when playing audio

public float circleWidth = 12;                      // diameter of circle at event points
boolean isIgnoreOutsideBounds = true;               // when drawing, clip or ignore points outside display bounds


/* ------------------------------------------------------------------ */
/*                        INTERACTION VARIABLES                       */
/* ------------------------------------------------------------------ */

/**
 * Simple container for a brush hit-test result.
 * Holds the brush that was hit and its index in the corresponding list.
 */
static class BrushHit {
  final AudioBrush brush;
  final int index;

  BrushHit(AudioBrush brush, int index) {
    this.brush = brush;
    this.index = index;
  }
}

/** AudioBrush wraps a PACurveMaker (gesture) and a GestureGranularConfig.Builder (granular synthesis parameters) */
private AudioBrush hoverBrush;               // the brush the mouse is over, if there is one
private int hoverIndex;                      // index of hoverBrush in a brush list
private AudioBrush activeBrush;              // brush slotted for selection/highlight/editing in GUI

// AudioBrushes for use with PAGranularInstrument
ArrayList<GranularBrush> granularBrushes;
GranularBrush activeGranularBrush = null;
int activeGranularIndex = -1;                // index of active brush in granularBrushes

// AudioBrushes for use with PASamplerInstrument
ArrayList<SamplerBrush> samplerBrushes;
SamplerBrush activeSamplerBrush;             // the currently active PACurveMaker, collecting points as user drags the mouse
int activeSamplerIndex = 0;                  // index of active brush in samplerBrushes

// dragging brushes to a new location
boolean dragBrushMode = false;    // toggle mode to drag brush to new location
AudioBrush draggedBrush;          // the brush to drag
boolean brushDragGesture;         // flag that a brush is being dragged
boolean duplicateOnBrushDrag;     // option-press and drag duplicates a brush
PVector brushRotationCenter;      // the center of rotation for brush rotation
float brushRotationAngle;         // angle to rotate brush

// reordering brushes
boolean brushReorderMode;         // modal switch for reordering brushes
final ArrayList<AudioBrush> brushOrderPicks = new ArrayList<>();
int brushDragX, brushDragY;       // dragged brush coordinates

volatile int playbackGapTime = 10; // milliseconds between brush playback events or reordered brushes

/** Selects which instruments are included when replaying the brush-creation timeline. */
public enum BrushPlaybackMode {
  GRANULAR, SAMPLER, BOTH
}

/** A brush waiting for its creation-time-relative replay deadline. */
static class ScheduledBrushPlayback implements Comparable<ScheduledBrushPlayback> {
  final AudioBrush brush;
  final int eventTimeMs;

  ScheduledBrushPlayback(AudioBrush brush, int eventTimeMs) {
    this.brush = brush;
    this.eventTimeMs = eventTimeMs;
  }

  @Override
    public int compareTo(ScheduledBrushPlayback other) {
    return Integer.compare(eventTimeMs, other.eventTimeMs);
  }
}

/** List of brush playback events */
final ArrayList<ScheduledBrushPlayback> brushPlaybackEvents = new ArrayList<>();


// TimedLocation events
ArrayList<TimedLocation> pointTimeLocs;             // a list of timed events for mouse clicks
ArrayList<SamplerBrushEvent> samplerBrushEvents;    // a list of sampler brush events
ArrayList<TimedLocation> grainTimeLocs;             // a list of timed events for Granular brushes
final Object pointTimeLocsLock   = new Object();    // dedicated lock for pointTimeLocs access
final Object samplerBrushEventsLock = new Object(); // dedicated lock for samplerBrushEvents
final Object grainTimeLocsLock   = new Object();    // dedicated lock for grainTimeLocsLock access

boolean pointEventUseSampler = true;
boolean runningFadeOut = true;

/* ------------------------------------------------------------------ */
/*                  GRAPHIC USER INTERFACE VARIABLES                  */
/* ------------------------------------------------------------------ */

// configuration for the GUI to control, also part of the audio synthesis chain
GestureGranularConfig.Builder gConfig = new GestureGranularConfig.Builder();
// for reset to default configuration, optionally set to non-default values
final GestureGranularConfig.Builder defaultGranConfig = new GestureGranularConfig.Builder().gainDb(0.0f);
final GestureGranularConfig.Builder defaultSampConfig  = new GestureGranularConfig.Builder().gainDb(-6.0f);

boolean guiSyncing = false;   // prevents event feedback loops
int baselineCount = 0;
int baselineDurationMs = 0;
GestureScheduleBuilder scheduleBuilder;

/** Modes available for drawing and editing curves and configuration. */
enum DrawingMode {
  DRAW_EDIT_SAMPLER, DRAW_EDIT_GRANULAR, PLAY_ONLY
}
DrawingMode drawingMode = DrawingMode.DRAW_EDIT_GRANULAR;

static final int CURVE_STEPS_HARD_MAX = 128;   // Curve steps GUI slider max
static final int CURVE_STEPS_SAFE_MAX = 32;    // Curve steps preferred max threshold
static final int CURVE_STEPS_FLOOR = 4;        // don’t go too low


/* ------------------------------------------------------------------ */
/*                    TIME/LOCATION/ACTION VARIABLES                  */
/* ------------------------------------------------------------------ */

/**
 * Barebones interface for "something that happens at a certain point",
 * for use with AudioScheduler. The time-when-something-happens gets connected to
 * the-room-where-it-happens and the entire cast of Hamilton steps in, if you let them.
 */
interface Happening {
  int x();
  int y();
}

AudioScheduler<Happening> audioSched = new AudioScheduler<>();

// grain density mod
float hopScale = 1.0f;
// optimal number of grains for specified time
int optGrainCount = 2;

int eventStep = 90;    // milliseconds between events, formerly used by Sampler instrument

/* ------------------------------------------------------------------ */
/*                              JSON FILE IO                          */
/* ------------------------------------------------------------------ */

boolean isSaveConfig = true;

/* ------------------------------------------------------------------ */
/*                           PLAY WHILE DRAWING                       */
/* ------------------------------------------------------------------ */

// ----- lightweight audio buffer "tasting" while drawing -----

int drawTasteIntervalMs = 30;      // minimum time between tasting triggers
float drawTasteMinDist = 6.0f;     // minimum mouse movement before retrigger
int drawTasteDurationMs = 96;      // short taste burst
int drawTasteMaxGrains = 12;       // hard cap on grains per taste
int drawTasteBurstGrains = 1;      // keep taste small and cheap

int lastDrawTasteMs = -100000;        // milliseconds since last draw taste
PVector lastDrawTastePoint = null;    // last point where we tasted a sample


/* ------------------------------------------------------------------ */
/*                                LOOPING                             */
/* ------------------------------------------------------------------ */

/**
 * Supports looping of brush animation and associated audio events.
 */
static class InstrumentLoop {
  final AudioBrush brush;     // optional owner, useful later for hover/cancel
  final Runnable playAction;
  final Runnable stopAction;

  final int durationMs;       // one cycle duration
  final int gapMs;            // silence between cycles
  int repeatsRemaining;       // -1 = infinite
  long nextStartMillis;       // next trigger time
  boolean active = true;

  InstrumentLoop(AudioBrush brush,
    Runnable playAction,
    Runnable stopAction,
    int durationMs,
    int gapMs,
    int repeatsRemaining,
    long nextStartMillis) {
    this.brush = brush;
    this.playAction = playAction;
    this.stopAction = stopAction;
    this.durationMs = Math.max(1, durationMs);
    this.gapMs = Math.max(0, gapMs);
    this.repeatsRemaining = repeatsRemaining;
    this.nextStartMillis = nextStartMillis;
  }

  void stop() {
    active = false;
    if (stopAction != null) stopAction.run();
  }
}

final ArrayList<InstrumentLoop> activeLoops = new ArrayList<>();

/* ------------------------------------------------------------------ */
/*                            OK PRESET LIST                          */
/* ------------------------------------------------------------------ */

/* OK Presets. Some examples are filled in already. Now roll your own.
 *    1. Resample curve to 4000 milliseconds long.
 *    2. Impose some weird settings.
 *    3. Create a random app.dynamics setting each time you draw.
 *       isAddDynamics must be true to hear the dynamics.
 *    4. No action in preset, but used in runPerformanceCue() to play brushstrokes.
 */
/**
 * Presets are applied to each new brush at the moment drawing is completed by
 * releasing the mouse button and calling makeBrush(), the bottleneck method for
 * all brush creation. Presets are best used just for brush modifications. If you
 * want to change application settings, use runPerformanceCue() with your own custom
 * code. You can address the host application with the <code>app</code> parameter,
 * but keep in mind that is is called on every brush.
 */
enum OK_PerformancePreset {
  NEW_DURATION('1') {
    // change the duration of a curve to newDurationMs
    @Override
      CueResult apply(GestureGranularConfig.Builder cfg, PACurveMaker curve, PerformanceModel app) {
      int newDurationMs = (int)(PixelAudio.randomInRange(2, 5)) * 500;
      println("---- new duration = "+ newDurationMs);
      cfg.targetDurationMs = newDurationMs;
      cfg.rdpEpsilon = 2;
      cfg.pathMode = GestureGranularConfig.PathMode.ALL_POINTS;
      cfg.hopMode = GestureGranularConfig.HopMode.GESTURE;
      cfg.burstGrains = 8;
      cfg.grainLengthSamples = 2560;
      cfg.hopLengthSamples = 640;
      return new CueResult(curve, cfg);
    }
  }
  ,
    WEIRD('2') {
    // make granular sound reeeally weird; add pitch jitter ('p') for more weirdness
    @Override
      CueResult apply(GestureGranularConfig.Builder cfg, PACurveMaker curve, PerformanceModel app) {
      cfg.pathMode = GestureGranularConfig.PathMode.ALL_POINTS;
      cfg.hopMode = GestureGranularConfig.HopMode.GESTURE;
      cfg.burstGrains = 8;
      cfg.grainLengthSamples = 108;
      cfg.hopLengthSamples = 216;
      cfg.warpShape = GestureGranularConfig.WarpShape.EXP;
      cfg.warpExponent = 1.5f;
      return new CueResult(curve, cfg);
    }
  }
  ,
    RANDOM_DYNAMICS('3') {
    // change the application setting "dynamics" each time you draw
    // note that isAddDynamics must be true to hear the dynamics
    @Override
      CueResult apply(GestureGranularConfig.Builder cfg, PACurveMaker curve, PerformanceModel app) {
      float dur = curve.getTimeOffset();
      float peak = Math.round(PixelAudio.randomInRange(dur * 0.1f, dur * 0.9f));
      float[] timesMs = new float[] {0, peak, dur * 0.9125f, dur * 1.05f};
      float t = timesMs[timesMs.length - 1];
      float[] values = new float[] {0.1f, 1.0f, 0.25f, 0.1f};
      float[] times = new float[timesMs.length];
      for (int i = 0; i < times.length; i++) {
        times[i] =  map(timesMs[i], 0f, t, 0f, 1f);
      }
      app.dynamics = new PAKeyframeControlCurve (times, values);
      return new CueResult(curve, cfg);
    }
  }
  ,
    BLANK('4') {
    @Override
      CueResult apply(GestureGranularConfig.Builder cfg, PACurveMaker curve, PerformanceModel app) {
      return new CueResult(curve, cfg);
    }
  };

  final char key;

  OK_PerformancePreset(char key) {
    this.key = key;
  }

  static OK_PerformancePreset fromKey(char k) {
    for (OK_PerformancePreset c : values()) {
      if (c.key == k) return c;
    }
    return null;
  }

  /**
   * Abstract method for concrete apply() methods implemented by each enum constant. In the preset
   * logic, each constant is in effect its own function, which can be invoked by reference.
   *
   * @param cfg      configuration parameters for GestureGranularConfig, used to modify audio synthesis
   * @param curve    a PACurveMaker gesture, which can be modifed by the concrete apply() method
   * @param app      a reference to the host application, use with caution
   * @return         a reference to the concrete apply() method for an enum constant
   */
  abstract CueResult apply(GestureGranularConfig.Builder cfg, PACurveMaker curve, PerformanceModel app);
}

ArrayList<OK_PerformancePreset> ok_presetStack = new ArrayList<>();



/**
 * Gesture and audio configuration data returned by a PerformancePreset.
 */
static class CueResult {
  final PACurveMaker curve;
  final GestureGranularConfig.Builder cfg;
  CueResult(PACurveMaker curve, GestureGranularConfig.Builder cfg) {
    this.curve = curve;
    this.cfg = cfg;
  }
}

/* ------------------------------------------------------------------ */
/*                    DEBUGGING + PERFORMANCE SETTINGS                */
/* ------------------------------------------------------------------ */

boolean isVerbose = true;       // set to true to get application feedback in console
boolean isDebugging = false;    // set to true to get debugging output to console

boolean shiftIsDown = false;         // flag for shift key down

// performance state
boolean doPlayOnNewBrush = false;    // play audio when a curve is drawn
boolean doPlayWhileDrawing = false;  // play audio events while drawing, or not
boolean isAutoOptimize = false;      // optimize the freshly drawn curve before playing it
boolean doMagicClick = false;        // trigger a brush by region; customize getBrushInRect() for your performance
boolean usePitchedGrains = false;    // jitter granular pitch if true
float   pitchJitter = 0.0167f;       // amount of jitter
boolean applyColorMapOnLoad = true;  // if true, apply the color map when a file is loaded

boolean isReplaceBrushes = true;     // if true, replace current brushes when we load a session or library folder
boolean isSaveSession = true;        // save the session brushes ('J' key commend)

boolean isRaining = false;           // if true, run random audio/animation point events

boolean isAddDynamics = false;       // add dynamics curve to gestures

// dynamics for sampler and granular gestures
PAControlCurve dynamics = new PAKeyframeControlCurve (
  new float[] {0.0f, 0.5f, 1.0f}, // times
  new float[] {0.1f, 1.0f, 0.1f} );  // values

boolean isBrushTransformTest = false;      // testing animation feature (key 'Y')
private AudioBrush animatedBrush;

boolean isBrushSelectionModal = false;     // if false, select all brushes, otherwise, select by active mode

PABoundsPolicy.PABoundaryMode boundaryMode = PABoundsPolicy.PABoundaryMode.CLIP;
PABoundsPolicy boundsPolicy;

int genSelector = 7;    // choose the PixelMapGen from {@code patternNames}
String[] patternNames = {
  "Hilbert Row Ortho 3x2",
  "Hilbert 4-letter Word Stack 3x2",
  "Hilbert Loop 3x2",
  "Hilbert Loop 6x4",
  "Hilbert Loop 12 x 8",
  "Zigzag Loop 6x4",
  "Hilbert Zigzag Loop 6x4",
  "Oriented Boustrophedon 3x2",
  "Horizontal Boustrophedon",
  "Vertical Boustrophedon",
  "Diagonal zigzag"
};


// *****]]] NETWORKING [[[***** //
NetworkDelegate nd;
boolean isUseNetworkDelegate = false;
boolean isNetSendDrawingPoints = true;
boolean isNetSendOutsideBrushPoints = true;
boolean isNetSendBrushTriggers = false;
boolean isNetSendFileInfo = false;
boolean isNetSendGestures = false;

// Path to the shared example data, resolved from the launch directory in initCustomSettings().
String performanceBasePath;
String daPath;   // path derived from performanceBasePath
String daFilename = "audioBlend.wav";    // "audioBlend.wav";
ArrayList<String> daFilelist = new ArrayList<>();

/* ------------- BEGIN APPLICATION METHODS ------------- */

public void settings() {
  size(3 * genWidth, 2 * genHeight);
}

public void setup() {
  // Playback and file-loading defaults for this performance.
  isLoadToBoth = true;
  isBlending = false;
  useWindowedBuffer = false;
  isWindowing = false;
  // Use a common professional-audio sample rate and a responsive visual frame rate.
  sampleRate = 48000;
  frameRate(120);       // 60, 30, 24 all good, actual frame rate may be different
  surface.setTitle("PixelAudio Performance Model");
  // we can put application and control panel always on top, see createControlWindow()
  surface.setAlwaysOnTop(false);
  // 1) initialize our library
  pixelaudio = new PixelAudio(this);
  // 2) create a PixelMapGen instance with dimensions equal to the display window.
  pixmapgen = loadPerformanceGen();
  // 3) Create a PixelAudioMapper to handle the mapping of pixel colors to audio samples.
  mapper = new PixelAudioMapper(pixmapgen);
  mapSize = mapper.getSize();
  scheduleBuilder = new GestureScheduleBuilder();
  // initialize the boundary policy for keeping points and indices in bounds
  boundsPolicy = PABoundsPolicy.fromWidthHeight(mapper.getWidth(), mapper.getHeight(), boundaryMode);
  colors = getColors(mapSize);    // create an array of rainbow colors with mapSize elements
  initImages();                   // load baseImage and mapImage
  initAudio();                    // set up Minim and our granular and sampling synths
  initConfig();                   // set up configuration for granular and sampling instruments
  initDrawing();                  // set up drawing variables
  initGUI();                      // set up the G4P control window and widgets
  resetConfigForMode();           // determine which GestureGranularConfig to use first and load it
  // *****]]] NETWORKING [[[***** //
  isUseNetworkDelegate = true;
  initNetwork();
  // customize environment, setting daPath from performanceBasePath
  initCustomSettings();
  applyColorMap();                // apply spectrum to mapImage and baseImage
  showHelp();                     // print key commands to console
}

/**
 	 * turn off audio processing when we exit
 	 */
public void stop() {
  if (pool != null) pool.close();
  if (minim != null) minim.stop();
  super.stop();
}

/**
 	 * Generates an array of rainbow colors using the HSB color space.
 	 * @param size    the number of entries in the colors array
 	 * @return an array of RGB colors ordered by hue
 	 */
public int[] getColors(int size) {
  int[] colorWheel = new int[size]; // an array for our colors
  pushStyle(); // save styles
  colorMode(HSB, colorWheel.length, 100, 100); // pop over to the HSB color space and give hue a very wide range
  for (int i = 0; i < colorWheel.length; i++) {
    colorWheel[i] = color(i, 30, 50); // fill our array with colors, gradually changing hue
  }
  popStyle(); // restore styles, including the default RGB color space
  return colorWheel;
}

/**
 	 * Initializes {@code mapImage} with the colors array.
 	 * {@code mapImage} handles the color data for {@code mapper} and also serves as our display image.
 	 * {@code baseImage} is a reference image that usually only changes when you open a new image file.
 	 */
public void initImages() {
  mapImage = createImage(width, height, ARGB);
  mapImage.loadPixels();
  mapper.plantPixels(colors, mapImage.pixels, 0, mapper.getSize()); // load colors to mapImage following signal path
  mapImage.updatePixels();
  baseImage = mapImage.copy();
}

/**
 	 * Initializes drawing and drawing interaction variables.
 	 */
public void initDrawing() {
  currentPoint = new PVector(-1, -1);    // used for drawing to the display
  granularBrushes = new ArrayList<>();
  samplerBrushes = new ArrayList<>();
  hoverBrush = null;
  hoverIndex = -1;
  activeBrush = null;
}

/**
 	 * Initializes default settings for granular synthesis, defaultGranConfig,
 	 * and for sampler synthesis, defaultSampConfig.
 	 */
public void initConfig() {
  granularEnv = new ADSRParams(1.0f, 0.005f, 0.02f, 0.975f, 0.025f);
  defaultGranConfig.grainLengthSamples = granLength;
  defaultGranConfig.hopLengthSamples = granHop;
  defaultGranConfig.curveSteps = curveSteps;
  defaultGranConfig.granularEnvelope(granularEnv);
  defaultGranConfig.wrapAround(true);
  samplerEnv = envPreset("Soft");
  defaultSampConfig.samplerEnvelope(samplerEnv);
  defaultSampConfig.rdpEpsilon = 8.0f;
  defaultSampConfig.pathMode = GestureGranularConfig.PathMode.REDUCED_POINTS;
}

/**
 	 * Initializes the control palette.
 	 */
public void initGUI() {
  createGUI();
  controlWindow.loop();
}

/**
 	 * @return the default signal-path generator for the performance model
 	 */
PixelMapGen loadPerformanceGen() {
  println("-- Loading PixelMapGen "+ patternNames[genSelector]);
  return createPattern(genSelector);
}

/**
 	 * Initializes performance presets and cues, including path to performance files, and loads
 	 * initial audio image files.
 	 */
void initCustomSettings() {
  performanceBasePath = sketchPath("../examples_data") + File.separator;
  println("-- performanceBasePath = "+ performanceBasePath);
  daPath = performanceBasePath + "/_sonic/";
  daFilename = "Crotales.wav";
  preloadFiles(daPath, daFilename);
}

/**
 	 * Sets up network for UDP communication.
 	 */
void initNetwork() {
  // *****]]] NETWORKING [[[***** //
  if (isUseNetworkDelegate) {
    String remoteAddress = "127.0.0.1";
    nd = new NetworkDelegate(this, remoteAddress, remoteAddress, 7401, 7400);
    nd.oscSendClear();
  }
}

/**
 	 * Preload an audio file using a file path and a filename.
 	 * @param path        the fully qualified path to the file's directory, ending with a '/'
 	 * @param fileName    the name of the file
 	 */
public void preloadFiles(String path, String fileName) {
  // the audio file we want to open on startup
  File sourceFile = new File(path + fileName);
  // load the file into audio buffer and Brightness channel of display image (mapImage)
  // if audio is also loaded to the image, will set baseImage to the new image
  fileSelected(sourceFile);
  if (!isLoadToBoth) return;
  // overlay colors on mapImage
  mapImage.loadPixels();
  applyColor(colors, mapImage.pixels, mapper.getImageToSignalLUT());
  mapImage.updatePixels();
  // write mapImage to baseImage
  commitMapImageToBaseImage();
}


public void draw() {
  // File chooser callbacks queue loads so they run before the next frame.
  Runnable action;
  while ((action = fileActions.poll()) != null) action.run();
  // *** WindowedBuffer support *** //
  if (isWindowing && windowBuff != null) {
    refreshWindowFromBacking(true);
    if (isLoadToBoth && applyColorMapOnLoad) applyColorMapToDisplay(true);
  }
  image(mapImage, 0, 0);
  handleDrawing();          // handle interactive drawing and audio events created by drawing
  syncPerformanceControls();
}

// ANIMATION METHODS //

public void animate() {
  stepAnimation();
  renderFrame(step);
}

/**
 	 * Step through the animation, called by the draw() method.
 	 * Will also record a frame of video, if we're recording.
 	 */
public void stepAnimation() {
  if (step >= videoSteps) {
    if (isRecordingVideo) {
      isRecordingVideo = false;
      videx.endMovie();
      isAnimating = false;
      println("--- Completed video at frame " + videoSteps);
    }
    step = 0;
  } else {
    step += 1;
    if (isRecordingVideo) {
      if (videx == null) {
        println("----->>> start video recording ");
        videx = new VideoExport(this, "TutorialOneVideo.mp4");
        videx.setFrameRate(videoFrameRate);
        videx.startMovie();
      }
      videx.saveFrame();
      if (isVerbose) println("-- video recording frame " + step + " of " + videoSteps);
    }
  }
}

/**
 	 * Renders a frame of pixel-shifting animation: moving along the signal path, copies baseImage
 	 * pixels to mapImage pixels, adjusting the index position of the copy using totalShift --
 	 * i.e. we don't actually rotate the pixels, we just shift the position they're copied to.
 	 *
 	 * @param step   current animation step
 	 */
public void renderFrame(int step) {
  // keep track of how much the pixel array is shifted
  totalShift = PixelAudioMapper.wrap(totalShift + shift, mapSize);
  // write the pixels in rgbSignal to mapImage, following the signal path
  mapImage.loadPixels();
  mapper.copyPixelsAlongPathShifted(baseImage.pixels, mapImage.pixels, totalShift);
  mapImage.updatePixels();
}

/**
 	 * Handles user's drawing actions, draws previously recorded brushstrokes,
 	 * tracks and generates animation and audio events.
 	 */
public void handleDrawing() {
  // 0) any animation of brushes goes first
  updateAnimatedBrushes();
  // 1) draw existing brushes
  drawBrushShapes();
  if (brushReorderMode) drawBrushReorderHighlights();
  // 2) update hover state (pure state update, no action)
  updateHover();
  // 3) if in the process of drawing, accumulate points while mouse is held down
  if (isEditable() && !dragBrushMode && !brushDragGesture && !brushReorderMode) {
    if (mousePressed) {
      addDrawingPoint(clipToWidth(mouseX), clipToHeight(mouseY));
    }
    if (allPoints != null && allPoints.size() > 2) {
      PACurveUtility.lineDraw(this, allPoints, dragColor, dragWeight);
    }
  }
  // 4) loooooooping of various sorts
  updateInstrumentLoops();
  if (isRaining) {
    // animation slows the frame rate, so we change the threshold when animating
    float thresh = 0.05f;
    if (random(0, 1) < thresh) {
      raindrops();							// trigger random audio events
    }
  }
  if (isAnimating) animate();
  // 5) depending on your event dispatching model, run scheduled events
  runBrushPlaybackEvents();   // automated replay of brushes
  runSamplerBrushEvents();    // sampler synth events
  runPointEvents();           // point events, usually audio + animation
  runGrainEvents();           // granular synth events
}

/**
 	 * @return a reference to the brushstroke the mouse is over, or null if there's no brushstroke.
 	 */
BrushHit findHoverHit() {
  // Decide z-order: check the list you draw last *first*,
  // so topmost brushes win.
  // granular on top here, descending for loop means most recent brushes are on top
  /* MODAL SELECTION */
  if (isBrushSelectionModal) {
    if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER || drawingMode == DrawingMode.PLAY_ONLY) {
      for (int i = samplerBrushes.size() - 1; i >= 0; i--) {
        SamplerBrush b = samplerBrushes.get(i);
        if (mouseInPoly(b.curve().getBrushPoly())) {
          return new BrushHit(b, i);
        }
      }
    }
    if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR || drawingMode == DrawingMode.PLAY_ONLY) {
      for (int i = granularBrushes.size() - 1; i >= 0; i--) {
        GranularBrush b = granularBrushes.get(i);
        if (mouseInPoly(b.curve().getBrushPoly())) {
          return new BrushHit(b, i);
        }
      }
    }
  } else {
    for (int i = samplerBrushes.size() - 1; i >= 0; i--) {
      SamplerBrush b = samplerBrushes.get(i);
      if (mouseInPoly(b.curve().getBrushPoly())) {
        return new BrushHit(b, i);
      }
    }
    for (int i = granularBrushes.size() - 1; i >= 0; i--) {
      GranularBrush b = granularBrushes.get(i);
      if (mouseInPoly(b.curve().getBrushPoly())) {
        return new BrushHit(b, i);
      }
    }
  }
  return null;
}

/**
 	 * Update the hoverBrush and hoverIndex global variables.
 	 */
void updateHover() {
  BrushHit hit = findHoverHit();
  if (hit != null) {
    hoverBrush = hit.brush;
    hoverIndex = hit.index;
  } else {
    hoverBrush = null;
    hoverIndex = -1;
  }
}

/**
 	 * Tests whether a supplied coordinate pair is within a rectangular tile that contains
 	 * a brush, if so, returns the brush in a BrushHit object.
 	 *
 	 * @param x        x-coordinate to test
 	 * @param y        y-coordinate to test
 	 * @param wStep    tiling rectangle offset on x-axis
 	 * @param hStep    tiling rectangle offset on y-axis
 	 * @return a BrushHit object or null, if no brush was selected
 	 */
BrushHit getBrushInRect(int x, int y, int wStep, int hStep) {
  float[] r = new float[4];
  int x1 = (x / wStep) * wStep;
  int y1 = (y / hStep) * hStep;
  int x2 = x1 + wStep;
  int y2 = y1 + hStep;
  r[0] = x1;
  r[1] = y1;
  r[2] = x2;
  r[3] = y2;
  if (isDebugging) {
    println("-- [", x1, y1, x2, y2, "] contains ", x, y, " == ", containsPoint(x, y, r));
  }
  if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR || drawingMode == DrawingMode.PLAY_ONLY) {
    for (int i = granularBrushes.size() - 1; i >= 0; i--) {
      GranularBrush b = granularBrushes.get(i);
      PVector v = b.curve().getDragPoints().get(0);
      if (containsPoint(v.x, v.y, r)) {
        return new BrushHit(b, i);
      }
    }
  }
  if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER || drawingMode == DrawingMode.PLAY_ONLY) {
    for (int i = samplerBrushes.size() - 1; i >= 0; i--) {
      SamplerBrush b = samplerBrushes.get(i);
      PVector v = b.curve().getDragPoints().get(0);
      if (containsPoint(v.x, v.y, r)) {
        return new BrushHit(b, i);
      }
    }
  }
  return null;
}

/**
 * @param x   x-coordinate of point to test
 * @param y   y-coordinate of point to test
 * @param r   rectangle to test
 * @return    {@code true} if r contains the specified point
 */
public static boolean containsPoint(float x, float y, float[] r) {
  return (    x >= r[0] && x <= r[2]
    && y >= r[1] && y <= r[3]);
}


/**
 	 * Displays a line of text to the screen, usually in the draw loop. Handy for debugging.
 	 * typical call: writeToScreen("When does the mind stop and the world begin?", 64, 1000, 24, true);
 	 *
 	 * @param msg     message to write
 	 * @param x       x coordinate
 	 * @param y       y coordinate
 	 * @param weight  font weight
 	 * @param isWhite if true, white text, otherwise, black text
 	 */
public void writeToScreen(String msg, int x, int y, int weight, boolean isWhite) {
  int fill1 = isWhite? 0 : 255;
  int fill2 = isWhite? 255 : 0;
  pushStyle();
  textSize(weight);
  float tw = textWidth(msg);
  int pad = 4;
  fill(fill1);
  rect(x - pad, y - pad - weight, x + tw + pad, y + weight/2 + pad);
  fill(fill2);
  text(msg, x, y);
  popStyle();
}


/**
 	 * The built-in mousePressed handler for Processing, used to begin drawing.
 	 */
public void mousePressed() {
  brushRotationCenter = null;
  if (brushReorderMode) return;
  brushDragGesture = dragBrushMode;
  if (brushDragGesture) {
    BrushHit hit = findHoverHit();
    draggedBrush = hit == null ? null : hit.brush;
    brushDragX = mouseX;
    brushDragY = mouseY;
    return;
  }
  if (isEditable()) {
    initAllPoints();
    lastDrawTasteMs = -100000;
    lastDrawTastePoint = null;
  }
  // expand here to call a handler for mousePressed when editing is not on (mode == PLAY_ONLY)
}

public void mouseDragged() {
  // handle dragged brushes or return
  if (draggedBrush == null) return;
  // rotate brush and return
  if (brushRotationCenter != null) {
    rotateHeldBrushWithMouse();
    return;
  }
  // handle dragging if mouse was displaced, otherwise return
  int dx = mouseX - brushDragX;
  int dy = mouseY - brushDragY;
  if (dx == 0 && dy == 0) return;
  AudioBrush brush = brushForDragEdit();
  if (brush == null) return;
  brush.translate(dx, dy);
  // update drag coordinates
  brushDragX = mouseX;
  brushDragY = mouseY;
}

public void mouseReleased() {
  brushRotationCenter = null;
  duplicateOnBrushDrag = false;
  if (brushReorderMode) return;
  if (dragBrushMode || brushDragGesture) {
    draggedBrush = null;
    if (allPoints != null) allPoints.clear();
    return;
  }
  if (allPoints != null && allPoints.size() > 2) {
    initCurveMakerAndAddBrush();    // create a new brush
    allPoints.clear();
    // possible preview action, play on draw
  } else {	// handle the event as a click in mouseClicked()
    if (allPoints != null) allPoints.clear();
  }
}

public void mouseClicked() {
  // pick a brush and skip out if we're in brush reorder mode
  if (brushReorderMode) {
    pickBrushForReorder();
    return;
  }
  // drag a brush and skip out if we are in brush dragging mode
  if (dragBrushMode || brushDragGesture) return;
  int x = this.clipToWidth(mouseX);
  int y = this.clipToHeight(mouseY);
  BrushHit hit = findHoverHit();
  if (hit != null) {
    openBrushEditor(hit.brush);      // flag the hit brush as the activeBrush
    PAControlCurve gainCurve = isAddDynamics ? dynamics : null;
    if (hit.brush instanceof SamplerBrush) {
      SamplerBrush sb = (SamplerBrush) hit.brush;
      scheduleSamplerBrushClick(sb, x, y, gainCurve);
    } else if (hit.brush instanceof GranularBrush) {
      GranularBrush gb = (GranularBrush) hit.brush;
      scheduleGranularBrushClick(gb, x, y, gainCurve);
    }
    return;
  }
  if (isDebugging) println(" in mouseClicked, calling handleClickOutsideBrush, drawing mode is "+ drawingMode.toString());
  handleClickOutsideBrush(x, y);
}


/**
 * built-in keyPressed handler, forwards events to parseKey.
 */
@Override
  public void keyPressed() {
  if (key == CODED && keyCode == SHIFT) {
    shiftIsDown = true;
    // if (isDebugging) println("-->> shiftIsDown " + shiftIsDown);
    return;
  }
  if (key != CODED) {
    parseKey(key, keyCode);
  } else {
    if (keyCode == UP) {
      adjustAudioGain(shiftIsDown ? 3.0f : 1.0f);
      println("---- audio gain is "+ nf(audioOut.getGain(), 0, 2) +"dB");
    } else if (keyCode == DOWN) {
      adjustAudioGain(shiftIsDown ? -3.0f : -1.0f);
      println("---- audio gain is "+ nf(audioOut.getGain(), 0, 2) +"dB");
    } else if (keyCode == RIGHT) {
      adjustInstrumentGain(3.0f);
      float newGain = (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) ?
        pool.getGainDb() : gDir.getInstrument().getGlobalGainDb();
      println("---- configuration gain is "+ nf(newGain, 0, 2) +"dB");
    } else if (keyCode == LEFT) {
      adjustInstrumentGain(-3.0f);
      float newGain = (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) ?
        pool.getGainDb() : gDir.getInstrument().getGlobalGainDb();
      println("---- configuration gain is "+ nf(newGain, 0, 2) +"dB");
    }
  }
}

@Override
  public void keyReleased() {
  if (key == CODED && keyCode == SHIFT) {
    shiftIsDown = false;
    // if (isDebugging) println("-->> shiftIsDown " + shiftIsDown);
  }
}

/**
 	 * Handles key press events passed on by the built-in keyPressed method.
 	 * By moving key event handling outside the built-in keyPressed method,
 	 * we make it possible to post key commands without an actual key event.
 	 * Methods and interfaces and even other threads can call parseKey().
 	 * This opens up many possibilities and a some risks, too.
 	 *
 	 * @param key        {@code char} for key that was pressed
 	 * @param keyCode    numeric code for key that was pressed
 	 */
public void parseKey(char key, int keyCode) { // TODO create auto-adjust Sampler note duration toggle
  // handle modal key commands in brush drag mode and return
  if (handleHeldBrushEdit(key)) return;
  // ignore certain key commands in drag brush or reorder mode
  if ((dragBrushMode || brushReorderMode) && (key == 'x' || key == 'X' || key == '≈')) return;
  // handle keys reserved for preset triggering
  if ("0123456789".contains("" + key)) {
    numericKey(key);
  }
  switch(key) {
  case TAB: // toggle selection of the hovered brush
    if (hoverBrush == null) {
      deselectActiveBrush();
      break;
    }
    if (hoverBrush == activeBrush) {
      deselectActiveBrush();
    } else if (isEditable()) {
      openBrushEditor(hoverBrush);
    }
    break;
  case ' ': // (spacebar) trigger a brush if we're hovering over a brush, otherwise trigger a point event
    if (doMagicClick) {
      BrushHit hit = getBrushInRect(clipToWidth(mouseX), clipToHeight(mouseY), genWidth, genHeight/4);
      if (hit != null) {
        hoverBrush = hit.brush;
        hoverIndex = hit.index;
        setActiveBrush(hoverBrush);
      }
    }
    if (hoverBrush != null) {
      PAControlCurve gainCurve = isAddDynamics ? dynamics : null;
      if (hoverBrush instanceof SamplerBrush) {
        SamplerBrush sb = (SamplerBrush) hoverBrush;
        scheduleSamplerBrushClick(sb, clipToWidth(mouseX), clipToHeight(mouseY), gainCurve);
      } else if (hoverBrush instanceof GranularBrush) {
        GranularBrush gb = (GranularBrush) hoverBrush;
        scheduleGranularBrushClick(gb, clipToWidth(mouseX), clipToHeight(mouseY), gainCurve);
      }
    } else {
      handleClickOutsideBrush(clipToWidth(mouseX), clipToHeight(mouseY));
    }
    break;
  case 'a': // toggle animation, turns off window traversal when true
    toggleAnimation();
    break;
  case 'A': // change animation shift and automatic window traversal hop size
    // animation is synchronized with the audio when we trigger an audio event once every frame
    // we can calculate with the actual rate, frameRate, or our requested rate, videoFrameRate
    changeAnimationShift();
    break;
  case 'c':
  case 'C': // print the current configuration status to the console
    printGConfigStatus();
    if (activeBrush != null) {
      println("-- "+ activeBrush.curve().curveInfo());
    }
    break;
  case 't': // switch between Granular, Sampler, and Play Only modes
    switchDrawingMode();
    break;
  case 'z': // change the drawing mode of the hover brush
    AudioBrush changed = null;
    if (hoverBrush != null) {
      changed = toggleHoveredBrushType();
      syncDrawingModeToBrush(changed);
    } else if (activeBrush != null) {
      changed = toggleActiveBrushType();
      syncDrawingModeToBrush(changed);
    } else {
      // no action
    }
    break;
  case 'd': // toggle doPlayOnNewBrush: if true, audio plays when a new brush is created
    togglePlayOnNewBrush();
    break;
  case 'D': // toggle doPlayOnDraw: if true, drawing triggers audio while you drag the mouse
    togglePlayWhileDrawing();
    break;
  case 'p': // jitter the pitch of granular gestures and point events
    togglePitchedGrains();
    break;
  case 'P': // toggle useLinearPointTraversal (granular click event behavior)
    useLinearPointTraversal = !useLinearPointTraversal;
    println("-- useLinearPointTraversal = "+ useLinearPointTraversal);
    break;
  case 'k': // apply the hue and saturation in the colors array to mapImage (not to baseImage)
    applyColorMapToDisplay(false);
    break;
  case 'K': // apply hue and saturation in colors to baseImage and mapImage
    applyColorMapToDisplay(true);
    break;
  case 'b': // toggle isLoadToBoth, linking image or audio updates when true, separating them when false
    toggleLoadToBoth();
    break;
  case 'B': // toggle blending for mapper-sized audio loads and all-channel image loads; audio blending is bypassed when useWindowedBuffer is true
    toggleBlending();
    break;
  case 'f':
  case 'F': // open a folder with JSON brush data and load all files
    chooseGestureLibraryFolder();
    break;
  case 'j': // save the active brush curve and config to JSON files
    isSaveSession = false;
    this.saveGestureJSON(isSaveSession);
    break;
  case 'J': // save all brushes curve and config to JSON Session file
    isSaveSession = true;
    this.saveGestureJSON(isSaveSession);
    break;
  case 'o': // open an audio file, image file, or JSON file
    chooseFile();
    break;
  case 'w': // write the map image to the audio buffer
    println("-- Writing transcoded mapImage to audio buffer");
    renderMapImageToAudio(PixelAudioMapper.ChannelNames.L);
    updateAudioChain(audioSignal);
    break;
  case 'W': // write the audio buffer to the display image
    writeAudioToImage(audioSignal, mapper, mapImage, PixelAudioMapper.ChannelNames.L);
    commitMapImageToBaseImage();
    if (applyColorMapOnLoad) applyColorMapToDisplay(true);
    break;
  case 's': // save image buffer to a PNG file
    saveToImage();
    break;
  case 'S': // save audio buffer to a .wav file
    saveToAudio();
    break;
  case 'm': // toggle Magic click; customize getBrushInRect() to control which brush a region triggers
    toggleMagicClick();
    break;
  case 'n': // set noise reduction policy for Sampler instrument audio mix
    pool.cycleMixProfile();
    println("-- mix profile is "+ pool.getMixProfile().name());
    break;
  case 'R': // restore defaults in the current edit panel (edit modes only)
    resetConfigToDefaults();
    break;
  case 'r': // reset path and timing on the hovered brush, falling back to the active brush
    resetBrushPathAndTiming(hoverBrush != null ? hoverBrush : activeBrush);
    break;
  case 'q': // automatically set an active GRANULAR brush to have an optimized number of samples
    if (activeBrush instanceof SamplerBrush) {
      println("-- please choose a Granular Brush to adjust resampling and duration values.");
      return;
    }
    optimizeActiveGranularBrush();
    println("-- optimized grain count is "+ this.optGrainCount);
    break;
  case 'u': // toggle granular sample optimization: same as the 'q' command, applied on brushstroke creation
    toggleAutoOptimize();
    break;
  case 'E': // toggle calculating envelope duration from brush points or setting it to envDurationMs
    gConfig.fitEnvelopeToBrush = !gConfig.fitEnvelopeToBrush;
    if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
      envFitToBrushCheck.setSelected(gConfig.fitEnvelopeToBrush);
    }
    println("-- Fit to brush is " + gConfig.fitEnvelopeToBrush);
    break;
  case 'g': // toggle use of dynamics in gainCurve with gesture
    toggleAddDynamics();
    break;
    // LOOPING
  case 'G': // create a beatBrush
    if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
      GranularBrush gBeatBrush = generateGranularBeatBrush(256, 117);
      this.granularBrushes.add(gBeatBrush);
      setActiveBrush(gBeatBrush);
    } else if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
      SamplerBrush sBeatBrush = generateSamplerBeatBrush(256, 117);
      this.samplerBrushes.add(sBeatBrush);
      setActiveBrush(sBeatBrush);
    } // for PLAY_ONLY, do nothing
    break;
  case 'l': // loop hovered brush 4 times, or active brush if there's no hovered brush
    int loops = 4;
    if (hoverBrush instanceof GranularBrush) {
      GranularBrush gb = (GranularBrush) hoverBrush;
      loopGranularBrush(gb, loops, 150);
      println("-- started granular loop x4");
    } else if (hoverBrush instanceof SamplerBrush) {
      SamplerBrush sb = (SamplerBrush) hoverBrush;
      loopSamplerBrush(sb, loops, 150);
      println("-- started sampler loop x4");
    } else if (activeBrush instanceof GranularBrush) {
      GranularBrush gb = (GranularBrush) activeBrush;
      loopGranularBrush(gb, loops, 150);
      println("-- started granular loop x4");
    } else if (activeBrush instanceof SamplerBrush) {
      SamplerBrush sb = (SamplerBrush) activeBrush;
      loopSamplerBrush(sb, loops, 150);
      println("-- started sampler loop x4");
    }
    break;
  case 'L': // run an infinite loop on hovered brush, or active brush if there's no hovered brush
    if (hoverBrush instanceof GranularBrush) {
      GranularBrush gb = (GranularBrush) hoverBrush;
      loopGranularBrush(gb, -1, 150);
      println("-- started infinite granular loop");
    } else if (hoverBrush instanceof SamplerBrush) {
      SamplerBrush sb = (SamplerBrush) hoverBrush;
      loopSamplerBrush(sb, -1, 150);
      println("-- started infinite sampler loop");
    } else if (activeBrush instanceof GranularBrush) {
      GranularBrush gb = (GranularBrush) activeBrush;
      loopGranularBrush(gb, -1, 150);
      println("-- started infinite granular loop");
    } else if (activeBrush instanceof SamplerBrush) {
      SamplerBrush sb = (SamplerBrush) activeBrush;
      loopSamplerBrush(sb, -1, 150);
      println("-- started infinite sampler loop");
    }
    break;
  case ';': // stop loop for hovered brush, or active brush if there's no hovered brush
    if (hoverBrush != null) {
      stopLoopsForBrush(hoverBrush);
      println("-- stopped loops for hover brush");
    } else if (activeBrush != null) {
      stopLoopsForBrush(activeBrush);
      println("-- stopped loops for active brush");
    }
    break;
  case ':': // stop all loops
    stopAllLoops();
    println("-- stopped all loops");
    break;
  case 'Y': // toggle transform animation test
    isBrushTransformTest = !isBrushTransformTest;
    if (!isBrushTransformTest) restoreAnimatedBrush();
    println(isBrushTransformTest ? "-- brush transform test ON" : "-- brush transform test OFF");
    break;
  case 'y': // toggle brush drag mode. Press and drag a brush to move it. Option-press and drag to duplicate.
    toggleDragBrushMode();
    break;
  case 'O': // pick brushes in playback order, press 'O' again to commit
    toggleBrushReorderMode();
    break;
  case 'x': // delete current hovered brush or the oldest brush, if none hovered
    if (hoverBrush != null) {
      removeHoverBrush();
    } else {
      removeOldestBrush();
    }
    break;
  case 'X': // delete the most recent brush shape
    removeNewestBrush();
    break;
  case '.': // turn random raindrops audio events on or off
    toggleRain();
    break;
  case '≈': // option-x on MacOS keyboard, clear all brushes
    granularBrushes.clear();
    samplerBrushes.clear();
    break;
  case '`': // fade out all instruments and cancel all loops
    stopAllAudio();
    break;
  case '&': // clear events in granular and sample synths
    clearSynthEvents();
    break;
    // *** WindowedBuffer support *** //
  case ']': // move forward one half window
    moveAudioWindow(windowSizeOrMapSize() / 2);
    break;
  case '[': // move backward one half window
    moveAudioWindow(-windowSizeOrMapSize() / 2);
    break;
  case '}': // move forward one full window
    moveAudioWindow(windowSizeOrMapSize());
    break;
  case '{': // move backward one full window
    moveAudioWindow(-windowSizeOrMapSize());
    break;
  case '\\': // rewind the WindowedBuffer
    resetAudioWindow();
    break;
  case '|': // toggle automatic WindowedBuffer traversal
    if (windowBuff == null) {
      println("-- No audio window installed. Set useWindowedBuffer before running.");
      break;
    }
    isWindowing = !isWindowing;
    if (isWindowing) {
      isAnimating = false;
    }
    println(isWindowing
      ? "-- WindowBuffer traversal is ON; animation is OFF"
      : "-- WindowBuffer traversal is OFF");
    break;
  case '=': // send UDP message to Max (simpleAudioIO.maxpat): reverb ON
    if (nd != null) nd.oscSendOnOff(1, true);
    break;
  case '-': // send UDP message to Max (simpleAudioIO.maxpat): reverb OFF
    if (nd != null) nd.oscSendOnOff(1, false);
    break;
  case '+': // send UDP message to Max (simpleAudioIO.maxpat): unused
    if (nd != null) nd.oscSendOnOff(2, true);
    break;
  case '_': // send UDP message to Max (simpleAudioIO.maxpat): unused
    if (nd != null) nd.oscSendOnOff(2, false);
    break;
  case 'v': // send UDP message to Max (simpleAudioIO.maxpat): small reverb settings
    if (nd != null) {
      nd.oscSendSetnum(1, 0.125f);
      nd.oscSendSetnum(2, 2048.0f);
      nd.oscSendSetnum(3, 0.125f);
      nd.oscSendSetnum(4, 2560.0f);
    }
    break;
  case 'V': // send UDP message to Max (simpleAudioIO.maxpat): big reverb settings
    if (nd != null) {
      nd.oscSendSetnum(1, 0.3f);
      nd.oscSendSetnum(2, 4096.0f);
      nd.oscSendSetnum(3, 0.3f);
      nd.oscSendSetnum(4, 5120.0f);
    }
    break;
  case '*': // toggle automatic coloring when loaded audio or a window refresh updates the display
    toggleColorMapOnLoad();
    break;
  case 'h': // show help message
    showHelp();
    break;
  case 'H': // cycle to the next PixelMapGen
    selectGenerator((genSelector + 1) % patternNames.length);
    break;
  default:
    break;
  }
}

/**
 	 * to generate help output, run RegEx search/replace on parseKey case lines with:
 	 * // case ('.'): // (.+)
 	 * // println(" * Press $1 to $2.");
 	 */
public void showHelp() {
  println(" * ----- Performance Panel -----");
  println(" * Drawing: Play new brush (d), Play while drawing (D), Optimize granular brush (u).");
  println(" * Playback: Apply dynamics (g), Jitter grain pitch (p), Click in rectangle (m), Play raindrops (.).");
  println(" * Interaction: Drag brushes (y), Reorder brushes (O), Animate pixels (a).");
  println(" * File handling: Load to audio and image (b), Blend new files (B),");
  println(" *   Color path on load (*), Replace brushes on load when opening a session or brush library.");
  println(" * Brush Defaults (R) deselects the active brush and restores the current edit panel's defaults.");
  println(" *   It has no effect in Play Only.");
  println(" * Play Brushes plays both brush types in timestamp order and rewrites their timestamps using the playback gap.");
  println(" *   Drag the gap value up or down in 1 ms steps. Hold Shift when starting the drag for 10 ms steps.");
  println(" *   Positive values leave a gap, zero plays back-to-back, and negative values overlap without reversing start order.");
  println(" * Stop Audio (`) stops rain and loops, clears pending playback, and releases active voices.");
  println(" * The mapper menu in Brush Settings switches PixelMapGens. Press 'H' to cycle through the same list.");

  println(" * ----- Audio Gain -----");
  println(" * Press UP ARROW to increase audio output volume by 1.0 or 3.0 dB (+shift).");
  println(" * Press DOWN ARROW to decrease audio output volume by 1.0 or 3.0 dB (+shift).");
  println(" * Press RIGHT ARROW to increase current instrument gain by 3.0 dB.");
  println(" * Press LEFT ARROW to decrease current instrument gain by 3.0 dB.");

  println(" * ----- Presets and Cues -----");
  println(" * Press 1 through 4 to toggle the example presets, or 0 to clear them. Keys 5 through 9 are reserved.");
  println(" * Enabling preset 4 plays both brush types using the current playback gap.");

  println(" * ----- Drawing, Audio Settings, Playback -----");
  println(" * Press TAB to deselect the hovered active brush, or select a hovered brush in an editable mode.");
  println(" * Press ' ' to (spacebar) trigger a brush if we're hovering over a brush, otherwise trigger a point event.");
  println(" * Press 'm' to toggle searching the cursor's rectangle for a brush when pressing Space.");
  println(" * Press 'a' to toggle animation, turns off window traversal when true.");
  println(" * Press 'A' to change animation shift and automatic window traversal hop size.");
  println(" * Press 't' to switch between Granular, Sampler, and Play Only modes.");
  println(" * Press 'z' to switch the hovered brush between Granular and Sampler, or use the active brush if none is hovered.");
  println(" * Press 'q' to automatically set an active GRANULAR brush to have an optimized number of samples.");
  println(" * Press 'u' to toggle granular sample optimization: same as the 'q' command, applied on brushstroke creation.");
  println(" * Press 'd' to toggle doPlayOnNewBrush: if true, audio plays when a new brush is created.");
  println(" * Press 'D' to toggle doPlayOnDraw: if true, drawing triggers audio while you drag the mouse.");
  println(" * Press 'p' to jitter the pitch of granular gestures and point events.");
  println(" * Press 'P' to toggle useLinearPointTraversal (granular click event behavior).");
  println(" * Press 'H' to cycle to the next PixelMapGen.");
  println(" * Press 'k' to apply the hue and saturation in the colors array to mapImage (not to baseImage).");
  println(" * Press 'K' to apply hue and saturation in colors to baseImage and mapImage.");
  println(" * Press '*' to toggle automatic coloring when loaded audio or a window refresh updates the display.");
  println(" * Press 'r' to reset path and timing on the hovered brush, or the active brush if none is hovered.");
  println(" *   In edit mode a hovered brush becomes active. Sampler resets restore the default envelope and Fit to Brush.");
  println(" * Press 'c' or 'C' to print the current configuration status to the console.");

  println(" * ----- File IO and Mapping -----");
  println(" * Press 'f' or 'F' to open a folder with JSON brush data and load all files.");
  println(" * Press 'j' to save the active brush curve and config to JSON files.");
  println(" * Press 'J' to save all brushes curve and config to JSON Session file.");
  println(" * Press 'o' to open an audio file, image file, or JSON file.");
  println(" * Press 'b' to toggle linked audio and image updates on file load and window movement.");
  println(" * Press 'B' to toggle blending for mapper-sized audio loads and all-channel image loads; "
    + "\n *   audio blending is bypassed when useWindowedBuffer is true.");
  println(" * Press 'w' to write the display image to the audio buffer.");
  println(" * Press 'W' to write the audio buffer to the display image.");
  println(" * Press 's' to save the image buffer to a PNG file.");
  println(" * Press 'S' to save the audio buffer to a WAV file.");

  println(" * ----- Audio Mix Dynamics -----");
  println(" * Press 'n' to set noise reduction policy for Sampler instrument audio mix.");
  println(" * Press 'E' to toggle calculating envelope duration from brush points or setting it to envDurationMs.");
  println(" * Press 'g' to toggle use of dynamics in gainCurve with gesture .");

  println(" * ----- Special FX -----");
  println(" * Press 'l' to loop the hovered brush 4 times, or active brush if there's no hovered brush.");
  println(" * Press 'L' to run an infinite loop on the hovered brush, or active brush if there's no hovered brush.");
  println(" * Press ';' to stop loop for the hovered brush, or active brush if there's no hovered brush.");
  println(" * Press ':' to stop all loops.");
  println(" * Press 'Y' to toggle the brush transform demo. Stopping it or switching brushes restores the previous brush's resting geometry.");
  println(" * Press 'y' to toggle brush drag mode. Press and drag a brush to move it. Option-press and drag to duplicate.");
  println(" *   In brush drag mode, hold Option/Alt when pressing a brush to drag a copy.");
  println(" *   While holding a brush, press 'r' to switch between moving and rotating with the mouse.");
  println(" *   Press 'v' to flip left/right, 'h' to flip top/bottom, or 'b' to reverse the held brush.");
  println(" * Press 'O' to pick brushes in playback order. Press 'O' again to commit.");
  println(" *   Committing uses the configured playback gap by default and keeps starts at least 1 ms apart.");
  println(" * Press 'G' to create a beatBrush.");
  println(" * Press '.' to turn random raindrops audio events on or off.");
  println(" * Press '&' to clear synth events, release voices, and cancel all loops.");

  if (useWindowedBuffer) {
    println(" * ----- Windowed Buffer -----");
    println(" * These commands require an installed audio window.");
    println(" * Press '[' or ']' to move backward or forward one half window.");
    println(" * Press '{' or '}' to move backward or forward one full window.");
    println(" * Press '\\' to rewind the WindowedBuffer.");
    println(" * Press '|' to toggle automatic window traversal. Starting traversal turns off image animation.");
  }

  println(" * ----- Brush Deletion -----");
  println(" * Deletion keys are disabled in brush drag and reorder modes.");
  println(" * Press 'x' to delete the current hovered brush or the oldest brush, if none hovered.");
  println(" * Press 'X' to delete the most recent brush shape.");
  println(" * Press '≈' to option-x on MacOS keyboard, clear all brushes.");

  println(" * ----- Network -----");
  println(" * Press '=' to send UDP message to Max (simpleAudioIO.maxpat): reverb ON.");
  println(" * Press '-' to send UDP message to Max (simpleAudioIO.maxpat): reverb OFF.");
  println(" * Press '+' to send UDP message to Max (simpleAudioIO.maxpat): unused.");
  println(" * Press '_' to send UDP message to Max (simpleAudioIO.maxpat): unused.");
  println(" * Press 'v' to send UDP message to Max (simpleAudioIO.maxpat): small reverb settings.");
  println(" * Press 'V' to send UDP message to Max (simpleAudioIO.maxpat): big reverb settings.");

  println(" * ----- Help -----");
  println(" * Press 'h' to show help message.");
}




/**
 	 * Apply color map hue and saturation to mapImage or baseImage.
 	 */
public void applyColorMapToDisplay(boolean updateBaseImage) {
  if (updateBaseImage) {
    baseImage.loadPixels();
    applyColor(colors, baseImage.pixels, mapper.getImageToSignalLUT());
    baseImage.updatePixels();
    refreshMapImageFromBase();
  } else {
    refreshMapImageFromBase();
    mapImage.loadPixels();
    applyColorShifted(colors, mapImage.pixels, mapper.getImageToSignalLUT(), totalShift);
    mapImage.updatePixels();
  }
}

/**
 	 * Sets GUI to edit a brush.
 	 * @param brush    the AudioBrush to accept for editing
 	 */
public void openBrushEditor(AudioBrush brush) {
  setActiveBrush(brush);
  syncDrawingModeToBrush(activeBrush);
}

/**
 	 * Sets audioOut.gain.
 	 * @param g    new value for audioOut, in decibels
 	 */
public void setAudioGain(float g) {
  audioOut.setGain(g);
  outputGain = audioOut.getGain();
}

/**
 	 * Adjusts audioOut.gain.
 	 * @param g   value to add to audioOut.gain, in decibels
 	 */
public void adjustAudioGain(float g) {
  float ag = audioOut.getGain();
  ag += g;
  if (ag > 12.0f || ag < -64.0f) return;
  audioOut.setGain(ag);
  outputGain = audioOut.getGain();
}

/**
 	 * Adjusts current instrument gain in dB.
 	 * @param g   gain increment or decrement, in decibels
 	 */
public void adjustInstrumentGain(float g) {
  if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
    adjustSamplerGain(g);
  } else if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
    adjustGranGain(g);
  } else {
    return;
  }
}

/**
 	 * Adjusts Sampler instrument {@code pool} gain in dB.
 	 * @param g   gain increment or decrement, in decibels
 	 */
public void adjustSamplerGain(float g) {
  float pg = pool.getGainDb();
  pg += g;
  if (pg > 12.0f || pg < -64.0f) return;
  pool.setGainDb(pg);
  gainSlider.setValue(pg);
}

/**
 	 * Adjusts Granular instrument gain in dB.
 	 * @param g   gain increment or decrement, in decibels
 	 */
public void adjustGranGain(float g) {
  float gg = gDir.getInstrument().getGlobalGainDb();
  gg += g;
  if (gg > 12.0f || gg < -64.0f) return;
  gDir.getInstrument().setGlobalGainDb(gg);
  gainSlider.setValue(gg);
}


/**
 	 * Sets the drawing mode to one of {DRAW_EDIT_GRANULAR, DRAW_EDIT_SAMPLER, PLAY_ONLY}.
 	 * @param newMode
 	 */
void setMode(DrawingMode newMode) {
  if (newMode == drawingMode) return;
  drawingMode = newMode;
  // Clear hover because the hover rules changed
  hoverBrush = null;
  hoverIndex = -1;
  // Choose what should be "active" in the new mode
  AudioBrush nextActive = null;
  switch (drawingMode) {
  case DRAW_EDIT_GRANULAR:
    nextActive = activeGranularBrush;
    break;
  case DRAW_EDIT_SAMPLER:
    nextActive = activeSamplerBrush;
    break;
  case PLAY_ONLY:
    nextActive = (activeBrush != null) ? activeBrush
      : (activeGranularBrush != null ? activeGranularBrush : activeSamplerBrush);
    break;
  default:
    {
    }
  }
  if (nextActive != null) {
    // Keep indices consistent: use stored index for the corresponding type
    int idx = (nextActive instanceof GranularBrush) ? activeGranularIndex : activeSamplerIndex;
    setActiveBrush(nextActive, idx);     // this also syncs GUI
  } else {
    // No selection for this mode
    activeBrush = null;
    resetConfigForMode();    // reset the GUI control palette
  }
  setControlsEnabled();        // enable or disable controls, depending on the drawing mode
}

/**
 	 * optimize grainCount for the activeBrush, most useful for granular brushes
 	 */
public void optimizeActiveBrush() {
  printGOptHints(hopScale);
  if (activeBrush != null) {
    activeBrush.cfg().resampleCount = optGrainCount;
    syncGuiFromConfig();
  }
}

/**
 	 * Reset tool config to defaults (copy, so default config never mutates).
 	 */
void resetConfigForMode() {
  if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
    gConfig = defaultGranConfig.copy();
  } else if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
    gConfig = defaultSampConfig.copy();
  } else {
    // PLAY_ONLY: choose what you want the GUI to show
    // Option: keep last gConfig; or keep a neutral preset:
    // gConfig = defaultGranularConfig.copy();
  }
  syncGuiFromConfig();    // enable or disable controls, depending on the drawing mode
}

public synchronized void fadeOutGranularNow() {
  if (gDir != null) gDir.cancelAndReleaseAll();
}

public synchronized void stopGranularNow() {
  if (gDir != null) gDir.cancelAndStopAll();
}

public synchronized void suspendScheduledEvents() {
  synchronized (pointTimeLocsLock) {
    for (TimedLocation tl : this.pointTimeLocs) {
      tl.setStale(true);
    }
  }
  synchronized (samplerBrushEventsLock) {
    samplerBrushEvents.clear();
  }
  synchronized (grainTimeLocsLock) {
    for (TimedLocation tl : this.grainTimeLocs) {
      tl.setStale(true);
    }
    grainTimeLocs.removeIf(TimedLocation::isStale);		// necessary on fade-out
  }
}


/**
 	 * Generates a {@code SamplerBrush} in code.
 	 * @param count         number of points to draw
 	 * @param intervalMs    interval between points (milliseconds)
 	 * @return a SamplerBrush with requested characteristics
 	 */
public SamplerBrush generateSamplerBeatBrush(int count, int intervalMs) {
  ArrayList<Integer> times = new ArrayList<>();
  ArrayList<PVector> points = new ArrayList<>();
  int xCtr = width/2;
  int yCtr = height/2;
  int rad = height/2 - 32;
  float theta = PI/64.0f;
  float dec = (rad * 0.5f)/count;
  PVector p0 = new PVector(xCtr, yCtr + rad);
  points.add(p0);
  times.add(0);
  for (int i = 1; i < count; i++) {
    times.add(i * intervalMs);
    PVector nextPoint = PACurveUtility.rotateCoordAroundPoint(xCtr, yCtr + rad, xCtr, yCtr, theta * i);
    points.add(nextPoint);
    rad -= dec;
  }
  PACurveMaker curve = PACurveMaker.buildCurveMaker(points, times, millis());
  GestureGranularConfig.Builder cfg = new GestureGranularConfig.Builder().gainDb(-12.0f);
  cfg.pathMode = GestureGranularConfig.PathMode.ALL_POINTS;
  cfg.rdpEpsilon = 8.0f;
  cfg.curveSteps = 8;
  ADSRParams env = new ADSRParams(1.0f, 0.025f, 0.02f, 0.025f, 0.05f);
  cfg.env = env;
  SamplerBrush beatBrush = new SamplerBrush(curve, cfg);
  return beatBrush;
}

/**
 	 * Generates a {@code GranularBrush} in code.
 	 * @param count         number of points to draw
 	 * @param intervalMs    interval between points (milliseconds)
 	 * @return a GranularBrush with requested characteristics
 	 */
public GranularBrush generateGranularBeatBrush(int count, int intervalMs) {
  ArrayList<Integer> times = new ArrayList<>();
  ArrayList<PVector> points = new ArrayList<>();
  int xCtr = width/2;
  int yCtr = height/2;
  int rad = height/2 - 32;
  float theta = PI/64.0f;
  float dec = (rad * 0.5f)/count;
  PVector p0 = new PVector(xCtr, yCtr + rad);
  points.add(p0);
  times.add(0);
  for (int i = 1; i < count; i++) {
    times.add(i * intervalMs);
    PVector nextPoint = PACurveUtility.rotateCoordAroundPoint(xCtr, yCtr + rad, xCtr, yCtr, theta * i);
    points.add(nextPoint);
    rad -= dec;
  }
  PACurveMaker curve = PACurveMaker.buildCurveMaker(points, times, millis());
  GestureGranularConfig.Builder cfg = new GestureGranularConfig.Builder().gainDb(-3.0f);
  cfg.hopLengthSamples = 512;
  cfg.grainLengthSamples = 2048;
  cfg.burstGrains = 4;
  cfg.pathMode = GestureGranularConfig.PathMode.ALL_POINTS;
  cfg.rdpEpsilon = 8.0f;
  cfg.curveSteps = 8;
  // we can use the default envelope,
  // granularEnv: ADSRParams(1.0f, 0.005f, 0.02f, 0.9f, 0.025f);
  cfg.env = granularEnv;
  // or not
  // ADSRParams env = new ADSRParams(1.0f, 0.025f, 0.25f, 1.0f, 0.25f);
  // cfg.env = env;
  GranularBrush beatBrush = new GranularBrush(curve, cfg);
  return beatBrush;
}

/**
 	 * Triggers a sample at a random location.
 	 */
public void raindrops() {
  int signalPos = (int) random(samplelen, mapSize - samplelen - 1);
  int[] coords = mapper.lookupImageCoordShifted(signalPos, totalShift);
  this.runRaindropPointEvent(coords[0], coords[1]);
}

/**
 	 * Plays a sample and animates a point
 	 * @param x    x-coordinate of event
 	 * @param y    y-coordinate of event
 	 */
void runRaindropPointEvent(int x, int y) {
  if (random(1.0f) > 0.5f) {
    ensureGranularReady();
    runGranularPointEvent(x, y);
    return;
  }
  ensureSamplerReady();
  int signalPos = getSamplePos(x, y);
  float panning = map(x, 0, width, -0.875f, 0.875f);
  int len = calcSampleLen(noteDuration, 1.0f, 0.0625f);
  // playSample(int samplePos, int samplelen, float amplitude, ADSRParams env, float pitch, float pan)
  // TODO vary gain and pitch, combine with granular jitter point events (eerie)
  float pitchRatio = AudioUtility.semitonesToRatio(-9.0f);
  samplelen = playSample(signalPos, len, samplerPointGain, envPreset("Pluck"), pitchRatio, panning);
  int durationMS = (int)(samplelen / sampleRate * 1000);
  pointTimeLocsAddPoint(new TimedLocation(x, y, durationMS + millis() + 50));
  // if (isVerbose) println("----- sampler point event, signalPos = "+ signalPos);
}

public void selectGenerator(int selector) {
  if (selector < 0 || selector >= patternNames.length) {
    throw new IllegalArgumentException("Unknown generator index: " + selector);
  }
  fileActions.add(() -> {
    if (selector == genSelector) return;
    PixelMapGen nextGen = createPattern(selector);
    if (nextGen.getWidth() != mapper.getWidth() || nextGen.getHeight() != mapper.getHeight()) {
      println("-- Generator must match the current map dimensions: " + patternNames[selector]);
      return;
    }
    mapper.setGenerator(nextGen);
    pixmapgen = nextGen;
    genSelector = selector;
    if (totalShift != 0) refreshMapImageFromBase();
    println("-- Selected PixelMapGen " + patternNames[selector]);
  }
  );
}

public PixelMapGen createPattern(int selector) {
  // Choose tile sizes that fill 1536 x 1024 at native resolution.
  int genW = genWidth;
  switch (selector) {
  case 0:
    return hilbRowOrtho(genW);
  case 1:
    return hilb4LetterWordStack3x2(genW/4);
  case 2:
    return hilbLoop3x2(genW);
  case 3:
    return hilbLoop6x4(genW/2);
  case 4:
    return hilbLoop12x8(genW/4);
  case 5:
    return zigzagLoop6x4(genW/2);
  case 6:
    return hilbZigzagLoop6x4(genW/2);
  case 7:
    return bouRowOriented(genW);
  case 8:
    return bouHorizontal(width, height);
  case 9:
    return bouVertical(height, width);
  case 10:
    return zigzag(width, height);
  default:
    return hilbLoop3x2(genW);
  }
}

MultiGen hilbRowOrtho(int edgeLength) {
  return HilbertGen.hilbertRowOrtho(3, 2, edgeLength, edgeLength);
}

MultiGen hilb4LetterWordStack3x2(int edgeLength) {
  return loadWordGen(edgeLength, edgeLength);
}

public MultiGen loadWordGen(int wordGenW, int wordGenH) {
  // list of PixelMapGens that create an image using mapper
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  // list of x,y coordinates for placing gens from genList
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int y = 0; y < 4; y++) {
    for (int x = 0; x < 4; x++) {
      genList.add(new HilbertGen(wordGenW, wordGenH));
      offsetList.add(new int[] {x * wordGenW, y * wordGenH});
    }
  }
  for (int y = 4; y < 8; y++) {
    for (int x = 0; x < 4; x++) {
      genList.add(new HilbertGen(wordGenW, wordGenH));
      offsetList.add(new int[] {x * wordGenW, y * wordGenH});
    }
  }
  for (int y = 0; y < 4; y++) {
    for (int x = 4; x < 8; x++) {
      genList.add(new HilbertGen(wordGenW, wordGenH));
      offsetList.add(new int[] {x * wordGenW, y * wordGenH});
    }
  }
  for (int y = 4; y < 8; y++) {
    for (int x = 4; x < 8; x++) {
      genList.add(new HilbertGen(wordGenW, wordGenH));
      offsetList.add(new int[] {x * wordGenW, y * wordGenH});
    }
  }
  for (int y = 0; y < 4; y++) {
    for (int x = 8; x < 12; x++) {
      genList.add(new HilbertGen(wordGenW, wordGenH));
      offsetList.add(new int[] {x * wordGenW, y * wordGenH});
    }
  }
  for (int y = 4; y < 8; y++) {
    for (int x = 8; x < 12; x++) {
      genList.add(new HilbertGen(wordGenW, wordGenH));
      offsetList.add(new int[] {x * wordGenW, y * wordGenH});
    }
  }
  return new MultiGen(width, height, offsetList, genList);
}

MultiGen hilbLoop3x2(int edgeLength) {
  return HilbertGen.hilbertLoop3x2(edgeLength, edgeLength);
}

MultiGen hilbLoop6x4(int edgeLength) {
  return HilbertGen.hilbertMultigenLoop(6, 4, edgeLength);
}

MultiGen hilbLoop12x8(int edgeLength) {
  return HilbertGen.hilbertMultigenLoop(12, 8, edgeLength);
}

MultiGen zigzagLoop6x4(int edgeLength) {
  return DiagonalZigzagGen.zigzagLoop6x4(edgeLength, edgeLength);
}

MultiGen hilbZigzagLoop6x4(int edgeLength) {
  return MultiGen.hilbertZigzagLoop6x4(edgeLength, edgeLength);
}

MultiGen bouRowOriented(int edgeLength) {
  return BoustropheGen.boustrophRowOriented(3, 2, edgeLength, edgeLength, PixelMapGen.nada);
}

PixelMapGen bouHorizontal(int w, int h) {
  return new BoustropheGen(w, h);                     // horizontal
}

PixelMapGen bouVertical(int w, int h) {
  return new BoustropheGen(w, h, PixelMapGen.r90);    // vertical
}

PixelMapGen zigzag(int w, int h) {
  return new DiagonalZigzagGen(width, height, PixelMapGen.nada);
}

public void mousePressed(processing.event.MouseEvent event) {
  mousePressed();
  duplicateOnBrushDrag = dragBrushMode && !brushReorderMode
    && draggedBrush != null && event.isAltDown();
}

AudioBrush brushForDragEdit() {
  if (duplicateOnBrushDrag) {
    duplicateOnBrushDrag = false;
    draggedBrush = duplicateBrushForDrag(draggedBrush);
  }
  return draggedBrush;
}

boolean handleHeldBrushEdit(char key) {
  if (!dragBrushMode || !mousePressed || draggedBrush == null) return false;
  switch (key) {
  case 'r': // rotate around bounding box center
    toggleHeldBrushRotation();
    return true;
  case 'v': // flip on vertical axis (flip x)
  case 'h': // flip on horizontal axis (flip y)
    PABezShape path = draggedBrush.curve().getCurveShape();
    if (path == null) return true;
    PVector center = path.getBoundsCenter();
    AudioBrush brush = brushForDragEdit();
    if (brush == null) return true;
    if (key == 'v') brush.mirrorAcrossVerticalAxis(center);
    else brush.mirrorAcrossHorizontalAxis(center);
    return true;
  case 'b': // "backwards"
    // Skip copying if there is no gesture to reverse.
    if (draggedBrush.curve().getDragTimes().length >= 2) {
      AudioBrush brushToReverse = brushForDragEdit();
      if (brushToReverse != null) brushToReverse.reverseGesture();
    }
    return true;
  default:
    return false;
  }
}

void toggleHeldBrushRotation() {
  if (brushRotationCenter != null) {
    brushRotationCenter = null;
    brushDragX = mouseX;
    brushDragY = mouseY;
    return;
  }
  PABezShape path = draggedBrush.curve().getCurveShape();
  if (path == null) return;
  PVector center = path.getBoundsCenter();
  float dx = mouseX - center.x;
  float dy = mouseY - center.y;
  if (dx * dx + dy * dy < 4f) {
    println("-- Move the pointer away from the brush center before rotating.");
    return;
  }
  brushRotationCenter = center.copy();
  brushRotationAngle = atan2(dy, dx);
}

void rotateHeldBrushWithMouse() {
  float dx = mouseX - brushRotationCenter.x;
  float dy = mouseY - brushRotationCenter.y;
  if (dx * dx + dy * dy < 4f) return;

  float angle = atan2(dy, dx);
  float turn = angle - brushRotationAngle;
  if (turn == 0f) return;
  AudioBrush brush = brushForDragEdit();
  if (brush == null) return;
  brush.rotate(brushRotationCenter, turn);
  brushRotationAngle = angle;
}

public void switchDrawingMode() {
  if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
    setMode(DrawingMode.DRAW_EDIT_SAMPLER);
    controlWindow.setTitle("Sampler Synth");
  } else if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
    setMode(DrawingMode.PLAY_ONLY);
    controlWindow.setTitle("Play Only: Both Synths");
  } else if (drawingMode == DrawingMode.PLAY_ONLY) {
    setMode(DrawingMode.DRAW_EDIT_GRANULAR);
    controlWindow.setTitle("Granular Synth");
  }
  println("---> mode is "+ drawingMode.toString());
}

public void toggleAnimation() {
  isAnimating = !isAnimating;
  if (isAnimating) {
    isWindowing = false;
  }
  println(isAnimating
    ? "-- animation is ON; window traversal is OFF"
    : "-- animation is OFF");
}

public void changeAnimationShift() {
  float rate = this.frameRate;
  shift = (shift == defaultShift)
    ? Math.round(audioOut.sampleRate() / rate)
    : defaultShift;
  windowHopSize = (int) shift;
  if (windowBuff != null) {
    windowBuff.setHopSize(windowHopSize);
  }
  println("-- shift = windowHopSize = "+ shift);
  println("   windowing is "+ isWindowing +", animating is "+ isAnimating);
}

public void toggleBlending() {
  isBlending = !isBlending;
  println(isBlending ? "New files blend with the audio or image buffer." : "New files replace the audio or image the buffer.");
}

public void toggleLoadToBoth() {
  isLoadToBoth = !isLoadToBoth;
  println(isLoadToBoth ? "-- load to both image and audio" : "-- load only to image or audio");
}

public void togglePlayOnNewBrush() {
  doPlayOnNewBrush = !doPlayOnNewBrush;
  println("-- play on new brush is "+ doPlayOnNewBrush);
}

public void togglePlayWhileDrawing() {
  doPlayWhileDrawing = !doPlayWhileDrawing;
  println("-- play while drawing is "+ doPlayWhileDrawing);
}

public void togglePitchedGrains() {
  String msg;
  usePitchedGrains = !usePitchedGrains;
  msg = (usePitchedGrains) ? " jitter granular pitch." : " steady granular pitch.";
  println("-- Play granular synth with "+ msg);
  println("-- usePitchedGrains = " + usePitchedGrains + ", pitchJitter = " + pitchJitter);
}

public void toggleMagicClick() {
  doMagicClick = !doMagicClick;
  println(doMagicClick ? "-- doMagicClick is true" : "-- doMagicClick is false");
}

public void toggleAutoOptimize() {
  isAutoOptimize = !isAutoOptimize;
  println("-- isAutoOptimize is "+ isAutoOptimize);
}

public void toggleAddDynamics() {
  isAddDynamics = !isAddDynamics;
  println("-- isAddDynamics = "+ isAddDynamics);
}

public void toggleDragBrushMode() {
  if (brushReorderMode) {
    println("-- Press O to finish brush reordering before dragging.");
    return;
  }
  dragBrushMode = !dragBrushMode;
  if (mousePressed) brushDragGesture = true;
  draggedBrush = null;
  brushRotationCenter = null;
  if (allPoints != null) allPoints.clear();
  println("-- brush drag mode = " + dragBrushMode);
}

public void toggleRain() {
  isRaining = !isRaining;
  println(isRaining ? "-- rain, rain" : "-- not a drop");
}

public void toggleColorMapOnLoad() {
  applyColorMapOnLoad = !applyColorMapOnLoad;
  println("-- applyColorMapOnLoad = "+ applyColorMapOnLoad);
}

public void deselectActiveBrush() {
  activeBrush = null;
  activeGranularBrush = null;
  activeGranularIndex = -1;
  activeSamplerBrush = null;
  activeSamplerIndex = -1;
  // Play Only retains the current settings, so detach them from the brush.
  if (!isEditable()) gConfig = gConfig.copy();
  resetConfigForMode();
}

public void stopAllAudio() {
  isRaining = false;
  stopAllLoops();
  suspendScheduledEvents();
  synchronized (brushPlaybackEvents) {
    brushPlaybackEvents.clear();
  }
  if (pool != null) pool.fadeOutAll();
  if (gDir != null) gDir.cancelAndReleaseAll();
  println("-- fade out all and cancel all loops");
}

public void optimizeActiveGranularBrush() {
  printGOptHints(hopScale);
  if (activeBrush != null) {
    activeBrush.cfg().resampleCount = optGrainCount;
    syncGuiFromConfig();
  }
}
