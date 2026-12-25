/** Starts a fixed-duration video export using the current image and shift settings. */
public void startVideoOutput() {
  showMenu = false;
  showTransformMenu = false;
  showVideoMenu = false;
  int durationSeconds = videoDurations[videoDurationIndex];
  videoFrameCount = durationSeconds * VIDEO_FRAME_RATE;
  videoFrame = 0;
  String fileName = sketchPath("MultiGenZooAnimation.mp4");
  videoImage = createImage(width, imageHeight, RGB);
  videoExport = new VideoExport(this, fileName, videoImage);
  videoExport.setFrameRate(VIDEO_FRAME_RATE);
  videoExport.startMovie();
  println("-- Recording " + durationSeconds + " seconds of video to " + fileName);
}

/** Finishes the current video cleanly; also permits an early stop with 'v'. */
public void finishVideoOutput() {
  if (videoExport == null) return;
  videoExport.endMovie();
  videoExport = null;
  videoImage = null;
  println("-- Video complete after " + videoFrame + " frames.");
}

/** Calls Processing's selectInput method to choose an audio or image file. */
public void chooseFile() {
  selectInput("Choose an audio file or an image file:", "fileSelected");
}

/**
 * Handles the file chooser result and loads the source on the sketch thread.
 *
 * @param selectedFile the file the user selected, or null if canceled
 */
public void fileSelected(File selectedFile) {
  if (selectedFile == null) {
    println("----- No audio or image file was selected.");
    return;
  }
  fileActions.add(() -> loadSource(selectedFile));
}

void loadSource(File file) {
  String name = file.getName().toLowerCase(Locale.ROOT);
  if (name.endsWith(".wav") || name.endsWith(".aiff") || name.endsWith(".aif")
    || name.endsWith(".mp3") || name.endsWith(".au")) {
    if (minim == null) minim = new Minim(this);
    MultiChannelBuffer buffer = new MultiChannelBuffer(1024, 1);
    float rate = minim.loadFileIntoBuffer(file.getAbsolutePath(), buffer);
    if (rate <= 0 || buffer.getBufferSize() == 0) {
      println("Unable to read audio: " + file);
      return;
    }
    // Use the first channel for the mono signal path.
    sourceAudio = Arrays.copyOf(buffer.getChannel(0), buffer.getBufferSize());
    sampleRate = rate;
    sourceImage = null;
  } else {
    PImage loaded = loadImage(file.getAbsolutePath());
    if (loaded == null || loaded.width <= 0 || loaded.height <= 0) {
      println("Unable to read image: " + file);
      return;
    }
    sourceImage = loaded;
    sourceAudio = null;
    sampleRate = 44100;
  }
  resetFrame(null);
}

// ------------- SAVE AUDIO OR IMAGE ------------- //

// Capture the frame and its sample rate before the file chooser opens.
PImage imageToSave;
float[] audioSignalToSave;
float sampleRateToSave;

/** Selects an output file for the current frame, read in signal-path order. */
public void saveToAudio() {
  if (audioSignalToSave != null) return;
  mapImage.loadPixels();
  audioSignalToSave = mapper.mapImgToSig(mapImage.pixels, new float[mapper.getSize()]);
  sampleRateToSave = sampleRate;
  selectOutput("Select an audio file to write to:", "audioFileSelectedWrite");
}

/** @param selection a file to write as audio, or null if canceled */
public void audioFileSelectedWrite(File selection) {
  fileActions.add(() -> {
    float[] samples = audioSignalToSave;
    audioSignalToSave = null;
    if (selection == null) {
      println("Window was closed or the user hit cancel.");
      return;
    }
    String fileName = outputFileName(selection, ".wav");
    try {
      saveAudioToFile(samples, sampleRateToSave, fileName);
    }
    catch (IOException e) {
      println("--->> There was an error outputting the audio file " + fileName + ", " + e.getMessage());
    }
  }
  );
}

/**
 * Saves samples as mono, 16-bit PCM in a WAV file.
 *
 * @param samples    audio values in the range [-1, 1]
 * @param sampleRate sample rate for the output file
 * @param fileName   path to the output file
 * @throws IOException if the file cannot be written
 */
public void saveAudioToFile(float[] samples, float sampleRate, String fileName) throws IOException {
  byte[] audioBytes = new byte[samples.length * 2];
  int index = 0;
  for (float sample : samples) {
    int intSample = Math.round(constrain(sample, -1, 1) * 32767);
    audioBytes[index++] = (byte) (intSample & 0xFF);
    audioBytes[index++] = (byte) ((intSample >> 8) & 0xFF);
  }
  AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
  ByteArrayInputStream byteStream = new ByteArrayInputStream(audioBytes);
  try (AudioInputStream audioStream = new AudioInputStream(byteStream, format, samples.length)) {
    AudioSystem.write(audioStream, AudioFileFormat.Type.WAVE, new File(fileName));
  }
}

/** Selects an output file for a PNG of the current mapImage. */
public void saveToImage() {
  if (imageToSave != null) return;
  imageToSave = mapImage.copy();
  selectOutput("Select an image file to write to:", "imageFileSelectedWrite");
}

/** @param selection a file to write as an image, or null if canceled */
public void imageFileSelectedWrite(File selection) {
  fileActions.add(() -> {
    PImage img = imageToSave;
    imageToSave = null;
    if (selection == null) {
      println("Window was closed or the user hit cancel.");
      return;
    }
    saveImageToFile(img, outputFileName(selection, ".png"));
  }
  );
}

public void saveImageToFile(PImage img, String fileName) {
  if (!img.save(fileName)) println("--->> Unable to save image: " + fileName);
}

String outputFileName(File selection, String extension) {
  String path = selection.getAbsolutePath();
  return selection.getName().toLowerCase(Locale.ROOT).endsWith(extension) ? path : path + extension;
}

public void stop() {
  finishVideoOutput();
  if (minim != null) minim.stop();
  super.stop();
}
