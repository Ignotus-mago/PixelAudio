package net.paulhertz.pixelaudio.example;

import processing.core.*;

import java.io.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

import javax.sound.sampled.*;

import ddf.minim.*;
import net.paulhertz.pixelaudio.*;
import net.paulhertz.pixelaudio.PixelAudioMapper.ChannelNames;
import net.paulhertz.pixelaudio.sampler.*;
import net.paulhertz.pixelaudio.schedule.AudioUtility;
import net.paulhertz.pixelaudio.schedule.TimedLocation;

/**
 * ImageChannelsAudio demonstrates how to combine image and audio files in color
 * channels and hear the effects of image processing. Loading into an individual
 * channel changes the image. Press 'w' to turn the resulting pixels into audio
 * using HSB brightness or a weighted mix of red, green, and blue.
 * 
 * <h2>QUICK START</h2>
 * <ol> 
 *   <li>Run ImageChannelsAudio. Press 'o' to load an image or audio file into all
 *   channels and initialize playback. Look in the library's examples/examples_data/
 *   directory for sample files.</li>
 *   <li>Press 'r', 'g', or 'b' to open a file into just the red, green, or blue
 *   channel. Try an audio file in one channel and an image in another. Use 'h',
 *   'v', or 'l' for HSB hue, saturation, or brightness.</li>
 *   <li>Press 'a' to switch from the default HSB brightness to RGB luminosity
 *   (0.30 red + 0.59 green + 0.11 blue). Press 'w' to write that mix to the audio
 *   signal, then click a spot in the image to listen.</li>
 *   <li>Press '+' to lighten the image or '-' to darken it with gamma. Press
 *   'w' again and click the same spot to hear what changed. Press '?' for all
 *   key commands.</li>
 * </ol>
 * <figure>
 * <img src="doc-files/loadimagetoaudio.png" alt="LoadAudioToImage Screen" width="768" height="527"/>
 * <figcaption>Blending image and audio data in different image color channels.</figcaption>
 * </figure>
 * <p>
 * You can write the current image to the audio signal with the 'w' key command. 
 * The sound of an image will probably be noisy since it is not designed with cyclic 
 * functions along the arbitrary signal path we impose on it with a PixelMapGen.
 * RGB values range in integer steps from 0 to 255. When we transcode them to 
 * audio values in the range (-1.0, 1.0), we have less resolution than the full 
 * range of floating point values. There's always some noise in values transcoded 
 * from images. In most of the examples for the PixelAudio library, when you load 
 * an audio file and it gets transcoded into an image we still use the audio 
 * signal with all its resolution to play sounds. When you click in the image, 
 * you will be playing a sample from the signal. 
 * </p><p>
 * Audio files are loaded without resampling. An all-channel audio load sets the
 * sampler to the file's sample rate. Individual-channel loads keep the current
 * playback signal and rate. After 'w', all channels in the result share the
 * readback rate, so sources with different original rates may sound different.
 * </p><p>
 * You can also write the audio signal to the image with the 'W' key command. This will 
 * convert the audioSignal into HSB Brightness values and write them to mapImage.
 * If you open this image in all color channels or in the HSB Brightness channel 
 * and then write it to the audio channel, you will get a reasonably good recreation
 * of the audio, at 8-bit resolution.
 * </p><p>
 * An audio signal or image can be loaded to various channels of the image: Red, 
 * Green, Blue or all channels in the RGB color space or Hue, Brightness, or
 * Saturation in the HSB color space. HSB Hue operations on grayscale images may 
 * result in no change to the image. Grayscale images have no saturation or hue,
 * only brightness, when they are represented in the HSB color space. Loading the
 * saturation of a grayscale image or a transcoded audio file to a color image
 * will turn it gray. To work more effectively with HSB, we can load both hue and
 * saturation from a color image to another color image or to a grayscale image, 
 * maintaining the brightness channel of the target image, with the 'c' command key.
 * </p><p>
 * PixelAudio's equivalence of image and audio, pixel values and sample values,
 * suggest that similar operations can be carried out and compared. For example,
 * normalization of a signal may be compared to histogram stretching of an image.
 * Press 'n' to normalize the audio signal to 0.0 dB. Press 'm' to stretch the
 * observed RGB component range to 0–255, using the same endpoints for all three
 * channels. For headroom, a custom stretch could use a narrower range centered at
 * 127.5. In grayscale, 64–191 is roughly equivalent to a -6 dBFS peak, and 37–218
 * to a -3 dBFS peak. With a color image, the actual peak after 'w' depends on the
 * readback mode and pixel colors. You can also make the image brighter ('=' and '+'
 * keys) or darker ('-' or '_' key) using a gamma function, a non-linear adjustment.
 * </p><p>
 * Similarly, you can run sharpening or blurring filters on images, and high 
 * pass or low pass filters on audio and compare the results in the image or
 * the signal. In this example we provide simple sharpening/high pass filters.
 * Repeated 'f' passes can sharpen an image, 'w' will write it to the signal. 
 * Repeated 'F' passes can boost a few audio peaks enough that peak protection
 * turns down the whole signal. After 'W', samples closer to zero map to
 * mid-brightness, so the image can look grayer even while those peaks stand out.
 * </p>
 * <pre>
 * Press ' ' to play audio for the point the mouse is currently over.
 * Press TAB to toggle animation.
 * Press 'o' to open an audio or image file in all RGB channels.
 * Press 'r' to open an audio or image file in the RED channel of the image.
 * Press 'g' to open an audio or image file in the GREEN channel of the image.
 * Press 'b' to open an audio or image file in the BLUE channel of the image.
 * Press 'h' to open an audio or image file in the HSB Hue channel of the image.
 * Press 'v' to open an audio or image file in the HSB Saturation channel of the image.
 * Press 'l' to open an audio or image file in the HSB Brightness channel of the image.
 * Press 'c' to apply color from an image file to the display image.
 * Press 'k' to apply the hue and saturation in the colors array to mapImage.
 * Press 'O' to reload the most recent image or audio file or show an Open File dialog.
 * Press 'm' to stretch the image's RGB component range to 0–255.
 * Press '=' to use a gamma function to make the image lighter.
 * Press '-' to use a gamma function to make the image darker.
 * Press 'S' to save the audio signal to an audio file.
 * Press 's' to save the image to a PNG file.
 * Press 'f' to sharpen the image with a Laplacian. Press 'w' to hear it.
 * Press 'F' to boost audio highs with a second-difference filter. Press 'W' to see it.
 * Press 'a' to toggle image readback between HSB brightness (default) and RGB luminosity.
 * Press 'w' to transcode the image using the selected readback mode and write it to the audio signal.
 * Press 'W' to transcode the audio signal and write it to the image.
 * Press '?' to show the Help Message in the console.
 * </pre>
 * 
 * PLEASE NOTE: Hue (H) and Saturation (V) operations may have no effect on gray pixels.<br>
 * ALSO: Image brightness determines image audio. Images with uniform brightness will be silent.<br>
 * 
 */
public class ImageChannelsAudio extends PApplet {
	// PixelAudio vars and objects
	PixelMapGen pixmapgen;    // a PixelMapGen, possibly a MultiGen
	int genWidth = 512;       // width of HilbertGen used in multiGen, must be a power of 2
	int genHeight = 512;      // height of HilbertGen used in multigen, for hGen must be equal to width
	PixelAudioMapper mapper;  // object for reading, writing, and transcoding audio and image data
	PImage mapImage;          // image for display
	PixelAudioMapper.ChannelNames chan = ChannelNames.ALL;
	boolean useLightness = true; // HSB brightness for image readback, otherwise RGB luminosity
	int[] colors;             // array of spectral colors

	// Java random number generator
	Random rando;

	/** Minim audio library */
	Minim minim;              // library that handles audio
	AudioOutput audioOut;     // line out to sound hardware
	MultiChannelBuffer playBuffer;     // data structure to hold audio samples
	float sampleRate = 44100;   // audioOut sample rate
	float[] audioSignal;      // the audio signal as an array
	int[] rgbSignal;          // the colors in the display image, in the order the signal path visits them

	// SampleInstrument setup
	int durationMS = 2000;
	PASamplerInstrument synth;      // instrument to generate audio events
	// ADSR and params
	ADSRParams adsr;                // good old attack, decay, sustain, release
	float maxAmplitude = 0.9f;
	float attackTime = 0.2f;
	float decayTime = 0.125f;
	float sustainLevel = 0.5f;
	float releaseTime = 0.2f;

	// audio file
	File audioFile;

	// image file
	File imageFile;
	
	boolean isLoadFromImage = false;

	// animation
	boolean isAnimating = false;       // animation status
	boolean oldIsAnimating;            // keep old animation status if we suspend animation
	int shift = 1024;                  // number of pixels to shift the animation
	int totalShift = 0;                // cumulative shift
	// interaction
	ArrayList<TimedLocation> timeLocsArray;
	// histogram and gamma adjustments
	float gammaLighter = 0.9f;
	float gammaDarker = 1.2f;
	int[] gammaTable;
	// audio normalization peak dB, -6.0 dB is typical for audio, 
	// but 0.0 will maximize the range of values in the transcoded image
	float peak = 0.0f;
	
	boolean isDebugging = false;


	public static void main(String[] args) {
		PApplet.main(new String[] { ImageChannelsAudio.class.getName() });
	}

	public void settings() {
		size(3 * genWidth, 2 * genHeight);
	}

	public void setup() {
		frameRate(30);
		new PixelAudio(this);
		sampleRate = 44100;
		rando = new Random();
		pixmapgen = HilbertGen.hilbertLoop3x2(genWidth, genHeight);
		mapper = new PixelAudioMapper(pixmapgen);
		initAudio();
		initImage();
		timeLocsArray = new ArrayList<TimedLocation>();
		showHelp();
	}

	/**
	 * Initialize audio variables
	 */
	public void initAudio() {
		this.minim = new Minim(this);
		// use the getLineOut method of the Minim object to get an AudioOutput object
		this.audioOut = minim.getLineOut(Minim.MONO, 1024, sampleRate);
		// create a Minim MultiChannelBuffer with one channel, buffer size equal to the mapper size
		// playBuffer will not contain audio data until we load a file
		this.playBuffer = new MultiChannelBuffer(mapper.getSize(), 1);
		this.audioSignal = playBuffer.getChannel(0);
		// ADSR envelope with maximum amplitude, attack Time, decay time, sustain level, and release time
		adsr = new ADSRParams(maxAmplitude, attackTime, decayTime, sustainLevel, releaseTime);
		// create a PASamplerInstrument with 8 voices, adsrParams will be its default envelope
		synth = new PASamplerInstrument(playBuffer, audioOut.sampleRate(), 8, audioOut, adsr);		
	}

	/**
	 * Initialize mapImage and associated variables
	 */
	public void initImage() {
		colors = getColors(); // create an array of rainbow colors
		mapImage = createImage(width, height, ARGB); // an image to use with mapper
		mapImage.loadPixels();
		mapper.plantPixels(colors, mapImage.pixels, 0, mapper.getSize()); // load colors to mapImage following signal path
		mapImage.updatePixels();
	}

	/**
	 * @return an array of RGB colors that cover a full rainbow spectrum
	 */
	public int[] getColors() {
		int[] colorWheel = new int[mapper.getSize()]; // an array for our colors
		pushStyle(); // save styles
		colorMode(HSB, colorWheel.length, 100, 100); // pop over to the HSB color space and give hue a very wide range
		for (int i = 0; i < colorWheel.length; i++) {
			colorWheel[i] = color(i, 40, 75); // fill our array with colors, gradually changing hue
		}
		popStyle(); // restore styles, including the default RGB color space
		return colorWheel;
	}

	public void draw() {
		image(mapImage, 0, 0);
		if (isAnimating)
			stepAnimation();
		runTimeArray();
	}

	public void stepAnimation() {
		mapImage.loadPixels();
		rgbSignal = mapper.pluckPixels(mapImage.pixels, 0, mapper.getSize());
		PixelAudioMapper.rotateLeft(rgbSignal, shift);
		mapper.plantPixels(rgbSignal, mapImage.pixels, 0, mapper.getSize());
		mapImage.updatePixels();
		totalShift += shift;
	}

	public void runTimeArray() {
		int currentTime = millis();
		timeLocsArray.forEach(tl -> {
			tl.setStale(tl.eventTime() < currentTime);
			if (!tl.isStale()) {
				drawCircle(tl.getX(), tl.getY());
			}
		});
		timeLocsArray.removeIf(TimedLocation::isStale);
	}

	public void drawCircle(int x, int y) {
		fill(color(233, 220, 199, 128));
		noStroke();
		circle(x, y, 60);
	}	
	
	public void keyPressed() {
		switch (key) {
		case ' ': // play audio for the point the mouse is currently over
			audioMouseClick(mouseX, mouseY);
			break;
		case TAB: // toggle animation
			isAnimating = !isAnimating;
			break;
		case 'o': // open an audio or image file in all RGB channels
			chan = PixelAudioMapper.ChannelNames.ALL;
			chooseFile();
			break;
		case 'r': // open an audio or image file in the RED channel of the image
			chan = PixelAudioMapper.ChannelNames.R;
			chooseFile();
			break;
		case 'g': // open an audio or image file in the GREEN channel of the image
			chan = PixelAudioMapper.ChannelNames.G;
			chooseFile();
			break;
		case 'b': // open an audio or image file in the BLUE channel of the image
			chan = PixelAudioMapper.ChannelNames.B;
			chooseFile();
			break;
		case 'h': // open an audio or image file in the HSB Hue channel of the image
			chan = PixelAudioMapper.ChannelNames.H;
			chooseFile();
			break;
		case 'v': // open an audio or image file in the HSB Saturation channel of the image
			chan = PixelAudioMapper.ChannelNames.S;
			chooseFile();
			break;
		case 'l': // open an audio or image file in the HSB Brightness channel of the image
			chan = PixelAudioMapper.ChannelNames.L;
			chooseFile();
			break;
		case 'c': // apply color from an image file to the display image
			chooseColorImage();
			break;
		case 'k': // apply the hue and saturation in the colors array to mapImage 
			mapImage.loadPixels();
			applyColor(colors, mapImage.pixels, mapper.getImageToSignalLUT());
			mapImage.updatePixels();
			break;
		case 'O': // reload the most recent image or audio file or show an Open File dialog
			if (isLoadFromImage) {
				if (imageFile == null) {
					chooseFile();
				} else {
					// reload image
					loadImageFile(imageFile);
					println("-------->>>>> Reloaded image file");
				}
			} 
			else {
				if (audioFile == null) {
					chooseFile();
				} else {
					// reload audio
					loadAudioFile(audioFile);
					println("-------->>>>> Reloaded audio file");
				}
			}
			break;
		case 'm': // stretch the image's RGB component range to 0–255
			mapImage.loadPixels();
			int[] bounds = getHistoBounds(mapImage.pixels);
			mapImage.pixels = stretch(mapImage.pixels, bounds[0], bounds[1]);
			mapImage.updatePixels();
			break;
		case '=': // use a gamma function to make the image lighter
		case '+':
			setGamma(gammaLighter);
			mapImage.loadPixels();
			mapImage.pixels = adjustGamma(mapImage.pixels);
			mapImage.updatePixels();
			break;
		case '-': // use a gamma function to make the image darker
		case '_':
			setGamma(gammaDarker);
			mapImage.loadPixels();
			mapImage.pixels = adjustGamma(mapImage.pixels);
			mapImage.updatePixels();
			break;
		case 'S': // save the audio signal to an audio file
			saveToAudio(); 
			break;
		case 's': // save the image to a PNG file
			saveToImage();
			break;
		case 'f': // filter image brightness
			mapImage.loadPixels();
			mapImage.pixels = filterImage(mapImage.pixels, mapImage.width, mapImage.height);
			mapImage.updatePixels();
			break;
		case 'F': // filter the audio signal
			audioSignal = filterAudio(audioSignal);
			playBuffer.setChannel(0, audioSignal);
			synth.setBuffer(audioSignal, synth.getBufferSampleRate());
			break;
		case 'n': // normalize the current audio signal
			audioSignal = normalize(audioSignal, peak);
			playBuffer.setChannel(0, audioSignal);
			synth.setBuffer(audioSignal, synth.getBufferSampleRate());
			break;
		case 'a': // toggle the image-to-audio readback mode
			useLightness = !useLightness;
			println("Image readback mode: " + (useLightness ? "HSB brightness (L)" : "RGB luminosity (ALL)"));
			break;
		case 'w': // transcode the image and write it to the audio signal
			writeImageToAudio();
			synth.setBuffer(audioSignal, sampleRate);
			println("--->> Wrote image to audio as audio data.");
			break;
		case 'W': // transcode the audio signal and write it to the image
			writeAudioToImage();
			println("--->> Wrote audio to image as audio data.");
			break;
		case '?': // show the Help Message in the console
			showHelp();
			break;
		default:
			break;
		}
	}
	
	public void showHelp() {
		println(" * Press ' ' to play audio for the point the mouse is currently over.");
		println(" * Press TAB to toggle animation.");
		println(" * Press 'o' to open an audio or image file in all RGB channels.");
		println(" * Press 'r' to open an audio or image file in the RED channel of the image.");
		println(" * Press 'g' to open an audio or image file in the GREEN channel of the image.");
		println(" * Press 'b' to open an audio or image file in the BLUE channel of the image.");
		println(" * Press 'h' to open an audio or image file in the HSB Hue channel of the image.");
		println(" * Press 'v' to open an audio or image file in the HSB Saturation channel of the image.");
		println(" * Press 'l' to open an audio or image file in the HSB Brightness channel of the image.");
		println(" * Individual-channel loads update the image. Press 'w' to hear the result.");
		println(" * Press 'c' to apply color from an image file to the display image.");
		println(" * Press 'k' to apply the hue and saturation in the colors array to mapImage.");
		println(" * Press 'O' to reload the most recent image or audio file or show an Open File dialog.");
		println(" * Press 'm' to stretch the image's RGB component range to 0–255.");
		println(" * Press '=' to use a gamma function to make the image lighter.");
		println(" * Press '-' to use a gamma function to make the image darker.");
		println(" * Press 'S' to save the audio signal to an audio file.");
		println(" * Press 's' to save the image to a PNG file.");
		println(" * Press 'f' to sharpen the image with a Laplacian. Press 'w' to hear it.");
		println(" * Press 'F' to boost audio highs with a second-difference filter. Press 'W' to see it.");
		println(" * Press 'n' to normalize audio to a peak of " + peak + " dBFS. Press 'W' to write the result to the image.");
		println(" * Press 'a' to toggle image readback between HSB brightness (default) and RGB luminosity.");
		println(" * Press 'w' to transcode the image using the selected readback mode and write it to the audio signal.");
		println(" * Press 'W' to transcode the audio signal and write it to the image.");
		println(" * Press '?' to show the Help Message in the console.");
	}
	
	/**
	 * Utility method for applying hue and saturation values from a source array of RGB values
	 * to the brightness values in a target array of RGB values, using a lookup table to redirect indexing.
	 * 
	 * @param colorSource    a source array of RGB data from which to obtain hue and saturation values
	 * @param graySource     an target array of RGB data from which to obtain brightness values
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

	public void mouseClicked() {
		audioMouseClick(mouseX, mouseY);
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
	
	public int audioMouseClick(int x, int y) {
		int sampleX = clipToWidth(x);
		int sampleY = clipToHeight(y);
		int samplePos = getSamplePos(sampleX, sampleY);
		int varyDuration = calcSampleLen(durationMS);
		return playSample(sampleX, sampleY, samplePos, varyDuration, 0.9f);
	}

	/**
	 * Calculates the index of the image pixel within the signal path,
	 * taking the shifting of pixels and audioSignal into account.
	 * See the MusicWindowBox sketch for use of a windowed buffer in this calculation. 
	 * 
	 * @param x    an x coordinate within mapImage and display bounds
	 * @param y    a y coordinate within mapImage and display bounds
	 * @return     the index of the sample corresponding to (x,y) on the signal path
	 */
	public int getSamplePos(int x, int y) {
	  int pos = mapper.lookupSignalPos(x, y);
	  // calculate how much animation has shifted the indices into the buffer
	  int mapSize = mapper.getSize();
	  totalShift = (totalShift + shift % mapSize + mapSize) % mapSize;
	  return (pos + totalShift) % mapSize;
	}

	
	/**
	 * @return a length in samples with some Gaussian variation
	 */
	public int calcSampleLen(int durationMS) {
		float vary = 0; 
		// skip the fairly rare negative numbers
		while (vary <= 0) {
			vary = (float) gauss(1.0, 0.0625);
		}
		// PASamplerInstrument accepts sampleCount in source-buffer samples.
		float bufferRate = synth.getBufferSampleRate();
		int len = (int)(abs((vary * durationMS) * bufferRate / 1000.0f));
		int actualLength = (int)((len / bufferRate) * 1000);
		if (isDebugging) println("---- calcSampleLen result = "+ len +" source samples at "+ bufferRate +" Hz buffer rate, "+ actualLength +" milliseconds");
		return len;
	}

	/**
	 * Returns a Gaussian variable using a Java library call to
	 * {@code Random.nextGaussian}.
	 * 
	 * @param mean
	 * @param variance
	 * @return a Gaussian-distributed random number with mean {@code mean} and
	 *         variance {@code variance}
	 */
	public double gauss(double mean, double variance) {
		return rando.nextGaussian() * Math.sqrt(variance) + mean;
	}

	/**
	 * Plays an audio sample with PASamplerInstrument and default ADSR.
	 * 
	 * @param sampleX      x-coordinate of the playback marker
	 * @param sampleY      y-coordinate of the playback marker
	 * @param samplePos    position of the sample in the audio buffer
	 * @param sampleCount  number of source-buffer samples to play
	 * @param amplitude    amplitude of the samples on playback
	 * @return calculated event duration in output samples
	 */
	public int playSample(int sampleX, int sampleY, int samplePos, int sampleCount, float amplitude) {
		sampleCount = synth.playSample(samplePos, sampleCount, amplitude);
		int durationMS = (int)(sampleCount/sampleRate * 1000);
		println("----- audio event duration = "+ durationMS +" millisconds");
		timeLocsArray.add(new TimedLocation(sampleX, sampleY, durationMS + millis()));
		// return the length of the sample
		return sampleCount;
	}

	
	public void writeImageToAudio() {
		println("----- writing image to signal ");
		mapImage.loadPixels();
		audioSignal = new float[mapper.getSize()];
		ChannelNames readbackChannel = useLightness ? ChannelNames.L : ChannelNames.ALL;
		mapper.mapImgToSig(mapImage.pixels, audioSignal, readbackChannel);
		playBuffer.setBufferSize(mapper.getSize());
		playBuffer.setChannel(0, audioSignal);
		if (playBuffer != null) println("--->> audioBuffer length channel 0 = "+ playBuffer.getChannel(0).length);
	}

	
	/*----------------------------------------------------------------*/
	/*                                                                */
	/*                       UTILITY METHODS                          */
	/*                                                                */
	/*----------------------------------------------------------------*/

	// ------------- HISTOGRAM AND GAMMA ADJUSTMENTS ------------- // 
		
	public int[] getHistoBounds(int[] source) {
	    int min = 255;
	    int max = 0;
	    for (int i = 0; i < source.length; i++) {
	      int[] comp = PixelAudioMapper.rgbComponents(source[i]);
	      for (int j = 0; j < comp.length; j++) {
	        if (comp[j] > max) max = comp[j];
	        if (comp[j] < min) min = comp[j];
	      }
	    }
	    println("--- min", min, " max ", max);
	    return new int[]{min, max};
	}

	// histogram stretch -- run getHistoBounds to determine low and high
	public int[] stretch(int[] source, int low, int high) {
	  if (low >= high) return source.clone();
	  int[] out = new int[source.length];
	  int r = 0, g = 0, b = 0;
	  for (int i = 0; i < out.length; i++) {
	    int[] comp = PixelAudioMapper.rgbComponents(source[i]);
	    r = comp[0];
	    g = comp[1];
	    b = comp[2];
	    r = constrain(round(map(r, low, high, 0, 255)), 0, 255);
	    g = constrain(round(map(g, low, high, 0, 255)), 0, 255);
	    b = constrain(round(map(b, low, high, 0, 255)), 0, 255);
	    out[i] = PixelAudioMapper.composeColor(r, g, b, 255);
	  }
	  return out;
	}

	/**
	 * Adds a scaled four-neighbor 3×3 Laplacian to HSB brightness, repeating the
	 * nearest pixel at the borders. Hue and saturation are retained.
	 *
	 * @param pixels    source pixels in row-major order
	 * @param width     image width
	 * @param height    image height
	 * @return the sharpened image pixels
	 */
	public int[] filterImage(int[] pixels, int width, int height) {
		float[] brightness = new float[pixels.length];
		float[] hsb = new float[3];
		for (int i = 0; i < pixels.length; i++) {
			brightness[i] = PixelAudioMapper.brightness(pixels[i], hsb);
		}
		int[] filtered = new int[pixels.length];
		for (int y = 0; y < height; y++) {
			int row = y * width;
			int above = max(0, y - 1) * width;
			int below = min(height - 1, y + 1) * width;
			for (int x = 0; x < width; x++) {
				int i = row + x;
				float center = brightness[i];
				float response = (center - brightness[row + max(0, x - 1)])
					+ (center - brightness[row + min(width - 1, x + 1)])
					+ (center - brightness[above + x])
					+ (center - brightness[below + x]);
				// The response spans -4 to 4 for brightness in [0, 1].
				float sharpened = center + response * 0.25f;
				filtered[i] = PixelAudioMapper.applyBrightness(2.0f * sharpened - 1.0f, pixels[i], hsb);
			}
		}
		return filtered;
	}

	/**
	 * Adds the response of [-1, 2, -1] / 4 to the source, repeating the nearest
	 * sample at either end. Reduces overall gain if the result exceeds full scale.
	 *
	 * @param signal    source samples in the range [-1, 1]
	 * @return the filtered audio signal
	 */
	public float[] filterAudio(float[] signal) {
		float[] filtered = new float[signal.length];
		for (int i = 0; i < signal.length; i++) {
			float left = signal[max(0, i - 1)];
			float right = signal[min(signal.length - 1, i + 1)];
			float response = ((signal[i] - left) + (signal[i] - right)) * 0.25f;
			filtered[i] = signal[i] + response;
		}
		float peakProtectionGain = AudioUtility.protectPeak(filtered, 1.0f);
		if (isDebugging) {
			float rms = AudioUtility.computeRMS(filtered);
			println("Audio filter | peak protection gain:", peakProtectionGain, "| output RMS:", rms);
		}
		return filtered;
	}

	public void setGamma(float gamma) {
	  if (gamma != 1.0) {
	    this.gammaTable = new int[256];
	    for (int i = 0; i < gammaTable.length; i++) {
	      float c = i/(float)(gammaTable.length - 1);
	      gammaTable[i] = (int) Math.round(Math.pow(c, gamma) * (gammaTable.length - 1));
	    }
	  }
	}

	public int[] adjustGamma(int[] source) {
	  int[] out = new int[source.length];
	  int r = 0, g = 0, b = 0;
	  for (int i = 0; i < out.length; i++) {
	    int[] comp = PixelAudioMapper.rgbComponents(source[i]);
	    r = comp[0];
	    g = comp[1];
	    b = comp[2];
	    r = gammaTable[r];
	    g = gammaTable[g];
	    b = gammaTable[b];
	    out[i] = PixelAudioMapper.composeColor(r, g, b, 255);
	  }
	  return out;
	}	
	
	/**
	 * Copies an audio signal and normalizes the copy to a peak of 0 dBFS.
	 * This has the effect of making its transcoded image range from 0..255.
	 *
	 * @param signal    the source audio samples
	 * @return a peak-normalized copy of the signal
	 */
	public float[] normalize(float[] signal, float peak) {
		float[] normalized = signal.clone();
		AudioUtility.normalizePeakDb(normalized, peak);
		return normalized;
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
	    String fileName = selectedFile.getName();
	    int extensionStart = fileName.lastIndexOf('.');
	    String fileTag = extensionStart > 0 ? fileName.substring(extensionStart + 1) : "";
	    if (extensionStart > 0) fileName = fileName.substring(0, extensionStart);
	    if (fileTag.equalsIgnoreCase("png") || fileTag.equalsIgnoreCase("jpg") || fileTag.equalsIgnoreCase("jpeg")) {
	      imageFile = selectedFile;
	      println("--- Selected color file "+ fileName +"."+ fileTag);
	      // apply the color data (hue, saturation) in the selected image to our display image, mapImage
	      applyImageColor(imageFile, mapImage);
	    } 
	    else {
	      println("----- File is not a recognized image format ending with \"png\", \"jpg\", or \"jpeg\".");
	    }
	  } 
	  else {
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
	      println("----- Selected file " + fileName + "." + fileTag + " at "
	          + filePath.substring(0, filePath.length() - fileName.length()));
	      // if (nd != null) nd.oscSendFileInfo(filePath, fileName, fileTag);
	      loadAudioFile(audioFile);
	    } 
	    else if (fileTag.equalsIgnoreCase("png") || fileTag.equalsIgnoreCase("jpg")
	        || fileTag.equalsIgnoreCase("jpeg")) {
	      // we chose an image file
	      imageFile = selectedFile;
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
	 * Attempts to load audio data from a selected file into playBuffer, then calls
	 * writeAudioToImage() to transcode audio data and write it to a mapImage channel.
	 * An all-channel load updates playback at the file's original sample rate.
	 * An individual-channel load updates only the image.
	 * 
	 * @param audioFile    an audio file
	 */
	public void loadAudioFile(File audioFile) {
		MultiChannelBuffer loaded = new MultiChannelBuffer(1024, 1);
		float fileSampleRate = minim.loadFileIntoBuffer(audioFile.getAbsolutePath(), loaded);
		if (fileSampleRate <= 0 || loaded.getBufferSize() == 0) {
			println("-- Unable to load audio: " + audioFile.getName());
			return;
		}
		loaded.setBufferSize(mapper.getSize());
		float[] loadedSignal = Arrays.copyOf(loaded.getChannel(0), mapper.getSize());
		if (chan == ChannelNames.ALL) {
			playBuffer = loaded;
			audioSignal = loadedSignal;
			synth.setBuffer(audioSignal, fileSampleRate);
			totalShift = 0;    // reset animation shift
		}
		writeAudioToImage(loadedSignal, mapper, mapImage, chan);
	}

	
	/**
	 * Convenience method to call writeAudioToImage(float[], PixelAudioMapper, PImage, PixelAudioMapper.ChannelNames)
	 * with audioSignal, mapper, and mapImage and ChannelNames.L as arguments.
	 */
	public void writeAudioToImage() {
		writeAudioToImage(audioSignal, mapper, mapImage, ChannelNames.L);
	}
	
	/**
	 * Transcodes audio data in sig[] and writes it to color channel chan of mapImage 
	 * using the lookup tables in mapper to redirect indexing. Calls mapper.mapSigToImg(), 
	 * which will throw an IllegalArgumentException if sig.length != img.pixels.length
	 * or sig.length != mapper.getSize(). 
	 * 
	 * @param sig         an source array of float, should be audio data in the range [-1.0, 1.0]
	 * @param mapper      a PixelAudioMapper
	 * @param img         a target PImage, modified by audio data in sig
	 * @param chan        a color channel
	 */
	public void writeAudioToImage(float[] sig, PixelAudioMapper mapper, PImage img, PixelAudioMapper.ChannelNames chan) {
	  // If sig.length == mapper.getSize() == mapImage.width * mapImage.height, we can call safely mapper.mapSigToImg()  
	  img.loadPixels();
	  mapper.mapSigToImg(sig, img.pixels, chan);
	  img.updatePixels();
	}

	/**
	 * Loads image data into mapImage. An all-channel load also transcodes HSB
	 * brightness to the playback signal. An individual-channel load updates only the image.
	 * 
	 * @param imgFile    an image file
	 */
	public void loadImageFile(File imgFile) {
	  PImage img = loadImage(imgFile.getAbsolutePath());
	  if (img == null || img.width <= 0 || img.height <= 0) {
	    println("-- Unable to load image: " + imgFile.getName());
	    return;
	  }
	  // calculate w and h for copying image to display (mapImage)
	  int w = img.width > mapImage.width ? mapImage.width : img.width;
	  int h = img.height > mapImage.height ? mapImage.height : img.height;
	  if (chan == PixelAudioMapper.ChannelNames.ALL) {
	    // copy the image directly using Processing copy command
	    mapImage.copy(img, 0, 0, w, h, 0, 0, w, h);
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
	    return;
	  }
	  // prepare to copy image data to audio variables
	  // resize the buffer to the mapper size, if necessary -- signal will not be overwritten
	  if (playBuffer.getBufferSize() != mapper.getSize()) playBuffer.setBufferSize(mapper.getSize());
	  audioSignal = playBuffer.getChannel(0);
	  writeImageToAudio(mapImage, mapper, audioSignal, PixelAudioMapper.ChannelNames.L);
	  // now that the image data has been written to audioSignal, set audioBuffer channel 0 to the new audio data
	  playBuffer.setChannel(0, audioSignal);
	  // pass the updated signal to our sampling synth 
	  synth.setBuffer(audioSignal, sampleRate);
	  totalShift = 0;    // reset animation shift
	}

	/**
	 * This method writes a color channel from the an image to an audio signal, fulfilling a 
	 * central concept of the PixelAudio library: image is sound. Calls mapper.mapImgToSig(), 
	 * which will throw an IllegalArgumentException if img.pixels.length != sig.length or 
	 * img.width * img.height != mapper.getWidth() * mapper.getHeight(). 
	 * 
	 * @param img       a PImage, a source of data
	 * @param mapper    a PixelAudioMapper, handles mapping between image and audio signal
	 * @param sig       an target array of float in audio format, rewritten by this method
	 * @param chan      a color channel
	 */
	public void writeImageToAudio(PImage img, PixelAudioMapper mapper, float[] sig, PixelAudioMapper.ChannelNames chan) {
	  sig = mapper.mapImgToSig(img.pixels, sig, chan);
	}    


	public void saveToAudio() {
	  // File folderToStartFrom = new File(dataPath("") + "/");
	  // selectOutput("Select an audio file to write to:", "audioFileSelectedWrite", folderToStartFrom);
	  selectOutput("Select an audio file to write to:", "audioFileSelectedWrite");
	}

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
	    saveAudioToFile(audioSignal, sampleRate, fileName);
	  } catch (IOException e) {
	    println("--->> There was an error outputting the audio file " + fileName +", "  + e.getMessage());
	  } catch (UnsupportedAudioFileException e) {
	    println("--->> The file format is unsupported " + e.getMessage());
	  }
	}

	/**
	 * Saves audio data to 16-bit integer PCM format, which Processing can also open.
	 * This same method can be called as a static method in PixelAudio.
	 * 
	 * @param samples       an array of floats in the audio range (-1.0f, 1.0f)
	 * @param sampleRate    audio sample rate for the file
	 * @param fileName      name of the file to save to
	 * @throws IOException  an Exception you'll need to handle to call this method (see keyPressed entry for 's')
	 * @throws UnsupportedAudioFileException    another Exception (see keyPressed entry for 's')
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
	
}
