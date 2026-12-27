//-------------------------------------------//
//               JSON FILE I/O               //
//-------------------------------------------//

// WaveSynthBuilder handles JSON loading and saving.

/*
 * Select a file of WaveData objects in JSON format to open.
 * See WaveSynthEditor for JSON i/o using WaveSynthBuilder methods.
 */
public void loadWaveData() {
  File folderToStartFrom = new File(dataPath("") + jsonFolder + "//*.json");
  selectInput("Select a file to open", "fileSelectedOpen", folderToStartFrom);
}

public void fileSelectedOpen(File selection) {
  try {
    if (!WaveSynthBuilder.getJSONFromFile(selection, wavesynth)) return;
    animSteps = wavesynth.getAnimSteps();
    animStop = wavesynth.getStop();
    wavesynth.prepareAnimation();
    wavesynth.renderFrame(0);
    currentDataFile = selection;
    currentFileName = selection.getAbsolutePath();
    surface.setTitle(currentFileName);
    println(WaveSynthBuilder.waveSynthAsString(wavesynth));
  } finally {
    isAnimating = oldIsAnimating;
  }
}

public void saveWaveData() {
  selectOutput("Select a file to write to:", "fileSelectedWrite");
}

public void fileSelectedWrite(File selection) {
  String savedPath = WaveSynthBuilder.saveWaveSynthJSON(this, selection, wavesynth);
  if (savedPath.isEmpty()) return;
  currentFileName = savedPath;
  currentDataFile = new File(savedPath);
  surface.setTitle(savedPath);
}
