/**
 * ImageChannelsAudio demonstrates how to combine image and audio files in color
 * channels and hear the effects of image processing. Loading into an individual
 * channel changes the image. Press 'w' to turn the resulting pixels into audio
 * using HSB brightness or a weighted mix of red, green, and blue.
 * QUICK START
 *
 * 1. Run ImageChannelsAudio. Press 'o' to load an image or audio file into all
 *   channels and initialize playback. Look in the library's examples/examples_data/
 *   directory for sample files.
 * 2. Press 'r', 'g', or 'b' to open a file into just the red, green, or blue
 *   channel. Try an audio file in one channel and an image in another. Use 'h',
 *   'v', or 'l' for HSB hue, saturation, or brightness.
 * 3. Press 'a' to switch from the default HSB brightness to RGB luminosity
 *   (0.30 red + 0.59 green + 0.11 blue). Press 'w' to write that mix to the audio
 *   signal, then click a spot in the image to listen.
 * 4. Press '+' to lighten the image or '-' to darken it with gamma. Press
 *   'w' again and click the same spot to hear what changed. Press '?' for all
 *   key commands.
 *
 * Screenshot: ../../src/net/paulhertz/pixelaudio/example/doc-files/loadimagetoaudio.png
 * Blending image and audio data in different image color channels.
 *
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
 *
 * Audio files are loaded without resampling. An all-channel audio load sets the
 * sampler to the file's sample rate. Individual-channel loads keep the current
 * playback signal and rate. After 'w', all channels in the result share the
 * readback rate, so sources with different original rates may sound different.
 *
 * You can also write the audio signal to the image with the 'W' key command. This will 
 * convert the audioSignal into HSB Brightness values and write them to mapImage.
 * If you open this image in all color channels or in the HSB Brightness channel 
 * and then write it to the audio channel, you will get a reasonably good recreation
 * of the audio, at 8-bit resolution.
 *
 * An audio signal or image can be loaded to various channels of the image: Red, 
 * Green, Blue or all channels in the RGB color space or Hue, Brightness, or
 * Saturation in the HSB color space. HSB Hue operations on grayscale images may 
 * result in no change to the image. Grayscale images have no saturation or hue,
 * only brightness, when they are represented in the HSB color space. Loading the
 * saturation of a grayscale image or a transcoded audio file to a color image
 * will turn it gray. To work more effectively with HSB, we can load both hue and
 * saturation from a color image to another color image or to a grayscale image, 
 * maintaining the brightness channel of the target image, with the 'c' command key.
 *
 * Image and audio data admit similar operations. Compare audio normalization
 * ('n') with histogram stretching ('m'). Normalization uses a peak of 0 dBFS
 * by default. The stretch maps the observed RGB component range to 0–255, using the
 * same endpoints for all three channels. For headroom, a custom stretch could
 * use a narrower range centered at 127.5. In grayscale, 64–191 is roughly
 * equivalent to a -6 dBFS peak, and 37–218 to a -3 dBFS peak. With a color
 * image, the actual peak after 'w' depends on the readback mode and pixel colors.
 * You can make the image brighter ('=' and '+' keys) or darker ('-' or '_' key)
 * using a gamma function, a non-linear adjustment.
 *
 * Compare sharpening an image ('f') with high-pass filtering the audio ('F').
 * Press 'w' to hear the sharpened image or 'W' to see the filtered audio.
 * Repeated 'F' passes can boost a few audio peaks enough that peak protection
 * turns down the whole signal. After 'W', samples closer to zero map to
 * mid-brightness, so the image can look grayer even while those peaks stand out.
 *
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
 *
 * PLEASE NOTE: Hue (H) and Saturation (V) operations may have no effect on gray pixels.
 * ALSO: Image brightness determines image audio. Images with uniform brightness will be silent.
 *
 */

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
