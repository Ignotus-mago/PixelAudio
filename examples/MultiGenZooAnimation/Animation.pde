void loadPattern(int index) {
  PImage previousFrame = keepFrame ? mapImage : null;
  patternIndex = Math.floorMod(index, patternNames.length);
  // Drop references to the old coordinate arrays before building new ones.
  mapper = null;
  gen = null;
  gen = createPattern(patternIndex);
  patternWidth = gen.getWidth();
  patternHeight = gen.getHeight();
  if (selectedTransform() != nada) gen.setTransformType(selectedTransform());
  rebuildMapper(previousFrame);
}

AffineTransformType selectedTransform() {
  return PixelMapGen.transArray[transformIndex];
}

void selectTransform(int index) {
  if (index == transformIndex) return;
  PImage previousFrame = keepFrame ? mapImage : null;
  // Undo the old orientation before applying the new one. This also
  // preserves the component orientations in randomized patterns.
  AffineTransformType old = selectedTransform();
  if (old != nada) gen.setTransformType(old == r90 ? r270 : old == r270 ? r90 : old);
  transformIndex = index;
  gen.setTransformType(selectedTransform());
  rebuildMapper(previousFrame);
}

void rebuildMapper(PImage previousFrame) {
  mapper = new PixelAudioMapper(gen);
  pathColors = null;
  shiftedPathColors = null;
  resetFrame(previousFrame);
}

void resetFrame(PImage previousFrame) {
  int w = mapper.getWidth();
  int h = mapper.getHeight();
  if (previousFrame != null || sourceAudio == null) {
    baseImage = fitImage(previousFrame == null ? sourceImage : previousFrame, w, h);
  } else {
    // Take the first w*h samples, padding short files with silence.
    baseImage = createImage(w, h, RGB);
    baseImage.loadPixels();
    mapper.mapSigToImg(Arrays.copyOf(sourceAudio, mapper.getSize()), baseImage.pixels);
    baseImage.updatePixels();
  }
  baseImage.loadPixels();
  mapImage = createImage(w, h, ARGB);
  // A captured frame already contains the old shift.
  totalShift = 0;
  renderFrame();
}

PImage fitImage(PImage source, int w, int h) {
  if (source.width == w && source.height == h) return source.copy();
  // Center crop to preserve proportions, then resize to the mapper.
  float scale = max(w / (float) source.width, h / (float) source.height);
  int cropW = max(1, min(source.width, round(w / scale)));
  int cropH = max(1, min(source.height, round(h / scale)));
  PImage fitted = source.get((source.width - cropW) / 2, (source.height - cropH) / 2, cropW, cropH);
  fitted.resize(w, h);
  return fitted;
}

void stepAnimation() {
  stepAnimation(direction * shift);
}

/**
 * Returns the unsigned path shift to use for a frame of video. Override this
 * method to vary the speed over the course of an export. The default keeps
 * the currently selected live-animation shift.
 *
 * @param frame zero-based frame currently being rendered
 * @param duration total number of frames in the video
 * @return path positions to advance for this frame
 */
public int shiftForVideoFrame(int frame, int duration) {
  return shift;
}

void stepAnimation(int signedShift) {
  totalShift = PixelAudioMapper.wrap(totalShift + signedShift, mapper.getSize());
  renderFrame();
}

void renderFrame() {
  mapImage.loadPixels();
  mapper.copyPixelsAlongPathShifted(baseImage.pixels, mapImage.pixels, totalShift);
  mapImage.updatePixels();
}


PImage pathColorsForFrame() {
  if (pathColors == null) buildPathColors();
  if (totalShift == 0) return pathColors;
  if (shiftedPathColors == null) {
    shiftedPathColors = createImage(mapper.getWidth(), mapper.getHeight(), RGB);
    pathColorShift = 0;
  }
  if (pathColorShift != totalShift) {
    shiftedPathColors.loadPixels();
    mapper.copyPixelsAlongPathShifted(pathColors.pixels, shiftedPathColors.pixels, totalShift);
    shiftedPathColors.updatePixels();
    pathColorShift = totalShift;
  }
  return shiftedPathColors;
}

void buildPathColors() {
  pathColors = createImage(mapper.getWidth(), mapper.getHeight(), RGB);
  pathColors.loadPixels();
  int[] positions = mapper.getSignalToImageLUT();
  pushStyle();
  colorMode(HSB, positions.length, 100, 100);
  for (int i = 0; i < positions.length; i++) {
    pathColors.pixels[positions[i]] = color(i, 100, 50);
  }
  popStyle();
  pathColors.updatePixels();
}

void drawBoundaries() {
  if (!(gen instanceof MultiGen)) return;
  MultiGen multi = (MultiGen) gen;
  ArrayList<int[]> offsets = multi.getOffsetList();
  if (offsets == null) return;
  pushStyle();
  noFill();
  stroke(255);
  for (int i = 0; i < offsets.size(); i++) {
    int[] offset = offsets.get(i);
    PixelMapGen component = multi.getGenList().get(i);
    // Transform opposite corners of each tile with the full raster dimensions.
    int[] a = BitmapTransform.coordTransform(offset[0], offset[1],
      patternWidth, patternHeight, selectedTransform());
    int[] b = BitmapTransform.coordTransform(offset[0] + component.getWidth() - 1,
      offset[1] + component.getHeight() - 1, patternWidth, patternHeight, selectedTransform());
    rect(min(a[0], b[0]), min(a[1], b[1]), abs(a[0] - b[0]), abs(a[1] - b[1]));
  }
  popStyle();
}

final int menuWidth = 290;
final int transformMenuWidth = 165;
final int videoMenuX = menuWidth + transformMenuWidth;
final int videoMenuWidth = 145;
final int rowHeight = 27;

void drawMenu(String[] names, int selected, int x, int w) {
  for (int i = 0; i < names.length; i++) {
    int y = headerHeight + i * rowHeight;
    noStroke();
    fill(i == selected ? 80 : 35);
    rect(x, y, w, rowHeight);
    fill(255);
    text(names[i], x + 12, y + rowHeight / 2);
  }
}
