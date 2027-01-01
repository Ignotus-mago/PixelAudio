import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.sound.sampled.*;

import com.hamoid.VideoExport;
import ddf.minim.Minim;
import ddf.minim.MultiChannelBuffer;
import net.paulhertz.pixelaudio.*;
import processing.event.KeyEvent;

/**
 * Testing ground for the visual effects of different PixelMapGens.
 * Shift a picture along the signal paths from MultiGenZoo. Try the same picture
 * and shift with several generators, then keep a frame and animate it again
 * along a different path. Open a sound file to see how its waveform folds.
 *
 * Click the generator name or press 'g' for the generator list.
 * Click the transform name or press 't' to orient the entire signal path.
 * Left/right selects a generator.
 * 'q' changes the size of square generators.
 * Space plays or pauses.
 * Up/down adjusts the shift by 1.
 *    Hold Shift to move to the next multiple of 16 in either direction.
 * 'a' reverses playback.
 * '.' and '>' step with playback. ',' and '<' step against it.
 * 'p' toggles the switch policy.
 * 'r' restores the original source.
 * 'b' shows component boundaries.
 * 'c' shows signal order as a color overlay.
 * 'o' opens an image or audio file.
 * 's' saves a PNG.
 * 'w' saves a mono WAV.
 * Click Video in the menu bar to set the duration (60 seconds by default).
 * 'v' saves MP4 video at 24 fps.
 *
 */

final int imageWidth = 1536;
final int imageHeight = 1024;
final int headerHeight = 40;
int squareSize = 1024;
int patternIndex;
final Random rand = new Random();

// The original source survives generator changes. baseImage is the
// unshifted working image, and mapImage is the frame we display.
PImage sourceImage;
float[] sourceAudio;
float sampleRate = 44100;
PImage baseImage;
PImage mapImage;
PImage pathColors;
PImage shiftedPathColors;
int pathColorShift;
PixelMapGen gen;
PixelAudioMapper mapper;
Minim minim;
final ConcurrentLinkedQueue<Runnable> fileActions = new ConcurrentLinkedQueue<>();

int totalShift;
int shift = 256;
int direction = 1;
boolean isAnimating;
static final int VIDEO_FRAME_RATE = 24;
final String[] videoDurationNames = {" 15 seconds", " 30 seconds", " 60 seconds", "120 seconds", "240 seconds", "360 seconds"};
final int[] videoDurations = {15, 30, 60, 120, 240, 360};
int videoDurationIndex = 2;
int videoFrameCount;
VideoExport videoExport;
PImage videoImage;
int videoFrame;
boolean keepFrame;
boolean showBoundaries;
boolean showColors;
boolean showMenu;
boolean showTransformMenu;
boolean showVideoMenu;
final String[] transformNames = {"r270", "r90", "r180", "flipx", "fx270", "fx90", "flipy", "nada"};
int transformIndex = transformNames.length - 1;
int patternWidth;
int patternHeight;

public void settings() {
  size(imageWidth, imageHeight + headerHeight, JAVA2D);
}

public void setup() {
  new PixelAudio(this);
  frameRate(24);
  textSize(15);
  // A raster-order test picture makes the first comparison repeatable.
  sourceImage = createImage(imageWidth, imageHeight, RGB);
  sourceImage.loadPixels();
  for (int y = 0; y < imageHeight; y++) {
    for (int x = 0; x < imageWidth; x++) {
      int stripe = (x / 64 + y / 64) % 2 == 0 ? 48 : 0;
      sourceImage.pixels[y * imageWidth + x] =
        color(x * 207 / imageWidth + stripe, y * 207 / imageHeight + stripe, 144 + stripe);
    }
  }
  sourceImage.updatePixels();
  loadPattern(0);

  File source = new File(sketchPath("../examples_data/crane_pattern.png"));
  if (source.isFile()) fileSelected(source);
  showHelp();
}

/* ----------------------------- DISPLAY AND KEYS ----------------------------- */

public void draw() {
  // File chooser callbacks may run on a different thread. Queue their work
  // so the sketch handles it before updating or displaying the next frame.
  Runnable action;
  while ((action = fileActions.poll()) != null) action.run();
  if (videoExport != null) {
    stepAnimation(direction * shiftForVideoFrame(videoFrame, videoFrameCount));
  } else if (isAnimating && !showMenu && !showTransformMenu && !showVideoMenu) {
    stepAnimation();
  }
  background(24);
  // A quarter turn can make the raster taller than the display.
  float scale = min(1, min(width / (float) mapImage.width, imageHeight / (float) mapImage.height));
  float x = (width - mapImage.width * scale) / 2;
  float y = headerHeight + (imageHeight - mapImage.height * scale) / 2;
  pushMatrix();
  translate(x, y);
  scale(scale);
  image(mapImage, 0, 0);
  if (showColors) {
    tint(255, 120);
    image(pathColorsForFrame(), 0, 0);
    noTint();
  }
  if (showBoundaries) drawBoundaries();
  popMatrix();
  if (videoExport != null) {
    videoImage.copy(g, 0, headerHeight, width, imageHeight, 0, 0, width, imageHeight);
    videoExport.saveFrame();
    videoFrame++;
    if (videoFrame >= videoFrameCount) finishVideoOutput();
  }
  fill(255);
  textAlign(LEFT, CENTER);
  text("[G] Generators  " + patternNames[patternIndex], 12, headerHeight / 2);
  text("[T] Transform  " + transformNames[transformIndex], menuWidth + 12, headerHeight / 2);
  text("Video  " + videoDurations[videoDurationIndex] + " s", videoMenuX + 12, headerHeight / 2);
  text(mapImage.width + " x " + mapImage.height + "    Shift " + direction * shift
    + "    Phase " + totalShift + "    P: " + (keepFrame ? "Keep current frame" : "Reset to source"),
    videoMenuX + videoMenuWidth + 12, headerHeight / 2);
  if (showMenu) drawMenu(patternNames, patternIndex, 0, menuWidth);
  if (showTransformMenu) drawMenu(transformNames, transformIndex, menuWidth, transformMenuWidth);
  if (showVideoMenu) drawMenu(videoDurationNames, videoDurationIndex, videoMenuX, videoMenuWidth);
}

public void mousePressed() {
  if (mouseY < headerHeight && mouseX < menuWidth) {
    showMenu = !showMenu;
    showTransformMenu = false;
    showVideoMenu = false;
  } else if (mouseY < headerHeight && mouseX < videoMenuX) {
    showTransformMenu = !showTransformMenu;
    showMenu = false;
    showVideoMenu = false;
  } else if (mouseY < headerHeight && mouseX < videoMenuX + videoMenuWidth) {
    showVideoMenu = !showVideoMenu;
    showMenu = false;
    showTransformMenu = false;
  } else if (mouseY >= headerHeight) {
    int row = (mouseY - headerHeight) / rowHeight;
    if (showMenu && mouseX < menuWidth && row < patternNames.length
      && row != patternIndex) loadPattern(row);
    if (showTransformMenu && mouseX >= menuWidth && mouseX < menuWidth + transformMenuWidth
      && row < transformNames.length) selectTransform(row);
    if (showVideoMenu && mouseX >= videoMenuX && mouseX < videoMenuX + videoMenuWidth
      && row < videoDurations.length) videoDurationIndex = row;
    showMenu = false;
    showTransformMenu = false;
    showVideoMenu = false;
  }
}

public void keyPressed(KeyEvent event) {
  if (key == CODED) {
    if (keyCode == LEFT) loadPattern(patternIndex - 1);   // previous gen
    if (keyCode == RIGHT) loadPattern(patternIndex + 1);  // next gen
    boolean coarseStep = event.isShiftDown();
    // Multiples of 16 align with the 4 x 4 blocks in a Hilbert path.
    if (keyCode == UP) shift = min(65536, coarseStep ? (shift / 16 + 1) * 16 : shift + 1);
    if (keyCode == DOWN) {
      if (!coarseStep) shift = max(1, shift - 1);
      else if (shift > 16) shift = ((shift - 1) / 16) * 16;
    }
    return;
  }
  switch (Character.toLowerCase(key)) {
  case 'g':
    showVideoMenu = false;
    showMenu = !showMenu;
    showTransformMenu = false;
    break;
  case 't':
    showVideoMenu = false;
    showTransformMenu = !showTransformMenu;
    showMenu = false;
    break;
  case ' ':
    isAnimating = !isAnimating;
    break;
  case 'a':
    direction = -direction;
    break;
  case '.':
  case '>':
    stepAnimation();
    break;
  case ',':
  case '<':
    stepAnimation(-direction * shift);
    break;
  case 'p':
    keepFrame = !keepFrame;
    break;
  case 'r':
    resetFrame(null);
    break;
  case 'b':
    showBoundaries = !showBoundaries;
    break;
  case 'c':
    showColors = !showColors;
    break;
  case 'q':
    squareSize = squareSize == 1024 ? 512 : 1024;
    if (patternIndex >= 20) loadPattern(patternIndex);
    break;
  case 'o':
    chooseFile();
    break;
  case 's':
    saveToImage();
    break;
  case 'w':
    saveToAudio();
    break;
  case 'v':
    if (videoExport == null) startVideoOutput();
    else finishVideoOutput();
    break;
  case 'h':
    showHelp();
    break;
  }
}

/**
 * Help messages print to console.
 */
public void showHelp() {
  println(" * Click the generator name or press 'g' for the generator list.");
  println(" * Click the transform name or press 't' to orient the entire signal path.");
  println(" * Left/right selects a generator. ");
  println(" * 'q' changes the size of square generators.");
  println(" * Space plays or pauses. ");
  println(" * Up/down adjusts the shift by 1.");
  println(" *    Hold Shift to move to the next multiple of 16 in either direction.");
  println(" * 'a' reverses playback. ");
  println(" * '.' and '>' step with playback. ',' and '<' step against it.");
  println(" * 'p' toggles the switch policy. ");
  println(" * 'r' restores the original source.");
  println(" * 'b' shows component boundaries. ");
  println(" * 'c' shows signal order as a color overlay.");
  println(" * 'o' opens an image or audio file.");
  println(" * 's' saves a PNG. ");
  println(" * 'w' saves a mono WAV.");
  println(" * Click Video in the menu bar to set the duration (60 seconds by default).");
  println(" * 'v' saves MP4 video at 24 fps (press again to stop early).");
}
