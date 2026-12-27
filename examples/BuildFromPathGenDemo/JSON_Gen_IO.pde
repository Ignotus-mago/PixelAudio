// -------------------------- //
//       JSON FILE I/O        //
// -------------------------- //

public void exportGenData(PixelMapGen gen) {
  currentGen = gen;
  selectOutput("Select a file to write to:", "fileSelectedWrite");
}

public void fileSelectedWrite(File selection) {
  if (selection == null) {
    println("Window was closed or the user hit cancel.");
    return;
  }
  println("User selected " + selection.getAbsolutePath());
  // Do we have a .json at the end?
  if (!selection.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".json")) {
    // missing ".json"
    currentFileName = selection.getAbsolutePath() + ".json";
  } 
  else {
    currentFileName = selection.getAbsolutePath();
  }
  saveJSONObject(BuildFromPathGen.toJson(currentGen), currentFileName);
}

public void importGenData() {
  oldIsAnimating = isAnimating;
  isAnimating = false;
  selectInput("Select a file to open", "fileSelectedOpen");
}

public void fileSelectedOpen(File selection) {
  try {
    if (selection == null) return;
    PixelMapGen loaded = BuildFromPathGen.fromJson(loadJSONObject(selection.getAbsolutePath()));
    mapper.setGenerator(loaded);
    currentGen = loaded;
    currentFileName = selection.getAbsolutePath();
    if (mapper.getWidth() != width || mapper.getHeight() != height) {
      windowResize(mapper.getWidth(), mapper.getHeight());
    }
    initImages();
  } catch (RuntimeException ex) {
    println("Could not load signal path: " + ex.getMessage());
  } finally {
    isAnimating = oldIsAnimating;
  }
}
