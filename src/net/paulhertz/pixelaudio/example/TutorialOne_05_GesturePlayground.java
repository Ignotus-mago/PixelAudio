package net.paulhertz.pixelaudio.example;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import java.util.concurrent.atomic.AtomicLong;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

import processing.core.PApplet;
import processing.core.PImage;
import processing.core.PVector;
import processing.event.KeyEvent;
import processing.event.MouseEvent;

// video export
import com.hamoid.VideoExport;

// Minim audio library
import ddf.minim.AudioOutput;
import ddf.minim.Minim;
import ddf.minim.MultiChannelBuffer;
import ddf.minim.AudioListener;

//GUI library for Processing
import g4p_controls.*;

// our red leaf lettuce of a library, so crisp and delicious
import net.paulhertz.pixelaudio.*;
import net.paulhertz.pixelaudio.PixelAudioMapper.ChannelNames;
import net.paulhertz.pixelaudio.curves.*;
import net.paulhertz.pixelaudio.schedule.*;
import net.paulhertz.pixelaudio.granular.*;
import net.paulhertz.pixelaudio.granular.GestureGranularConfig.HopMode;
import net.paulhertz.pixelaudio.sampler.*;


/* 
 * 
 */

/**
 * 
 * Uses a GUI to provide a tour of curve drawing with an interface to the two audio synthesis
 * engines available in PixelAudio: the Sampler synth and the Granular synth.
 * <p>
 * {@link Bagatelle} and {@link TutorialOne_05_GesturePlayground} both use the same GUI.
 * {@link PerformanceModel} expands the GUI to provide a full set of features for live performance.
 * GesturePlayground is a tutorial presenting the two audio synthesis engines available in PixelAudio: 
 * the Sampler synth and the Granular synth. Bagatelle provides documentation of the GUI and the ways the
 * performance presets can be used. PerformanceModel is intended as a starting point for you own code. 
 * It only documents new features, to leave room for your own notes.</p>
 * <h2>QUICK START</h2>
 * <figure>
 * <img src="doc-files/tutorialone_05_gestureplayground.jpg" alt="TutorialOne_05_GesturePlayground Screen" width="768" height="512"/>
 * <figcaption>TutorialOne_05_GesturePlayground sketch in background with control panel. Open image in a new tab to see full size.</figcaption>
 * </figure>
 * <ol>
 * <li>Launch the sketch. A display window and a palette of Graphical User Interface (GUI) controls appears.
 * The display window has an audio file preloaded. The grayscale values in the image are transcoded audio
 * samples. An overlaid rainbow spectrum traces the "signal path", which maps an audio signal to the image
 * pixels. The signal path is created by the PixelMapGen {@code pixmapgen} and managed by the
 * PixelAudioMapper {@code mapper}. </li> 
 * 
 * <li>Drawing is already turned on, so go ahead and drag the mouse to draw a line. As in {@link TutorialOne_03_Drawing}, 
 * a brushstroke appears when you release the mouse. TutorialOne_03_Drawing gave you limited control over
 * the attributes of the brushstroke and its associated audio parameters. In GesturePlayground, you can
 * control nearly all the available parameters with the control palette.</li> 
 * 
 * <li>At the top of the control palette, you'll find Path Source radio buttons and sliders for setting 
 * the geometry of the brush curve. When the curve is set to Reduced Points or Curve Points, the epsilon 
 * slider will allow you to visualize changes in the curve. For the curve points representation of the 
 * curve, the Curve Points slider will add or subtract subdivision points.</li>
 * 
 * <li>The GUI palette displays controls for the current audio synthesis instrument.
 * Press the 't' key to change the instrument. The control palette will reflect the changes. The 
 * control palette provides three play modes: one for editing granular synthesis parameters, another
 * for the sampler synthesizer, and a "play only" mode where you can play both instruments but
 * don't have editing enabled.</li>
 * 
 * <li>The controls for the Sampler are fairly simple. You can change the number of points in the curve
 * with the geometry controls. You can also change the duration of the gesture and the number of 
 * points in it with the Resample and Duration sliders. Finally, there's a Sampler Envelope menu
 * that will change the ADSR envelope of each sampler event point. The Duration (ms) control below
 * it sets the duration of a single click event. When {@code gConfig.fitEnvelopeToBrush} is true (the default,
 * toggled with the 'E' key), brush event durations are calculated from the gesture timing. When it
 * is false, the Duration (ms) control sets both click and brush event durations.</li>
 * 
 * <li>The Granular Synth has all the controls of the Sampler synth except for the envelopes, plus 
 * many controls for granular synthesis:
 *   <ol>
 *   <li>The Hop Mode radio buttons determine if the duration of the granular event is determined 
 *   by the gesture timing data in the brushstroke's PACurveMaker instance, or by the Grain
 *   Length and Hop Length sliders.</li> 
 *   <li>Burst Count sets the number of linear grains at each event point. Its effect is to expand
 *   the sound of each grain.</li> 
 *   <li>Grain Length and Hop Length sliders control the spacing of the grains. Hop Length is only 
 *   used for Fixed Hop Mode. In Gesture mode the recorded timing of the gesture takes over. Grain 
 *   and Hop durations are in milliseconds.</li> 
 *   <li>The Warp radio buttons and slider control non-linear timing changes to the gesture. 
 *   Experiment to find out how they work.</li> 
 *   </ol></li>
 * <li>There are many key commands too, including the 'o' command to load a new audio files. Some 
 * commands are particularly useful with granular synthesis:
 *   <ol>
 *   <li>The 'q' command key will calculate the optimal number of grains in a gesture (usually in 
 *   GESTURE Path Mode) and update the control palette. This can provide smooth granular synthesis 
 *   even as it preserves the timing characteristic of the gesture.</li> 
 *   <li>The 'c' command key will print configuration data to the console.</li>
 *   <li>The 'x' command key deletes the brush you are hovering over, if it is editable.</li>
 *   <li>The 'z' command key swaps the instrument type of the brush you are hovering over and changes 
 *   edit mode to match.</li>
 *   </ol></li>
 * <li>Note that sliders in the GUI post their values to a text field. Some of the sliders proceed
 * by a fixed step. You can get fine control over values by pressing in the text fields and 
 * dragging the mouse up or down.
 * </li>
</ol>
 * 
 * <h2>About GesturePlayground</h2>
 * <p>
 * <b>GesturePlayground</b> uses a GUI to provide a tour of the usage and properties of the
 * {@code AudioBrush} subclasses {@code GranularBrush} and {@code SamplerBrush},
 * the {@code GestureSchedule} class, and the Sampler and Granular audio synthesis
 * instruments {@code PASamplerInstrumentPool} and {@code PAGranularInstrumentDirector}. 
 * An AudioBrush combines a {@code PACurveMaker} and a {@code GestureGranularConfig.Builder}. 
 * PACurveMaker models <i>gestures</i>, one of the core concepts of PixelAudio. In its simplest
 * encoded form, the {@code PAGesture} interface, a gesture consists of an array of points
 * and an array of times. The times array records the times when something as-yet-unspecified
 * will happen at the corresponding point in the points array. The times array and the points
 * array must be the same size. 
 * </p><p>
 * In my demos for PixelAudio, what happens at a point is typically an audio event and an
 * animation event. A very specific sound happens at every point in the bitmap image because
 * bitmap locations map onto audio buffer indices with a one-to-one correspondence. The mapping
 * is generated by a PixelMapGen instance and managed by a PixelMapper instance. Gestures over
 * the 2D space of an image become paths through audio buffers. The audio buffer is accessed
 * either by a granular synthesis engine or by a sampling synthesizer. For the granular synth, a
 * gesture corresponds to a non-linear traversal of an audio buffer, potentially as a continuous
 * sequence of overlapping grains with a single envelope. The sampling synthesizer treats each
 * point as a discrete event with its own envelope. Depending on how gestures and schedules are
 * structured, the two synthesizers can sound very similar, but there are possibilities in each
 * that the other cannot realize. As you might expect, GranularBrush implements granular synth
 * events and SamplerBrush implements sampler synth events. Both rely on PACUrveMaker which, in
 * addition to capturing the raw gesture of drawing a line, provides methods to reduce points
 * and times, create Bezier paths, and generate event schedules. PACurveMaker scheduling data
 * can be modified by changing duration, interpolating samples, or by non-linear time warping.
 * GesturePlayground uses {@code GestureScheduleBuilder} to interpolate and warp time and
 * point lists. 
 * </p>
 * <p>The parameters for gesture modeling, granular and sampling synthesis, time and sample
 * interpolation, and audio events are modeled in the GUI, which uses
 * {@code GestureGranularConfig.Builder gConfig} to track its current state. A
 * GestureGranularConfig instance is associated with each AudioBrush. When you click on an
 * AudioBrush and activate it, its configuration data is loaded to the GUI and you can edit it.
 * It will be saved to the brush when you select another brush or change the edit mode. When a
 * brush is activated with a click, the schedule is built from its PACurveMaker and
 * GestureGranularConfig.Builder instance variables: </p>
 *     <pre>GestureSchedule schedule = scheduleBuilder.build(gb.curve(), cfg.build(), audioOut.sampleRate());</pre>
 * 
 * <h2>Code Details</h2>
 * <p>The calling chain for a GranularBrush:</p>
 * <ul>
 * <li>{@code mouseClicked()} calls {@code scheduleGranularBrushClick(gb, x, y);}.</li>
 * 
 * <li>In {@code scheduleGranularBrushClick(...)} we get a reference to the audio buffer
 * {@code buf} and then use the PACurveMaker object {@code gb.curve()} and
 * {@code gb.snapshot()} to build a {@code GestureSchedule}, {@code sched}.</li>
 * 
 * <li>{@code sched} gets timing and location information for the gesture from
 * {@code gb.curve()} and modifies it with the settings from the control palette which are
 * stored {@code gb.snapshot()}.</li>
 *
 * <li>We port the granular synthesis parameters from the brush to a
 * {@code GestureGranularParams} object, and then call {@code playGranularGesture(buf,
 * sched, gParams)} to play the granular synth.</li>
 * 
 * <li>We also call {@code storeGranularCurveTL(...)}, which sets up UI animation events to 
 * track the grains.</li>
 *
 * <li>Parameter {@code buf} is the audio signal that is the source of our grains, parameter
 * {@code sched} provides the points and times for grains and parameter, {@code params}
 * provides the core parameters for granular synthesis.</li>
 *
 * <li>{@code playGranularGesture()} builds arrays for buffer position and pan for each
 * individual grain and then calls {@code gDir.playGestureNow(buf, sched, params, startIndices,
 * panPerGrain)} to play the PAGranularInstrumentDirector granular synth. The 'p' command
 * key can toggle per-grain pitch jitter, which calls {@code playGestureNow()}in a slightly
 * different way. See {@code playGranularGesture()} for details.</li>
 *
 * <li>{@code PAGranularInstrumentDirector} has its own calling chain that goes all the way down to
 * the individual sample level using the Minim library's UGen interface. If you just want to
 * play music, you'll probably never have to deal with the hierarchy of classes directly. The 
 * various {@code playGesture*} methods in {@code PAGranularInstrumentDirector} can address
 * the timing, buffer position, panning, pitch, and amplitude of each individual grain. 
 * If you're curious, there's an outline of the audio chain in 
 * {@link net.paulhertz.pixelaudio.granular.PAGranularInstrumentDirector}. </li>
 * </ul>
 * 
 * <p>Part of the calling chain for a SamplerBrush:</p><ul>
 * <li>{@code mouseClicked()} calls {@code scheduleSamplerBrushClick(sb, x, y)}.</li>
 *
 * <li>In {@code scheduleSamplerBrushClick()} we get array of points on the curve with
 * {@code getPathPoints(sb)} and then use {@code sb.snapshot()} and
 * {@code scheduleBuilder.build()} to build a {@code GestureSchedule} </li>
 *
 * <li>Finally, we pass the schedule, configuration snapshot, and a small time offset to
 * {@code storeSamplerCurveTL()},
 * an array of {@code TimedLocation} objects that is checked at every pass through the
 * {@code draw()} loop and posts both Sampler instrument triggers and animation events.
 * Unlike the Granular instrument, which requires very accurate timing, the Sampler synth
 * requires less precision, so we can handle it through the UI frames. Sample-accurate timing is
 * a topic for another as-yet-unreleased example sketch. </li>
 *
 * <li>The {@code runSamplerBrushEvents()} method executes the UI brushstroke animation and the
 * Sampler audio events. Sampler events all pass through {@code pool.playSample(samplePos,
 * samplelen, amplitude, env, pitch, pan)}.</li>
 * </ul>
 * 
 * <p>See {@link net.paulhertz.pixelaudio.sampler.PASamplerInstrumentPool PASamplerInstrumentPool} or
 * Issue #45 <a href="https://github.com/Ignotus-mago/PixelAudio/issues/45">Noise in Sampler Instruments</a> 
 * for information about suggested {@code poolSize} and {@code maxVoices} usage with PASamplerInstrumentPool.</p>
 * 
 * <pre>
 * KEY COMMANDS
 * 
 * Press ' ' to spacebar triggers a brush if we're hovering over a brush, otherwise it triggers a point event.
 * Press 'c' or 'C' to print the current configuration status to the console.
 * Press 't' to switch between Granular and Sampler editing and playing.
 * Press 'z' to change the drawing mode of the hover brush.
 * Press 'd' to toggle doPlayOnDraw to play when a drawing gesture ends or not.
 * Press 'E' to toggle calculating envelope duration from brush points or setting it to envDurationMs.
 * Press 'p' to jitter the pitch of granular gestures.
 * Press 'k' to apply the hue and saturation in the colors array to mapImage (not to baseImage).
 * Press 'K' to apply hue and saturation in colors to baseImage and mapImage.
 * Press 'l' or 'L' to toggle loading data to both image and audio buffers when you open either an image or an audio file.
 * Press 'f' or 'F' to toggle verbose output to the console.
 * Press 'o' to open an audio file.
 * Press 'r' to reset path and timing on the hovered brush, or the active brush if none is hovered.
 * Press 'R' to restore current edit panel defaults (edit modes only).
 * Press 'q' to automatically set an active GRANULAR brush to have an optimized number of samples.
 * Press 's' to save display image to a PNG file.
 * Press 'S' to save audio buffer to a .wav file.
 * Press 'x' to delete the current active brush shape or the oldest brush shape.
 * Press 'X' to delete the most recent brush shape.
 * Press 'h' or 'H' to print help.
 * </pre>
 * 
 * 
 * <br>
 * Note that animation is not enabled in this tutorial. 
 * See {@link Bagatelle} for a performance-oriented application with a GUI, presets, and networking.<br>
 * See (@link PerformanceModel) for a shell application version of Bagatelle ready for you to modify. 
 * 
 * 
 * 
 */
public class TutorialOne_05_GesturePlayground extends PApplet {

	/* ------------------------------------------------------------------ */
	/*                       PIXELAUDIO VARIABLES                         */
	/* ------------------------------------------------------------------ */
	
	PixelAudio pixelaudio;     // our shiny new library
	PixelMapGen pixmapgen;     // generator for the mapper, including composite MultiGens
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
	
	boolean isLoadToBoth = true;    // if true, load newly opened file both to audio and to video
	boolean isBlending = false;


	/* ------------------------------------------------------------------ */
	/*                          AUDIO VARIABLES                           */
	/* ------------------------------------------------------------------ */
	
	/** Minim audio library */
	Minim minim;					// library that handles audio 
	AudioOutput audioOut;			// line out to sound hardware
	boolean isBufferStale = false;	// flags that audioBuffer needs to be reset
	float sampleRate = 44100;       // target audio engine rate used to configure audioOut
	float fileSampleRate;           // sample rate of most recently opened file (before resampling)
	float bufferSampleRate;         // sample rate of playBuffer: fileSampleRate when not resampled, audioOut.sampleRate() when resampled
	boolean doResample = true;      // if true, resample audio from files whose sampling rate != audioOut.sampleRate()
	float[] audioSignal;			// the audio signal as an array of floats
	MultiChannelBuffer playBuffer;	// a buffer for playing the audio signal
	int samplePos;                  // an index into the audio signal, selected by a mouse click on the display image
	int audioLength;				// length of the audioSignal, same as the number of pixels in the display image

	// ADSR and its parameters
	ADSRParams samplerEnv;			// good old attack, decay, sustain, release for Sampler instrument
	ADSRParams granularEnv;         // envelope for a granular-style series of samples
	float maxAmplitude = 0.75f;     // 0..1
	float attackTime = 0.4f;        // seconds
	float decayTime = 0.0f;         // seconds, no decay
	float sustainLevel = 0.75f;     // 0..1, same as maxAmplitude
	float releaseTime = 0.5f;       // seconds, same as attack
	float pitchScaling = 1.0f;      // factor for changing pitch
	float defaultPitchScaling = 1.0f;
	float lowPitchScaling = 0.5f;
	float highPitchScaling = 2.0f;
		
	boolean envIsGranular = false;  // if true, sets all envelopes to the same size, with 50% overlap when playing
	int grainDuration = 120;        // granular envelope duration in milliseconds
	
	// ====== Sampler Synth ====== //

	// SampleInstrument setup
	int noteDuration = 1000;        // average sample synth note duration, milliseconds
	int envDuration = noteDuration; // current Sampler envelope duration
	int envMinDurationMs = 40;
	int envMaxDurationMs = 1280;
	int samplelen;                  // calculated sample synth note length, samples
	float samplerGain = 0.95f;      // linear gain setting for Sampler instrument
	float samplerPointGain = 0.75f;   // linear gain for Sampler instrument point events
	float outputGain = -6.0f;       // gain setting for audio output, decibels
	boolean isMuted = false;
	PASamplerInstrumentPool pool;   // an allocation pool of PASamplerInstruments
	// See Issue #45 https://github.com/Ignotus-mago/PixelAudio/issues/45, for suggested poolSize and sMaxVoices settings
	int poolSize = 8;               // number of instruments in the pool
	int sMaxVoices = 64;            // number of voices to allocate to pool or synth

    // ====== Granular Synth ====== //

	public float[] granSignal;
	public PAGranularInstrument gSynth;
	public int curveSteps = 16;
	public int granLength = 4096;
	public int granHop = 1024;
	public int gMaxVoices = 256;
	public ADSRParams granEnvelope = new ADSRParams(1.0f, 0.02f, 0.06f, 0.9f, 0.10f);
	
	String currentGranStatus = "";
	
    public PAGranularInstrumentDirector gDir;   // director of granular events
    public float granularGain = 1.0f;           // gain for a granular gesture event
    public float granularPointGain = 0.9f;      // gain for a granular point event ("granular burst")
    // parameters for granular synthesis
    boolean useShortGrain = true;               // default to short grains, if true
    int longSample = 4096;                      // number of samples for a moderately long grain
    int shortSample = 512;                      // number of samples for a relatively short grain
    int granSamples = useShortGrain ? shortSample : longSample;    // number of samples in a grain window
    int hopSamples = granSamples/4;             // number of samples between each grain in a granular burst
    GestureGranularParams gParamsFixed;         // granular parameters when hopMode == HopMode.FIXED, for granular point event
    boolean useLinearPointTraversal = false;              // controls the number of burst grain in a point event or gesture event
    int maxBurstGrains = 4;
    int burstGrains = 1;
    int granPointDurationMs = noteDuration;     // granular point event duration
    boolean usePitchedGrains = false;

	
	/* ------------------------------------------------------------------ */
	/*                   ANIMATION AND VIDEO VARIABLES                    */
	/* ------------------------------------------------------------------ */
	
    // This example concentrates on audio synthesis, we don't do pixel-shift 
    // animation, but the hooks for handling it are all here
    
    int shift = 1024;                    // number of pixels to shift the animation
    int totalShift = 0;                  // cumulative shift
    boolean isAnimating = false;         // do we run animation or not?
    boolean oldIsAnimating;              // keep track of animation state when opening a file
    boolean isTrackMouse = false;        // if true, drag the mouse to change shift value
    // animation variables
    int animSteps = 720;                 // how many steps in an animation loop
    boolean isRecordingVideo = false;    // are we recording? (only if we are animating)
    int videoFrameRate = 24;             // fps, frames per second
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
	
	public int dragColor = color(233, 199, 89, 128);	// color for initial drawing 
	public float dragWeight = 8.0f;						// weight (brush diameter) of initial line drawing
	
	public int polySteps = 5;							// number of steps in polygon representation of a Bezier curve	
	
	// ====== Visual styling for brushstrokes ======
	
	// the next series of colors seems to be all we need
	int readyBrushColor1 = color(34, 55, 89, 178);		// color for a brushstroke when available to be clicked
	int hoverBrushColor1 = color(55, 89, 144, 178);     // color for brushstroke under the cursor
	int selectedBrushColor1 = color(199, 123, 55, 233);	// color for the selected (clicked or currently active for editing) brushstroke
	int readyBrushColor2 = color(55, 34, 89, 178);		// color for a brushstroke when available to be clicked
	int hoverBrushColor2 = color(89, 55, 144, 178);     // color for brushstroke under the cursor
	int selectedBrushColor2 = color(123, 199, 55, 233);	// color for the selected (clicked or currently active for editing) brushstroke

	int dimmedBrushColor = color(55, 55, 55, 178);      // color for a brush that cannot be selected
	
	int circleColor = color(233, 178, 144);             // interior circles in brushstrokes
	int dimCircleColor = color(178, 168, 136);
	int lineColor = color(233, 220, 178);               // interior lines in brushStrokes
	int dimLineColor = color(178, 168, 136);
    int animatedCircleColor = color(233, 220, 199);     // color for animated circles when playing audio   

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
	private AudioBrush hoverBrush;         // the brush the mouse is over, if there is one
	private int hoverIndex;                // index of hoverBrush in a brush list
	private AudioBrush activeBrush;        // brush slotted for selection/highlight/editing in GUI

	// AudioBrushes for use with PAGranularInstrument
	ArrayList<GranularBrush> granularBrushes;
	GranularBrush activeGranularBrush = null;
	int activeGranularIndex = -1; // index of activeStroke in strokes, optional convenience

	// AudioBrushes for use with PASamplerInstrument 
	ArrayList<SamplerBrush> samplerBrushes;      
	SamplerBrush activeSamplerBrush;             // the currently active PACurveMaker, collecting points as user drags the mouse
	int activeSamplerIndex = 0;                  // index of current brush in brushShapesList, useful for UDP/OSC messages, replaced
	
    // TimedLocation events
	ArrayList<TimedLocation> pointTimeLocs;      // a list of timed events for mouse clicks
    ArrayList<TimedLocation> samplerTimeLocs;    // a list of timed events for Sampler brushes
	ArrayList<TimedLocation> grainTimeLocs;      // a list of timed events for Granular brushes
	
	boolean pointEventUseSampler = true;
	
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

	enum DrawingMode { DRAW_EDIT_SAMPLER, DRAW_EDIT_GRANULAR, PLAY_ONLY }
	DrawingMode drawingMode = DrawingMode.DRAW_EDIT_GRANULAR;

	static final int CURVE_STEPS_HARD_MAX = 128;   // Curve steps GUI slider max
	static final int CURVE_STEPS_SAFE_MAX = 32;    // Curve steps preferred max threshold
	static final int CURVE_STEPS_FLOOR = 4;        // don’t go too low

	
	/* ------------------------------------------------------------------ */
	/*                    TIME/LOCATION/ACTION VARIABLES                  */
	/* ------------------------------------------------------------------ */

	/**
	 * Future Development:
	 * Barebones interface for "something that happens at a certain point", 
	 * and then in AudioScheduler the time-when-something-happens gets connected to
	 * the-room-where-it-happens and the entire cast of Hamilton steps in. 
	 */
	interface Happening { int x(); int y(); }
		
	AudioScheduler<Happening> audioSched = new AudioScheduler<>();	

	// Future development: Tracks current absolute sample position (block start) on the audio thread
	private final AtomicLong audioBlockStartSample = new AtomicLong(0);

	// Optional, Future development: if you want to schedule “now”, this is a safe estimate of the next block start.
	private final AtomicLong audioNextBlockStartSample = new AtomicLong(0);
		
	// grain density mod
	float hopScale = 1.0f;
	// optimal number of grains for specified time
	int optGrainCount = 2;

	int eventStep = 90;    // milliseconds between events, formerly used by Sampler instrument
	
	/* ------------------------------------------------------------------ */
	/*                       DEBUGGING & LOCAL SETTINGS                   */
	/* ------------------------------------------------------------------ */

	// PABoundsPolicy: CLIP, WRAP, REFLECT, SKIP_TIME, KEEP_TIME. CLIP may be 
	// the most versatile if you are drawing with a mouse or other device.
	// Exercise: draw a curve that strikes the display bounds. Increase epsilon. 
	// Set Path Source to Curve Points in the GUI control panel. Play the brushstroke. 
	// Brush points will likely extend beyond the display bounds, but be clipped
	// to it for playback. 
	PABoundsPolicy.PABoundaryMode boundaryMode = PABoundsPolicy.PABoundaryMode.CLIP;
	PABoundsPolicy boundsPolicy;

	boolean isRunWordGame = false;    // load DeadBodyWorkFlow audio at 48KHz sampleRate
	boolean doPlayOnDraw = false;     // play audio when a curve is drawn

	// path to the shared example files data
	String daPath;
	String daFile = "audioBlend.wav";

	boolean isVerbose = true;       // set to true to get application feedback in console
	boolean isDebugging = false;    // set to true to get debugging output to console

	/* ------------- BEGIN APPLICATION METHODS ------------- */
	
	/**
	 * @param args
	 */
	public static void main(String[] args) {
		PApplet.main(new String[] { TutorialOne_05_GesturePlayground.class.getName() });
	}
	
	public void settings() {
		size(3 * genWidth, 2 * genHeight);
	}
	
	public void setup() {
		daPath = sketchPath("examples/examples_data") + File.separator;
		// Set video framerate, window title, screen location
		frameRate(24);
		surface.setTitle("Granular Playground");
		surface.setLocation(60, 20);
		// 1) Initialize our library
		pixelaudio = new PixelAudio(this);
		if (isRunWordGame) {
			sampleRate = 48000;
			daFile = "workflow_48Khz.wav";
		}
		// 2) Create a PixelMapGen instance with dimensions equal to the display window.
		pixmapgen = loadPerformanceGen();
		// 3) Create a PixelAudioMapper to handle the mapping of pixel colors to audio samples.
		mapper = new PixelAudioMapper(pixmapgen);
		mapSize = mapper.getSize();
		scheduleBuilder = new GestureScheduleBuilder();
		// initialize the boundary policy for keeping points and indices in bounds
		boundsPolicy = PABoundsPolicy.fromWidthHeight(mapper.getWidth(), mapper.getHeight(), boundaryMode);
		colors = getColors(mapSize);    // create an array of rainbow colors with mapSize elements
		initImages();                   // load baseImage and mapImage
		initAudio();                    // set up Minima and our granular and sampling synths
		initConfig();                   // set up configuration for granular and sampling instruments
		initDrawing();                  // set up drawing variables
		initGUI();                      // set up the G4P control window and widgets
		resetConfigForMode();           // determine which GestureGranularConfig to use first and load it
		preloadFiles(daPath, daFile);    // load files - BEWARE system dependent file references!
		applyColorMap();                // apply spectrum to mapImage and baseImage
		showHelp();                     // print key commands to console
	}

	/** Creates the generator for the current sketch mode. */
	PixelMapGen loadPerformanceGen() {
		if (isRunWordGame) {
			return loadWordGen(genWidth / 4, genHeight / 4);
		}
		return HilbertGen.hilbertRowOrtho(6, 4, width / 6, height / 4);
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
	 * Adds PixelMapGen objects to the local variable genList. The genList 
	 * initializes a MultiGen, which can be used to map audio and pixel data.
	 * Generation order in {@code offsetList} follows the words in the workFlowPanel.png graphic.
	 *
	 * @param wordGenW    width of single gen element
	 * @param wordGenH    height of single gen element
	 * @return a MultiGen following the workFlowPanel.png layout
	 */
	public MultiGen loadWordGen(int wordGenW, int wordGenH) {
		// list of PixelMapGens that create an image using mapper
		ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>(); 
		// list of x,y coordinates for placing gens from genList
		ArrayList<int[]> offsetList = new ArrayList<int[]>();
		// first column top
		for (int y = 0; y < 4; y++) {
			for (int x = 0; x < 4; x++) {
				genList.add(new HilbertGen(wordGenW, wordGenH));
				offsetList.add(new int[] {x * wordGenW, y * wordGenH});
			}
		}
		// first column bottom
		for (int y = 4; y < 8; y++) {
			for (int x = 0; x < 4; x++) {
				genList.add(new HilbertGen(wordGenW, wordGenH));
				offsetList.add(new int[] {x * wordGenW, y * wordGenH});
			}
		}
		// second column top
		for (int y = 0; y < 4; y++) {
			for (int x = 4; x < 8; x++) {
				genList.add(new HilbertGen(wordGenW, wordGenH));
				offsetList.add(new int[] {x * wordGenW, y * wordGenH});
			}
		}
		// second column bottom
		for (int y = 4; y < 8; y++) {
			for (int x = 4; x < 8; x++) {
				genList.add(new HilbertGen(wordGenW, wordGenH));
				offsetList.add(new int[] {x * wordGenW, y * wordGenH});
			}
		}
		// third column top
		for (int y = 0; y < 4; y++) {
			for (int x = 8; x < 12; x++) {
				genList.add(new HilbertGen(wordGenW, wordGenH));
				offsetList.add(new int[] {x * wordGenW, y * wordGenH});
			}
		}
		// third column bottom
		for (int y = 4; y < 8; y++) {
			for (int x = 8; x < 12; x++) {
				genList.add(new HilbertGen(wordGenW, wordGenH));
				offsetList.add(new int[] {x * wordGenW, y * wordGenH});
			}
		}
		return new MultiGen(width, height, offsetList, genList);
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
	 * Initializes {@code mapImage} with the colors array, copies it to {@code baseImage}. 
	 * MapImage handles the color data for mapper and also serves as our display image.
	 * BaseImage is a reference image that typically changes only when you load a new image.
	 */
	public void initImages() {
		mapImage = createImage(width, height, ARGB);
		mapImage.loadPixels();
		mapper.plantPixels(colors, mapImage.pixels, 0, mapSize); // load colors to mapImage following signal path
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
	 * Initializes default settings for granular synthesis, {@code defaultGranConfig}, 
	 * and for sampler synthesis, {@code defaultSampConfig}.
	 */
	public void initConfig() {
		defaultGranConfig.grainLengthSamples = granLength;
		defaultGranConfig.hopLengthSamples = granHop;
		defaultGranConfig.curveSteps = curveSteps;
		defaultGranConfig.env = envPreset("Triangle");
		defaultSampConfig.env = envPreset("Pluck");
	}
	
	/**
	 * Initializes the control palette and its draw loop.
	 */
	public void initGUI() {
		createGUI();
		controlWindow.loop();
	}
	
	/**
	 * Preload an audio file using a file path and a filename.
	 * @param path        the fully qualified path to the file's directory, ending with a '/' 
	 * @param fileName    the name of the file
	 */
	public void preloadFiles(String path, String fileName) {
		// the audio file we want to open on startup
		File audioSource = new File(path + fileName);
		// load the file into audio buffer and Brightness channel of display image (mapImage)
		// if audio is also loaded to the image, will set baseImage to the new image 
		fileSelected(audioSource);
		// overlay colors on mapImage
		mapImage.loadPixels();
		applyColor(colors, mapImage.pixels, mapper.getImageToSignalLUT());
		mapImage.updatePixels();
		// write mapImage to baseImage
		commitMapImageToBaseImage();
	}

	
	public void draw() {
		image(mapImage, 0, 0);
		handleDrawing();          // handle interactive drawing and audio events created by drawing
	}
	
	// WE OMIT ANIMATION METHODS 
	// But we keep animation code. 
	// See Bagatelle for complete animation example with GUI.
	
	/**
	 * Handles user's drawing actions, draws previously recorded brushstrokes, 
	 * tracks and generates animation and audio events. 
	 */
	public void handleDrawing() {	
	    // 1) draw existing brushes
		drawBrushShapes();
	    // 2) update hover state (pure state update, no action)
		updateHover();
	    // 3) if in the process of drawing, accumulate points while mouse is held down
		if (isEditable()) {
			if (mousePressed) {
	            addDrawingPoint(clipToWidth(mouseX), clipToHeight(mouseY));
			}
			if (allPoints != null && allPoints.size() > 2) {
				PACurveUtility.lineDraw(this, allPoints, dragColor, dragWeight);
			}
		}
		// 4) depending on your event dispatching model, run scheduled events
	    runSamplerBrushEvents();
	    runPointEvents();
	    runGrainEvents();
	}

	/**
	 * @return a reference to the brushstroke the mouse is over, or null if there's no brushstroke. 
	 */
	BrushHit findHoverHit() {
		// Decide z-order: check the list you draw last *first*, so topmost brushes win.
		// granular on top here, descending for loop means most recent brushes are on top
		if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR || drawingMode == DrawingMode.PLAY_ONLY) {
			if (granularBrushes != null && !granularBrushes.isEmpty()) {
				for (int i = granularBrushes.size() - 1; i >= 0; i--) {
					GranularBrush b = granularBrushes.get(i);
					if (mouseInPoly(b.curve().getBrushPoly())) {
						return new BrushHit(b, i);
					}
				}
			}
		}
		if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER || drawingMode == DrawingMode.PLAY_ONLY) {
			if (samplerBrushes != null && !samplerBrushes.isEmpty()) {
				for (int i = samplerBrushes.size() - 1; i >= 0; i--) {
					SamplerBrush b = samplerBrushes.get(i);
					if (mouseInPoly(b.curve().getBrushPoly())) {
						return new BrushHit(b, i);
					}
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
	    } 
	    else {
	        hoverBrush = null;
	        hoverIndex = -1;
	    }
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
		if (isEditable()) {
			initAllPoints();
		} 
		// expand here to call a handler for mousePressed when editing is not on (mode == PLAY_ONLY)
	}
	
	public void mouseDragged() {
		// we don't need to handle dragging -- the draw() loop takes care of drawing to the display
	}
	
	public void mouseReleased() {
		// if (!(isEditable() && allPoints != null)) return; // EDIT to go ahead in all modes
		if (allPoints.size() > 2) {	
			initCurveMakerAndAddBrush();    // create a new brush
			// possible preview action, play on draw
		}
		else {	// handle the event as a click in mouseClicked()
			// nothing
		}
		allPoints.clear();
	}
	
	public void mouseClicked() {
		int x = this.clipToWidth(mouseX);
		int y = this.clipToHeight(mouseY);
		BrushHit hit = findHoverHit();
		if (hit != null) {
			setActiveBrush(hit.brush);      // flag the hit brush as the activeBrush
			if (hit.brush instanceof SamplerBrush sb) {
				scheduleSamplerBrushClick(sb, x, y);
			}
			else if (hit.brush instanceof GranularBrush gb) {
				scheduleGranularBrushClick(gb, x, y);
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
    	if (key != CODED) {
    		parseKey(key, keyCode);
    	}
    	else {
			if (keyCode == UP) {
				adjustAudioGain(3.0f);
				println("---- audio gain is "+ nf(audioOut.getGain(), 0, 2));
			}
			else if (keyCode == DOWN) {
				adjustAudioGain(- 3.0f);
				println("---- audio gain is "+ nf(audioOut.getGain(), 0, 2));
			}
			else if (keyCode == RIGHT) {

			}
			else if (keyCode == LEFT) {

			}
    	}
    }

	/**
	 * Handles key press events passed on by the built-in keyPressed method. 
	 * By moving key event handling outside the built-in keyPressed method, 
	 * we make it possible to post key commands without an actual key event.
	 * Methods and interfaces and even other threads can call parseKey(). 
	 * This opens up many possibilities and a some risks, too.  
	 * 
	 * @param key
	 * @param keyCode
	 */
	public void parseKey(char key, int keyCode) {
		String msg;
		switch(key) {
		case ' ': // spacebar triggers a brush if we're hovering over a brush, otherwise it triggers a point event
			if (hoverBrush != null) {
				if (hoverBrush instanceof SamplerBrush sb) {
					scheduleSamplerBrushClick(sb, clipToWidth(mouseX), clipToHeight(mouseY));
				}
				else if (hoverBrush instanceof GranularBrush gb) {
					scheduleGranularBrushClick(gb, clipToWidth(mouseX), clipToHeight(mouseY));
				}
			}
			else {
				handleClickOutsideBrush(clipToWidth(mouseX), clipToHeight(mouseY));
			}
			break;
		case 'c': case 'C': // print the current configuration status to the console
			printGConfigStatus();
			break;
		case 't': // switch between Granular and Sampler editing and playing
			if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
				setMode(DrawingMode.DRAW_EDIT_SAMPLER);
				controlWindow.setTitle("Sampler Synth");				
			}
			else if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
				setMode(DrawingMode.PLAY_ONLY);
				controlWindow.setTitle("Play Only: Both Synths");
			}
			else if (drawingMode == DrawingMode.PLAY_ONLY) {
				setMode(DrawingMode.DRAW_EDIT_GRANULAR);
				controlWindow.setTitle("Granular Synth");
			}
			println("---> mode is "+ drawingMode.toString());			
			break;
		case 'z': // change the drawing mode of the hover brush
		    AudioBrush changed = null;
		    if (hoverBrush != null) {
		        changed = toggleHoveredBrushType();
			    syncDrawingModeToBrush(changed);
		    }
		    else if (activeBrush != null) {
		        changed = toggleActiveBrushType();
			    syncDrawingModeToBrush(changed);
		    }
		    else {
		        handleClickOutsideBrush(clipToWidth(mouseX), clipToHeight(mouseY));
		    }
		    break;
		case 'd': // toggle doPlayOnDraw to play when a drawing gesture ends or not
			doPlayOnDraw = !doPlayOnDraw;
			println("-- play on draw is "+ doPlayOnDraw);
			break;
		case 'E': // toggle calculating envelope duration from brush points or setting it to envDurationMs
			if (drawingMode != DrawingMode.DRAW_EDIT_SAMPLER) break;
			gConfig.fitEnvelopeToBrush = !gConfig.fitEnvelopeToBrush;
			envFitToBrushCheck.setSelected(gConfig.fitEnvelopeToBrush);
			println("-- Fit to brush is " + gConfig.fitEnvelopeToBrush);
			break;
		case 'p': // jitter the pitch of granular gestures
			usePitchedGrains = !usePitchedGrains;
			msg = (usePitchedGrains) ? " jitter granular pitch." : " steady granular pitch.";
			println("-- Play granular synth with "+ msg);
			break;
		case 'j': // turn audio and image blending on or off
			isBlending = !isBlending;
			println("-- isBlending is "+ isBlending +" (images blend only if chan = ChannelNames.ALL)");
			break;
		case 'k': // apply the hue and saturation in the colors array to mapImage (not to baseImage)
			refreshMapImageFromBase();
			mapImage.loadPixels();
			applyColorShifted(colors, mapImage.pixels, mapper.getImageToSignalLUT(), totalShift);
			mapImage.updatePixels();
			break;
		case 'K': // apply hue and saturation in colors to baseImage and mapImage
			baseImage.loadPixels();
			applyColor(colors, baseImage.pixels, mapper.getImageToSignalLUT());
			baseImage.updatePixels();
			refreshMapImageFromBase();
			break;
		case 'l': case 'L': // toggle loading data to both image and audio buffers when you open either an image or an audio file
			isLoadToBoth = !isLoadToBoth;
			println(isLoadToBoth ? "-- load to both image and audio" : "-- load only to image or audio");
			break;
		case 'f': case 'F': // toggle verbose output to the console
			isVerbose = !isVerbose;
			println("-- isVerbose == "+ isVerbose);
			break;
		case 'o': // open an audio file
			chooseFile();
			break;
		case 'R': // restore current edit panel defaults
			resetEditPanelDefaults();
			break;
		case 'r': // reset path and timing on the hovered or active brush
			resetBrushPathAndTiming(hoverBrush != null ? hoverBrush : activeBrush);
			break;
		case 'q': // automatically set an active GRANULAR brush to have an optimized number of samples
			if (activeBrush instanceof SamplerBrush) {
				println("-- please choose a Granular Brush to adjust resampling and duration values.");
				return;
			}
			printGOptHints(hopScale);
			println("-- optimized grain count is "+ this.optGrainCount);
			if (activeBrush != null) {
				activeBrush.cfg().resampleCount = optGrainCount;
				syncGuiFromConfig();
			}
			break;
		case 's': // save display image to a PNG file
			saveToImage();
			break;
		case 'S': // save audio buffer to a .wav file
			saveToAudio();
			break;
		case 'x': // delete the current active brush shape or the oldest brush shape
			if (hoverBrush != null) {
				removeHoverBrush();
			}
			else {
				removeOldestBrush();
			}
			break;
		case 'X': // delete the most recent brush shape
			removeNewestBrush();
			break;
		case 'h': case 'H': // show help message
			showHelp();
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
		println(" * Press UP ARROW to increase audio gain by 3 dB (when focus in display window).");
		println(" * Press DOWN ARROW to decrease audio gain by 3 dB (when focus in display window).");
		println(" * Press ' ' (spacebar) triggers a brush if we're hovering over a brush, otherwise it triggers a point event.");
		println(" * Press 'c' or 'C' to print the current configuration status to the console.");
		println(" * Press 't' to switch between Granular and Sampler editing and playing.");
		println(" * Press 'z' to change the drawing mode of the hover brush.");
		println(" * Press 'd' to toggle doPlayOnDraw to play when a drawing gesture ends or not.");
		println(" * Press 'E' to toggle calculating envelope duration from brush points or setting it to envDurationMs.");
		println(" * Press 'p' to jitter the pitch of granular gestures.");
		println(" * Press 'j' to turn audio and image blending on or off.");
		println(" * Press 'k' to apply the hue and saturation in the colors array to mapImage (not to baseImage).");
		println(" * Press 'K' to apply hue and saturation in colors to baseImage and mapImage.");
		println(" * Press 'l' or'L' to toggle loading data to both image and audio buffers when you open either an image or an audio file.");
		println(" * Press 'f' or 'F' to toggle verbose output to the console.");
		println(" * Press 'o' to open an audio file.");
		println(" * Press 'r' to reset path and timing on the hovered brush, or the active brush if none is hovered.");
		println(" * Press 'R' to restore current edit panel defaults (edit modes only).");
		println(" * Press 'q' to automatically set an active GRANULAR brush to have an optimized number of samples.");
		println(" * Press 's' to save display image to a PNG file.");
		println(" * Press 'S' to save audio buffer to a .wav file.");
		println(" * Press 'x' to delete the current active brush shape or the oldest brush shape.");
		println(" * Press 'X' to delete the most recent brush shape.");
		println(" * Press 'h' or 'H' to show help message.");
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
	 * Sets the drawing mode.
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
			gConfig.env = granEnvelope;
			break;
		case DRAW_EDIT_SAMPLER:  
			nextActive = activeSamplerBrush;
			break;
		case PLAY_ONLY:
			nextActive = (activeBrush != null) ? activeBrush
					: (activeGranularBrush != null ? activeGranularBrush : activeSamplerBrush);
			break;
		default: {}
		}
		if (nextActive != null) {
			// Keep indices consistent: use stored index for the corresponding type
			int idx = (nextActive instanceof GranularBrush) ? activeGranularIndex : activeSamplerIndex;
			setActiveBrush(nextActive, idx);     // this also syncs GUI
		} 
		else {
			// No selection for this mode
			activeBrush = null;
			resetConfigForMode();    // reset the GUI control palette
		}
		setControlsEnabled();        // enable or disable controls, depending on the drawing mode
	}
	
	/**
	 * Reset tool config to defaults (copy, so default config never mutates).
	 */
	void resetConfigForMode() {
		if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
			gConfig = defaultGranConfig.copy();
		} 
		else if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
			gConfig = defaultSampConfig.copy();
		} 
		else {
			// PLAY_ONLY: choose what you want the GUI to show
			// Option: keep last gConfig; or keep a neutral preset:
			// gConfig = defaultGranularConfig.copy();
		}
		syncGuiFromConfig();    // enable or disable controls, depending on the drawing mode
	}

	
	
	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                FILE I/O METHODS (AUDIO ONLY)                   */
	/*                                                                */
	/*----------------------------------------------------------------*/
	
	// ------------- FILE I/O SECTION FOR GranularPlayground ------------- 
	// We omit file IO for coloring grayscale images. See TutorialOne_03_Drawing for methods.

	/**
	 * Wrapper method for Processing's selectInput command
	 */
	public void chooseFile() {
		// we aren't animating in GesturePlayground, this is logic for when we do 
		oldIsAnimating = isAnimating;
		isAnimating = false;
		selectInput("Choose an audio file to load to audio buffer and display image: ", "fileSelected");
	}
	
	/**
	 * callback method for chooseFile(), handles standard audio and image formats for Processing.
	 * If a file has been successfully selected, continues with a call to loadAudioFile() or loadImageFile().
	 * 
	 * @param selectedFile    the File the user selected
	 */
	public void fileSelected(File selectedFile) {
		if (null != selectedFile) {
			String filePath = selectedFile.getAbsolutePath();
			String fileName = selectedFile.getName();
			int extensionStart = fileName.lastIndexOf('.');
			String fileTag = extensionStart > 0 ? fileName.substring(extensionStart + 1) : "";
			if (extensionStart > 0) fileName = fileName.substring(0, extensionStart);
			if (fileTag.equalsIgnoreCase("mp3") || fileTag.equalsIgnoreCase("wav") || fileTag.equalsIgnoreCase("aif")
					|| fileTag.equalsIgnoreCase("aiff")) {
				// we chose an audio file
				audioFile = selectedFile;
				audioFilePath = filePath;
				audioFileName = fileName;
				audioFileTag = fileTag;
				println("---- Selected file " + fileName + "." + fileTag + " at "
						+ filePath.substring(0, filePath.length() - fileName.length()));
				loadAudioFile(audioFile);
			} 
			else if (fileTag.equalsIgnoreCase("png") || fileTag.equalsIgnoreCase("jpg")
					|| fileTag.equalsIgnoreCase("jpeg")) {
				// we chose an image file
				imageFile = selectedFile;
				imageFilePath = filePath;
				imageFileName = fileName;
				imageFileTag = fileTag;
				loadImageFile(imageFile);
			} 
			else {
				println("---- File is not a recognized audio or image format ending with "
						+ "\"mp3\", \"wav\", \"aif\", \"aiff\", \"png\", \"jpg\" or \"jpeg\" .");
			}
		} 
		else {
			println("---- No audio or image file was selected.");
		}
		// we aren't animating in GesturePlayground, this is logic for when we do 
		isAnimating = oldIsAnimating;
	}

	/**
	 * Attempts to load audio data from a selected file into playBuffer, then calls
	 * writeAudioToImage() to transcode audio data and write it to mapImage.
	 * If doResample is true, resamples files whose sample rate differs from the current audio output.
	 * If you want to load the image file and audio file separately, comment out writeAudioToImage(). 
	 * 
	 * @param audFile    an audio file
	 */
	public void loadAudioFile(File audFile) {
		float previousBufferRate = bufferSampleRate;
		MultiChannelBuffer buff = new MultiChannelBuffer(1024, 1);
		fileSampleRate =  minim.loadFileIntoBuffer(audFile.getAbsolutePath(), buff);
		if (fileSampleRate <= 0) {
			println("-- Unable to load file. File may be empty, wrong format, or damaged.");
			return;
		}
		float sig[];
		// load the audio file and resample it if necessary
		if (fileSampleRate != audioOut.sampleRate() && doResample) {
			sig = AudioUtility.resampleMonoToOutput(buff.getChannel(0), fileSampleRate, audioOut);
			bufferSampleRate = audioOut.sampleRate();
		}
		else {
			sig = Arrays.copyOf(buff.getChannel(0), buff.getBufferSize());
			bufferSampleRate = fileSampleRate;
		}
		this.audioFileLength = sig.length;
		if (isVerbose) println("---- file sample rate = "+ this.fileSampleRate 
				+", buffer sample rate = "+ bufferSampleRate
				+", audio output sample rate = "+ audioOut.sampleRate());
		if (isBlending && previousBufferRate == bufferSampleRate) {
			buff.setBufferSize(sig.length);
			buff.setChannel(0, sig);
			blendInto(playBuffer, buff, 0.5f, false, -12.0f);
			updateAudioChain(playBuffer.getChannel(0), bufferSampleRate);
		}
		else {
			updateAudioChain(sig, bufferSampleRate);
		}
		// if loadToBoth is true, transcode the audio to RGB pixel data and write it to mapImage
		if (isLoadToBoth) {
			if (isVerbose) println("-- loading transcoded audio to display image\n");
			renderAudioToMapImage(chan, 0);   
			commitMapImageToBaseImage();
		}		
		totalShift = 0;    // reset animation shift when audio is reloaded
	}

	/**
	 * Attempts to load image data from a selected file into mapImage, then calls writeImageToAudio() 
	 * to transcode HSB brightness channel to audio and writes it to playBuffer and audioSignal.
	 * 
	 * @param imgFile    an image file
	 */
	public void loadImageFile(File imgFile) {
		PImage img = loadImage(imgFile.getAbsolutePath());
		if (img == null || img.width <= 0 || img.height <= 0) {
			println("-- Unable to load image: " + imgFile.getName());
			return;
		}
		// stash information about the image in imgFileWidth, imageFileHeight for future use
		imageFileWidth = img.width;
		imageFileHeight = img.height;
		// calculate w and h for copying image to display (mapImage)
		int w = img.width > mapImage.width ? mapImage.width : img.width;
		int h = img.height > mapImage.height ? mapImage.height : img.height;
		if (chan == PixelAudioMapper.ChannelNames.ALL) {
			if (isBlending) {
				PImage dest = mapImage;
				PImage src = img;
				src.loadPixels();
				for (int i = 0; i < src.pixels.length; i++) {
					int pixel = src.pixels[i];
					src.pixels[i] = setAlphaWithBlack(pixel, 96);
				}
				src.updatePixels();
				dest.blend(src, 0, 0, src.width, src.height, 0, 0, dest.width, dest.height, BLEND);
			}
			else {
				// copy the image directly using Processing copy command
				mapImage.copy(img, 0, 0, w, h, 0, 0, w, h);
			}
		} 
		else {
			// copy only specified channels of the new image
			PImage mixImage = createImage(w, h, RGB);
			mixImage.copy(mapImage, 0, 0, w, h, 0, 0, w, h);
			PImage sourceRegion = img.get(0, 0, w, h);
			sourceRegion.loadPixels();
			mixImage.loadPixels();
			mixImage.pixels = PixelAudioMapper.pushChannelToPixel(sourceRegion.pixels, mixImage.pixels, chan);
			mixImage.updatePixels();
			mapImage.copy(mixImage, 0, 0, w, h, 0, 0, w, h);
		}
		if (isLoadToBoth) {
			commitMapImageToAudio();
		}
		else {
			commitMapImageToBaseImage();
		}
	}

	/**
	 * Blends audio data from buffer "src" into buffer "dest" in place.
	 *
	 * The formula per sample is:
	 *    dest[i] = weight * src[i] + (1 - weight) * dest[i]
	 *
	 * @param dest   Destination buffer (will be modified)
	 * @param src    Source buffer to blend into dest
	 * @param weight Blend ratio (0.0 = keep dest, 1.0 = replace with src)
	 */
	public static void blendInto(MultiChannelBuffer dest, MultiChannelBuffer src, float weight, boolean normalize, float targetDB) {
		// Clamp blend ratio to [0, 1]
		weight = Math.max(0f, Math.min(1f, weight));
		float invWeight = 1f - weight;
		// Match dimensions safely
		int channels = Math.min(dest.getChannelCount(), src.getChannelCount());
		int frames = Math.min(dest.getBufferSize(), src.getBufferSize());
		// Perform blending directly on dest channels
		for (int c = 0; c < channels; c++) {
			float[] d = dest.getChannel(c);
			float[] s = src.getChannel(c);
			for (int i = 0; i < frames; i++) {
				d[i] = weight * s[i] + invWeight * d[i];
			}
		}
		if (normalize) {
		    for (int c = 0; c < channels; c++) {
		        float[] d = dest.getChannel(c);
		        normalize(d, targetDB);
		    }

		}
	}
		
	/**
	 * Normalizes a single-channel signal array to a target RMS level in dBFS (decibels relative to full scale).
	 * 0 is the maximum digital amplitude. -6.0 dB is 50% of the maximum level. 
	 *  
	 * @param signal
	 * @param targetPeakDB
	 */
	public static void normalize(float[] signal, float targetPeakDB) {
		AudioUtility.normalizeRmsWithCeiling(signal, targetPeakDB, -3.0f);
	}

	/**
	 * Transcodes audio data in audioSignal and writes it to color channel chan of mapImage.
	 * 
	 * @param chan     A color channel
	 * @param shift    number of index positions to shift the audio signal
	 */
	public void renderAudioToMapImage(PixelAudioMapper.ChannelNames chan, int shift) {
	    // Render current audioSignal into mapImage using current mapper & current totalShift
	    writeAudioToImage(audioSignal, mapper, mapImage, chan, shift);
	}
	
	/**
	 * Transcodes audio data in sig[] and writes it to color channel chan of img 
	 * using the lookup tables in mapper to redirect indexing. Calls mapper.mapSigToImgShifted(), 
	 * which will throw an IllegalArgumentException if sig.length != img.pixels.length
	 * or sig.length != mapper.getSize(). 
	 * 
	 * @param sig         an array of float, should be audio data in the range [-1.0, 1.0]
	 * @param mapper      a PixelAudioMapper
	 * @param img         a PImage
	 * @param chan        a color channel
	 * @param shift       the number of indices to shift when writing audio
	 */
	public void writeAudioToImage(float[] sig, PixelAudioMapper mapper, PImage img, PixelAudioMapper.ChannelNames chan, int shift) {
		img.loadPixels();
	    mapper.mapSigToImgShifted(sig, img.pixels, chan, shift); // commit current phase
	    img.updatePixels();
	}

	/**
	 * Transcodes audio data in sig[] and writes it to color channel chan of mapImage
	 * using the lookup tables in mapper to redirect indexing. Calls mapper.mapSigToImg(),
	 * which will throw an IllegalArgumentException if sig.length != img.pixels.length
	 * or sig.length != mapper.getSize().
	 * We typically use PixelAudioMapper.ChannelNames.ALL or PixelAudioMapper.ChannelNames.L
	 * as the chan value. Both result in gray values, with PixelAudioMapper.ChannelNames.L
	 * maintaining previous hue and saturation color values in the image.
	 *
	 * @param sig         an array of float, should be audio data in the range [-1.0, 1.0]
	 * @param mapper      a PixelAudioMapper
	 * @param img         a PImage
	 * @param chan        a color channel
	 */
	public void writeAudioToImage(float[] sig, PixelAudioMapper mapper, PImage img, PixelAudioMapper.ChannelNames chan) {
		// If sig.length == mapper.getSize() == mapImage.width * mapImage.height, we can call safely mapper.mapSigToImg()	
		img.loadPixels();
		mapper.mapSigToImg(sig, img.pixels, chan);
		img.updatePixels();
	}

	
	/**
	 * Sets the alpha channel of an RGBA color, conditionally setting alpha = 0 if all other channels = 0.
	 *
	 * @param argb     an RGBA color value
	 * @param alpha    the desired alpha value to apply to argb
	 * @return         the argb color with changed alpha channel value
	 */
	public int setAlphaWithBlack(int argb, int alpha) {
		int[] c = PixelAudioMapper.rgbaComponents(argb);
		if (c[0] == c[1] && c[1] == c[2] && c[2] == 0) {
			alpha = 0;
		}
		return alpha << 24 | c[0] << 16 | c[1] << 8 | c[2];
	}
	
	/**
	 * Sets the alpha channel of an RGBA color.
	 * 
	 * @param argb     an RGBA color value
	 * @param alpha    the desired alpha value to apply to argb
	 * @return         the argb color with changed alpha channel value
	 */
	public static int setAlpha(int argb, int alpha) {
		 return (argb & 0x00FFFFFF) | (alpha << 24);
	}

	/**
	 * This method writes a color channel from an image to playBuffer, fulfilling a 
	 * central concept of the PixelAudio library: image is sound. Calls mapper.mapImgToSig(), 
	 * which will throw an IllegalArgumentException if img.pixels.length != sig.length or 
	 * img.width * img.height != mapper.getWidth() * mapper.getHeight(). 
	 * Sets totalShift = 0 on completion: the image and audio are now in sync.
	 * 
	 * @param img       a PImage, a source of data
	 * @param mapper    a PixelAudioMapper, handles mapping between image and audio signal
	 * @param sig       a target array of float in audio format
	 * @param chan      a color channel
	 * @param shift     number of indices to shift 
	 */
	public void writeImageToAudio(PImage img, PixelAudioMapper mapper, float[] sig, PixelAudioMapper.ChannelNames chan, int shift) {
		// If img is the *display* (shifted) image, commit its phase into audio:
		sig = mapper.mapImgToSigShifted(img.pixels, sig, chan, shift);
	}
	
	/**
	 * Writes a specified channel of mapImage to audioSignal.
	 * 
	 * @param chan    the selected color channel
	 */
	public void renderMapImageToAudio(PixelAudioMapper.ChannelNames chan) {
		writeImageToAudio(mapImage, mapper, audioSignal, chan, totalShift);
	}

	public void commitMapImageToAudio() {
		float[] sig = new float[mapper.getSize()];
		audioSignal = sig;
		renderMapImageToAudio(PixelAudioMapper.ChannelNames.L);
		updateAudioChain(sig);
		commitMapImageToBaseImage();
	}

	/**
	 * Writes the mapImage, which may change with animation, to the baseImage, a reference image
	 * that usually only changes when a new file is loaded.
	 */
	public void commitMapImageToBaseImage() {
		baseImage = mapImage.copy();
		totalShift = 0;
	}
	
	/**
	 * Copies the supplied PImage to mapImage and baseImage, sets totalShift to 0 (the images are identical).
	 * @param img
	 */
	public void commitNewBaseImage(PImage img) {
		baseImage = img.copy();
		mapImage = img.copy();
		totalShift = 0;
	}
	
	/**
	 * Writes baseImage to mapImage with an index position offset of totalShift.
	 */
	public void refreshMapImageFromBase() {
	    mapImage.loadPixels();
	    mapper.copyPixelsAlongPathShifted(baseImage.pixels, mapImage.pixels, totalShift);
	    mapImage.updatePixels();
	}

	/**
	 * Calls Processing's selectOutput method to start the process of saving
	 * the current audio signal to a .wav file.
	 */
	public void saveToAudio() {
		// File folderToStartFrom = new File(dataPath("") + "/");
		// selectOutput("Select an audio file to write to:", "audioFileSelectedWrite", folderToStartFrom);
		selectOutput("Select an audio file to write to:", "audioFileSelectedWrite");
	}

	/**
	 * @param selection    a File to write as audio
	 */
	public void audioFileSelectedWrite(File selection) {
		if (selection == null) {
			println("Window was closed or the user hit cancel.");
			return;
		}
		String fileName = selection.getAbsolutePath();
		if (!selection.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".wav")) {
			fileName += ".wav";
		}
		try {
			// Save at the current audio output rate. This favors performance use, but the rate
			// may differ from the originally loaded file if resampling was disabled or applied.
			saveAudioToFile(audioSignal, sampleRate, fileName);
		}
		catch (IOException e) {
			println("--->> There was an error outputting the audio file " + fileName +", "  + e.getMessage());
		}
		catch (UnsupportedAudioFileException e) {
			println("--->> The file format is unsupported " + e.getMessage());
		}
	}

	/**
	 * Saves audio data to 16-bit integer PCM format, which Processing can also open.
	 * This same method can be called as a static method in AudioUtility.
	 *
	 * @param samples       an array of floats in the audio range (-1.0f, 1.0f)
	 * @param sampleRate    audio sample rate for the file
	 * @param fileName      name of the file to save to
	 * @throws IOException  an Exception you'll need to handle to call this method
	 * @throws UnsupportedAudioFileException    another Exception
	 */
	public void saveAudioToFile(float[] samples, float sampleRate, String fileName)
		throws IOException, UnsupportedAudioFileException {
		// Convert samples from float to 16-bit PCM
		byte[] audioBytes = new byte[samples.length * 2];
		int index = 0;
		for (float sample : samples) {
			// Scale sample to 16-bit signed integer
			int intSample = (int) (sample * 32767);
			// Convert to bytes
			audioBytes[index++] = (byte) (intSample & 0xFF);
			audioBytes[index++] = (byte) ((intSample >> 8) & 0xFF);
		}
		// Create an AudioInputStream
		ByteArrayInputStream byteStream = new ByteArrayInputStream(audioBytes);
		AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
		AudioInputStream audioInputStream = new AudioInputStream(byteStream, format, samples.length);
		// Save the AudioInputStream to a WAV file
		File outFile = new File(fileName);
		AudioSystem.write(audioInputStream, AudioFileFormat.Type.WAVE, outFile);
	}

	/**
	 * Calls Processing's selectOutput method to start the process of saving
	 * the mapImage (the offscreen copy of the display image) to a .png file.
	 */
	public void saveToImage() {
		// File folderToStartFrom = new File(dataPath(""));
		selectOutput("Select an image file to write to:", "imageFileSelectedWrite");
	}

	public void imageFileSelectedWrite(File selection) {
		if (selection == null) {
			println("Window was closed or the user hit cancel.");
			return;
		}
		String fileName = selection.getAbsolutePath();
		if (!selection.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".png")) {
			fileName += ".png";
		}
		saveImageToFile(mapImage, fileName);
	}

	public void saveImageToFile(PImage img, String fileName) {
		img.save(fileName);
	}
	
	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                        AUDIO METHODS                           */
	/*                                                                */
	/*----------------------------------------------------------------*/
	
	/**
	 * CALL THIS METHOD IN SETUP()
	 * Initializes Minim audio library and audio variables.
	 */
	public void initAudio() {
		// initialize the Minim library
		minim = new Minim(this);
		// use the getLineOut method of the Minim object to get an AudioOutput object
		// PixelAudio instruments require a STEREO output. 1024 is a standard number of
		// samples for the output buffer to process at one time. You should usually set
		// the output sampleRate to either 44100 or 48000, standards for digital audio.
		this.audioOut = minim.getLineOut(Minim.STEREO, 1024, sampleRate);
		// set the gain lower to avoid clipping from multiple voices (UP and DOWN arrow keys adjust)
		// See TutorialOne_03_Drawing for information about audio processing and noise in PixelAudio.
		audioOut.setGain(outputGain); 
		println("---- audio out gain is "+ nf(audioOut.getGain(), 0, 2) +", sample rate is "+ sampleRate);
		// create a Minim MultiChannelBuffer with one channel, buffer size equal to mapSize
		// the buffer will not have any audio data -- you'll need to open a file for that
		// create a Minim MultiChannelBuffer with one channel, buffer size equal to mapSize
		// the buffer will not have any audio data -- you'll need to open an audio file
		this.playBuffer = new MultiChannelBuffer(mapSize, 1);
		this.audioSignal = playBuffer.getChannel(0);
		this.granSignal = audioSignal;
		this.audioLength = audioSignal.length;
		// Sampler envelope with maximum amplitude, vary sampler gain reduce amplitude
		samplerEnv = new ADSRParams(maxAmplitude, attackTime, decayTime, sustainLevel, releaseTime);
		granularEnv = ADSRUtils.fitEnvelopeToDuration(samplerEnv, grainDuration);
		// set up the sampler synth
		ensureSamplerReady();
		// set up the granular synth
		ensureGranularReady();
		// initialize event animation tracking arrays
		initTimedEventLists();   
	}

	/**
	 * Prepares Sampler instruments and assets
	 */
	void ensureSamplerReady() {
		if (playBuffer == null) return;
	    // updateAudioChain handles source changes. Reloading here would cut off release tails.
	    if (pool == null) pool = new PASamplerInstrumentPool(playBuffer, sampleRate, poolSize, sMaxVoices, audioOut, samplerEnv);
    	pool.setGain(samplerGain);
	}
	
	/**
	 * Prepares Granular instruments and assets
	 */
	void ensureGranularReady() {
	    if (gSynth == null) {
	    	ADSRParams granEnv = new ADSRParams(1.0f, 0.005f, 0.02f, 0.875f, 0.025f);
	    	gSynth = buildGranSynth(audioOut, granEnv, gMaxVoices);
	    }
	    if (granSignal == null) {
	        granSignal = (audioSignal != null) ? audioSignal : playBuffer.getChannel(0);
	    }
	    if (gParamsFixed == null) {
	    	initGranularParams();
	    }
	    if (gDir == null) {
	    	gDir = new PAGranularInstrumentDirector(gSynth);
	    }
	}	
	
	/**
	 * Initialize lists of TimedLocation objects, used for animated response to mouse clicks
	 * on brushstrokes and outside brushstrokes.
	 */
	public void initTimedEventLists() {
		pointTimeLocs = new ArrayList<TimedLocation>();      // events outside a brush
	    samplerTimeLocs = new ArrayList<TimedLocation>();    // events in a Sampler brush
		grainTimeLocs = new ArrayList<TimedLocation>();      // events in a Granular brush
	}

	/**
	 * Calculates the index of the image pixel within the signal path,
	 * taking the shifting of pixels and audioSignal into account.
	 * See MusicBoxBuffer for use of a windowed buffer in this calculation. 
	 * 
	 * @param x    an x coordinate within mapImage and display bounds
	 * @param y    a y coordinate within mapImage and display bounds
	 * @return     the index of the sample corresponding to (x,y) on the signal path
	 */
	public int getSamplePos(int x, int y) {
	  int pos = mapper.lookupSignalPosShifted(x, y, totalShift);
	  // * BUG * do not add any shift !!!
	  // calculate how much animation has shifted the indices into the buffer
	  // totalShift = (totalShift + shift % mapSize + mapSize) % mapSize;
	  // return (pos + totalShift) % mapSize;
	  return pos;
	}

	/**
	 * Calculates the display image coordinates corresponding to a specified audio sample index.
	 * @param pos    an index into an audio signal, must be between 0 and width * height - 1.
	 * @return       a PVector with the x and y coordinates
	 */
	public PVector getCoordFromSignalPos(int pos) {
		int[] xy = this.mapper.lookupImageCoordShifted(pos, totalShift);
		return new PVector(xy[0], xy[1]);
	}
	
	/**
	 * Bottleneck "commit" method for audio state. 
     * 
     * Takes an arbitrary input signal and installs it as the canonical audio signal
     * used by the application. This method:
     *
     *  - Resizes/pads/truncates the input to mapper.getSize()
     *  - Copies the data to ensure no external aliasing
     *  - Updates audioSignal (canonical signal handled by application code)
     *  - Updates playBuffer (audio buffer used by Minim audio library methods)
     *  - Propagates the buffer to active instruments: edit for your own instruments
     * 
     * This is the ONLY method that should mutate the global audio signal state.
     * 
     * In PixelAudio examples, the signal is typically loaded from a file, but
     * it could also be signal cached in memory, a signal generated by code, audio
     * captured live, etc. 
	 * 
	 * @param sig                 an audio signal
	 * @param bufferSampleRate    audio sample rate for sig, 
	 *                            usually obtained when reading from an audio file
	 */
	void updateAudioChain(float[] sig, float bufferSampleRate) {
		this.bufferSampleRate = bufferSampleRate;
	    // 0) Decide target length (make this a single source of truth)
	    int targetSize = mapper.getSize();
	    if (targetSize <= 0) return;
	    // 1) Ensure playBuffer matches target
	    float[] canonical = new float[targetSize];
	    if (sig != null) {
	    	System.arraycopy(sig, 0, canonical, 0, Math.min(sig.length, targetSize));
	    	if (isDebugging) println("**** copied sig to canonical");
	    }
	    // 3) Set audioSignal and other audio arrays
	    audioSignal = canonical;
	    granSignal = audioSignal;    // copy if you want an independent granular source
	    audioLength = targetSize;
	    // 4) Store signal in playBuffer
	    if (playBuffer == null || playBuffer.getBufferSize() != targetSize) {
	        playBuffer = new MultiChannelBuffer(targetSize, 1);
	        if (isDebugging) println("**** playBuffer initialized, length = "+ playBuffer.getBufferSize());
	    }
	    playBuffer.setChannel(0, canonical);
	    // 5) Propagate into synths (adjust to your actual API)
	    if (pool != null) {
	    	pool.setBuffer(playBuffer, bufferSampleRate);
	    	if (isDebugging) println("**** playBuffer updated, length = "+ playBuffer.getBufferSize());
	    }
	}
	
	void updateAudioChain(float[] sig) {
		updateAudioChain(sig, audioOut.sampleRate());
	}
	
	
	
	// -------------- METHODS TO PLAY SAMPLING OR GRANULAR SYNTH ------------- //
		
	/**
	 * Plays a sample and animates a point
	 * @param x    x-coordinate of event
	 * @param y    y-coordinate of event
	 */
	void runSamplerPointEvent(int x, int y) {
		ensureSamplerReady();
		int signalPos = mapper.lookupSignalPosShifted(x, y, totalShift);
		float panning = map(x, 0, width, -0.8f, 0.8f);
		int len = calcSampleLen(envDuration, 1.0f, 0.0625f);
		samplelen = playSample(signalPos, len, samplerPointGain, samplerEnv, panning);
		int durationMS = (int)(samplelen / sampleRate * 1000);
		pointTimeLocs.add(new TimedLocation(x, y, durationMS + millis() + 50));		
		if (isVerbose) println("----- sampler point event, signalPos = "+ signalPos);
	}

	/**
	 * Plays a granular burst and animates a point
	 * @param x    x-coordinate of event
	 * @param y    y-coordinate of event
	 */
	void runGranularPointEvent(int x, int y) {
		ensureGranularReady();
		float hopMsF = Math.round(AudioUtility.samplesToMillis(hopSamples, sampleRate));
		final int grainCount = useLinearPointTraversal ?  (int) Math.round(granPointDurationMs/hopMsF) : (int) Math.round(granPointDurationMs/hopMsF);
		if (isDebugging) println("-- granular point burst with grainCount = "+ grainCount);
		ArrayList<PVector> path = new ArrayList<>(grainCount);
		int[] timing = new int[grainCount];
		int signalPos = mapper.lookupSignalPosShifted(x, y, totalShift);		
		for (int i = 0; i < grainCount; i++) {
			if (useLinearPointTraversal) {
				path.add(getCoordFromSignalPos(signalPos + hopSamples * i));
			}
			else {
				path.add(this.jitterCoord(x, y, 3));
			}
			timing[i] = Math.round(i * hopMsF);
		}
		int startTime = millis() + 10;
		PACurveMaker curve = PACurveMaker.buildCurveMaker(path);
		curve.setDragTimes(timing);
		curve.setTimeStamp(startTime);
		GestureSchedule sched = curve.getAllPointsSchedule();
		float[] buf = (granSignal != null) ? granSignal : audioSignal;
	    playGranularGesture(buf, sched, gParamsFixed);
	    storeGranularCurveTL(sched, startTime, false);
		if (isVerbose) println("----- granular point event, signalPos = " + signalPos);
		return;
	}

	
	/**
	 * Primary method for playing a granular synthesis audio event.
	 * 
	 * @param buf       an audio signal as a array of float
	 * @param sched     GestureSchedule (points + times) for grains
	 * @param params    core parameters for granular synthesis
	 */
	public void playGranularGesture(float buf[], GestureSchedule sched, GestureGranularParams params) {
		// get the position of each grain we're going to play as an array of indices into the audio buffer
		int[] startIndices = mapper.lookupSignalPosArray(sched.points, totalShift, mapper.getSize());
		//println("---> startIndices[0] = "+ startIndices[0] +" for "+ sched.points.get(0).x, sched.points.get(0).y, totalShift, mapper.getSize());
		// calculate the panning for each grain and save it to an array of float with range (-1.0, 1.0)
		float[] panPerGrain = new float[sched.size()];
		for (int i = 0; i < sched.size(); i++) {
		    PVector p = sched.points.get(i);
		    // use the x-coordinate for left to right stereo field mapping
		    panPerGrain[i] = map(p.x, 0, width-1, -0.875f, 0.875f);
		}
		if(isDebugging) { 
			println("\n----->>> playGranularGesture()");
			// debugIndexHeadroom(buf, startIndices, params);
			// debugTimesMs(sched);
			// println("\n");
		}
		// we can can set start pitch and gain for each grain, but we need to create a GestureEventParams
		// object to do that. We don't both with a gain array here. 
		if (usePitchedGrains) {
			float[] pitch = generateJitterPitch(sched.size(), 0.0167f);
            GestureEventParams eventParams = GestureEventParams.builder(sched.size())
                .startIndices(startIndices)
                .pan(panPerGrain)
                .pitchRatio(pitch)
                .build();
            // this is the playGestureNow() command with maximum control over individual grains
			gDir.playGestureNow(buf, sched, params, eventParams);
			// if (isDebugging) println("-- pitch jitter -- "+ pitch[0]);
			return;
		}
		// there's a version of playGestureNow that accepts a array of buffer indices and and array panning values
		gDir.playGestureNow(buf, sched, params, startIndices, panPerGrain);
	}
	
	// debugging -- TODO drop in PROCESSING sketch
	static void debugIndexHeadroom(float[] buf, int[] startIndices, GestureGranularParams ggp) {
	    int bufLen = buf.length;
	    int grainLen = Math.max(1, ggp.grainLengthSamples);
	    int hop = Math.max(1, ggp.hopLengthSamples);
	    int burst = Math.max(1, ggp.burstGrains);
	    float pitch = (ggp.pitchRatio > 0f) ? ggp.pitchRatio : 1.0f;

	    int indexHop = hop; // your current semantics
	    int need = (int)Math.ceil((grainLen - 1) * pitch) + (burst - 1) * indexHop;

	    int maxStart = bufLen - 2 - need;
	    if (maxStart < 0) maxStart = 0;

	    int over = 0;
	    int maxIdx = Integer.MIN_VALUE;
	    int minIdx = Integer.MAX_VALUE;

	    for (int idx : startIndices) {
	        if (idx > maxStart) over++;
	        if (idx > maxIdx) maxIdx = idx;
	        if (idx < minIdx) minIdx = idx;
	    }

	    System.out.println("-- bufLen=" + bufLen
	        + " grainLen=" + grainLen
	        + " burst=" + burst
	        + " hop=" + hop
	        + " pitch=" + pitch
	        + " need=" + need
	        + " maxStart=" + maxStart);
	    System.out.println("-- startIndices: min=" + minIdx + " max=" + maxIdx
	        + " overMaxStart=" + over + "/" + startIndices.length);
	}

	// debugging -- TODO drop in PROCESSING sketch
	static void debugTimesMs(GestureSchedule s) {
	    int n = s.size();
	    if (n <= 1 || s.timesMs == null) return;

	    float[] t = s.timesMs;
	    float t0 = t[0];
	    float tLast = t[n - 1];

	    float minDt = Float.POSITIVE_INFINITY;
	    float maxDt = Float.NEGATIVE_INFINITY;
	    int nonInc = 0;
	    int tiny = 0;

	    for (int i = 1; i < n; i++) {
	        float dt = t[i] - t[i - 1];
	        if (dt <= 0f) nonInc++;
	        if (dt >= 0f && dt < 0.1f) tiny++; // <0.1ms buckets into same ~4 samples at 44.1k
	        if (dt < minDt) minDt = dt;
	        if (dt > maxDt) maxDt = dt;
	    }

	    System.out.println("-- sched n=" + n
	        + " spanMs=" + (tLast - t0)
	        + " t0=" + t0 + " tLast=" + tLast);
	    System.out.println("-- dtMs min=" + minDt
	        + " max=" + maxDt
	        + " nonInc=" + nonInc
	        + " tiny(<0.1ms)=" + tiny);
	}
	
	/**
	 * Calculate an envelope of length totalSamples. 
	 * @param gainDb          desired gain in dB, currently ignored
	 * @param totalSamples    number of samples the envelope should cover
	 * @param sampleRate      sample rate of the audio buffer the envelope is applied to
	 * @return and ADSRParams envelope
	 */
	public ADSRParams calculateEnvelopeDb(float gainDb, int totalSamples, float sampleRate) {
		float linear = AudioUtility.dbToLinear(gainDb);
		return calculateEnvelopeLinear(linear, totalSamples * 1000f / sampleRate);
	}

	/**
	 * Calculate an envelope of length totalSamples. 
	 * @param linear     desired gain as a linear ratio, currently ignored
	 * @param totalMs    desired duration of the envelope in milliseconds
	 * @return an ADSRParams envelope
	 */
	public ADSRParams calculateEnvelopeLinear(float linear, float totalMs) {
		float attackMS = Math.min(50, totalMs * 0.1f);
		float releaseMS = Math.min(200, totalMs * 0.3f);
		float envGain = 1.0f;    // or = linear;
		ADSRParams env = new ADSRParams(envGain, attackMS / 1000f, 0.01f, 0.8f, releaseMS / 1000f);
		return env;
	}

	
	/*----------------------------------------------------------------*/
	/*       See PASamplerInstrument and PASamplerInstrumentPool      */
	/*       for all the ways you can play a Sampler instrument.      */
	/*       The ones listed here are the most useful of them.        */
	/*----------------------------------------------------------------*/

	/**
	 * Plays an audio sample with default envelope and stereo pan.
	 * 
	 * @param samplePos    position of the sample in the audio buffer
	 * @param samplelen    length of the sample (will be adjusted)
	 * @param amplitude    amplitude of the sample on playback
	 * @param pan          stereo pan [-1.0, 1.0] for sample
	 * @return the calculated sample length in samples
	 */
	public int playSample(int samplePos, int samplelen, float amplitude, float pan) {
		return playSample(samplePos, samplelen, amplitude, samplerEnv, 1.0f, pan);
	}

	/**
	 * Plays an audio sample with a custom envelope and stereo pan.
	 * 
	 * @param samplePos    position of the sample in the audio buffer
	 * @param samplelen    length of the sample (will be adjusted)
	 * @param amplitude    amplitude of the sample on playback
	 * @param env          an ADSR envelope for the sample
	 * @param pan          position of sound in the stereo audio field (-1.0 = left, 0.0 = center, 1.0 = right)
	 * @return the calculated sample length in samples
	 */
	public int playSample(int samplePos, int samplelen, float amplitude, ADSRParams env, float pan) {
		return playSample(samplePos, samplelen, amplitude, env, 1.0f, pan);
	}

	/**
	 * Plays an audio sample with  with a custom envelope, pitch and stereo pan.
	 * 
	 * @param samplePos    position of the sample in the audio buffer
	 * @param samplelen    length of the sample (will be adjusted)
	 * @param amplitude    amplitude of the sample on playback
	 * @param env          an ADSR envelope for the sample
	 * @param pitch        pitch scaling as deviation from default (1.0), where 0.5 = octave lower, 2.0 = oactave higher 
	 * @param pan          position of sound in the stereo audio field (-1.0 = left, 0.0 = center, 1.0 = right)
	 * @return
	 */
	public int playSample(int samplePos, int samplelen, float amplitude, ADSRParams env, float pitch, float pan) {
		return pool.playSample(samplePos, samplelen, amplitude, env, pitch, pan);
	}

	/**
	 * @param dur         sample duration in milliseconds
	 * @param mean        multiplier for duration, 1.0 leaves duration as mean value
	 * @param variance    variance from mean value
	 * @return a length in samples with some Gaussian variation
	 */
	public int calcSampleLen(int dur, float mean, float variance) {
		float vary = 0; 
		// skip the fairly rare negative numbers
		while (vary <= 0) {
			vary = (float) PixelAudio.gauss(mean, variance);
		}
		samplelen = (int)(abs((vary * dur) * sampleRate / 1000.0f));
		// if (isDebugging) println("---- calcSampleLen samplelen = "+ samplelen +" samples at "+ sampleRate +"Hz sample rate");
		return samplelen;
	}
	
	public int calcSampleLen() {
		return calcSampleLen(envDuration, 1.0f, 0.0625f);
	}

	/**
	 * Calculates a Sampler event duration from the average interval between scheduled points.
	 * Envelope presets use different overlap factors, and the result is constrained to the
	 * configured minimum and maximum durations.
	 *
	 * @param sched       schedule whose timing determines the event duration
	 * @param envName     envelope preset name used to select an overlap factor
	 * @param fallbackMs  duration returned when the schedule has fewer than two points
	 * @return event duration in milliseconds
	 */
	int computeEnvDurationMs(GestureSchedule sched, String envName, int fallbackMs) {
		int n = sched.points.size();
		if (n < 2) return fallbackMs;
		float avgStepMs = sched.durationMs() / (float)(n - 1);
		float factor;
		switch (envName) {
		case "Pluck":
		case "Percussion":
			factor = 4.0f;
			break;
		case "Soft":
		case "Fade":
			factor = 3.0f;
			break;
		case "Swell":
		case "Pad":
			factor = 2.0f;
			break;
		default:
			factor = 3.0f;
		}
		return PApplet.constrain(
				Math.round(avgStepMs * factor), envMinDurationMs, envMaxDurationMs);
	}
	
	/**
	 * Initializes a PAGranularInstrument.
	 * @param out          AudioOutput for this application
	 * @param env          an ADSRParams envelope
	 * @param numVoices    number of voices for the synth
	 * @return a PAGranularInstrument
	 */
	public PAGranularInstrument buildGranSynth(AudioOutput out, ADSRParams env, int numVoices) {
		PAGranularInstrument inst = new PAGranularInstrument(out, env, numVoices);
		return inst;
	}

	/**
	 * Initializes gParamsFixed, a GestureGranularParams instances used for granular point events.
	 */
	public void initGranularParams() {
		ADSRParams env = this.calculateEnvelopeLinear(granularGain, 1000);
		gParamsFixed = GestureGranularParams.builder()
				.grainLengthSamples(granSamples)
				.hopLengthSamples(hopSamples)
				.gainLinear(granularPointGain)
				.looping(false)
				.env(env)
				.hopMode(GestureGranularParams.HopMode.FIXED)
				.burstGrains(burstGrains)
				.build();
	}
	

	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                        DRAWING METHODS                         */
	/*                                                                */
	/*----------------------------------------------------------------*/
	
	/**
	 * Utility method for applying hue and saturation values from a source array of RGB values
	 * to the brightness values in a target array of RGB values, using a lookup table to redirect indexing.
	 * 
	 * @param colorSource    a source array of RGB data from which to obtain hue and saturation values
	 * @param graySource     a target array of RGB data from which to obtain brightness values
	 * @param lut            a lookup table, must be the same size as colorSource and graySource
	 * @return the graySource array of RGB values, with hue and saturation values changed
	 * @throws IllegalArgumentException if array arguments are null or if they are not the same length
	 */
	public int[] applyColor(int[] colorSource, int[] graySource, int[] lut) {
		if (colorSource == null || graySource == null || lut == null) 
			throw new IllegalArgumentException("colorSource, graySource and lut cannot be null.");
		if (colorSource.length != graySource.length || colorSource.length != lut.length) 
			throw new IllegalArgumentException("colorSource, graySource and lut must all have the same length.");
		// initialize a reusable array for HSB color data -- this is a way to speed up the applyColor() method
		float[] hsbPixel = new float[3];
		for (int i = 0; i < graySource.length; i++) {
			graySource[i] = PixelAudioMapper.applyColor(colorSource[lut[i]], graySource[i], hsbPixel);
		}
		return graySource;
	}

	/**
	 * Utility method for applying hue and saturation values from a source array of RGB values
	 * to the brightness values in a target array of RGB values, using a lookup table to redirect indexing,
	 * taking into account any pixels that were shifted.
	 *
	 * @param colorSource    a source array of RGB data from which to obtain hue and saturation values
	 * @param graySource     a target array of RGB data from which to obtain brightness values
	 * @param lut            a lookup table, must be the same size as colorSource and graySource
	 * @param shift          pixel shift from array rotation, windowed buffer, etc.
	 * @return the graySource array of RGB values, with hue and saturation values changed
	 * @throws IllegalArgumentException if array arguments are null or if they are not the same length
	 */
	public int[] applyColorShifted(int[] colorSource, int[] graySource, int[] lut, int shift) {
	    if (colorSource == null || graySource == null || lut == null)
	        throw new IllegalArgumentException("colorSource, graySource and lut cannot be null.");
	    if (colorSource.length != graySource.length || colorSource.length != lut.length)
	        throw new IllegalArgumentException("colorSource, graySource and lut must all have the same length.");
	    int n = graySource.length;
	    int s = ((shift % n) + n) % n; // wrap + allow negative shifts
	    float[] hsbPixel = new float[3];
	    for (int i = 0; i < n; i++) {
	        int srcIdx = lut[i] + s;
	        if (srcIdx >= n) srcIdx -= n; // faster than % in tight loop
	        graySource[i] = PixelAudioMapper.applyColor(colorSource[srcIdx], graySource[i], hsbPixel);
	    }
	    return graySource;
	}	

	/**
	 * Applies the Hue and Saturation of pixel values in the colors[] array to mapImage and baseImage. 
	 */
	public void applyColorMap() {
		mapImage.loadPixels();
		applyColorShifted(colors, mapImage.pixels, mapper.getImageToSignalLUT(), totalShift);
		mapImage.updatePixels();
		baseImage.loadPixels();
		applyColor(colors, baseImage.pixels, mapper.getImageToSignalLUT());
		baseImage.updatePixels();
	}
	
	/**
	 * Initializes allPoints and adds the current mouse location to it. 
	 */
	public void initAllPoints() {
		allPoints = new ArrayList<PVector>();
		allTimes = new ArrayList<Integer>();
		startTime = millis();
		addDrawingPoint(clipToWidth(mouseX), clipToHeight(mouseY));
	}
	
	/**
	 * Respond to mousePressed events, usually by triggering an event
	 */
	public void handleClickOutsideBrush(int x, int y) {
		if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
			runSamplerPointEvent(x, y);
			return;
		}
		else if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
			runGranularPointEvent(x, y);
			return;
		}
		else if (drawingMode == DrawingMode.PLAY_ONLY) {
			// In play-only, play what user clicked/hovered, otherwise fall back to selected
			if (pointEventUseSampler) {
				runSamplerPointEvent(x, y);
				return;
			}
			else {
				runGranularPointEvent(x, y);
				return;
			}
		}		
	}
	
	// NOT USED
	boolean isOverAnyBrush(int x, int y) {
	    // optionally gate by mode; or check both lists always
	    for (int i = granularBrushes.size() - 1; i >= 0; i--) {
	        AudioBrush b = granularBrushes.get(i);
	        if (pointInPoly(b.curve().getBrushPoly(), x, y)) return true;
	    }
	    for (int i = samplerBrushes.size() - 1; i >= 0; i--) {
	        AudioBrush b = samplerBrushes.get(i);
	        if (pointInPoly(b.curve().getBrushPoly(), x, y)) return true;
	    }
	    return false;
	}

	/**
	 * While user is dragging the mouse and mode == Mode.DRAW_EDIT_GRANULAR or DRAW_EDIT_SAMPLER, 
	 * accumulates new points to allPoints and event times to allTimes. Coordinates should be 
	 * constrained to display window bounds. 
	 */
	public void addDrawingPoint(int x, int y) {
		// we do some very basic point thinning to eliminate successive duplicate points
		if (x != currentPoint.x || y != currentPoint.y) {
			currentPoint = new PVector(x, y);
			allPoints.add(currentPoint);
			allTimes.add(millis() - startTime);   // store time offset, not absolute time, in allTimes
		}
	}
	
	/**
	 * @param x    a value to constrain to the current window width
	 * @return the constrained value
	 */
	public int clipToWidth(int x) {
		return min(max(0, x), width - 1);
	}
	/**
	 * @param y    a value to constrain to the current window height
	 * @return the constrained value
	 */
	public int clipToHeight(int y) {
		return min(max(0, y), height - 1);
	}
	
	/**
	 * Displaces a supplied point by a random Gaussian variable.
	 * @param x              x-coordinate
	 * @param y              y-coordinate
	 * @param deviationPx    average deviation, in pixels
	 * @return a displaced coordinate point as a PVector
	 */
	public PVector jitterCoord(int x, int y, int deviationPx) {
	    double variance = deviationPx * deviationPx;
	    int jx = (int)Math.round(PixelAudio.gauss(0, variance));
	    int jy = (int)Math.round(PixelAudio.gauss(0, variance));
	    int nx = clipToWidth(x + jx);
	    int ny = clipToHeight(y + jy);
	    return new PVector(nx, ny);
	}
	
	float[] generateJitterPitch(int length, float deviationPitch) {
		float[] pitch = new float[length];
		double variance = deviationPitch * deviationPitch;
		for (int i = 0; i < pitch.length; i++) {
			pitch[i] = (float) PixelAudio.gauss(1, variance);
		}
		return pitch;
	}

	/**
	 * Builds a {@code GestureSchedule} for a {@code PACurveMaker} brush and a snapshot of a {@code GestureGranularConfig}
	 * @param brush    a {@code PACurveMaker} brush
	 * @param snap     a snapshot of a {@code GestureGranularConfig}
	 * @return a {@code GestureSchedule}
	 */
	public GestureSchedule loadGestureSchedule(PACurveMaker brush, GestureGranularConfig snap) {
	    if (brush == null || snap == null) return null;
	    GestureSchedule schedule = scheduleBuilder.build(brush, snap, audioOut.sampleRate());
	    if (schedule == null || schedule.isEmpty()) return null;
	    // we could set a global variable, this.currentSchedule
	    return schedule;
	}

	/**
	 * Initializes a PACurveMaker instance with allPoints as an argument to the factory method 
	 * PACurveMaker.buildCurveMaker() and then fills in PACurveMaker instance variables. 
	 */
	public AudioBrush initCurveMakerAndAddBrush() {
		if (gConfig == null) {
		    throw new IllegalStateException("gConfig is null: you probably need to initialize it.");
		}
		curveMaker = PACurveMaker.buildCurveMaker(allPoints, allTimes, startTime);
		curveMaker.setBrushColor(readyBrushColor1);
		curveMaker.setActiveBrushColor(hoverBrushColor1);
		curveMaker.setEpsilon(epsilon);                   // control resolution of reduced points
		curveMaker.setTimeOffset(millis() - startTime);   // time between first point and last point
		curveMaker.calculateDerivedPoints();              // initialize all the useful structures up front
		// reset some fields in gConfig
		gConfig.resampleCount = 0;
		gConfig.targetDurationMs = 0;
		gConfig.pitchSemitones = 0.0f;
		if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {  // TODO implement complete logic for mode, what if mode is PLAY_ONLY?
			SamplerBrush sb = new SamplerBrush(curveMaker, gConfig.copy());
			this.samplerBrushes.add(sb);                   // add new brush to sampler brush list
			setActiveBrush(sb, samplerBrushes.size() - 1);
			if (doPlayOnDraw) {
				scheduleSamplerBrushClick(sb, clipToWidth(mouseX), clipToHeight(mouseY));
			}
			return sb;
		}
		else {
			gConfig.warpShape = GestureGranularConfig.WarpShape.LINEAR;
			GestureGranularConfig.Builder cfg = gConfig.copy();
			cfg.curveSteps = Math.min(cfg.curveSteps, 32);     // simplest way to set curveSteps
			cfg.env = envPreset("Fade");    // TODO calculate optimal envelope
			GranularBrush gb = new GranularBrush(curveMaker, cfg);
			granularBrushes.add(gb);                           // add new brush to granular brush list
			setActiveBrush(gb, granularBrushes.size() - 1);
			if (doPlayOnDraw) {
				scheduleGranularBrushClick(gb, clipToWidth(mouseX), clipToHeight(mouseY));
			}
			if (isVerbose) println("----- new granular brush created");
			return gb;
		}
	}
	
	/**
	 * @param b   an AudioBrush instance
	 * @return    return true if brush aligns with current drawingMode
	 */
	boolean isBrushInteractable(AudioBrush b) {
	    switch (drawingMode) {
	        case DRAW_EDIT_SAMPLER: return b instanceof SamplerBrush;
	        case DRAW_EDIT_GRANULAR: return b instanceof GranularBrush;
	        case PLAY_ONLY: return true; // both playable
	        default: return false;
	    }
	}

	/**
	 * Assigns a brush to be the current active brush, accessible for editing and other options.
	 * @param brush   an AudioBrush to assign
	 */
	void setActiveBrush(AudioBrush brush) {
		setActiveBrush(brush, hoverIndex);
	}

	void setActiveBrush(AudioBrush brush, int idx) {
		if (brush == null) return;
		if (brush instanceof GranularBrush gb) {
			activeBrush = gb;
			activeGranularBrush = gb;
			activeGranularIndex = idx;
			activeSamplerBrush = null;
			activeSamplerIndex = -1;
		}
		else if (brush instanceof SamplerBrush sb) {
			activeBrush = sb;
			activeSamplerBrush = sb;
			activeSamplerIndex = idx;
			activeGranularBrush = null;
			activeGranularIndex = -1;
		}
		gConfig = brush.cfg();
		recomputeUIBaselinesFromActiveBrush();
		syncGuiFromConfig();
	}
	
	/**
	 * Caching for UI settings, may be superfluous.
	 */
	void recomputeUIBaselinesFromActiveBrush() {
		if (activeBrush == null) {
			baselineCount = 0;
			baselineDurationMs = 0;
			return;
		}
		// 1) Count: based on the point set implied by current PathMode
		PACurveMaker curve = activeBrush.curve();
		List<PVector> pts;
		switch (gConfig.pathMode) {
		  case REDUCED_POINTS:
		    pts = curve.getReducedPoints();
		    break;
		  case CURVE_POINTS:
		    pts = curve.getCurvePoints();
		    break;
		  case ALL_POINTS:
		  default:
		    pts = curve.getAllPoints();
		    break;
		}
		baselineCount = (pts == null) ? 0 : pts.size();
		// 2) Duration: depends on HopMode (baseline has resample/duration/warp off)
		if (baselineCount <= 1) {
			baselineDurationMs = 0;
			return;
		}
		if (gConfig.hopMode == GestureGranularConfig.HopMode.FIXED) {
			// Baseline FIXED duration = hop * (n - 1), excludes last grain length by design
			int hop = Math.max(1, gConfig.hopLengthSamples);
			double hopMs = 1000.0 * hop / audioOut.sampleRate();
			baselineDurationMs = (int) Math.round((baselineCount - 1) * hopMs);
		} 
		else {
			// Gesture-timed baseline duration: use the curve's own recorded timing if available.
			// PACurveMaker already tracks "timeOffset" between first and last point.
			baselineDurationMs = Math.max(0, curve.getTimeOffset()); // int ms (adjust if getter differs)
		}
		if (isVerbose) {
			println("-- baseLineCount = "+ baselineCount +"; baseLineDurationMs = "+ baselineDurationMs);
		}
	}

	
	/**
	 * Iterates over brushShapesList and draws the brushstrokes stored in 
	 * each PACurveMaker in the list. 
	 */
	public void drawBrushShapes() {
		drawBrushes(granularBrushes, readyBrushColor1, hoverBrushColor1, selectedBrushColor1);
		drawBrushes(samplerBrushes, readyBrushColor2, hoverBrushColor2, selectedBrushColor2);
	}
	
	/**
	 * Iterates over a brush list and draws the brushstrokes stored in each PACurveMaker in the list.
	 * @param brushes
	 * @param readyColor
	 * @param hoverColor
	 * @param selectedColor
	 */
	public void drawBrushes(List<? extends AudioBrush> brushes, int readyColor, int hoverColor, int selectedColor) {
		if (brushes.isEmpty()) return;
		for (int i = 0; i < brushes.size(); i++) {
			AudioBrush b = brushes.get(i);
			PACurveMaker brush = b.curve();
			boolean isHover = (b == hoverBrush);
			boolean isSelected = (b == activeBrush);
			int fill = readyColor;
			if (isSelected) {
				fill = selectedColor;
				brush.setEpsilon(b.cfg().rdpEpsilon);
				brush.setCurveSteps(b.cfg().curveSteps);
			} 
			else if (isHover) {
				fill = hoverColor;
			}
			GestureGranularConfig.PathMode pm = b.cfg().pathMode;
			PACurveUtility.shapeDraw(this, brush.getBrushShape(), fill, fill, 2);
			int w = 1, d = 5;
			int lc = isSelected ? lineColor : dimLineColor;
			int cc = isSelected ? circleColor : dimCircleColor;
			// new feature, turn points off when not editable
			if (isEditable()) {
				switch (pm) {
				case REDUCED_POINTS:
					PACurveUtility.lineDraw(this, brush.getReducedPoints(), lc, w);
					PACurveUtility.pointsDraw(this, brush.getReducedPoints(), cc, d);
					break;
				case CURVE_POINTS:
					PACurveUtility.lineDraw(this, brush.getCurvePoints(), lc, w);
					PACurveUtility.pointsDraw(this, brush.getCurvePoints(), cc, d);
					break;
				case ALL_POINTS:
					PACurveUtility.lineDraw(this, brush.getAllPoints(), lc, w);
					PACurveUtility.pointsDraw(this, brush.getAllPoints(), cc, d);
					break;
				default: {
					PACurveUtility.lineDraw(this, brush.getAllPoints(), lc, w);
					PACurveUtility.pointsDraw(this, brush.getAllPoints(), cc, d);
				}
				}
			}
		}
		if (activeBrush == null) {
			currentGranStatus = "Draw or select a brushstroke.";
		}
	}
	
	/**
	 * Provides the list of points for a brush in its assigned PathMode representation.
	 * @param b   an AudioBrush
	 * @return points in the path associated with the brush, as a list of PVector
	 */
	ArrayList<PVector> getPathPoints(AudioBrush b) {
		PACurveMaker cm = b.curve();
		switch (b.cfg().pathMode) {
			case ALL_POINTS: return cm.getAllPoints();
			case REDUCED_POINTS: return cm.getReducedPoints();
			case CURVE_POINTS: return cm.getCurvePoints();
			default: return cm.getAllPoints();
		}
	}

	/**
	 * @param b    an AudioBrushLite instance
	 * @return     GestureSchedule for the current pathMode of the brush
	 */
	public GestureSchedule getScheduleForBrush(AudioBrush b) {
		switch (b.cfg().pathMode) {
			case REDUCED_POINTS: return b.curve().getReducedSchedule(b.cfg().rdpEpsilon);
			case CURVE_POINTS: return b.curve().getCurveSchedule(b.cfg().rdpEpsilon, curveSteps, false);
			case ALL_POINTS: default: return b.curve().getAllPointsSchedule();
		}
	}


	/*             END DRAWING METHODS              */
	
	/**
	 * @param poly    a polygon described by an ArrayList of PVector
	 * @return        true if the mouse is within the bounds of the polygon, false otherwise
	 */
	public boolean mouseInPoly(ArrayList<PVector> poly) {
		return pointInPoly(poly, mouseX, mouseY);
	}

	/**
	 * @param poly    a polygon described by an ArrayList of PVector
	 * @param x       x-coordinate
	 * @param y       y-coordinate
	 * @return        true if the mouse is within the bounds of the polygon, false otherwise
	 */
	public boolean pointInPoly(ArrayList<PVector> poly, int x, int y) {
		return PABezShape.pointInPoly(poly, x, y);
	}

	/**
	 * Reinitializes audio and clears event lists. If isClearCurves is true, clears brushShapesList.
	 * @param isClearCurves
	 */
	public void reset(boolean isClearCurves) {
		// note that initAudio also clears TimedLocation event lists
		initAudio();
		if (audioFile != null)
			loadAudioFile(audioFile);
		if (this.curveMaker != null) this.curveMaker = null;
		this.activeSamplerIndex = 0;
		if (isClearCurves) {
			if (this.samplerBrushes != null) this.samplerBrushes.clear();
			if (this.granularBrushes != null) this.granularBrushes.clear();
			println("----->>> RESET audio, event points and brushes <<<------");
		}
		else {
			println("----->>> RESET audio and event points <<<------");
		}
	}
	
	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                   BRUSH INTERACTION METHODS                    */
	/*                                                                */
	/*----------------------------------------------------------------*/

	//------------- REMOVE BRUSHES -------------//
	
	
	/**
	 * Removes the current active PACurveMaker instance, flagged by a highlighted brush stroke,
	 * from brushShapesList, if there is one.
	 */
	public void removeActiveBrush() {
		if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
			if (activeBrush instanceof SamplerBrush) removeSamplerBrush(activeBrush, activeSamplerIndex);
		}
		else if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
			if (activeBrush instanceof GranularBrush) removeGranularBrush(activeBrush, activeGranularIndex);
		}
		else {
			// play mode, no edting
		}
	}

	/**
	 * Removes the current active PACurveMaker instance, flagged by a highlighted brush stroke,
	 * from brushShapesList, if there is one.
	 */
	public void removeHoverBrush() {
		if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
			if (hoverBrush instanceof SamplerBrush) removeSamplerBrush(hoverBrush, activeSamplerIndex);
		}
		else if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
			if (hoverBrush instanceof GranularBrush) removeGranularBrush(hoverBrush, activeGranularIndex);
		}
		else {
			// play mode, no edting
		}
	}

	/**
	 * Removes the newest PACurveMaker instance, shown as a brush stroke
	 * in the display, from brushShapesList.
	 */
	public void removeNewestBrush() {
		if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
			if (samplerBrushes != null && !samplerBrushes.isEmpty()) {
				int idx = samplerBrushes.size();
				samplerBrushes.remove(idx - 1);	// brushShapes array starts at 0
				if (isVerbose) println("-->> removed newest brush");
				curveMaker = null;
			}
		}
		else if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
			if (granularBrushes != null && !granularBrushes.isEmpty()) {
				int idx = granularBrushes.size();
				granularBrushes.remove(idx - 1);
				if (isVerbose) println("-->> removed newest brush");
				curveMaker = null;
			}
		}
		else {

		}
	}

	/**
	 * Removes the oldest brush in brushShapesList.
	 */
	public void removeOldestBrush() {
		if (drawingMode == DrawingMode.DRAW_EDIT_SAMPLER) {
			if (samplerBrushes != null && !samplerBrushes.isEmpty()) {
				samplerBrushes.remove(0);	// brushShapes array starts at 0
				if (isVerbose) println("-->> removed oldest brush");
				if (samplerBrushes.isEmpty()) curveMaker = null;
			}
		}
		else if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) {
			if (granularBrushes != null && !granularBrushes.isEmpty()) {
				granularBrushes.remove(0);
				if (isVerbose) println("-->> removed oldest brush");
				if (granularBrushes.isEmpty()) curveMaker = null;
			}
		}
		else {

		}
	}
	
	
	// -------------- CONVERT BRUSH TYPES ------------- //
	
	/**
	 * Convert a brush to the opposite type, reusing the same PACurveMaker
	 * and the same GestureGranularConfig.Builder instance.
	 *
	 * This is a replacement operation: the old brush should be removed
	 * from its list immediately after conversion.
	 * 
	 * @param brush    AudioBrush to convert, GranularBrush to/from SamplerBrush
	 */
	AudioBrush toggleBrushType(AudioBrush brush) {
	    if (brush == null) return null;

	    PACurveMaker curve = brush.curve();
	    GestureGranularConfig.Builder cfg = brush.cfg();   // reuse same builder intentionally

	    if (brush instanceof SamplerBrush) {
	        normalizeConfigForGranular(cfg);
	        return new GranularBrush(curve, cfg);
	    }
	    else if (brush instanceof GranularBrush) {
	        normalizeConfigForSampler(cfg);
	        return new SamplerBrush(curve, cfg);
	    }

	    return brush;
	}

	/**
	 * Convert a brush explicitly to SamplerBrush.
	 * @param brush   an AudioBrush instance
	 * @return the brush reconfigured as a SamplerBrush
	 */
	SamplerBrush toSamplerBrush(AudioBrush brush) {
	    if (brush == null) return null;
	    if (brush instanceof SamplerBrush sb) return sb;
	    PACurveMaker curve = brush.curve();
	    GestureGranularConfig.Builder cfg = brush.cfg();   // reuse same builder intentionally
	    normalizeConfigForSampler(cfg);
	    return new SamplerBrush(curve, cfg);
	}

	/**
	 * Convert a brush explicitly to GranularBrush.
	 * @param brush   an AudioBrush instance
	 * @return the brush reconfigured as a GranularBrush
	 */
	GranularBrush toGranularBrush(AudioBrush brush) {
	    if (brush == null) return null;
	    if (brush instanceof GranularBrush gb) return gb;
	    PACurveMaker curve = brush.curve();
	    GestureGranularConfig.Builder cfg = brush.cfg();   // reuse same builder intentionally
	    normalizeConfigForGranular(cfg);
	    return new GranularBrush(curve, cfg);
	}

	/**
	 * Remove oldBrush from its current typed list, insert newBrush into
	 * the opposite typed list, and preserve hover/active state.
	 *
	 * oldIndex should be the index in the old brush's own list.
	 */
	void replaceBrush(AudioBrush oldBrush, AudioBrush newBrush, int oldIndex) {
	    if (oldBrush == null || newBrush == null || oldBrush == newBrush) return;
	    boolean wasHover  = (hoverBrush == oldBrush);
	    boolean wasActive = (activeBrush == oldBrush);
	    // 1) Remove from old typed list
	    if (oldBrush instanceof GranularBrush gbOld) {
	        removeGranularBrush(gbOld, oldIndex);
	    }
	    else if (oldBrush instanceof SamplerBrush sbOld) {
	        removeSamplerBrush(sbOld, oldIndex);
	    }
	    // 2) Add to new typed list
	    int newIndex = -1;
	    if (newBrush instanceof GranularBrush gbNew) {
	        newIndex = appendGranularBrush(gbNew);
	    }
	    else if (newBrush instanceof SamplerBrush sbNew) {
	        newIndex = appendSamplerBrush(sbNew);
	    }
	    // 3) Restore hover state
	    if (wasHover) {
	        hoverBrush = newBrush;
	        hoverIndex = newIndex;
	    }
	    // 4) Restore active state
	    if (wasActive) {
	        setActiveBrush(newBrush, newIndex);
	    }
	    if (isVerbose) {
	        println("-- converted " 
	            + oldBrush.getClass().getSimpleName()
	            + " -> "
	            + newBrush.getClass().getSimpleName()
	            + " at index " + newIndex);
	    }
	}

	/**
	 * Append a granular brush and return its new index.
	 * @param gb   a GranularBrush instance
	 * @return the index of the brush in the {@code granularBrushes} list
	 */
	int appendGranularBrush(GranularBrush gb) {
	    if (gb == null) return -1;
	    granularBrushes.add(gb);
	    return granularBrushes.size() - 1;
	}

	/**
	 * Append a sampler brush and return its new index.
	 * @param sb   a SamplerBrush instance
	 * @return the index of the brush in the {@code samplerBrushes} list
	 */
	int appendSamplerBrush(SamplerBrush sb) {
	    if (sb == null) return -1;
	    samplerBrushes.add(sb);
	    return samplerBrushes.size() - 1;
	}

	/**
	 * Remove a granular brush using index when reliable, else by object.
	 * @param gb    an AudioBrush expected to be a GranularBrush
	 * @param idx   index in the granular brush list, or a negative value when unknown
	 */
	void removeGranularBrush(AudioBrush gb, int idx) {
		if (gb instanceof SamplerBrush) return;
	    if (gb == null || granularBrushes == null || granularBrushes.isEmpty()) return;
	    if (idx >= 0 && idx < granularBrushes.size() && granularBrushes.get(idx) == gb) {
	        granularBrushes.remove(idx);
	    }
	    else {
	        granularBrushes.remove(gb);
	    }
	    if (activeGranularBrush == gb) {
	        activeGranularBrush = null;
	        activeGranularIndex = -1;
	    }
	}

	/**
	 * Remove a sampler brush using index when reliable, else by object.
	 * @param sb    an AudioBrush expected to be a SamplerBrush
	 * @param idx   index in the sampler brush list, or a negative value when unknown
	 */
	void removeSamplerBrush(AudioBrush sb, int idx) {
		if (sb instanceof GranularBrush) return;
	    if (sb == null || samplerBrushes == null || samplerBrushes.isEmpty()) return;
	    if (idx >= 0 && idx < samplerBrushes.size() && samplerBrushes.get(idx) == sb) {
	        samplerBrushes.remove(idx);
	    }
	    else {
	        samplerBrushes.remove(sb);
	    }
	    if (activeSamplerBrush == sb) {
	        activeSamplerBrush = null;
	        activeSamplerIndex = -1;
	    }
	}

	/**
	 * Normalize config values when converting to SamplerBrush.
	 * Keep most gesture/path information intact.
	 * @param cfg   a GestureGranularConfig.Builder instance
	 */
	void normalizeConfigForSampler(GestureGranularConfig.Builder cfg) {
	    if (cfg == null) return;
	    // Sampler is point-oriented; FIXED hop is not very meaningful there.
	    cfg.hopMode = GestureGranularConfig.HopMode.GESTURE;
	    // Keep curve/path settings as-is.
	    // Keep resampleCount / targetDurationMs / pitchSemitones 
	    // Envelope: supply a default if missing.
	    if (cfg.env == null) {
	        cfg.env = envPreset("Pluck");
	    }
	    
	}

	/**
	 * Normalize config values when converting to GranularBrush.
	 * Keep most gesture/path information intact, but make a few granular-friendly adjustments.
	 * @param cfg   a GestureGranularConfig.Builder instance
	 */
	void normalizeConfigForGranular(GestureGranularConfig.Builder cfg) {
	    if (cfg == null) return;
	    // Granular can use either hop mode, so keep current hopMode.
	    // But ensure warp shape has a valid default.
	    if (cfg.warpShape == null) {
	        cfg.warpShape = GestureGranularConfig.WarpShape.LINEAR;
	    }
	    // Granular rendering gets unwieldy with huge curveSteps in your sketch;
	    // your init path already clamps this for newly-created granular brushes.
	    cfg.curveSteps = Math.min(cfg.curveSteps, 32);
	    // Envelope: supply a default if missing.
	    if (cfg.env == null) {
	        cfg.env = envPreset("Fade");
	    }
	}

	/**
	 * Toggle the currently hovered brush between SamplerBrush and GranularBrush.
	 */
	AudioBrush toggleHoveredBrushType() {
	    if (hoverBrush == null) return null;
	    AudioBrush oldBrush = hoverBrush;
	    AudioBrush newBrush = toggleBrushType(oldBrush);
	    replaceBrush(oldBrush, newBrush, hoverIndex);
	    return newBrush;
	}

	/**
	 * Toggle the currently active brush between SamplerBrush and GranularBrush.
	 */
	AudioBrush toggleActiveBrushType() {
	    if (activeBrush == null) return null;
	    AudioBrush oldBrush = activeBrush;
	    int oldIndex = (oldBrush instanceof GranularBrush) ? activeGranularIndex : activeSamplerIndex;
	    AudioBrush newBrush = toggleBrushType(oldBrush);
	    replaceBrush(oldBrush, newBrush, oldIndex);
	    return newBrush;
	}	
	
	/**
	 * Change the current DrawingMode to suit the brush passed as an argument.
	 * 
	 * @param brush    an AudioBrush instance
	 */
	void syncDrawingModeToBrush(AudioBrush brush) {
	    if (brush instanceof GranularBrush) {
	        setMode(DrawingMode.DRAW_EDIT_GRANULAR);
			controlWindow.setTitle("Granular Synth");				
	    }
	    else if (brush instanceof SamplerBrush) {
	        setMode(DrawingMode.DRAW_EDIT_SAMPLER);
			controlWindow.setTitle("Sampler Synth");				
	    }
	}
	
	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                 TIME/LOCATION/ACTION METHODS                   */
	/*                                                                */
	/*----------------------------------------------------------------*/
	
	// ------------- STANDARD SAMPLER AND GRANULAR BRUSH SCHEDULING ------------- //

	void scheduleSamplerBrushClick(SamplerBrush sb, int clickX, int clickY) {
		if (sb == null) return;
		ArrayList<PVector> pts = getPathPoints(sb);
		if (pts == null || pts.size() < 2) return;
		ensureSamplerReady();
		GestureGranularConfig snap = sb.snapshot();
		GestureSchedule sched = scheduleBuilder.build(sb.curve(), snap, audioOut.sampleRate());
		sched = boundsPolicy.applySchedule(sched);
		storeSamplerCurveTL(sched, snap, millis() + 10);
		PVector startPoint = sched.points.get(0);
		int clickPos = mapper.lookupSignalPos(clickX, clickY);
		int signalPos = mapper.lookupSignalPos((int)startPoint.x,  (int)startPoint.y);
		if (isVerbose) println("-- sampler brush event, signalPos = "+ signalPos +", clickPos = "+ clickPos);
	}

	/**
	 * Queues Sampler brush events with the duration determined at scheduling time.
	 *
	 * @param sched      event locations and offsets for the brush
	 * @param snap       immutable brush configuration used for event duration
	 * @param startTime  requested playback start time in milliseconds
	 */
	public synchronized void storeSamplerCurveTL(
			GestureSchedule sched, GestureGranularConfig snap, int startTime) {
		int i = 0;
		int eventDuration = snap.fitEnvelopeToBrush
				? computeEnvDurationMs(sched, envNameFor(snap.env), noteDuration)
				: snap.envDurationMs;
		// we store the point and the current time + time offset, where timesMs[0] == 0
		for (PVector loc : sched.points) {
			int x = Math.round(loc.x);
			int y = Math.round(loc.y);
			int t = startTime + Math.round(sched.timesMs[i++]);
			this.samplerTimeLocs.add(new TimedLocation(x, y, t, eventDuration));
		}
		Collections.sort(samplerTimeLocs);
	}

	public synchronized void runSamplerBrushEvents() {
	    if (samplerTimeLocs == null || samplerTimeLocs.isEmpty()) return;
	    int currentTime = millis();
	    samplerTimeLocs.forEach(tl -> {
	        if (tl.eventTime() < currentTime) {
	            int sampleX = PixelAudio.constrain(Math.round(tl.getX()), 0, width - 1);
	            int sampleY = PixelAudio.constrain(Math.round(tl.getY()), 0, height - 1);
	            float panning = map(sampleX, 0, width, -0.8f, 0.8f);
	            int pos = getSamplePos(sampleX, sampleY);
	            playSample(pos, calcSampleLen(tl.getDurationMs(), 1.0f, 0.0625f), samplerGain, panning);
        		pointTimeLocs.add(new TimedLocation(sampleX, sampleY, tl.getDurationMs() + millis()));
	            tl.setStale(true);
	        } 
	        else {
	            return;
	        }
	    });
	    samplerTimeLocs.removeIf(TimedLocation::isStale);
	}
		
	void scheduleGranularBrushClick(GranularBrush gb, int clickX, int clickY) {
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
	    // ***** LIMIT SCHED TO IN-BOUNDS POINTS ***** 
	    sched = boundsPolicy.applySchedule(sched);
	    if (isVerbose) {
		    println("sched.size=" + sched.size()
		    + " durationMs=" + sched.durationMs()
		    + " cfg.resampleCount=" + snap.resampleCount
		    + " cfg.targetDurationMs=" + snap.targetDurationMs
		    + " cfg.pathMode=" + snap.pathMode
		    + " warp=" + snap.warpShape);
	    }    
	    boolean isGesture = gb.cfg().hopMode == HopMode.GESTURE;
		GestureGranularParams gParams = gb.cfg().build().toParams();
		// GestureSchedule sched = getScheduleForBrush(gb); 
	    playGranularGesture(buf, sched, gParams);
		storeGranularCurveTL(sched, millis() + 10, isGesture);
		PVector startPoint = sched.points.get(0);
		int clickPos = mapper.lookupSignalPos(clickX, clickY);
		int signalPos = mapper.lookupSignalPos((int)startPoint.x,  (int)startPoint.y);
		if (isVerbose) println("-- granular brush event "+ signalPos +", clickPos = "+ clickPos);
	}	

	public synchronized void storeGranularCurveTL(GestureSchedule sched, int startTime, boolean isGesture) {
		int i = 0;
		for (PVector loc : sched.points) {
			int x = Math.round(loc.x);
			int y = Math.round(loc.y);
			int t = startTime + Math.round(sched.timesMs[i++]);
			int d = 200;
			this.grainTimeLocs.add(new TimedLocation(x, y, t, d));
		}
		Collections.sort(grainTimeLocs);
	}
		
	/**
	 * Tracks and runs TimedLocation events in the grainLocsArray list, which is 
	 * associated with granular synthesis gestures.
	 */
	public synchronized void runGrainEvents() {
	    if (grainTimeLocs == null || grainTimeLocs.isEmpty()) return;	
	    int t = millis();
		for (Iterator<TimedLocation> iter = grainTimeLocs.iterator(); iter.hasNext();) {
			TimedLocation tl = iter.next();
			int low = tl.eventTime();
			int high = (tl.eventTime() + tl.getDurationMs());
			if (t >= low && t < high) { // event in the interval between low and high
				drawCircle(tl.getX(), tl.getY());
			}
			else {
				if (t >= high) {        // event in the past
					tl.setStale(true);
					iter.remove();
				}
				if (t < low) {          // event in the future
					break;
				}
			}
		}
		// grainLocsArray.removeIf(TimedLocation::isStale);		// not necessary if we remove in loop
	}

	/**
	 * Tracks and runs TimedLocation events in the timeLocsArray list, which is 
	 * associated with mouse clicks that trigger audio a the click point.
	 */
	public synchronized void runPointEvents() {
		int currentTime = millis();
		for (Iterator<TimedLocation> iter = pointTimeLocs.iterator(); iter.hasNext();) {
			TimedLocation tl = iter.next();
			tl.setStale(tl.eventTime() < currentTime);
			if (!tl.isStale()) {
				drawCircle(tl.getX(), tl.getY());
			}
		}
		pointTimeLocs.removeIf(TimedLocation::isStale);		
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
		circle(x, y, 18);
	}

	

	
	
//-----------------------------------------------------------------------------
//-----------------------------------------------------------------------------
//-----------------------------------------------------------------------------
//-----------------------------------------------------------------------------
//-----------------------------------------------------------------------------

	// ----- BEGIN OLD LISTENER-STYLE CODE ----- //	
	
	// TODO revise
	/**
	 * Sets up sample-accurate AudioListener called from the Minim audio processing loop.
	 * We use the samples() methods in the AudioListener interface to call our processAudioBlock()
	 * method. The audio samples don't concern us, just the regular interval over which they are processed:
	 * essentially, we have a timer that wakes up at a regular interval. 
	 * 
	 */
	public void initListener() {
		// define the AudioListener class instance inline
		audioOut.addListener(new AudioListener() {

			/**
			 * we use the samples() methods  in the AudioListener interface to call processAudioBlock()
			 * the audio samples don't concern us, just the regular interval over which they are processed
			 */
			@Override
			public void samples(float[] samp) {
				// mono callback (blockSize == samp.length)
				processAudioBlock(samp.length);
			}

			@Override
			public void samples(float[] left, float[] right) {
				// stereo callback (blockSize == left.length)
				processAudioBlock(left.length);
			}

			private void processAudioBlock(int blockSize) {
				long blockStart = audioBlockStartSample.getAndAdd(blockSize);
				long nextBlockStart = blockStart + blockSize;
				audioNextBlockStartSample.set(nextBlockStart);

				audioSched.processBlock(
						blockStart,
						blockSize,
						(Happening h, int offsetInBlock) -> {
							if (h instanceof SamplerPointHappening sph) {
								playSample(sph.samplePos, sph.len, sph.gain, sph.env, sph.pitchRatio, sph.pan);
							}
							// We add an event for the draw() loop
							// dotInbox.add(new ActiveDot(h.x(), h.y(), System.currentTimeMillis() + dotLifeMs));
						},
						null // span handler later
						);
			}
		});
		audioSched.setLatePolicy(AudioScheduler.LatePolicy.DROP);
	}

	// TODO revise or drop
	static final class ActiveDot {
		final int x, y;
		final long expireMs;

		ActiveDot(int x, int y, long expireMs) {
			this.x = x;
			this.y = y;
			this.expireMs = expireMs;
		}
	}


	// TODO revise or drop
	// Happening at a point with PASamplerInstrument use
	static final class SamplerPointHappening implements Happening {
		final int x, y;
		final int samplePos, len;
		final float gain, pan;
		final float pitchRatio;     // pitch scaling as rate multiplier
		final ADSRParams env;
		final float noteMs;

		SamplerPointHappening(int x, int y,
				int samplePos, int len,
				float gain, float pan,
				float pitch,
				ADSRParams env, int noteMs) {
			this.x = x; this.y = y;
			this.samplePos = samplePos;
			this.len = len;
			this.gain = gain;
			this.pan = pan;
			this.pitchRatio = pitch;
			this.env = env;
			this.noteMs = noteMs;
		}

		@Override public int x() { return x; }
		@Override public int y() { return y; }
	}

		
	// ----- END OLD LISTENER-STYLE CODE ----- //
	
//-----------------------------------------------------------------------------
//-----------------------------------------------------------------------------
//-----------------------------------------------------------------------------
//-----------------------------------------------------------------------------
//-----------------------------------------------------------------------------


	
	
	
	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                          GUI METHODS                           */
	/*                                                                */
	/*----------------------------------------------------------------*/

	/**
	 * Timing ranges in points, milliseconds or samples. Linear sliders use those
	 * units directly. Curved sliders use normalized positions internally.
	 */
	private enum TimingScale {
		//              min    max    exponent  step
		RESAMPLE(         2,   2048,    3.0,     1),
		DURATION(        50,  16000,    1.5,     1),
		ENV_DURATION(   125,   5000,    1.0,     5),
		GRAN_DURATION(  125,   5000,    1.0,     5),
		GRAIN_LENGTH(    64,   4096,    1.0,    16),
		HOP_LENGTH(      64,   4096,    1.0,    16);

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
	GLabel envelopeValuesLabel;
	GLabel envDurationLabel;
	GSlider envDurationSlider;
	GTextField envDurationField;
	GLabel granDurationLabel;
	GSlider granDurationSlider;
	GTextField granDurationField;
	GCheckbox envFitToBrushCheck;

	
	GTextArea commentsField;    // testing

	static final String ENV_CUSTOM = "Custom";
	String[] envPresetItems = {"Pluck", "Soft", "Percussion", "Fade", "Swell", "Pad"};

	/**
	 * Create all the GUI controls. 
	 */
	public void createGUI(){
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
		controlWindow = GWindow.getWindow(this, "Granular Synth", 60, 420, 460, 620, JAVA2D);
		controlWindow.noLoop();
		controlWindow.setActionOnClose(G4P.EXIT_APP);
		controlWindow.addDrawHandler(this, "winDraw");
		controlWindow.addKeyHandler(this, "winKey");
		controlWindow.addMouseHandler(this, "winMouse");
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
		commentsField.addEventHandler(this, "comments_hit");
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
		envelopeMenu = new GDropList(controlWindow, 100, yPos, 120, 80, 3, 10);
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
		controlPanel.addControl(envDurationLabel);
		controlPanel.addControl(envDurationSlider);
		controlPanel.addControl(envDurationField);
		controlPanel.addControl(envFitToBrushCheck);
		controlPanel.addControl(granDurationLabel);
		controlPanel.addControl(granDurationSlider);
		controlPanel.addControl(granDurationField);
		controlPanel.setCollapsed(false);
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
		/// if (mode != Mode.DRAW_EDIT_GRANULAR) return;
		if (activeBrush == null) return;
		gConfig.pathMode = GestureGranularConfig.PathMode.ALL_POINTS;
		recomputeUIBaselinesFromActiveBrush();
		syncGuiFromConfig();
		if (isVerbose) println("gConfig.pathMode = "+ gConfig.pathMode.toString());
	} 

	public void rdpOption_clicked(GOption source, GEvent event) { 
		if (!isEditable()) return;
		if (guiSyncing) return;
		/// if (mode != Mode.DRAW_EDIT_GRANULAR) return;
		if (activeBrush == null) return;
		gConfig.pathMode = GestureGranularConfig.PathMode.REDUCED_POINTS;
		recomputeUIBaselinesFromActiveBrush();
		syncGuiFromConfig();
		if (isVerbose) println("gConfig.pathMode = "+ gConfig.pathMode.toString());
	} 

	public void curveOption_clicked(GOption source, GEvent event) { 
		if (!isEditable()) return;
		if (guiSyncing) return;
		/// if (mode != Mode.DRAW_EDIT_GRANULAR) return;
		if (activeBrush == null) return;
		gConfig.pathMode = GestureGranularConfig.PathMode.CURVE_POINTS;
		recomputeUIBaselinesFromActiveBrush();
		syncGuiFromConfig();
		if (isVerbose) println("gConfig.pathMode = "+ gConfig.pathMode.toString());
	} 

	public void rdpEpsilonSlider_changed(GSlider source, GEvent event) { 
		if (!isEditable()) return;
		if (guiSyncing) return;
		/// if (mode != Mode.DRAW_EDIT_GRANULAR) return;
		if (activeBrush == null) return;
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
		/// if (mode != Mode.DRAW_EDIT_GRANULAR) return;
		if (activeBrush == null) return;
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
		if (activeBrush == null) return;
		gConfig.hopMode = GestureGranularConfig.HopMode.FIXED;
		recomputeUIBaselinesFromActiveBrush();
		syncGuiFromConfig();
		if (isVerbose) println("gConfig.hopMode = "+ gConfig.hopMode);
	} 
	
	public void burstSlider_changed(GSlider source, GEvent event) {
		if (!isEditable()) return;
		if (guiSyncing) return;
		if (drawingMode != DrawingMode.DRAW_EDIT_GRANULAR) return;
		if (activeBrush == null) return;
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
				timingDragStartValue = envDuration;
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
			if (value == envDuration) return;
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

	// currently not used
	public void arcLengthTimeOption_clicked(GOption source, GEvent event) {
		if (!isEditable()) return;
		if (guiSyncing) return;
		gConfig.useArcLengthTime  = source.isSelected();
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
		envDuration = value;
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
		if (raw == envDuration) return;
		int quant = TimingScale.ENV_DURATION.quantize(raw);
		if (quant != raw) TimingScale.ENV_DURATION.write(source, quant);
		setEnvelopeDurationMs(quant);
		if (event == GEvent.RELEASED) if (isVerbose) println("gConfig.envDurationMs = "+ gConfig.envDurationMs);
	}


	public void fitToBrush_clicked(GCheckbox source, GEvent event) {
		if (!isEditable()) return;
		if (guiSyncing) return;
		if (drawingMode == DrawingMode.DRAW_EDIT_GRANULAR) return;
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
		case "Pluck"      : return new ADSRParams(1.0f, 0.005f, 0.18f, 0.0f, 0.12f);   
        // medium fast attack, medium decay to 0.15, short tail 
		case "Soft"       : return new ADSRParams(1.0f, 0.020f, 0.60f, 0.15f, 0.25f);   
		// sharp attack, fast decay to 0.1, short tail
        case "Percussion" : return new ADSRParams(1.0f, 0.002f, 0.20f, 0.10f, 0.18f);   
        // trapezoid, medium tail
		case "Fade"       : return new ADSRParams(1.0f, 0.05f, 0.0f, 1.0f, 0.50f);      
        // soft attack, medium decay, medium long tail
		case "Swell"      : return new ADSRParams(1.0f, 0.90f, 0.40f, 0.70f, 0.90f);    
        // long attack, slight decay, long tail
		case "Pad"        : return new ADSRParams(1.0f, 1.40f, 0.60f, 0.85f, 1.80f);    
        // fast attack, fast decay to 0.75, medium tail
		default           : return new ADSRParams(1.0f, 0.01f, 0.15f, 0.75f, 0.25f);    
		}
	}

	static boolean nearlyEqual(float a, float b) {
		return Math.abs(a - b) < 0.0001f;
	}

	static boolean envEquals(ADSRParams a, ADSRParams b) {
		if (a == b) return true;
		if (a == null || b == null) return false;
		return nearlyEqual(a.getMaxAmp(), b.getMaxAmp())
			&& nearlyEqual(a.getAttack(),   b.getAttack())
			&& nearlyEqual(a.getDecay(),    b.getDecay())
			&& nearlyEqual(a.getSustain(), b.getSustain())
			&& nearlyEqual(a.getRelease(),  b.getRelease());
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
		return "A " + nf(env.getAttack(),   0, 3)
			 + "  D " + nf(env.getDecay(),    0, 3)
			 + "  S " + nf(env.getSustain(), 0, 3)
			 + "  R " + nf(env.getRelease(),  0, 3);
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
			int envDurSafe = TimingScale.ENV_DURATION.clamp(envDuration);
			boolean isSamplerDefaultContext = activeBrush == null
					&& drawingMode == DrawingMode.DRAW_EDIT_SAMPLER;
			int envDurShown = isSamplerDefaultContext
					? envDurSafe
					: ((gConfig.envDurationMs == 0) ? envDurSafe : gConfig.envDurationMs);
			envDurShown = TimingScale.ENV_DURATION.clamp(envDurShown);
			boolean isSamplerContext = activeBrush instanceof SamplerBrush
					|| isSamplerDefaultContext;
			if (isSamplerContext) {
				envDuration = envDurShown;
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
	
	void resetEditPanelDefaults() {
		if (!isEditable()) return;
		activeBrush = null;
		activeGranularBrush = null;
		activeGranularIndex = -1;
		activeSamplerBrush = null;
		activeSamplerIndex = -1;
		baselineCount = 0;
		baselineDurationMs = 0;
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
			setActiveBrush(brush);
			syncDrawingModeToBrush(brush);
		} else if (brush == activeBrush) {
			recomputeUIBaselinesFromActiveBrush();
			syncGuiFromConfig();
		}
	}
	
	
	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                          EXPERIMENTAL                          */
	/*                                                                */
	/*----------------------------------------------------------------*/
	
	
	/**
	 * Print suggested values for optimizing grain overlap for a brush. 
	 * 
	 * @param alpha
	 */
	void printGOptHints(float alpha) {
		if (activeBrush == null) return;

		GestureGranularConfig snap = activeBrush.snapshot();
		GestureSchedule schedule = scheduleBuilder.build(activeBrush.curve(), snap, audioOut.sampleRate());
		if (schedule == null || schedule.isEmpty()) {
			System.out.println("---- Granular OptHints [activeBrush] ----");
			System.out.println("No schedule / empty schedule.");
			System.out.println("----------------------------------------");
			return;
		}

		// Use the ACTUAL N and T produced by the builder
		int Nactual = schedule.points.size();

		// Duration from schedule times (robust to whether builder used drag time, target time, clamping, etc.)
		float[] tMs = schedule.timesMs;
		float t0 = tMs[0];
		float t1 = tMs[tMs.length - 1];
		float TactualMs = Math.max(0f, t1 - t0);

		// If you normally normalize/enforce for playback, do the same here so the debug matches playback.
		// (Optional but recommended)
		float[] norm = GestureSchedule.normalizeTimesToStartAtZero(tMs);
		GestureSchedule.enforceNonDecreasing(norm);
		TactualMs = norm[norm.length - 1] - norm[0];
		
		float S = PACurveUtility.pathLength(schedule.points);
		float Tsec = schedule.durationMs() / 1000f;
		float hsec = snap.hopLengthSamples / audioOut.sampleRate();
		float dHop = (S / Tsec) * hsec;   // px per hop
		float targetSpacingPx = dHop * alpha;     // or 0.75*dHop, etc.
		if (isDebugging) {
			println("-- path length px = "+ S);
			println("-- dHop = "+ dHop +", alpha = "+ alpha);
			println("-- targetSpacingPx = "+ targetSpacingPx);
		}
		
		StringBuffer info = new StringBuffer();
		this.optGrainCount = calcGranularOptHints(
				"activeBrush",
				Nactual,
				TactualMs,
				snap.hopLengthSamples,
				snap.grainLengthSamples,
				audioOut.sampleRate(),
				(ArrayList<PVector>) schedule.points,
				targetSpacingPx,   // d0
				1.0f,   // wt
				0.25f,   // ws
				info
				);
		if (isDebugging) println(info.toString());
	}

	/**
	 * Calculate optimal configuration settings for a granular brush. 
	 * 
	 * @return optimal number of samples if time duration is kept as is
	 */
	public int calcGranularOptHints(
			String tag,
			int N, float Tms,
			int hopSamples, int grainLenSamples,
			float sr,
			List<PVector> scheduledPoints,   // the list you will actually schedule
			float targetSpacingPx, float wt, float ws,
			StringBuffer sb
			) {
		// ---- GUI ranges ----
		final int   RESAMPLE_MIN = 2,    RESAMPLE_MAX = 2048;
		final float DUR_MIN_MS   = 50f,  DUR_MAX_MS   = 16000f; // bump from 10000 -> 16000 if desired

		// Path length in px
		float S = PACurveUtility.pathLength(scheduledPoints);

		// Guard rails
		N = Math.max(RESAMPLE_MIN, Math.min(RESAMPLE_MAX, N));
		Tms = Math.max(DUR_MIN_MS, Math.min(DUR_MAX_MS, Tms));

		float T = Math.max(0.001f, Tms / 1000f);
		float h = hopSamples / sr;        // seconds
		float hopMs = 1000f * h;

		int Nm1 = Math.max(1, N - 1);
		float dtMs = Tms / Nm1;
		float r = dtMs / hopMs;           // dt/hop ratio
		float dsPx = (S > 0 ? S / Nm1 : Float.NaN);

		// Time-opt formulas
		float ToptRawMs = 1000f * (Nm1 * h);
		int NoptRaw = 1 + Math.max(1, Math.round((T * sr) / hopSamples));

		// Clamp to widget ranges
		float ToptMs = Math.max(DUR_MIN_MS, Math.min(DUR_MAX_MS, ToptRawMs));
		int Nopt = Math.max(RESAMPLE_MIN, Math.min(RESAMPLE_MAX, NoptRaw));

		// Compromise N* (time+space)
		int NstarRaw = -1, Nstar = -1;
		if (S > 0 && targetSpacingPx > 0 && (wt > 0 || ws > 0)) {
			float numer = wt * T * T + ws * S * S;
			float denom = wt * T * h + ws * S * targetSpacingPx;
			if (denom > 1e-9f) {
				float xStar = numer / denom; // x = N-1
				NstarRaw = 1 + Math.max(1, Math.round(xStar));
				Nstar = Math.max(RESAMPLE_MIN, Math.min(RESAMPLE_MAX, NstarRaw));
			}
		}

		float overlapPct = Float.NaN;
		if (grainLenSamples > 0) overlapPct = 100f * (1f - hopSamples / (float)grainLenSamples);

		String densityWord = (r > 1.25f) ? "SPARSE" : (r < 0.80f ? "DENSE" : "OK");
		
		// construct informative StringBuffer
		sb.append("\n---- Granular OptHints" + (tag == null ? "" : " [" + tag + "]") + " ----\n");
		sb.append("Current: N=" + N + "  Tms=" + fmt(Tms, 2) +
				"  hop=" + hopSamples + " samp (" + fmt(hopMs, 3) + " ms)" +
				"  grain=" + grainLenSamples + " samp  sr=" + fmt(sr, 1) +"\n");
		sb.append("Timing:  avg dt≈" + fmt(dtMs, 3) + " ms  dt/hop≈" + fmt(r, 2) + "  => " + densityWord +"\n");
		if (!Float.isNaN(dsPx)) sb.append("Space:   pathLen≈" + fmt(S, 2) + " px  avg ds≈" + fmt(dsPx, 3) + " px");
		if (!Float.isNaN(overlapPct)) sb.append("Overlap: ≈" + fmt(overlapPct, 1) + "% (1 - H/L)\n");
		sb.append("If keep N:  Topt≈" + fmt(ToptRawMs, 2) + " ms" +
				(ToptMs != ToptRawMs ? "  (clamped→" + fmt(ToptMs, 2) + ")" : ""));
		sb.append("\n");
		sb.append("If keep T:  Nopt≈" + NoptRaw +
				(Nopt != NoptRaw ? "  (clamped→" + Nopt + ")" : ""));
		sb.append("\n");
		if (Nstar > 0) {
			sb.append("Compromise (wt=" + fmt(wt,3) + ", ws=" + fmt(ws,3) + ", d0=" + fmt(targetSpacingPx,2) + "px): N*≈" +
					NstarRaw + (Nstar != NstarRaw ? " (clamped→" + Nstar + ")" : ""));
			sb.append("\n");
		}
		// Extra guidance when clamped
		if (NoptRaw > RESAMPLE_MAX && r > 1.25f) {
			sb.append("Note: Nopt exceeds max; likely sparse even at max resample. Consider CURVE_POINTS, shorter T, or smaller hop.\n");
		}
		if (ToptRawMs > DUR_MAX_MS && r > 1.25f) {
			sb.append("Note: Topt exceeds max; consider raising Duration max (you mentioned 16000ms), or increase N / use CURVE_POINTS.\n");
		}
		sb.append("-------------------------------------------");
		
		// optimal number of samples if time is kept as is
		return Nstar;
	}

	static String fmt(float v, int decimals) {
		return String.format("%." + decimals + "f", v);
	}



}
