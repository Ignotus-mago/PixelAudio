package net.paulhertz.pixelaudio.example;

import processing.core.PApplet;
import processing.core.PImage;
import processing.core.PVector;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

//Mama's ever-lovin' blue-eyed PixelAudio library
import net.paulhertz.pixelaudio.*;
import net.paulhertz.pixelaudio.PixelAudioMapper.ChannelNames;
import net.paulhertz.pixelaudio.curves.*;
import net.paulhertz.pixelaudio.schedule.*;
import netP5.NetAddress;
import oscP5.OscMessage;
import oscP5.OscP5;
import net.paulhertz.pixelaudio.granular.*;
import net.paulhertz.pixelaudio.sampler.*;

//audio library
import ddf.minim.*;

//video export library
import com.hamoid.*;


/**
 * Adds networking with UDP to the previous drawing tutorial. 
 * 
 * <p>
 * TutorialOne_04_Network is a copy of {@link TutorialOne_03_Drawing} with networking features added. 
 * Refer to the notes for {@link TutorialOne_03_Drawing} for information about drawing and audio synthesis
 * in TutorialOne_04_Network. Here, we're going to explain just the networking features.
 * </p>
 * <figure>
 * <img src="doc-files/tutorialone_04_network.jpg" alt="TutorialOne_04_Network Screen" width="768" height="512"/>
 * <figcaption>TutorialOne_04_Network sketch in background, Max app in foreground. Open image in a new tab to see full size.</figcaption>
 * </figure>
 * <p>
 * TutorialOne_04_Network is designed to work with a Max patch, {@code simpleAudioIO.maxpat}, which is 
 * included in the example code for PixelAudio. The simpleAudioIO patch is designed to process 
 * audio output from TutorialOne_04_Network and to respond to UDP messages from TutorialOne_04_Network. 
 * We'll discuss the audio setup first, for MacOS (something similar can be done in the Windows OS). 
 * You can use the audio signal flow without using UDP. It's handy for situations where you want to
 * add a layer of audio processing and it will function with many audio applications besides Max. 
 * Next, we'll discuss UDP network messaging. Finally we'll look at the {@code PANetworkClientINF} interface
 * and its implementation in {@code NetworkDelegate}, an inner class of TutorialOne_04_Network. 
 * </p>
 * <h2>Audio Setup with Blackhole in MacOS</h2>
 * <p>
 * Using the System Settings for Sound in MacOS and the BlackHole audio routing tool 
 * (https://existential.audio/blackhole/), you can set up a wide range of inputs and outputs, 
 * depending on your system software and hardware. Here's how to route between this sketch
 * and Max. 
 * </p>
 * <ol>
 *   <li>Open simpleAudioIO.maxpat (in the "examples_data" directory) in Max.</li>
 *   <li>Open MacOS System Settings control panel and select the Sound tab.</li>
 *   <li>In the Input and Output section, select BlackHole 16ch as the Output.</li>
 *   <li>If you have an external audio input device, set that to you Input.</li>
 *   <li>In the Max Audio Status control panel, set Input Device to BlackHole 16ch.</li>
 *   <li>In Max, if you have an external audio output device, set that to your Output Device.</li> 
 *   <li>In simpleAudioIO.maxpat in Max, turn on audio processing.</li>
 *   <li>Run TutorialOne_04_Network and play some sounds.</li>
 * </ol>
 * <h2>UDP: User Datagram Protocol</h2>
 * <p>UDP (User Datagram Protocol) is a network communications protocol that is apt for 
 * sending relatively short, real-time messages over a network. In Processing, it is implemented
 * with external libraries. I'm using the oscP5 library by Andreas Schlegel, which is included
 * in Processing's Contributed Libraries. You can install it with the Sketch -> Import Library...
 * -> Manage Libraries... menu command in Processing. UDP requires an IP address and a port
 * number to enable communications. In this example, we use 127.0.0.1 as the IP address. 
 * The address 127.0.0.1 is the standard address for IPv4 loopback traffic, i.e., for services
 * running on the host computer. If you are communicating with a remote computer, you will need
 * the IP address for that computer and your own, either on the local area network or on the 
 * internet, if the addresses are static. We're using ports 7400 and 7401. TutorialOne_04_Network 
 * sends messages out on port 7400. The Max application simpleAudioIO receives messages on 7400,
 * using the udpreceive objects. It sends messages to TutorialOne_04_Network via IP address 
 * 127.0.0.1 on port 7401 using the udpsend object. TutorialOne_04_Network receives messages 
 * over port 7401. See the examples for oscP5 in Processing for more information. 
 * </p>
 * <h2>PANetworkClientINF and NetworkDelegate</h2>
 * <P>Since UDP communications are independent of the PixelAudio library, they are implemented in the 
 * example code, not in the library. The {@code PANetworkClientINF} interface is included in the example software. 
 * It defines the methods that an implementing class must provide:  
 * </p>
 * <ul>
 *   <li>public PixelAudioMapper getMapper();</li>
 *   <li>public int playSample(int samplePos);</li>
 *   <li>public void {@code playPoints(ArrayList<PVector> pts);}</li>
 *   <li>public void parseKey(char key, int keyCode);</li>
 *   <li>public void controlMsg(String control, float val);</li>
 *   <li>public PApplet getPApplet();</li>
 * </ul>
 * <p>If you are running Processing in an IDE like Eclipse, the PApplet class you create should implement 
 * PANetworkClientINF and provide these methods. In Processing, the PApplet host class doesn't provide
 * a way to implement an interface directly, but you can still provide all the required methods and
 * create a network delegate to handle UDP communications. In TutorialOne_04_Network we use the 
 * {@code NetworkDelegate} subclass. In Eclipse, NetworkDelegate's constructors require a 
 * PANetworkClientINF object as their first argument. In Processing, the constructors should require
 * an instance of your PApplet class, which is indicated with the name of your application.</p>
 * <ul>
 *   <li>Eclipse:    {@code NetworkDelegate(PANetworkClientINF app, String remoteFromAddr, String remoteToAddr, int inPort, int outPort)}</li>
 *   <li>Processing: {@code NetworkDelegate(TutorialOne_04_Network app, String remoteFromAddr, String remoteToAddr, int inPort, int outPort)}</li>
 * </ul>
 * <h2>Messages and Methods</h2>
 * <p>To find the points at which networking code is implemented in methods in this sketch, 
 * search for "// *****]]] NETWORKING [[[***** //". 
 * The NetworkDelegate class provides a number of messaging methods, each prefaced with "oscSend". 
 * For receiving remote messages, it calls oscP5's "plug" method (in {@link NetworkDelegate#initOscPlugs() initOscPlugs}) 
 * to link incoming messages to local methods. In addition, it provides some boolean toggles, such as
 * {@code isNetSendDrawingPoints}, to turn features on or off at various points in the 
 * TutorialOne_04_Network code--if you aren't going to use data, don't send it. 
 * In this sketch, we don't implement all the available methods and messages. We concentrate on:
 * </p>
 * <ul>
 * <li>sending mouse coordinates and audio buffer position to simpleAudioIO</li>
 * <li>turning Max reverb on or off with the ']' or '[' keys (we've left '{' and '}' open in simpleAudioIO)</li>
 * <li>changing Max reverb settings with 'q' or 'Q' keys</li>
 * </ul>
 * <p>See NetworkDelegate comments for more information. There is quite a lot more that can be accomplished
 * with UDP communications. In my collaborations with composer Christopher Walczak, it's been very useful
 * in performances where we use mouse position to control objects in Max or trigger brushstrokes to send 
 * control values to Max. It's not an integral part of PixelAudio, but I will post useful examples as
 * I chance to develop them. 
 * </p>
 * <div>
 * <pre>
 * Here are the key commands for this sketch:
 * 
 * Press UP ARROW to increase audio gain by 3 dB.
 * Press DOWN ARROW to decrease audio gain by 3 dB.
 * Press RIGHT ARROW to increase Sampler audio gain by 3 dB.
 * Press LEFT ARROW to decrease Sampler audio gain by 3 dB.
 * Press SHIFT-RIGHT ARROW to increase Granular audio gain by 3 dB.
 * Press SHIFT-LEFT ARROW to decrease Granular audio gain by 3 dB.
 * Press ' ' (spacebar) to trigger a brush if we're hovering over a brush, otherwise trigger a point event.
 * Press '1' to set brushstroke under cursor to PathMode ALL_POINTS.
 * Press '2' to set brushstroke under cursor to PathMode REDUCED_POINTS.
 * Press '3' to set brushstroke under cursor to PathMode CURVE_POINTS.
 * Press 't' to set brushstroke under cursor to use Sampler or Granular synth.
 * Press 'f' to set brushstroke under cursor to FIXED hop mode for granular events.
 * Press 'g' to set brushstroke under cursor to GESTURE hop mode for granular events.
 * Press 'y' to select granular or sampler synth for click response.
 * Press 'r' to select long or short grain duration .
 * Press 'b' to toggle between long burst grains and short burst grains.
 * Press 'B' to toggle between long and short granular point event duration.
 * Press 'p' to jitter the pitch of granular gestures.
 * Press 'P' to adjust pitch of current brushstroke.
 * Press '.' to increment epsilon value of current brush (reduced points decrease).
 * Press ',' to decrement epsilon value of current brush (reduced points increase).
 * Press '&gt;' to increment curve steps value of current brush.
 * Press '&lt;' to decrement curve steps value of current brush.
 * Press 'n' to change the Sampler noise reduction profile.
 * Press 'N' to normalize the audio buffer to -6.0dB.
 * Press 'e' to change the envelope we're using .
 * Press 'E' to toggle whether we adjust envelope duration in relation to gesture duration.
 * Press 'D' to toggle between long and short Sampler point envelope duration.
 * Press 'a' to  start or stop animation (bitmap rotation along the signal path).
 * Press 'd' to toggle play audio on new brush .
 * Press 'c' to apply color from image file to display image.
 * Press 'k' to toggle Color Path.
 * Press 'j' to turn audio and image blending on or off.
 * Press 'L' or 'l' to determine whether to load a new file to both image and audio or not.
 * Press 'o' or 'O' to open an audio or image file and load to image or audio buffer or both.
 * Press 's' to save display image to a PNG file.
 * Press 'S' to save audio buffer to a .wav file.
 * Press 'w' to write the image HSB Brightness channel to the audio buffer as transcoded sample values .
 * Press 'W' to write the signal data to sourceImage as transcoded grayscale values.
 * Press 'x' to delete the current active brush shape or the oldest brush shape.
 * Press 'X' to delete the most recent brush shape.
 * Press 'u' to mute audio.
 * Press 'V' to record a video.
 * Press '=' to send UDP message to Max (simpleAudioIO.maxpat): reverb ON.
 * Press '-' to send UDP message to Max (simpleAudioIO.maxpat): reverb OFF.
 * Press '+' to send UDP message to Max (simpleAudioIO.maxpat): unused.
 * Press '_' to send UDP message to Max (simpleAudioIO.maxpat): unused.
 * Press 'q' to send UDP message to Max (simpleAudioIO.maxpat): small reverb settings.
 * Press 'Q' to send UDP message to Max (simpleAudioIO.maxpat): big reverb settings.
 * Press 'h' or 'H' to show help message in the console.
 * </pre>
 * </div>
 * 
 * <p>See {@link net.paulhertz.pixelaudio.sampler.PASamplerInstrumentPool PASamplerInstrumentPool} or
 * Issue #45 <a href="https://github.com/Ignotus-mago/PixelAudio/issues/45">Noise in Sampler Instruments</a> 
 * for information about suggested {@code poolSize} and {@code maxVoices} usage with PASamplerInstrumentPool.</p>
 * 
 * 
 */
public class TutorialOne_04_Network extends PApplet implements PANetworkClientINF {
	
	
	/* ------------------------------------------------------------------ */
	/*                       PIXELAUDIO VARIABLES                         */
	/* ------------------------------------------------------------------ */
	
	PixelAudio pixelaudio;     // our shiny new library
	MultiGen multigen;         // a PixelMapGen that links together multiple PixelMapGens
	int genWidth = 512;        // width of multigen PixelMapGens
	int genHeight = 512;       // height of  multigen PixelMapGens
	PixelAudioMapper mapper;   // object for reading, writing, and transcoding audio and image data
	int mapSize;               // size of the display bitmap, audio signal, wavesynth pixel array, mapper arrays, etc.
	// sourceImage is a reference image set when you load a new file or visualize the audio signal
	private PImage sourceImage; // cached zero-shift image before path coloring
	PImage baseImage;          // animation base derived from sourceImage
	private boolean colorPath = true;
	// mapImage can change, and often does so with reference to the stable baseImage, for example when animating
	PImage mapImage;           // image for display, may be animated
	PixelAudioMapper.ChannelNames chan = ChannelNames.ALL;    // also try ChannelNames.L (HSB brightness channel)
	int[] spectrum;              // array of spectral colors
	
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
    boolean isBlending = false;     // flags blending of newly opened audio or image file with display/buffer 

	// path to the shared example files data
	String daPath;
    String daFile = "Saucer/Saucer_mixdown.wav";


    /* ------------------------------------------------------------------ */
	/*                          AUDIO VARIABLES                           */
	/* ------------------------------------------------------------------ */
	
	/*
	 * Audio playback support is added with the audio variables and audio methods. 
	 * You will also need the ADSRParams, PASamplerInstrument, PASamplerInstrumentPool
	 * and TimedLocation classes. In setup(), call initAudio(), then add
	 * a mousePressed() method that calls audioMousePressed(mouseX, mouseY)
	 * and call runTimeArray() in your draw method. 
	 */

	// ====== Minim audio library ====== //
    
	Minim minim;					// library that handles audio 
	AudioOutput audioOut;			// line out to sound hardware
	float outputGain = 0.0f;        // gain setting for audio output, decibels
	boolean isBufferStale = false;	// flags that audioBuffer needs to be reset, not used in TutorialOneDrawing
	float sampleRate = 48000;       // target audio engine rate used to configure audioOut
	float fileSampleRate;           // sample rate of most recently opened file (before resampling)
	float bufferSampleRate;         // sample rate of playBuffer: fileSampleRate when not resampled, audioOut.sampleRate() when resampled
	boolean doResample = true;      // if true, resample audio from files whose sampling rate != audioOut.sampleRate()
	float[] audioSignal;			// the audio signal as an array of floats
	MultiChannelBuffer playBuffer;	// a buffer for playing the audio signal
	int samplePos;                  // an index into the audio signal, selected by a mouse click on the display image
	int audioLength;				// length of the audioSignal, same as the number of pixels in the display image

	// ====== Sampler Synth ====== //

	// Sampler Instrument duration and envelopes
	final int noteDuration = 1000;  // average sample synth note duration, milliseconds, for reference
	int envDuration;                // current envelope duration
	final int shortPointDurationMs = 250;
	final int longPointDurationMs = noteDuration;
	boolean useLongSamplerPointDuration = true;
	int samplerPointDurationMs = longPointDurationMs;
	boolean isAdjustEnvelope = true;    // if true, adjust envelope duration based on gesture duration
    String[] envPresets = {"Soft", "Percussion", "Pad", "default"};    // envelope presets
    int presetIndex = envPresets.length - 1;    // current preset index
    float overlapFactor = 3.0f;     // envelope overlap
    int envMinDurationMs = 40;        // min envelope duration, milliseconds
    int envMaxDurationMs = 1280;      // max envelope duration, milliseconds
    
    // Sampler Instrument setup
	int samplelen;                  // calculated sample synth note length, samples
	float samplerGain = AudioUtility.dbToLinear(-6.0f);    // linear gain for Sampler gesture event
	float samplerPointGain = 0.75f; // linear gain for point events with the Sampler instrument
	boolean isMuted = false;
	PASamplerInstrumentPool pool;   // an allocation pool of PASamplerInstruments
	int poolSize = 8;               // number of sampler instruments for polyphony
	int samplerMaxVoices = 64;      // number of voices for each sampler instrument

	// ADSR and its parameters
	float maxAmplitude = 1.0f;          // set envelopes to 1.0f amplitude, then scale later with audio instrument gain
	// ADSR envelope with maximum amplitude, attack Time, decay time, sustain level, and release time
	ADSRParams defaultEnv = new ADSRParams(maxAmplitude, 0.2f, 0.1f, maxAmplitude * 0.75f, 0.5f);
	// ADSRParams granularEnv = new ADSRParams(maxAmplitude, 0.125f, 0.125f, 0, 0);
	float pitchScaling = 1.0f;          // factor for changing pitch
	float defaultPitchScaling = 1.0f;   // pitch scaling factor
	float lowPitchScaling = 0.5f;       // low pitch scaling, 0.5 => one octave down
	float highPitchScaling = 2.0f;      // high pitch scaling, 2.0 => one octave up
	
    // toggle for sampler events with a "granular" envelope
    boolean useGranularSynth = false;   // which synth do we use for point events (mouse clicks and the like)
    int granEnvDuration = 120;          // envelope duration in ms

    // ====== Granular Synth ====== //
    
    public float[] granSignal;                  // buffer source for granular (defaults to audioSignal)
    public PAGranularInstrument gSynth;         // granular synthesis instrument
    public PAGranularInstrumentDirector gDir;   // director of granular events
    public float granularGain = AudioUtility.dbToLinear(-6.0f);    // linear gain for a granular gesture event
    public float granularPointGain = 1.0f;      // linear gain for a granular point event
    // parameters for granular synthesis
    boolean useShortGrain = false;              // default to short grains, if true
    int longSample = 4096;                      // number of samples for a moderately long grain
    int shortSample = 512;                      // number of samples for a relatively short grain
    int granSamples = useShortGrain ? shortSample : longSample;    // number of samples in a grain window
    int hopSamples = granSamples/4;             // number of samples between each grain in a granular burst
    GestureGranularParams gParamsGesture;       // granular parameters when hopMode == HopMode.GESTURE
    GestureGranularParams gParamsFixed;         // granular parameters when hopMode == HopMode.FIXED
    public int curveSteps = 8;                  // number of steps in curve representation of a brushstroke path
    public int gMaxVoices = 256;                // number of voices managed by a PAGranularInstrument (gSynth)
    boolean useLongBursts = true;               // controls the number of burst grains in a point event or gesture event
    int maxBurstGrains = 8;
    int minBurstGrains = 1;
    int burstGrains = useLongBursts ? maxBurstGrains : minBurstGrains;
	boolean useLongGranularPointDuration = true;
	int granPointDurationMs = longPointDurationMs;
	boolean usePitchedGrains = false;           // detune a granular gesture, if true


    /* ------------------------------------------------------------------ */
	/*                   ANIMATION AND VIDEO VARIABLES                    */
	/* ------------------------------------------------------------------ */
    
    // animation consists of rotating pixels / audio samples along the mapper's "signal path"
    // it's an effect that looks glitchy or hypnotic, depending on your source material
    // you an also use it to shift audio samples with respect to brushstrokes
	
    int shift = 1024;                    // number of pixels to shift the animation
    int totalShift = 0;                  // cumulative shift
    boolean isAnimating = false;         // do we run animation or not?
    boolean oldIsAnimating;              // keep track of animation state when opening a file
    // animation variables for video recording
    int videoSteps = 768;                // how many steps in an animation loop
    boolean isRecordingVideo = false;    // are we recording? (only if we are animating)
    int videoFrameRate = 24;             // frames per second
    int step;                            // number of current step in animation loop
    VideoExport videx;                   // hamoid library class for video export (requires ffmpeg)
    

    /* ------------------------------------------------------------------ */
	/*                         DRAWING VARIABLES                          */
	/* ------------------------------------------------------------------ */
	
	/*
	 * Drawing uses classes in the package net.paulhertz.pixelaudio.curves to store gesture data
	 * and draw Bezier curves and lines. It also provides very basic brushstroke modeling code. 
	 * Unlike most of the code in PixelAudio, which avoids dependencies on Processing, the 
	 * curves.* classes interface with Processing to draw to PApplets and PGraphics instances. 
	 * See the CurveMaker class for details of how drawing works. Because CurveMaker also stores
	 * timing data for each point it stores, it can reproduce gestures as audio events. 
	 */
	    
    PACurveMaker curveMaker;             // a PACurveMaker instance for use when drawing a new brushstroke
    public boolean isDrawMode = false;   // flag that drawing is enabled
    public float epsilon = 4.0f;         // variable that controls point reduction in PACurveMaker
    
    public PVector currentPoint = new PVector(-1, -1);  // point to add to brushstroke points
    public ArrayList<PVector> allPoints; // in-progress brushstroke points
    public ArrayList<Integer> allTimes;  // in-progress brushstroke times
    public int startTime;                // in-progress brushstroke start time
    
    public int dragColor = color(233, 199, 89, 128);    // color of line while dragging the mouse
    public float dragWeight = 8.0f;                     // line weight

    public int polySteps = 5;                           // polygon steps for brush, used by PACurveMaker

    public ArrayList<AudioBrushLite> brushes;           // a list of AudioBrushLite, a class that wraps a PACurveMaker and a BrushConfig
    // Hover + selection
    public AudioBrushLite hoverBrush = null;            // brush the mouse is over, if there is one
    public int hoverIndex = -1;                         // index of the brush in the brushes list
    public AudioBrushLite activeBrush = null;           // “selected” brush (optional but useful)

    // ====== Visual styling for brushstrokes ====== //
    
    int readyBrushColor = color(34, 89, 55, 233);       // color for a brushstroke when available to be clicked
    int hoverBrushColor = color(144, 89, 55, 233);      // color for brushstroke under the cursor
    int selectedBrushColor = color(233, 199, 144, 233); // color for the selected (clicked or currently active for editing) brushstroke
    
	int readyBrushColor1 = color(34, 55, 89, 178);		// color for a brushstroke when available to be clicked
	int hoverBrushColor1 = color(55, 89, 144, 178);     // color for brushstroke under the cursor
	int selectedBrushColor1 = color(199, 123, 55, 233);	// color for the selected (clicked or currently active for editing) brushstroke
	int readyBrushColor2 = color(55, 34, 89, 178);		// color for a brushstroke when available to be clicked
	int hoverBrushColor2 = color(89, 55, 144, 178);     // color for brushstroke under the cursor
	int selectedBrushColor2 = color(123, 199, 55, 233);	// color for the selected (clicked or currently active for editing) brushstroke

	int lineColor = color(233, 220, 178);               // brushstroke interior line color
	int dimLineColor = color(178, 168, 136);            // brushstroke interior line color, dimmed
	int circleColor = color(233, 178, 144);             // brushstroke interior point color
	int dimCircleColor = color(178, 168, 136);          // brushstroke interiro point color, dimmed

    // TimedLocation events
    public ArrayList<SamplerBrushEvent> samplerTimeLocs;    // a list of timed events for Sampler brushes
	ArrayList<TimedLocation> pointTimeLocs;             // a list of timed events for mouse clicks
	ArrayList<TimedLocation> grainTimeLocs;             // a list of timed events for Granular brushes
    int animatedCircleColor = color(233, 220, 199);     // color for animated circles when playing audio   

    PABoundsPolicy.PABoundaryMode boundaryMode = PABoundsPolicy.PABoundaryMode.CLIP;
    PABoundsPolicy boundsPolicy;

    /* ------------------------------------------------------------------ */
	/*                       INTERACTION VARIABLES                        */
	/* ------------------------------------------------------------------ */

    // ====== Minimal gesture + audio synthesis configuration ====== //
    // GesturePlayground example provides a complete configuration model with the GestureGranularConfig class
    
    /** Select PACurveMaker gesture points model. */
    public enum PathMode { ALL_POINTS, REDUCED_POINTS, CURVE_POINTS }    
    /** Select audio synthesis model */
    public enum BrushOutput { SAMPLER, GRANULAR } 
    /** Select audio gesture sequence timing model. */
    public enum HopMode { GESTURE, FIXED }

    /**
     * Defines the curve drawing model for a brush using PACurveMaker. 
     */
    public static final class BrushConfig {
    	/** PathMode for drawing */
        public PathMode pathMode = PathMode.ALL_POINTS;
    	/** Point reduction parameter */
        public float rdpEpsilon = 4.0f;
    	/** Number of polygon segments in a curve */
        public int curveSteps = 8;
        // leave room for future compatibility
    }

    /**
     * A light-weight version of the AudioBrush class for combining gestures and
     * audio synthesis. AudioBrushLite combines PACurveMaker gesture and curve
     * modeling with basic audio synthesis parameters. AudioBrush, introduced in
     * TutorialOne_05_GesturePlayground, exposes most of the parameters used for 
     * granular synthesis in PixelAudio, along with a many of the brush and gesture
     * settings available in PACurveMaker. 
     */
    public static final class AudioBrushLite {
    	/** PACurveMaker instance stores point and time data, provides drawing and scheduling methods  */
    	private final PACurveMaker curve;
    	/** Configuration variables for drawing */
        private final BrushConfig cfg;
        /** Audio output variable */
        private BrushOutput output;
    	/** For granular instrument, timing model */
        private HopMode hopMode;
        /** Pitch scaling */
        private float pitchRatio = 1.0f;

        public AudioBrushLite(PACurveMaker curve, BrushConfig cfg, BrushOutput output, HopMode hopMode) {
            this.curve = curve;
            this.cfg = cfg;
            this.output = output;
            this.hopMode = hopMode;
            this.pitchRatio = 1.0f;
        }
        public PACurveMaker curve() { return curve; }
        public BrushConfig cfg() { return cfg; }
        public BrushOutput output() { return output; }
        public void setOutput(BrushOutput out) { this.output = out; }
        public float pitchRatio() { return pitchRatio; }
        public void setPitchRatio(float newRatio) { this.pitchRatio = newRatio; }
        public HopMode hopMode() { return hopMode; }
        public void setHopMode(HopMode hop) { this.hopMode = hop; }
        
    }

    /**
     *  A class to store a hit-test result, recording an AudioBrushLite instance and its index in brush list.
     */
    public static final class BrushHit {
        public final AudioBrushLite brush;
        public final int index;
        public BrushHit(AudioBrushLite brush, int index) {
            this.brush = brush;
            this.index = index;
        }
    }
    
	// *****]]] NETWORKING [[[***** //
	NetworkDelegate nd;
	boolean isUseNetworkDelegate = false;
	boolean isNetSendDrawingPoints = true;
	boolean isNetSendOutsideBrushPoints = true;
	boolean isNetSendBrushTriggers = false;
	boolean isNetSendFileInfo = false;
	boolean isNetSendGestures = false;
    
	// application settings
    
    boolean doPlayOnNewBrush = true;
	boolean shiftIsDown = false;


	boolean isVerbose = true;       // set to true to get application feedback in console
	boolean isDebugging = false;    // set to true to get debugging output to console

	/* ------------- BEGIN APPLICATION METHODS ------------- */


	public static void main(String[] args) {
		PApplet.main(new String[] { TutorialOne_04_Network.class.getName() });
	}

	public void settings() {
		size(3 * genWidth, 2 * genHeight);
	}
	
	public void setup() {
		daPath = sketchPath("examples/examples_data") + File.separator;
		// set a standard animation framerate
		frameRate(24);
		// 1. Initialize our library.
		pixelaudio = new PixelAudio(this);
		// 2. create a PixelMapGen object with dimensions equal to the display window.
		//   the call to "hilbertLoop3x2(genWidth, genHeight)" produces a MultiGen that is 3 * genWidth x 2 * genHeight, 
		//   where genWidth == genHeight and genWidth is a power of 2 (a restriction on Hilbert curves)
		//
		// multigen = HilbertGen.hilbertLoop3x2(genWidth, genHeight);
		//
		//   Here's an alternative multigen that is good for visualizing audio location within the image
		//   It reads left to right, top to bottom, like a musical score. I've divided it 12 x 8, but 6 x 4 is good, too.
		//
		multigen = HilbertGen.hilbertRowOrtho(12, 8, width/12, height/8);
		// 3. Initialize a PixelAudioMapper with multigen
		mapper = new PixelAudioMapper(multigen);
		// area of the PixelAudioMapper == number of pixels in display == number of samples in audio buffer
		mapSize = mapper.getSize();
		// initialize the boundary policy for keeping points and indices in bounds
		boundsPolicy = PABoundsPolicy.fromWidthHeight(mapper.getWidth(), mapper.getHeight(), boundaryMode);
		// create an array of rainbow colors with mapSize elements
		spectrum = getColors(mapSize);
		// 4. create image for display
		initImages();
		// 5. set up the audio environment and variables
		initAudio();
		// 6. set up the drawing environment and variables
		initDrawing();
		// 7. set up networking 
	    // *****]]] NETWORKING [[[***** //
		isUseNetworkDelegate = true;
		initNetwork();
		// 8. output a help message to the console
		showHelp();
		// preload files, parameters will vary with the system where we're running
		preloadFiles(daPath, daFile);    // handy when debugging, too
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
		colorMode(HSB, colorWheel.length, 100, 100); // create colors in the HSB color space, giving hue a very wide range
		for (int i = 0; i < colorWheel.length; i++) {
			colorWheel[i] = color(i, 50, 70); // fill our array with colors, gradually changing hue
		}
		popStyle(); // restore styles, including the default RGB color space
		return colorWheel;
	}
	
	/**
	 * Initializes a neutral gray source for the path-colored animation base.
	 * MapImage handles the color data for mapper and also serves as our display image.
	 * BaseImage is intended as a reference image that typically only changes when you load a new image.
	 */
	public void initImages() {
		mapImage = createImage(width, height, ARGB);
		mapImage.loadPixels();
		Arrays.fill(mapImage.pixels, color(128));
		mapImage.updatePixels();
		commitMapImageToBaseImage();
	}
	
	/**
	 * Initializes drawing and drawing interaction variables. 
	 */
	public void initDrawing() {
	    currentPoint = new PVector(-1, -1);    // used for drawing to the display
	    brushes = new ArrayList<>();           // keep track of brushstrokes/gestures
	    hoverBrush = null;                     
	    hoverIndex = -1;
	    activeBrush = null;
	    samplerTimeLocs = new ArrayList<>();   // capture timing data when drawing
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
	 * @param filename    the name of the file
	 */
	public void preloadFiles(String path, String filename) {
		// the audio file we want to open on startup
		File audioSource = new File(path + filename);
		// load the file into audio buffer and Brightness channel of display image (mapImage)
		// if audio is also loaded to the image, will set baseImage to the new image 
		fileSelected(audioSource);
	}

	public void draw() {
		image(mapImage, 0, 0);    // draw mapImage to the display window
		handleDrawing();          // handle interactive drawing and audio events created by drawing
		if (isAnimating) {        // animation is different from windowed buffer
			animate();            // do some animation, here it's just to rotate mapImage.pixels by shift number of pixels
		}
	}
	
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
				isAnimating = oldIsAnimating;
				println("--- Completed video at frame " + videoSteps);
			}
			step = 0;
		} 
		else {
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
	 * Renders a frame of pixel-shifting animation: moving along the signal path, copies baseImage pixels to
	 * mapImage pixels, adjusting the index position of the copy using totalShift --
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
	 * Handles user's drawing actions: draws previously recorded brushstrokes, 
	 * tracks and generates interactive animation and audio events. 
	 */
	public void handleDrawing() {
	    // 1) draw existing brushes
	    drawBrushShapes();
	    // 2) update hover state (pure state update, no action)
	    updateHover();
	    // 3) if in the process of drawing, accumulate points while mouse is held down
	    if (isDrawMode) {
	        if (mousePressed) {
	            addDrawingPoint(clipToWidth(mouseX), clipToHeight(mouseY));
	        }
	        if (allPoints != null && allPoints.size() > 2) {
	            PACurveUtility.lineDraw(this, allPoints, dragColor, dragWeight);
	        }
	    }
	    // 4) run scheduled events
	    runSamplerBrushEvents();
	    runPointEvents();
	    runGrainEvents();
	}
	
	/**
	 * @return a reference to the brushstroke the mouse is over, or null if there's no brushstroke. 
	 */
	BrushHit findHoverHit() {
	    if (brushes == null || brushes.isEmpty()) return null;    // no brushes
	    // check from topmost (end) to bottom (start)
	    for (int i = brushes.size() - 1; i >= 0; i--) {
	        AudioBrushLite b = brushes.get(i);
	        if (mouseInPoly(b.curve().getBrushPoly())) {
	            return new BrushHit(b, i);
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
	 * The built-in mousePressed handler for Processing, clicks are handled in mouseClicked().
	 */
	public void mousePressed() {
	    if (isDrawMode) {
	        initAllPoints();    // start capturing points and times for a brushstroke
	    }
	}
	
	public void mouseDragged() {
		// we don't do anything here, drawing will be handled by the draw() loop
	}
	
	public void mouseReleased() {
	    if (isDrawMode && allPoints != null) {
	        if (allPoints.size() > 2) {
	            initCurveMakerAndAddBrush();    // finalize curve drawing into a new PACurveMaker instance, add a brush
	        }
	        allPoints.clear();                  // clear points accumulated while dragging the mouse
	        // mouseClicked() handles actual clicks
	    }
	}
	
	public void mouseClicked() {
		BrushHit hit = findHoverHit();    // are we over a brush?
		if (hit != null) {                // yes, let's figure out what to do
			activeBrush = hit.brush;      // flag the brush as the activeBrush
			if (activeBrush.output() == BrushOutput.SAMPLER) {
				scheduleSamplerBrushClick(activeBrush);    // Sampler brush clicked event
			} else {
				scheduleGranularBrushClick(activeBrush);   // Granular brush clicked event
			}
		} else {
			// click outside any brush is handled here
			handleClickOutsideBrush(clipToWidth(mouseX), clipToHeight(mouseY));
		}
		// *****]]] NETWORKING [[[***** //
		sendCoordsUDP(mouseX, mouseY);
	}

	/**
	 * Send coordinates and corresponding sample position through network connection.
	 * Coords will be clipped to display and sent with sample index if isNetSendOutsideBrushPoints == true.
	 */
	public void sendCoordsUDP(int x, int y) {
		x = clipToWidth(x);
		y = clipToHeight(y);
		int pos = getSamplePos(x, y);
	    if (nd != null && isNetSendOutsideBrushPoints) nd.oscSendMouseClicked(x, y, pos);
	}

		
	/**
     * Built-in keyPressed handler, forwards events to parseKey.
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
    	}
    	else {
			if (keyCode == UP) {
				adjustAudioGain(shiftIsDown ? 3.0f : 1.0f);
				println("---- audio gain is "+ nf(audioOut.getGain(), 0, 2) +"dB");
			}
			else if (keyCode == DOWN) {
				adjustAudioGain(shiftIsDown ? -3.0f : -1.0f);
				println("---- audio gain is "+ nf(audioOut.getGain(), 0, 2) +"dB");
			}
			else if (keyCode == RIGHT) {				
				if (!shiftIsDown) {
					adjustPoolGain(3.0f);
					println("---- pool gain is "+ nf(pool.getGainDb(), 0, 2) +"dB");					
				} else {
					adjustGranGain(3.0f);
					println("---- granular gain is "+ nf(gDir.getInstrument().getGlobalGainDb(), 0, 2) +"dB");					
				}
			}
			else if (keyCode == LEFT) {
				if (!shiftIsDown) {
					adjustPoolGain(-3.0f);					
					println("---- pool gain is "+ nf(pool.getGainDb(), 0, 2) +"dB");					
				} else {
					adjustGranGain(-3.0f);
					println("---- granular gain is "+ nf(gDir.getInstrument().getGlobalGainDb(), 0, 2) +"dB");					
				}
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
	 * @param key        the key that was pressed, as a char
	 * @param keyCode    keyCode for the key that was pressed
	 */
	public void parseKey(char key, int keyCode) {
		String msg;
		switch(key) {
		case ' ': // (spacebar) trigger a brush if we're hovering over a brush, otherwise trigger a point event
			if (hoverBrush != null) {
				if (hoverBrush.output() == BrushOutput.SAMPLER) {
					scheduleSamplerBrushClick(hoverBrush);    // Sampler brush clicked event
				} else {
					scheduleGranularBrushClick(hoverBrush);   // Granular brush clicked event
				}
			}
			else {
				handleClickOutsideBrush(clipToWidth(mouseX), clipToHeight(mouseY));
				// *****]]] NETWORKING [[[***** //
				sendCoordsUDP(mouseX, mouseY);
			}
			break;
		case '1': // set brushstroke under cursor to PathMode ALL_POINTS
		    // if (activeBrush != null) activeBrush.cfg().pathMode = PathMode.ALL_POINTS;
		    if (hoverBrush != null) hoverBrush.cfg().pathMode = PathMode.ALL_POINTS;
	        println("-- hover brush path mode is now " + PathMode.ALL_POINTS);		    
		    break;
		case '2': // set brushstroke under cursor to PathMode REDUCED_POINTS
		    if (hoverBrush != null) hoverBrush.cfg().pathMode = PathMode.REDUCED_POINTS;
	        println("-- hover brush path mode is now " + PathMode.REDUCED_POINTS);		    
		    break;
		case '3': // set brushstroke under cursor to PathMode CURVE_POINTS
		    if (hoverBrush != null) hoverBrush.cfg().pathMode = PathMode.CURVE_POINTS;
	        println("-- hover brush path mode is now " + PathMode.CURVE_POINTS);		    
		    break;
		case 't': // set brushstroke under cursor to use Sampler or Granular synth
		    if (hoverBrush != null) {
		    	hoverBrush.setOutput(hoverBrush.output() == BrushOutput.SAMPLER ? BrushOutput.GRANULAR : BrushOutput.SAMPLER);
			    hoverBrush.cfg.pathMode = defaultPathModeFor(hoverBrush.output());
		        println("-- hover brush output is now " + hoverBrush.output());
		    }
		    break;
		case 'f': // set brushstroke under cursor to FIXED hop mode for granular events
			if (hoverBrush != null) {
				hoverBrush.hopMode = HopMode.FIXED;
				println("-- hover brush hop mode is now " + hoverBrush.hopMode());
			}
			break;
		case 'g': // set brushstroke under cursor to GESTURE hop mode for granular events
			if (hoverBrush != null) {
				hoverBrush.hopMode = HopMode.GESTURE;
				println("-- hover brush hop mode is now " + hoverBrush.hopMode());
			}
			break;
		case 'y': // select granular or sampler synth for click response
			useGranularSynth = !useGranularSynth;
			String synth = (useGranularSynth) ? "granular." : "sampler.";
			println("-- default synth for click events is "+ synth);
			break;
		case 'r': // select long or short grain duration 
			useShortGrain = !useShortGrain;
			granSamples = useShortGrain ? shortSample : longSample;
			hopSamples = granSamples/4;
			initGranularParams();
			println("-- Granular synth grain length = "+ granSamples +" samples with "+ hopSamples +" samples hop length");
			break;
		case 'b': // toggle between long burst grains and short burst grains
			useLongBursts = !useLongBursts;
			burstGrains = useLongBursts ? maxBurstGrains : 1;
			initGranularParams();
			msg = useLongBursts ? "long bursts of "+ maxBurstGrains : "short bursts of "+ minBurstGrains ;
			println("-- Granular synth uses "+ msg +" grains.");
			break;
		case 'B': // toggle between long and short granular point event duration
			useLongGranularPointDuration = !useLongGranularPointDuration;
			granPointDurationMs = useLongGranularPointDuration ? longPointDurationMs : shortPointDurationMs;
			println("-- granular point duration = " + granPointDurationMs + " ms");
			break;
		case 'p': // jitter the pitch of granular gestures
			usePitchedGrains = !usePitchedGrains;
			msg = (usePitchedGrains) ? " jitter granular pitch." : " steady granular pitch.";
			println("-- Play granular synth with "+ msg);
			break;
		case 'P': // adjust pitch of current brushstroke
			if (hoverBrush == null) return;
			pitchScaling = hoverBrush.pitchRatio();
			if (pitchScaling == defaultPitchScaling) {
				pitchScaling = lowPitchScaling;
			} else if (pitchScaling == lowPitchScaling) {
				pitchScaling = highPitchScaling;
			} else if (pitchScaling == highPitchScaling) {
				pitchScaling = defaultPitchScaling;
			} else {
				pitchScaling = defaultPitchScaling;
			}
			hoverBrush.setPitchRatio(pitchScaling);
			msg = "hover brush pitch scaling set to "+ hoverBrush.pitchRatio();
			println("-- "+ msg);
			break;
		case '.': // increment epsilon value of current brush (reduced points decrease)
			if (hoverBrush != null) {
				float e = hoverBrush.curve.getEpsilon();
				e = e < 32 ? e + 1 : e;
				setBrushEpsilon(hoverBrush, e);
				println("-- epsilon for current brush is "+ hoverBrush.curve.getEpsilon());
			}
			break;
		case ',': // decrement epsilon value of current brush (reduced points increase)
			if (hoverBrush != null) {
				float e = hoverBrush.curve.getEpsilon();
				e = e > 1 ? e - 1 : e;
				setBrushEpsilon(hoverBrush, e);
				println("-- epsilon for current brush is "+ hoverBrush.curve.getEpsilon());
			}
			break;
		case '>': // increment curve steps value of current brush
			if (hoverBrush != null) {
				int cs = hoverBrush.curve.getCurveSteps();
				cs = cs < 32 ? cs + 1 : cs;
				setBrushCurveSteps(hoverBrush, cs);
				println("-- curveSteps for current brush is "+ hoverBrush.curve.getCurveSteps());
			}
			break;
		case '<': // decrement curve steps value of current brush
			if (hoverBrush != null) {
				int cs = hoverBrush.curve.getCurveSteps();
				cs = cs > 1 ? cs - 1 : cs;
				setBrushCurveSteps(hoverBrush, cs);
				println("-- curveSteps for current brush is "+ hoverBrush.curve.getCurveSteps());
			}
			break;
		case 'n': // change the Sampler noise reduction profile
			pool.cycleMixProfile();
			println("-- mix profile is "+ pool.getMixProfile().name());
			break;
		case 'N': // normalize the audio buffer to -6.0dB
			audioSignal = playBuffer.getChannel(0);
			normalize(audioSignal, -6.0f);
			updateAudioChain(audioSignal);
			ensureSamplerReady();
			ensureGranularReady();
		    println("---- normalized");
			break;
		case 'e': // change the envelope we're using 
			presetIndex = (presetIndex + 1) % envPresets.length;
			defaultEnv = envPreset(envPresets[presetIndex]);
			println("-- default envelope is "+ envPresets[presetIndex] +", "+ defaultEnv.toString());
			break;
		case 'E': // toggle whether we adjust envelope duration in relation to gesture duration
			isAdjustEnvelope = !isAdjustEnvelope;
			println("-- isAdjustEnvelope is "+ isAdjustEnvelope);
			break;
		case 'D': // toggle between long and short Sampler point envelope duration
			useLongSamplerPointDuration = !useLongSamplerPointDuration;
			samplerPointDurationMs = useLongSamplerPointDuration ? longPointDurationMs : shortPointDurationMs;
			println("-- Sampler point envelope duration = " + samplerPointDurationMs + " ms");
			break;
		case 'a': //  start or stop animation (bitmap rotation along the signal path)
			isAnimating = !isAnimating;
			println("-- animation is " + isAnimating);
			break;
		case '/': // turn drawing on or off
			// "on" also turns animation off (if you insist, you can try drawing with it on, just press the 'a' key)
			isAnimating = false;
			isDrawMode = !isDrawMode;
			println(isDrawMode ? "----- Drawing is turned on" : "----- Drawing is turned off");
			break;
		case 'd': // toggle play audio on new brush 
			doPlayOnNewBrush = !doPlayOnNewBrush;
			println("-- play audio when creating a new brush is "+ (doPlayOnNewBrush ? "ON" : "OFF"));
			break;
		case 'c': // apply color from image file to display image
			chooseColorImage();
			break;
		case 'k': // toggle reversible path coloring
			setColorPath(!colorPath);
			break;
		case 'j': // turn audio and image blending on or off
			isBlending = !isBlending;
			println("-- isBlending is "+ isBlending);
			break;
		case 'L': case 'l': // determine whether to load a new file to both image and audio or not
			isLoadToBoth = !isLoadToBoth;
			msg = isLoadToBoth ? "loads to both audio and image. " : "loads only to selected format. ";
			println("---- isLoadToBoth is "+ isLoadToBoth +", opening a file "+ msg);
			break;
		case 'o': case 'O': // open an audio or image file and load to image or audio buffer or both
			chooseFile();
			break;
		case 's': // save display image to a PNG file
			saveToImage();
			break;
		case 'S': // save audio buffer to a .wav file
			saveToAudio();
			break;
		case 'w': // write the image HSB Brightness channel to the audio buffer as transcoded sample values 
			copyShiftedToDisplay(sourceImage);
			commitMapImageToAudio();
			println("--->> Wrote image to audio as audio data.");
			break;
		case 'W': // write the signal data to sourceImage as transcoded grayscale values
			commitAudioToSourceImage(PixelAudioMapper.ChannelNames.ALL);
			println("--->> Wrote audio to image as pixel data.");
			break;
		case 'x': // delete the current active brush shape or the oldest brush shape
			if (activeBrush != null) removeHoveredOrOldestBrush();
			break;
		case 'X': // delete the most recent brush shape
			removeNewestBrush();
			break;
		case 'u': // mute audio
			isMuted = !isMuted;
			if (isMuted) {
				audioOut.mute();
			}
			else {
				audioOut.unmute();
			}
			msg = isMuted ? "muted" : "unmuted";
			println("---- audio out is "+ msg);
			break;
		case 'V': // record a video
			// records a complete video loop with following actions:
			// Go to frame 0, turn recording on, turn animation on,
			// record animSteps number of frames. 
		    // not of much use in this sketch, but here to keep code complete
			step = 0;
			renderFrame(step);
			isRecordingVideo = true;
			oldIsAnimating = isAnimating;
			isAnimating = true;
			break;
		// *****]]] NETWORKING [[[***** // key commands for networking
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
		case 'q': // send UDP message to Max (simpleAudioIO.maxpat): small reverb settings
			if (nd != null) {
				nd.oscSendSetnum(1, 0.125f);
				nd.oscSendSetnum(2, 2048.0f);
				nd.oscSendSetnum(3, 0.125f);
				nd.oscSendSetnum(4, 2560.0f);
			}
			break;
		case 'Q': // send UDP message to Max (simpleAudioIO.maxpat): big reverb settings
			if (nd != null) {
				nd.oscSendSetnum(1, 0.3f);
				nd.oscSendSetnum(2, 4096.0f);
				nd.oscSendSetnum(3, 0.3f);
				nd.oscSendSetnum(4, 5120.0f);
			}
			break;
		case 'h': case 'H': // show help message in the console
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
		println(" * Press UP ARROW to increase audio gain by 3 dB.");
		println(" * Press DOWN ARROW to decrease audio gain by 3 dB.");
		println(" * Press RIGHT ARROW to increase Sampler audio gain by 3 dB.");
		println(" * Press LEFT ARROW to decrease Sampler audio gain by 3 dB.");
		println(" * Press SHIFT-RIGHT ARROW to increase Granular audio gain by 3 dB.");
		println(" * Press SHIFT-LEFT ARROW to decrease Granular audio gain by 3 dB.");
		println(" * Press ' ' (spacebar) to trigger a brush if we're hovering over a brush, otherwise trigger a point event.");
		println(" * Press '1' to set brushstroke under cursor to PathMode ALL_POINTS.");
		println(" * Press '2' to set brushstroke under cursor to PathMode REDUCED_POINTS.");
		println(" * Press '3' to set brushstroke under cursor to PathMode CURVE_POINTS.");
		println(" * Press 't' to set brushstroke under cursor to use Sampler or Granular synth.");
		println(" * Press 'f' to set brushstroke under cursor to FIXED hop mode for granular events.");
		println(" * Press 'g' to set brushstroke under cursor to GESTURE hop mode for granular events.");
		println(" * Press 'y' to select granular or sampler synth for click response.");
		println(" * Press 'r' to select long or short grain duration .");
		println(" * Press 'b' to toggle between long burst grains and short burst grains.");
		println(" * Press 'B' to toggle between long and short granular point event duration.");
		println(" * Press 'p' to jitter the pitch of granular gestures.");
		println(" * Press 'P' to adjust pitch of current brushstroke.");
		println(" * Press '.' to increment epsilon value of current brush (reduced points decrease).");
		println(" * Press ',' to decrement epsilon value of current brush (reduced points increase).");
		println(" * Press '>' to increment curve steps value of current brush.");
		println(" * Press '<' to decrement curve steps value of current brush.");
		println(" * Press 'n' to change the Sampler noise reduction profile.");
		println(" * Press 'N' to normalize the audio buffer to -6.0dB.");
		println(" * Press 'e' to change the envelope we're using .");
		println(" * Press 'E' to toggle whether we adjust envelope duration in relation to gesture duration.");
		println(" * Press 'D' to toggle between long and short Sampler point envelope duration.");
		println(" * Press 'a' to  start or stop animation (bitmap rotation along the signal path).");
		println(" * Press 'd' to toggle play audio on new brush .");
		println(" * Press 'c' to apply color from image file to display image.");
		println(" * Press 'k' to toggle Color Path.");
		println(" * Press 'j' to turn audio and image blending on or off.");
		println(" * Press 'L' or 'l' to determine whether to load a new file to both image and audio or not.");
		println(" * Press 'o' or 'O' to open an audio or image file and load to image or audio buffer or both.");
		println(" * Press 's' to save display image to a PNG file.");
		println(" * Press 'S' to save audio buffer to a .wav file.");
		println(" * Press 'w' to write the image HSB Brightness channel to the audio buffer as transcoded sample values .");
		println(" * Press 'W' to write the signal data to sourceImage as transcoded grayscale values.");
		println(" * Press 'x' to delete the current active brush shape or the oldest brush shape.");
		println(" * Press 'X' to delete the most recent brush shape.");
		println(" * Press 'u' to mute audio.");
		println(" * Press 'V' to record a video.");
		println(" * Press '=' to send UDP message to Max (simpleAudioIO.maxpat): reverb ON.");
		println(" * Press '-' to send UDP message to Max (simpleAudioIO.maxpat): reverb OFF.");
		println(" * Press '+' to send UDP message to Max (simpleAudioIO.maxpat): unused.");
		println(" * Press '_' to send UDP message to Max (simpleAudioIO.maxpat): unused.");
		println(" * Press 'q' to send UDP message to Max (simpleAudioIO.maxpat): small reverb settings.");
		println(" * Press 'Q' to send UDP message to Max (simpleAudioIO.maxpat): big reverb settings.");
		println(" * Press 'h' or 'H' to show help message in the console.");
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
	 * Sets Sampler instrument {@code pool} gain in dB.
	 * @param g   gain increment or decrement, in decibels
	 */
	public void adjustPoolGain(float g) {
		float pg = pool.getGainDb();
		pg += g;
		if (pg > 12.0f || pg < -64.0f) return;
		pool.setGainDb(pg);
	}
	
	/**
	 * Sets Granular instrument gain in dB.
	 * @param g   gain value for audioOut, in decibels
	 */
	public void adjustGranGain(float g) {		
		float gg = gDir.getInstrument().getGlobalGainDb();
		gg += g;
		if (gg > 12.0f || gg < -64.0f) return;
		gDir.getInstrument().setGlobalGainDb(gg);
	}
	
	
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
		return applyColorShifted(colorSource, graySource, lut, 0);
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
	 * Apply color map hue and saturation to mapImage or baseImage.
	 *
	 * @param updateBaseImage    if true, update baseImage, otherwise just update mapImage
	 */
	public void applyColorMapToDisplay(boolean updateBaseImage) {
		if (updateBaseImage) {
			setColorPath(true);
		} else {
			refreshMapImageFromBase();
			mapImage.loadPixels();
			applyColorShifted(spectrum, mapImage.pixels, mapper.getImageToSignalLUT(), totalShift);
			mapImage.updatePixels();
		}
	}

	public void setColorPath(boolean enabled) {
		colorPath = enabled;
		if (sourceImage != null) refreshColorPath();
	}

	private void installSourceImage(PImage imageSource) {
		sourceImage = imageSource;
		totalShift = 0;
		refreshColorPath();
	}

	private void commitAudioToSourceImage(PixelAudioMapper.ChannelNames channel) {
		writeAudioToImage(audioSignal, mapper, sourceImage, channel, 0);
		totalShift = 0;
		refreshColorPath();
	}

	private void refreshColorPath() {
		if (colorPath) {
			if (baseImage == null || baseImage == sourceImage
					|| baseImage.width != sourceImage.width || baseImage.height != sourceImage.height) {
				baseImage = createImage(sourceImage.width, sourceImage.height, sourceImage.format);
			}
			sourceImage.loadPixels();
			baseImage.loadPixels();
			System.arraycopy(sourceImage.pixels, 0, baseImage.pixels, 0, sourceImage.pixels.length);
			applyColor(spectrum, baseImage.pixels, mapper.getImageToSignalLUT());
			baseImage.updatePixels();
		} else {
			baseImage = sourceImage;
		}
		refreshMapImageFromBase();
	}
	
	
	
	// ------------- Granular Schedule Optimization ------------- //	
	
	// It will be difficult to optimize scheduling in TutorialOne_03_Drawing: 
	// we rely on GestureScheduleBuilder, which is not introduced until GesturePlayground. 
	public void optimizeActiveBrush(float alpha) {
		if (activeBrush == null) return;
		if (activeBrush.output() != BrushOutput.GRANULAR) {
			println("-- optimization only applies to Granular brushes. Select a granular brush.");
			return;
		}

		GestureSchedule sched = getScheduleForBrush(activeBrush);
		int N = sched.points.size();

		float[] times = sched.timesMs;
		float t0 = times[0];
		float t1 = times[times.length - 1];
		float tMs = Math.max(0f, t1 - t0);

		// hopSample, granSamples, sampleRate, (ArrayList<PVector>) schedule.points
		// are easily obtained or built-in variables

		float S = PACurveUtility.pathLength(sched.points);
		float Tsec = sched.durationMs() / 1000f;
		float hsec = hopSamples / audioOut.sampleRate();
		float dHop = (S / Tsec) * hsec;          // pixels per hop
		float targetSpacingPx = dHop * alpha;    // or 0.75 * dHop, etc.

		StringBuffer info = new StringBuffer();
		int optGrainCount = calcGranularOptHints(
				"activeBrush",
				N,
				tMs,
				hopSamples,
				granSamples,
				audioOut.sampleRate(),
				(ArrayList<PVector>) sched.points,
				targetSpacingPx,
				1.0f,    // proportion of granular window
				0.25f,   // proportion of hop between windows
				info
				);
		println(info.toString());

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
		int NstarRaw = -1; 
		int Nstar = -1;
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

	
	
	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                   BEGIN FILE I/O METHODS                       */
	/*                                                                */
	/*----------------------------------------------------------------*/
	
	// -------- BEGIN FILE I/O FOR APPLYING COLOR --------- //
	
	/* 
	 * Here is a special section of code for TutorialOne and other applications that
	 * color a grayscale image with color data from a file. The color and saturation
	 * come from the selected file, the brightness (gray values, more or less) come
	 * from an image you supply, such as display image. 
	 */

	
	/**
	 * Call to initiate process of opening an image file to get its color data.
	 */
	public void chooseColorImage() {
		selectInput("Choose an image file to apply color: ", "colorFileSelected");
	}

	/**
	 * callback method for chooseColorImage() 
	 * @param selectedFile    the File the user selected
	 */
	public void colorFileSelected(File selectedFile) {
		if (null != selectedFile) {
			String filePath = selectedFile.getAbsolutePath();
			String fileName = selectedFile.getName();
			int extensionStart = fileName.lastIndexOf('.');
			String fileTag = extensionStart > 0 ? fileName.substring(extensionStart + 1) : "";
			if (extensionStart > 0) fileName = fileName.substring(0, extensionStart);
			if (fileTag.equalsIgnoreCase("png") || fileTag.equalsIgnoreCase("jpg") || fileTag.equalsIgnoreCase("jpeg")) {
				imageFile = selectedFile;
				imageFilePath = filePath;
				imageFileName = fileName;
				imageFileTag = fileTag;
				println("--- Selected color file "+ fileName +"."+ fileTag);
				// apply the color data (hue, saturation) in the selected image to our display image, mapImage
				applyImageColor(imageFile, mapImage);
			} else {
				println("----- File is not a recognized image format ending with \"png\", \"jpg\", or \"jpeg\".");
			}
		} else {
			println("----- No file was selected.");
		}
	}
	
    /**
     * Apply the hue and saturation of a chosen image file to the brightness channel of the display image.
     * @param imgFile        selected image file, source of hue and saturation values
     * @param targetImage    target image where brightness will remain unchanged
     */
    public void applyImageColor(File imgFile, PImage targetImage) {
		PImage colorImage = loadImage(imgFile.getAbsolutePath());
		int w = colorImage.width > mapImage.width ? targetImage.width : colorImage.width;
		int h = colorImage.height > targetImage.height ? targetImage.height : colorImage.height;
        float[] hsbPixel = new float[3];
        colorImage.loadPixels();
        int[] colorSource = colorImage.pixels;
        targetImage.loadPixels();
        int[] graySource = targetImage.pixels;
        for (int y = 0; y < h; y++) {
        	int rowStart = y * w;
        	for (int x = 0; x < w; x++) {
        		int cPos = rowStart + x;
        		int gPos = y * targetImage.width + x;
        		graySource[gPos] = PixelAudioMapper.applyColor(colorSource[cPos], graySource[gPos], hsbPixel);
        	}
        }
        targetImage.updatePixels();
	}
	
	// -------- END FILE I/O FOR APPLYING COLOR --------- //
    
    /*
     * Here is a section of "regular" file i/o methods for audio and image files.
     */
	
	
	/**
	 * Wrapper method for Processing's selectInput command
	 */
	public void chooseFile() {
		oldIsAnimating = isAnimating;
		isAnimating = false;
		selectInput("Choose an audio file or an image file: ", "fileSelected");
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
				println("----- Selected file " + fileName + "." + fileTag + " at "
						+ filePath.substring(0, filePath.length() - fileName.length()));
				loadAudioFile(audioFile);
				// *****]]] NETWORKING [[[***** //
			    if (nd != null && isNetSendFileInfo) nd.oscSendFileInfo(filePath, fileName, fileTag);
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
				println("----- File is not a recognized audio format ending with \"mp3\", \"wav\", \"aif\", or \"aiff\".");
			}
		} 
		else {
			println("----- No audio or image file was selected.");
		}
		isAnimating = oldIsAnimating;
	}

	/**
	 * Attempts to load audio data from a selected file into playBuffer. When isLoadToBoth is true, 
	 * transcodes audio data and writes it to mapImage. If doResample is true, resamples audio files 
	 * whose sample rate differs from the current audio output sample rate. As long as the Sampler
	 * keeps track of the bufferSampleRate with updateAudioChain(), the audio will not sound different.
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
        float[] sig;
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
		if (isLoadToBoth) {
		    if (isVerbose) println("-- loading transcoded audio to display image\n");
		    commitAudioToSourceImage(chan);
		}
        totalShift = 0;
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
		copyShiftedToDisplay(sourceImage);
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
		installSourceImage(mapImage.copy());
	}
	
	/**
	 * Copies the supplied PImage to mapImage and baseImage, sets totalShift to 0 (the images are identical).
	 * @param img
	 */
	public void commitNewBaseImage(PImage img) {
		mapImage = img.copy();
		installSourceImage(img.copy());
	}

	/**
	 * Writes baseImage to mapImage with an index position offset of totalShift.
	 */
	public void refreshMapImageFromBase() {
		copyShiftedToDisplay(baseImage);
	}

	private void copyShiftedToDisplay(PImage imageSource) {
		imageSource.loadPixels();
		mapImage.loadPixels();
		mapper.copyPixelsAlongPathShifted(imageSource.pixels, mapImage.pixels, totalShift);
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
		} catch (IOException e) {
			println("--->> There was an error outputting the audio file " + fileName +", "	+ e.getMessage());
		} catch (UnsupportedAudioFileException e) {
			println("--->> The file format is unsupported " + e.getMessage());
		}
	}
	
	/**
	 * Saves audio data to 16-bit integer PCM format, which Processing can also open.
	 * This same method can be called as a static method in AudioUtility.
	 * 
	 * @param samples			an array of floats in the audio range (-1.0f, 1.0f)
	 * @param sampleRate		audio sample rate for the file
	 * @param fileName			name of the file to save to
	 * @throws IOException		an Exception you'll need to handle to call this method
	 * @throws UnsupportedAudioFileException		another Exception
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
	/*                     BEGIN AUDIO METHODS                        */
	/*                                                                */
	/*----------------------------------------------------------------*/
	
	/**
	 * CALL THIS METHOD IN SETUP()
	 * Initializes Minim audio library and audio variables.
	 */
	public void initAudio() {
		// initialize the Minim library
		minim = new Minim(this);
		// Use the getLineOut method of the Minim object to get an AudioOutput object.
		// PixelAudio instruments require a STEREO output. 1024 is a standard number of
		// samples for the output buffer to process at one time. You should usually set
		// the output sampleRate to either 44100 or 48000, standards for digital audio.
		this.audioOut = minim.getLineOut(Minim.STEREO, 1024, sampleRate);
		// set the gain (UP and DOWN arrow keys adjust)
		audioOut.setGain(outputGain); 
		println("---- audio out gain is "+ nf(audioOut.getGain(), 0, 2));
		// create a Minim MultiChannelBuffer with one channel, buffer size equal to mapSize
		// the buffer will not have any audio data -- you'll need to open an audio file
		this.playBuffer = new MultiChannelBuffer(mapSize, 1);
		this.audioSignal = playBuffer.getChannel(0);
		this.granSignal = audioSignal;
		this.audioLength = audioSignal.length;
		// set up the sampler synth
		ensureSamplerReady();
		// set up the granular synth
		ensureGranularReady();
		// start envelope duration at noteDuration
		envDuration = noteDuration;
		// initialize mouse event tracking array
		pointTimeLocs = new ArrayList<TimedLocation>();
	}
	
	/**
	 * Ensures that all resources and variable necessary for the Sampler synth are ready to go.
	 */
	void ensureSamplerReady() {
	    // updateAudioChain handles source changes. Reloading here would cut off release tails.
	    if (pool == null) pool = new PASamplerInstrumentPool(playBuffer, sampleRate, poolSize, samplerMaxVoices, audioOut, defaultEnv);
	    pool.setGain(samplerGain);
	}
	
	/**
	 * Ensures that all resources and variable necessary for the Granular synth are ready to go.
	 */
	void ensureGranularReady() {
		if (gParamsGesture == null || gParamsFixed == null) {
			initGranularParams();
		}
	    if (gSynth == null) {
	    	ADSRParams granEnv = new ADSRParams(1.0f, 0.005f, 0.02f, 0.875f, 0.025f);
	    	gSynth = buildGranSynth(audioOut, granEnv, gMaxVoices);
	    	gSynth.setGlobalGain(granularGain);
	    }
	    if (granSignal == null) {
	        granSignal = (audioSignal != null) ? audioSignal : playBuffer.getChannel(0);
	    }
	    if (gDir == null) {
	    	gDir = new PAGranularInstrumentDirector(gSynth);
	    }
	}

	/**
	 * Initializes global variables gParamsGesture and gParamsFixed, which provide basic
	 * settings for granular synthesis the follows gesture timing or fixed hop timing 
	 * between grains. 
	 */
	public void initGranularParams() {
		ADSRParams env = this.calculateEnvelopeLinear(granularGain, 1000);
	    gParamsGesture = GestureGranularParams.builder()
	            .grainLengthSamples(granSamples)
	            .hopLengthSamples(hopSamples)
	            .gainLinear(granularGain)
	            .looping(false)
	            .env(env)
	            .hopMode(GestureGranularParams.HopMode.GESTURE)
	            .burstGrains(burstGrains)
	            .build();
	   gParamsFixed = GestureGranularParams.builder()
	            .grainLengthSamples(granSamples)
	            .hopLengthSamples(hopSamples)
	            .gainLinear(granularGain)
	            .looping(false)
	            .env(env)
	            .hopMode(GestureGranularParams.HopMode.FIXED)
	            .burstGrains(burstGrains)
	            .build();
	}
			
	/**
	 * @param x
	 * @param y
	 */
	public int handleClickOutsideBrush(int x, int y) {
		samplePos = mapper.lookupSignalPosShifted(x, y, totalShift);
	    if (!useGranularSynth) {
	    	// use Sampler synthesis instrument
	    	ensureSamplerReady();
	        float panning = map(x, 0, width, -0.8f, 0.8f);
	        int len = calcSampleLen(samplerPointDurationMs, 1.0, 0.0625);
	        samplelen = playSample(samplePos, len, samplerPointGain, defaultEnv, panning);
	        int durationMS = (int)(samplelen / sampleRate * 1000);
	        pointTimeLocs.add(new TimedLocation(x, y, durationMS + millis() + 50));
	        return durationMS;
	    }
    	// use Granular synthesis instrument
	    ensureGranularReady();
	    float hopMsF = (int)Math.round(AudioUtility.samplesToMillis(hopSamples, sampleRate));
	    final int grainCount = Math.max(1, (int) Math.round(granPointDurationMs / hopMsF));
	    if (isDebugging) println("-- granular point burst with grainCount = "+ grainCount);
	    ArrayList<PVector> path = new ArrayList<>(grainCount);
	    int[] timing = new int[grainCount];
	    for (int i = 0; i < grainCount; i++) {
	    	if (useLongBursts) { 
	    		// follow the signal path
	    		path.add(getCoordFromSignalPos(samplePos + hopSamples * i));	
	    	}
	    	else {
	    		// cluster samples around the sample location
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
	    playGranularGesture(buf, sched, gParamsFixed, 1.0f);
	    storeGranularCurveTL(sched, startTime, false);
	    return curve.getTimeOffset();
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
		return mapper.lookupSignalPosShifted(x, y, totalShift);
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
	 * Draws a circle at the location of an audio trigger (mouseDown event).
	 * @param x		x coordinate of circle
	 * @param y		y coordinate of circle
	 */
	public void drawCircle(int x, int y) {
		//float size = isRaining? random(10, 30) : 60;
		fill(animatedCircleColor);
		noStroke();
		circle(x, y, 16);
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
	 * @return the calculated sample length in samples
	 */
	public int playSample(int samplePos, int samplelen, float amplitude, float pan) {
		return playSample(samplePos, samplelen, amplitude, defaultEnv, 1.0f, pan);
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
	 * @param pitch        pitch scaling as deviation from default (1.0), where 0.5 = octave lower, 2.0 = octave higher 
	 * @param pan          position of sound in the stereo audio field (-1.0 = left, 0.0 = center, 1.0 = right)
	 * @return
	 */
	public int playSample(int samplePos, int samplelen, float amplitude, ADSRParams env, float pitch, float pan) {
		return pool.playSample(samplePos, samplelen, amplitude, env, pitch, pan);
	}
	
	
    /**
	 * @return a length in samples with some Gaussian variation
	 */
	public int calcSampleLen(int durMs, double mean, double variance) {
		float vary = 0; 
		// skip the fairly rare negative numbers
		while (vary <= 0) {
			vary = (float) PixelAudio.gauss(mean, variance);
		}
		samplelen = (int)(abs((vary * durMs) * sampleRate / 1000.0f));
		// if (isDebugging) println("---- calcSampleLen samplelen = "+ samplelen +" samples at "+ sampleRate +"Hz sample rate");
		return samplelen;
	}

	/**
	 * @return a length in samples with some Gaussian variation
	 */
	public int calcSampleLen() {
		return calcSampleLen(envDuration, 1.0, 0.0625);
	}

	/**
	 * Initializes a new PAGranularSynth instance that you probably would pass to a PAGranularInstrumentDirector.
	 * 
	 * @param out          and AudioOutput, most likely the one used by this sketch
	 * @param env          an ADSRParams envelope
	 * @param numVoices    the number of voices to use for synthesizing simultaneous grains
	 * @return             a PAGranularSynth instance
	 */
	public PAGranularInstrument buildGranSynth(AudioOutput out, ADSRParams env, int numVoices) {
	    return new PAGranularInstrument(out, env, numVoices);
	}
	
	/**
	 * @param name   the name of the ADSRParams envelope to return
	 * @return the specified ADSRParams envelope
	 */
	static ADSRParams envPreset(String name) {
		switch (name) {
        // medium fast attack, medium decay to 0.15, short tail 
		case "Soft"       : return new ADSRParams(1.0f, 0.02f, 0.80f, 0.7f, 0.2f);   
		// sharp attack, fast decay to 0.1, short tail
        case "Percussion" : return new ADSRParams(1.0f, 0.005f, 0.04f, 0.20f, 0.06f);   
        // long attack, slight decay, long tail
		case "Pad"        : return new ADSRParams(1.0f, 0.50f, 0.25f, 0.75f, 1.0f);    
        // fast attack, fast decay to 0.75, medium tail
		default           : return new ADSRParams(1.0f, 0.01f, 0.15f, 0.75f, 0.25f);    
		}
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
	    }
	    // 3) Set audioSignal and other audio arrays
	    audioSignal = canonical;
	    granSignal = audioSignal;    // copy if you want an independent granular source
	    audioLength = targetSize;
	    // 4) Store signal in playBuffer
	    if (playBuffer == null || playBuffer.getBufferSize() != targetSize) {
	        playBuffer = new MultiChannelBuffer(targetSize, 1);
	    }
	    playBuffer.setChannel(0, canonical);
	    // 5) Propagate into synths (adjust to your actual API)
	    if (pool != null) pool.setBuffer(playBuffer, bufferSampleRate);
	}
	
	void updateAudioChain(float[] sig) {
		updateAudioChain(sig, audioOut.sampleRate());
	}

	
	/**
	 * Calls PAGranularInstrumentDirector gDir to play a granular audio event.
	 * 
	 * @param buf       an audio signal as an array of float
	 * @param sched     an GestureSchedule with coordinate and timing information 
	 * @param params    a bundle of control parameters for granular synthesis
	 */
	public void playGranularGesture(float[] buf, GestureSchedule sched, GestureGranularParams params, float pitchRatio) {
		// call mapper method lookupSignalPosArray to obtain an array of indices into buf, derived from points in sched
		int[] startIndices = mapper.lookupSignalPosArray(sched.points, totalShift, mapper.getSize());
		// calculate the pan for each grain, based on its x-coordinate
		float[] panPerGrain = new float[sched.size()];
		for (int i = 0; i < sched.size(); i++) {
		    PVector p = sched.points.get(i);
		    // example: map x to [-0.8, +0.8]
		    panPerGrain[i] = map(p.x, 0, width-1, -0.875f, 0.875f);
		}
		float jitter = usePitchedGrains ? 0.25f : 0f;
		float[] pitch = generateJitterPitch(sched.size(), jitter, pitchRatio);
		// assemble all the grain-level attributes into a GestureEventParams object
		GestureEventParams eventParams = GestureEventParams.builder(sched.size())
				.startIndices(startIndices)
				.pan(panPerGrain)
				.pitchRatio(pitch)
				.build();
		// call playGestureNow() with eventParams and return
		gDir.playGestureNow(buf, sched, params, eventParams);
		if (isDebugging) println("-- pitch jitter -- "+ pitch[0]);
		// if we aren't using a pitch array, we could call playGestureNow() instead
		// gDir.playGestureNow(buf, sched, params, startIndices, panPerGrain);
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
	 * @param gainDb     desired gain in dB, currently ignored
	 * @param totalMs    desired duration of the envelope in milliseconds
	 * @return an ADSRParams envelope
	 */
	public ADSRParams calculateEnvelopeLinear(float gainDb, float totalMs) {
	    float attackMS = Math.min(50, totalMs * 0.1f);
	    float releaseMS = Math.min(200, totalMs * 0.3f);
	    float envGain = AudioUtility.dbToLinear(gainDb);
	    envGain = 1.0f;
	    return new ADSRParams(envGain, attackMS / 1000f, 0.01f, 0.8f, releaseMS / 1000f);
	}
		
	
	/*				END AUDIO METHODS                        */
	

	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                    BEGIN DRAWING METHODS                       */
	/*                                                                */
	/*----------------------------------------------------------------*/
	
	/**
	 * Initializes allPoints and adds the current mouse location to it. 
	 */
	public void initAllPoints() {
	    allPoints = new ArrayList<>();
	    allTimes = new ArrayList<>();
	    startTime = millis();
	    int x = clipToWidth(mouseX);
	    int y = clipToHeight(mouseY);
	    addDrawingPoint(x, y);
	}
	
	/**
	 * While user is dragging the mouses and isDrawMode == true, accumulates new points
	 * to allPoints and event times to allTimes. Sets sampleX, sampleY and samplePos variables.
	 * We constrain points outside the bounds of the display window. An alternative approach 
	 * is be to ignore them, which may give a more "natural" appearance for fast drawing. 
	 *
	 * @param x    x-coordinate of point to add to allPoints
	 * @param y    y-coordinate of point to add to allPoints
	 */
	public void addDrawingPoint(int x, int y) {
	    if (x != currentPoint.x || y != currentPoint.y) {
	    	x = clipToWidth(x);
	    	y = clipToHeight(y);
	        currentPoint = new PVector(x, y);
	        allPoints.add(currentPoint);
	        allTimes.add(millis() - startTime);
		    // *****]]] NETWORKING [[[***** //
			if (nd != null && isNetSendDrawingPoints) nd.oscSendMouseClicked(x, y, getSamplePos(x, y));	    
	    }
	}
		
	/**
	 * Clips parameter i to the interval (0..width-1)
	 * @param i    integer to clip to width
	 * @return     value within the range 0..width-1
	 */
	public int clipToWidth(int i) {
		return min(max(0, i), width - 1);
	}
	/**
	 * Clips parameter i to the interval (0..width-1)
	 * @param i    integer to clip to height
	 * @return     value within the range 0..height-1
	 */
	public int clipToHeight(int i) {
		return min(max(0, i), height - 1);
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
	
	
	/**
	 * Generates an array of Gaussian values for shifting pitch, where 1.0 = no shift.
	 * @param length            length of the returned array
	 * @param deviationPitch    expected average deviation of the pitch 
	 * @return                  an array of Gaussian values centered on 1.0
	 */
	float[] generateJitterPitch(int length, float deviationPitch) {
		float[] pitch = new float[length];
		double variance = deviationPitch * deviationPitch;
		for (int i = 0; i < pitch.length; i++) {
			pitch[i] = (float) PixelAudio.gauss(1, variance);
		}
		return pitch;
	}
			
	/**
	 * Generates an array of Gaussian values for shifting pitch, where 1.0 = no shift.
	 * @param length            length of the returned array
	 * @param deviationPitch    expected average deviation of the pitch around center pitch ratio
	 * @param centerPitch       ratio of center pitch, 1.0 => no change in source
	 * @return                  an array of Gaussian values centered on 1.0
	 */
	float[] generateJitterPitch(int length, float deviationPitch, float centerPitch) {
		float[] pitch = new float[length];
		double variance = deviationPitch * deviationPitch;
		for (int i = 0; i < pitch.length; i++) {
			pitch[i] = (float) PixelAudio.gauss(centerPitch, variance);
		}
		return pitch;
	}

	/**
	 * Initializes a PACurveMaker instance with allPoints as an argument to the factory method 
	 * PACurveMaker.buildCurveMaker() and then fills in PACurveMaker instance variables from 
	 * variables in the calling class (TutorialOneDrawing, here). 
	 */
	public AudioBrushLite initCurveMakerAndAddBrush() {
	    curveMaker = PACurveMaker.buildCurveMaker(allPoints, allTimes, startTime);
	    // configure from globals
	    curveMaker.setEpsilon(epsilon);
	    curveMaker.setCurveSteps(curveSteps);
	    curveMaker.setTimeOffset(millis() - startTime);
	    curveMaker.calculateDerivedPoints();    // load all internal point lists
	    // Optional: set PACurveMaker brush colors if you want them retained internally
	    curveMaker.setBrushColor(readyBrushColor);
	    curveMaker.setActiveBrushColor(selectedBrushColor);
	    // Create a forward-compatible config object
	    BrushConfig cfg = new BrushConfig();
	    cfg.rdpEpsilon = epsilon;
	    cfg.curveSteps = curveSteps;
	    cfg.pathMode = PathMode.REDUCED_POINTS; // tutorial default
	    // Default output for newly drawn strokes: SAMPLER (tutorial-centric)
	    AudioBrushLite b = new AudioBrushLite(curveMaker, cfg, BrushOutput.SAMPLER, HopMode.GESTURE);
	    b.cfg.pathMode = defaultPathModeFor(b.output());
	    brushes.add(b);
	    // Optionally auto-select the new brush
	    activeBrush = b;
	    if (this.doPlayOnNewBrush) {
	    	if (b.output() == BrushOutput.GRANULAR) {
	    		scheduleGranularBrushClick(b);
	    	} else {
	    		scheduleSamplerBrushClick(b);
	    	}
	    }
		// *****]]] NETWORKING [[[***** //
		if (nd != null && isNetSendGestures) {
			int x = clipToWidth(mouseX);
			int y = clipToHeight(mouseY);
			nd.oscSendMouseClicked(x, y, getSamplePos(x, y));
			nd.oscSendDrawPoints(curveMaker.getRdpPoints());
			nd.oscSendTimeStamp(curveMaker.timeStamp, curveMaker.timeOffset);
		}
	    return b;
	}

	/**
	 * Determines the path mode for a particular BrushOutput.
	 * @param out    a BrushOutput (SAMPLER of GRANULAR)
	 * @return       a PathMode (ALL_POINTS for Sampler instruments, CURVE_POINTS for Granular instruments)
	 */
	PathMode defaultPathModeFor(BrushOutput out) {
	    return (out == BrushOutput.SAMPLER) ? PathMode.ALL_POINTS : PathMode.CURVE_POINTS;
	}

	/**
	 * Entry point for drawing brushstrokes on the screen.
	 */
	public void drawBrushShapes() {
		if (brushes == null || brushes.isEmpty()) return;
		drawBrushes(brushes);
	}

	/**
	 * Draw brushstrokes on the display image.
	 * 
	 * @param list    a list of all the brushstrokes (AudioBrushLite)
	 */
	public void drawBrushes(List<AudioBrushLite> list) {
		// step through the list of all brushes
		int readyColor; 
		int hoverColor; 
		int selectedColor;
		for (int i = 0; i < list.size(); i++) {
			AudioBrushLite b = list.get(i);
			if (b.output == BrushOutput.GRANULAR) {
				readyColor = readyBrushColor1;
				hoverColor = hoverBrushColor1;
				selectedColor = selectedBrushColor1;
			} else {
				readyColor = readyBrushColor2;
				hoverColor = hoverBrushColor2;
				selectedColor = selectedBrushColor2;
			}
			PACurveMaker cm = b.curve();
			boolean isHover = (b == hoverBrush);
			boolean isSelected = (b == activeBrush);
			int fill = readyColor;
			if (isSelected) {
				fill = selectedColor;
				// keep selected brush geometry consistent with cfg
				cm.setEpsilon(b.cfg().rdpEpsilon);
				cm.setCurveSteps(b.cfg().curveSteps);
				cm.calculateDerivedPoints();
			} 
			else if (isHover) {
				fill = hoverColor;
			}
			// brush body
			PACurveUtility.shapeDraw(this, cm.getBrushShape(), fill, fill, 2);
			// overlay points/lines depending on PathMode
			int w = 1, d = 5;
			int lc = isSelected ? lineColor : dimLineColor;
			int cc = isSelected ? circleColor : dimCircleColor;
			// selected the appropriate point set for drawing
			switch (b.cfg().pathMode) {
			case REDUCED_POINTS: {
				PACurveUtility.lineDraw(this, cm.getReducedPoints(), lc, w);
				PACurveUtility.pointsDraw(this, cm.getReducedPoints(), cc, d);
				break;
			}
			case CURVE_POINTS: {
				PACurveUtility.lineDraw(this, cm.getCurvePoints(), lc, w);
				PACurveUtility.pointsDraw(this, cm.getCurvePoints(), cc, d);
				break;
			}
			case ALL_POINTS: {
				PACurveUtility.lineDraw(this, cm.getAllPoints(), lc, w);
				PACurveUtility.pointsDraw(this, cm.getAllPoints(), cc, d);
				break;
			}
			default: {
				PACurveUtility.lineDraw(this, cm.getAllPoints(), lc, w);
				PACurveUtility.pointsDraw(this, cm.getAllPoints(), cc, d);
				break;
			}
			}
		}
	}
	
	/**
	 * Sets epsilon value for the PACurveMaker associated with an AudioBrushLite instance.
	 * 
	 * @param b    an AudioBrushLite instance
	 * @param e    desired epsilon value to control point reduction
	 */
	public void setBrushEpsilon(AudioBrushLite b, float e) {
		PACurveMaker cm = b.curve();
		BrushConfig cfg = b.cfg();
		cfg.rdpEpsilon = e;
		cm.setEpsilon(e);
		cm.calculateDerivedPoints();
	}

	
	/**
	 * Sets epsilon value for the PACurveMaker associated with an AudioBrushLite instance.
	 * 
	 * @param b    an AudioBrushLite instance
	 * @param cs    desired epsilon value to control point reduction
	 */
	public void setBrushCurveSteps(AudioBrushLite b, int cs) {
		PACurveMaker cm = b.curve();
		BrushConfig cfg = b.cfg();
		cfg.curveSteps = cs;
		cm.setCurveSteps(cs);
		cm.calculateDerivedPoints();
	}

	/**
	 * Get the path points of a brushstroke, with the representation determined by the BrushConfig's path mode.
	 * 
	 * @param b    an AudioBrushLite instance
	 * @return     an all points, reduced, or curve representation of the path points of an AudioBrushLite instance
	 */
	ArrayList<PVector> getPathPoints(AudioBrushLite b) {
		PACurveMaker cm = b.curve();
		switch (b.cfg().pathMode) {
	    case ALL_POINTS: return cm.getAllPoints();
	    case REDUCED_POINTS: return cm.getReducedPoints();
	    case CURVE_POINTS: return cm.getCurvePoints();
	    default:  return cm.getAllPoints();
		}
	}

	/**
	 * Get a GestureSchedule (points + timing) for an AudioBrushLite instance.
	 * @param b    an AudioBrushLite instance
	 * @return     GestureSchedule for the current pathMode of the brush
	 */
	public GestureSchedule getScheduleForBrush(AudioBrushLite b) {
		GestureSchedule sched;
		switch (b.cfg().pathMode) {
		case REDUCED_POINTS: {
			sched = b.curve.getReducedSchedule(b.cfg.rdpEpsilon); 
			break;
		}
		case CURVE_POINTS: {
			sched = b.curve.getCurveSchedule(b.cfg.rdpEpsilon, b.cfg.curveSteps, isAnimating); 
			break;
		}
		case ALL_POINTS: {
			sched = b.curve.getAllPointsSchedule(); 
			break;
		}
		default: {
			sched = b.curve.getAllPointsSchedule(); 
			break;
		}
		}
		return sched;
	}
	
	/**
	 * @param b    an AudioBrushLIte instance
	 * @return     a GestureSchedule filtered by boundsPolicy to provide only in-bounds points
	 */
	GestureSchedule getPlaybackScheduleForBrush(AudioBrushLite b) {
	    GestureSchedule sched = getScheduleForBrush(b);
	    if (b.output == BrushOutput.SAMPLER) {
	    	// divide gesture duration by number of gesture intervals and multiply result a fixed value
	    	envDuration = isAdjustEnvelope ? computeEnvDurationMs(sched, defaultEnv.toString(), noteDuration ) : noteDuration;
	    if (isDebugging) println("-- envelope duration = "+ envDuration);
	    }
	    return boundsPolicy.applySchedule(sched);
	}
	
	
	/**
	 * @param sched         a {@code GestureSchedule} to access for calculating an envelope duration
	 * @param envName       name of an envelope preset
	 * @param fallbackMs    default duration in milliseconds
	 * @return calculated sample length in samples of an envelope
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
	    int minEnvMs = envMinDurationMs;
	    int maxEnvMs = envMaxDurationMs;
	    return PApplet.constrain(Math.round(avgStepMs * factor), minEnvMs, maxEnvMs);
	}
	
	/**
	 * Schedule a Sampler brush audio / animation event.
	 * 
	 * @param sb    an AudioBrushLite instance
	 */
	void scheduleSamplerBrushClick(AudioBrushLite sb) {
		if (sb == null) return;
		ArrayList<PVector> pts = getPathPoints(sb);
		if (pts == null || pts.size() < 2) return;
		GestureSchedule sched = getPlaybackScheduleForBrush(sb);
		storeSamplerCurveTL(sb, sched, millis() + 10);
		// *****]]] NETWORKING [[[***** //
		if (nd != null && isNetSendBrushTriggers) nd.oscSendTrig(brushes.indexOf(sb)); 
	}

	/**
	 * Store scheduled sampler synth / animation events for future activation. 
	 * @param sched        a GestureSchedule (points + timing for a brush)
	 * @param startTime    time to start a series of events
	 */
	public synchronized void storeSamplerCurveTL(AudioBrushLite b, GestureSchedule sched, int startTime) {
		if (this.samplerTimeLocs == null) samplerTimeLocs = new ArrayList<>();
		int i = 0;
		startTime = millis() + 5;
		// we store the point and the current time + time offset, where timesMs[0] == 0
		for (PVector loc : sched.points) {
			int x = Math.round(loc.x);
			int y = Math.round(loc.y);
			int t = startTime + Math.round(sched.timesMs[i++]);
			int pos = getSamplePos(x, y);
			int len = calcSampleLen();
			int d = 200;
			float gain = samplerGain;
			float pitch = b.pitchRatio;
			ADSRParams env = defaultEnv.copy();
			float pan = map(x, 0, width - 1, -0.875f, 0.875f);
			this.samplerTimeLocs.add(new SamplerBrushEvent(x, y, t, pos, len, gain, pitch, env, pan));
		}
		Collections.sort(samplerTimeLocs);
	}

	/**
	 * Execute audio / animation events for Sampler brushstrokes.
	 */
	public synchronized void runSamplerBrushEvents() {
	    if (samplerTimeLocs == null || samplerTimeLocs.isEmpty()) return;
	    int currentTime = millis();
	    int durationMs = 200;
	    samplerTimeLocs.forEach(stl -> {
	        if (stl.eventTimeMs() < currentTime) {
	        	// sched points from storeSamplerCurveTL are already in bounds
	            int sampleX = Math.round(stl.getX());
	            int sampleY = Math.round(stl.getY());
	            // playSample(int samplePos, int samplelen, float amplitude, ADSRParams env, float pitch, float pan)
                playSample(stl.samplePos, stl.durationSamples, stl.gain, stl.env, stl.pitchRatio, stl.pan);
        		pointTimeLocs.add(new TimedLocation(sampleX, sampleY, durationMs + millis()));
	            stl.setStale(true);
	        } 
	        else {
	            return;
	        }
	    });
	    samplerTimeLocs.removeIf(SamplerBrushEvent::isStale);
	}

	/**
	 * Schedule a Granular brush audio / animation event.
	 * 
	 * @param gb    an AudioBrushLite instance
	 */
	void scheduleGranularBrushClick(AudioBrushLite gb) {
	    if (gb == null) return;
	    ArrayList<PVector> pts = getPathPoints(gb);
	    if (pts == null || pts.size() < 2) return;
	    ensureGranularReady();
	    float[] buf = (granSignal != null) ? granSignal : audioSignal;
	    boolean isGesture = (gb.hopMode() == HopMode.GESTURE);
		GestureGranularParams gParams = isGesture ? gParamsGesture : gParamsFixed;
		GestureSchedule sched = getPlaybackScheduleForBrush(gb); 
	    playGranularGesture(buf, sched, gParams, gb.pitchRatio); 
		storeGranularCurveTL(sched, millis() + 10, isGesture);
		// *****]]] NETWORKING [[[***** //
		if (nd != null && isNetSendBrushTriggers) nd.oscSendTrig(brushes.indexOf(gb)); 
	}	

	/**
	 * Store scheduled granular synth / animation events for future activation. 
	 * @param sched        a GestureSchedule (points + timing for a brush)
	 * @param startTime    time to start a series of events
	 * @param isGesture    is the schedule for a GESTURE or FIXED granular event (ignored)
	 */
	public synchronized void storeGranularCurveTL(GestureSchedule sched, int startTime, boolean isGesture) {
		if (this.grainTimeLocs == null) grainTimeLocs = new ArrayList<>();
		int i = 0;
		int hopMs = (int) Math.round(AudioUtility.samplesToMillis(hopSamples, sampleRate));
		int durMsFixed = (int) Math.round(AudioUtility.samplesToMillis(granSamples, sampleRate)); // or hopMs if you prefer
		// we store the point and the current time + time offset, where timesMs[0] == 0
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
	 * @param poly    a polygon described by an ArrayList of PVector
	 * @return        true if the mouse is within the bounds of the polygon, false otherwise
	 */
	public boolean mouseInPoly(ArrayList<PVector> poly) {
		return PABezShape.pointInPoly(poly, mouseX, mouseY);
	}

	/**
	 * Removes the current active AudioBrushLite instance.
	 */
	public void removeHoveredOrOldestBrush() {
	    if (brushes == null || brushes.isEmpty()) return;
	    if (hoverBrush != null) {
	        brushes.remove(hoverBrush);
	        if (activeBrush == hoverBrush) activeBrush = null;
	        hoverBrush = null;
	        hoverIndex = -1;
	    } else {
	        brushes.remove(0);
	    }
	}
	
	/**
	 * Removes the most recent AudioBrushLite instance.
	 */
	public void removeNewestBrush() {
	    if (brushes == null || brushes.isEmpty()) return;
	    AudioBrushLite removed = brushes.remove(brushes.size() - 1);
	    if (activeBrush == removed) activeBrush = null;
	    if (hoverBrush == removed) {
	        hoverBrush = null;
	        hoverIndex = -1;
	    }
	}

	/*             END DRAWING METHODS              */
	
	
	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                        NETWORKING                              */
	/*                                                                */
	/*----------------------------------------------------------------*/
	
	
	// required by the PANetworkCLientINF interface
	public PApplet getPApplet() {
		return this;
	}

	// required by the PANetworkCLientINF interface
	public PixelAudioMapper getMapper() {
		return this.mapper;
	}
	
	// required by the PANetworkCLientINF interface
	public void controlMsg(String control, float val) {
		if (control.equals("detune")) {
		    println("--->> controlMsg is \"detune\" = "+ val +"; detune is not implemented.");
		}
	}

	// required by the PANetworkCLientINF interface
	public int playSample(int samplePos) {
		int[] coords = mapper.lookupImageCoord(samplePos);
		int x = coords[0];
		int y = coords[1];
		return handleClickOutsideBrush(x, y);
	}

	// required by the PANetworkCLientINF interface
	public void playPoints(ArrayList<PVector> pts) {
		float[] times = new float[pts.size()];
		int interval = noteDuration / 4;
		for (int i = 0; i < pts.size(); i++) {
			times[i] = i * interval;
		}
		GestureSchedule sched = new GestureSchedule(pts, times);
		// storeSamplerBrushEvents(GestureSchedule sched, GestureGranularConfig snap, int startTime, PAControlCurve gainCurve) 
		// TODO verify that this works
		// storeSamplerBrushEvents(sched, gConfig.build(), millis() + 10, null);
	}
	
	
	
	
	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                       NETWORK DELEGATE                         */
	/*                                                                */
	/*----------------------------------------------------------------*/

	
	/**
	 * A class to handle network connections over UDP, for example, with a Max or Pd patch.
	 * Used by applications that implement the PANetworkClientINF.
	 * 
	 * @see PANetworkClientINF
	 */
	public class NetworkDelegate {
		private PApplet parent;
		private PANetworkClientINF app;
		private OscP5 osc;
		private int inPort = 7401;
		private int outPort = 7400;
		private String remoteFromAddress = "127.0.0.1";
		private String remoteToAddress = "127.0.0.1";
		// 192.168.1.77
		private NetAddress remoteFrom;
		private NetAddress remoteTo;
		private int drawCount = 0;
		

		public NetworkDelegate(PANetworkClientINF app, String remoteFromAddr, String remoteToAddr, int inPort, int outPort) {
			this.app = app;
			this.parent = app.getPApplet();
			this.osc = new OscP5(parent, inPort);
			this.remoteFromAddress = remoteFromAddr;
			this.remoteToAddress = remoteToAddr;
			this.inPort = inPort;
			this.outPort = outPort;
			init();
		}

		public NetworkDelegate(PANetworkClientINF app, String remoteFromAddr, String remoteToAddr) {
			this.app = app;
			this.parent = app.getPApplet();
			this.osc = new OscP5(parent, inPort);
			this.remoteFromAddress = remoteFromAddr;
			this.remoteToAddress = remoteToAddr;
			init();
		}
		
		public NetworkDelegate(PANetworkClientINF app) {
			this.app = app;
			this.parent = app.getPApplet();
			this.osc = new OscP5(parent, inPort);
			init();
		}
			
		public void init() {
			this.remoteFrom = new NetAddress(this.remoteFromAddress, this.inPort);
			this.remoteTo = new NetAddress(this.remoteToAddress, this.outPort);
			System.out.println("== remoteFromAddress "+ remoteFromAddress +", in port: "+ inPort);
			System.out.println("== remoteToAddress "+ remoteToAddress +", out port: "+ outPort);
			initOscPlugs();		
		}
		
		/*----------------------------------------------------------------*/
		/*                                                                */
		/*                      GETTERS AND SETTERS                       */
		/*                                                                */
		/*----------------------------------------------------------------*/
		
		public int getInPort() {
			return inPort;
		}

		public void setInPort(int inPort) {
			this.inPort = inPort;
		}

		public int getOutPort() {
			return outPort;
		}

		public void setOutPort(int outPort) {
			this.outPort = outPort;
		}

		public NetAddress getRemoteFrom() {
			return remoteFrom;
		}

		public void setRemoteFrom(NetAddress remoteFrom) {
			this.remoteFrom = remoteFrom;
		}

		public NetAddress getRemoteTo() {
			return remoteTo;
		}

		public void setRemoteTo(NetAddress remoteTo) {
			this.remoteTo = remoteTo;
		}

		public int getDrawCount() {
			return drawCount;
		}

		public void setDrawCount(int drawCount) {
			this.drawCount = drawCount;
		}

		/*----------------------------------------------------------------*/
		/*                                                                */
		/*                  OscP5 PLUG & MESSAGE SETUP                    */
		/*                                                                */
		/*----------------------------------------------------------------*/	
		
		/**
		 * SET UP RESPONSE TO INCOMING MESSAGES
		 * Call the osc.plug(Object theObject, String the MethodName, String theAddrPattern)
		 * or osc.plug(Object theObject, String the MethodName, String theAddrPattern, String the TypeTag)
		 * to setup callbacks to methods in the current object ("this") or other object instance. 
		 */
		public void initOscPlugs() {
			osc.plug(this, "sampleHit", "/sampleHit");
			osc.plug(this, "drawHit", "/draw");
			osc.plug(this, "multislider", "/multislider");
			osc.plug(this, "parseKey", "/parseKey");
			osc.plug(this, "controlMsg", "/controlMsg");
		}


		/** Post address pattern and typetag from incoming osc message to the console. 
		 * @param theOscMessage  forwarded OscMessage
		 */
		void oscEvent(OscMessage theOscMessage) {
		  /* print the address pattern and the typetag of the received OscMessage */
		  PApplet.print("### received an osc message.");
		  PApplet.print(" addrpattern: "+theOscMessage.addrPattern());
		  PApplet.println(" typetag: "+theOscMessage.typetag());
		}

		
		/*----------------------------------------------------------------*/
		/*                                                                */
		/*                   OUTGOING MESSAGE METHODS                     */
		/*                                                                */
		/*----------------------------------------------------------------*/
		
		/**
		 * Sends display coordinates and audio buffer index associated with a mouse click.
		 * @param sampleX
		 * @param sampleY
		 * @param sample
		 */
		public void oscSendMouseClicked(int sampleX, int sampleY, int sample) {
		  OscMessage msg = new OscMessage("/click");
		  msg.add(sample);
		  msg.add(sampleX);
		  msg.add(sampleY);
		  osc.send(msg, this.remoteTo);
		  // PApplet.println("---> msg: "+ msg);
		}

		/**
		 * Sends a list of points as possible Max MultiSlider settings.
		 * @param drawPoints
		 */
		public void oscSendMultiSlider(ArrayList<PVector> drawPoints) {
		  int y0 = (int) drawPoints.get(0).y;
		  int sliders = 12;
		  int[] multi = new int[sliders];
		  int i = 0;
		  for (PVector vec : drawPoints) {
		    if (i < sliders) {
		      multi[i++] = ((int) PApplet.abs(y0 - vec.y)) % 128;
		    }
		  }
		  OscMessage msg = new OscMessage("/multislider");
		  for (i = 0; i < multi.length; i++) {
		    msg.add(multi[i]);
		  }
		  osc.send(msg, this.remoteTo);
		}  
		
		/**
		 * Sends a list of points.
		 * @param drawPoints
		 */
		public void oscSendDrawPoints(ArrayList<PVector> drawPoints) {
			OscMessage msg = new OscMessage("/draw");
			int i = 0;
			msg.add(++this.drawCount);
			for (PVector vec : drawPoints) {
				msg.add(i++);
				int x = (int) vec.x;
				int y = (int) vec.y;
				msg.add(this.app.getMapper().lookupSignalPos(x, y));
				msg.add(x);
				msg.add(y);
			}
			osc.send(msg, this.remoteTo);
		}
		
		/**
		 * Sends a "/time" message with a time stamp and offset.
		 * @param timeStamp    milliseconds time stamp
		 * @param timeOffset   milliseconds time offset
		 */
		public void oscSendTimeStamp(int timeStamp, int timeOffset) {
			OscMessage msg = new OscMessage("/time");
			msg.add(drawCount);
			msg.add(timeStamp);
			msg.add(timeOffset);
			osc.send(msg, this.remoteTo);
		}
		  	
		/**
		 * Sends a trigger message, "/trig", with a numerical value.
		 * @param index   number to send
		 */
		public void oscSendTrig(int index) {
			OscMessage msg = new OscMessage("/trig");
			msg.add(index);
			osc.send(msg, this.remoteTo);
		}
		
		/**
		 * Sends an "/onoff" message with an index and state value.  
		 * @param index
		 * @param state
		 */
		public void oscSendOnOff(int index, boolean state) {
			OscMessage msg = new OscMessage("/onoff");
			msg.add(state ? 1 : 0);
			msg.add(index);
			osc.send(msg, this.remoteTo);
		}
		
		/**
		 * Sends a "/setnum" message with an index and value. 
		 * @param index
		 * @param value
		 */
		public void oscSendSetnum(int index, float value) {
			OscMessage msg = new OscMessage("/setnum");
			msg.add(value);
			msg.add(index);
			osc.send(msg, this.remoteTo);
		}
		
		/**
		 * Sends a "/del" message with an index.
		 * @param index
		 */
		public void oscSendDelete(int index) {
			OscMessage msg = new OscMessage("/del");
			msg.add(index);
			osc.send(msg, this.remoteTo);
		}
		
		/**
		 * Sends a "/clear" message.
		 */
		public void oscSendClear() {
			OscMessage msg = new OscMessage("/clear");
			osc.send(msg, this.remoteTo);
		}
		
		/** Sends a "/file" message with file path, file name, and file tag.
		 * @param path
		 * @param name
		 * @param tag
		 */
		public void oscSendFileInfo(String path, String name, String tag) {
			OscMessage msg = new OscMessage("/file");
			msg.add(path);
			msg.add(name);
			msg.add(tag);
			osc.send(msg, this.remoteTo);
		}
		
		/*----------------------------------------------------------------*/
		/*                                                                */
		/*                      OscP5 PLUG METHODS                        */
		/*                                                                */
		/*----------------------------------------------------------------*/
		
		
		/* 
		 * OscP5 plug-in methods, which call methods on the client,
		 * are implemented in this section. They take calls from 
		 * the service (UDP, here) and pass them on to the client.
		 * If you want to extend the available calls, modify the 
		 * PANetworkClientINF interface to make the contracts
		 * between client and delegate explicit. 
		 */
		
		/**
		 * Play an audio event at a position in the audio buffer.
		 * @param sam   buffer index
		 */
		public void sampleHit(int sam) {
			int[] xy = app.getMapper().lookupImageCoord(sam);
			PApplet.println("---> sampleHit " + xy[0], xy[1]);
			app.playSample(sam);
		}

		/**
		 * Play audio/animation events using a supplied list of event points.
		 * @param args
		 */
		public void drawHit(int... args) {
			ArrayList<PVector> pts = new ArrayList<PVector>();
			PApplet.println("---> drawHit "+ args.length);
			for (int pos : args) {
				int[] xy = app.getMapper().lookupImageCoord(pos);
				pts.add(new PVector(xy[0], xy[1]));
				// PApplet.println("  "+ xy[0] +", "+ xy[1]);
			}
			app.playPoints(pts);
		}

		/**
		 * Receive Max MultiSlider data.
		 * @param args   MultiSlider values
		 */
		public void multislider(int... args) {
			PApplet.print("---> multislider: ");
			for (int pos : args) {
				PApplet.print(pos + ", ");
			}
			PApplet.println();
		}
		
		/**
		 * Interprets a received value as a char and uses it as an argument to {@code parseKey()}.
		 * @param arg
		 */
		public void parseKey(int arg) {
			char ch = PApplet.parseChar(arg);
			PApplet.println("---> parseKey: "+ ch);
			app.parseKey(ch, 0);
		}
		
		public void controlMsg(String ctrl, float val) {
			PApplet.println("---> control: "+ ctrl +", value: "+ val);		
		}

	}

		

}
