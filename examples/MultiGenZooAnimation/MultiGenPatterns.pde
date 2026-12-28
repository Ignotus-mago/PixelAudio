String[] patternNames = {
  "Hilbert loop 3x2",
  "Hilbert loop 6x4",
  "Hilbert + Zigzag loop 6x4",
  "Hilbert stack ortho",
  "Hilbert stack bou",
  "Hilbert rows ortho",
  "Hilbert columns ortho",
  "Zigzag loop 6x4",
  "Zigzag rows ortho",
  "Zigzag rows alt ortho",
  "Zigzag columns ortho",
  "Zigzag columns alt ortho",
  "Random zigzag 6x4",
  "Random zigzag 12x8",
  "Random boustrophedon 6x4",
  "Random Hilbert 6x4",
  "Random Hilbert 12x8",
  "Random Hilbert 24x16",
  "Oriented Boustrophedon 6x4",
  "Horizontal Boustrophedon",
  "Vertical Boustrophedon",
  "Diagonal zigzag",
  "Hilbert",
  "Moore"
};

// short names for AffineTransformType transforms
public static AffineTransformType r270 = AffineTransformType.R270;
public static AffineTransformType r90 = AffineTransformType.R90;
public static AffineTransformType r180 = AffineTransformType.R180;
public static AffineTransformType flipx = AffineTransformType.FLIPX;
public static AffineTransformType fx270 = AffineTransformType.FX270;
public static AffineTransformType fx90 = AffineTransformType.FX90;
public static AffineTransformType flipy = AffineTransformType.FLIPY;
static final AffineTransformType nada = AffineTransformType.NADA;

public PixelMapGen createPattern(int selector) {
  // Choose tile sizes that fill 1536 x 1024 at native resolution.
  int genW = 256;
  if (selector == 0 || selector == 18) genW = 512;
  if (selector == 3 || selector == 4 || selector == 13 || selector == 16) genW = 128;
  if (selector == 17) genW = 64;
  int genH = genW;
  switch (selector) {
  case 0:
    return HilbertGen.hilbertLoop3x2(genW, genH);
  case 1:
    return HilbertGen.hilbertMultigenLoop(6, 4, genW);
  case 2:
    return MultiGen.hilbertZigzagLoop6x4(genW, genH);
  case 3:
    return HilbertGen.hilbertVerticalStackOrtho(3, 8, 4, genW, genH);
  case 4:
    return HilbertGen.hilbertVerticalStackBou(3, 8, 4, genW, genH);
  case 5:
    return HilbertGen.hilbertRowOrtho(6, 4, genW, genH);
  case 6:
    return HilbertGen.hilbertColumnOrtho(6, 4, genW, genH);
  case 7:
    return DiagonalZigzagGen.zigzagLoop6x4(genW, genH);
  case 8:
    return DiagonalZigzagGen.zigzagRowOrtho(6, 4, genW, genH);
  case 9:
    return DiagonalZigzagGen.zigzagRowAltOrtho(6, 4, genW, genH);
  case 10:
    return DiagonalZigzagGen.zigzagColumnOrtho(6, 4, genW, genH);
  case 11:
    return DiagonalZigzagGen.zigzagColumnAltOrtho(6, 4, genW, genH);
  case 12:
    return zigzagRowRandomFlip(6, 4, genW, genH);
  case 13:
    return zigzagRowRandomFlip(12, 8, genW, genH);
  case 14:
    return boustrophRowRandom(6, 4, genW, genH);
  case 15:
    return hilbertRowRandomFlip(6, 4, genW, genH);
  case 16:
    return hilbertRowRandomFlip(12, 8, genW, genH);
  case 17:
    return hilbertRowRandomFlip(24, 16, genW, genH);
  case 18:
    return BoustropheGen.boustrophRowOriented(3, 2, genW, genH, nada);
  case 19:
    return new BoustropheGen(1536, 1024);         // horizontal
  case 20:
    return new BoustropheGen(1024, 1536, r90);    // vertical
  case 21:
    return new DiagonalZigzagGen(1536, 1024);
  case 22:
    return new HilbertGen(squareSize, squareSize);
  case 23:
    return new MooreGen(squareSize, squareSize);
  default:
    return HilbertGen.hilbertLoop3x2(genW, genH);
  }
}

/**
 * Creates a MultiGen with rows * cols DiagonalZigzagGens.
 * Note that you should set values for such that:
 * (rows * genW) == width and (cols * genH) == height.
 * The MultiGen steps along rows.
 * "Ortho" implies that each row starts at the left edge.
 * The orientation of the diagonals is randomized.
 *
 * @param cols    number of vertical columns
 * @param rows    number of horizontal rows
 * @param genW    width of an individual PixelMapGen
 * @param genH    height of an individual PixelMapGen
 * @return        a MultiGen created from rows * cols PixelMapGens
 */
public MultiGen zigzagRowRandomFlip(int cols, int rows, int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int y = 0; y < rows; y++) {
    for (int x = 0; x < cols; x++) {
      genList.add(new DiagonalZigzagGen(genW, genH, PixelMapGen.randomTransform(rand)));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(cols * genW, rows * genH, offsetList, genList);
}

/**
 * Creates a MultiGen with rows * cols BoustropheGens.
 * Note that you should set values for such that:
 * (rows * genW) == width and (cols * genH) == height.
 *
 * @param cols    number of vertical columns wide
 * @param rows    number of horizontal rows high
 * @param genW    width of an individual PixelMapGen
 * @param genH    height of an individual PixelMapGen
 * @return        a MultiGen created from rows * cols PixelMapGens
 */
public MultiGen boustrophRowRandom(int cols, int rows, int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int y = 0; y < rows; y++) {
    for (int x = 0; x < cols; x++) {
      genList.add(new BoustropheGen(genW, genH, PixelMapGen.randomTransform(rand)));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(cols * genW, rows * genH, offsetList, genList);
}

/**
 * Creates a MultiGen with rows * cols HilbertGens.
 * Note that you should set values for such that:
 * (rows * genW) == width and (cols * genH) == height
 * and that genH == genW and both are powers of 2.
 * The orientation of the HilbertGens is randomized.
 *
 * @param cols    number of vertical columns wide
 * @param rows    number of horizontal rows high
 * @param genW    width of an individual PixelMapGen
 * @param genH    height of an individual PixelMapGen
 * @return        a MultiGen created from rows * cols PixelMapGens
 */
public MultiGen hilbertRowRandomFlip(int cols, int rows, int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int y = 0; y < rows; y++) {
    for (int x = 0; x < cols; x++) {
      genList.add(new HilbertGen(genW, genH, PixelMapGen.randomTransform(rand)));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(cols * genW, rows * genH, offsetList, genList);
}
