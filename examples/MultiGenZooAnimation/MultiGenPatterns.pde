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
    return hilbertLoop3x2(genW, genH);
  case 1:
    return hilbertLoop6x4(genW);
  case 2:
    return hilbertZigzagLoop6x4(genW, genH);
  case 3:
    return hilbertStackOrtho(3, 8, 4, genW, genH);
  case 4:
    return hilbertStackBou(3, 8, 4, genW, genH);
  case 5:
    return hilbertRowOrtho(6, 4, genW, genH);
  case 6:
    return hilbertColumnOrtho(6, 4, genW, genH);
  case 7:
    return zigzagLoop6x4(genW, genH);
  case 8:
    return zigzagRowOrtho(6, 4, genW, genH);
  case 9:
    return zigzagRowAltOrtho(6, 4, genW, genH);
  case 10:
    return zigzagColumnOrtho(6, 4, genW, genH);
  case 11:
    return zigzagColumnAltOrtho(6, 4, genW, genH);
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
    return hilbertLoop3x2(genW, genH);
  }
}

/**
 * hilbertLoop3x2() returns a looping fractal signal path consisting of
 * 6 Hilbert gens, 3 wide by 2 tall, to fit a 3 * genW by 2 * genH image.
 * This method is available as a static method of HilbertGen.
 *
 * Note that genH must equal genW and both must be powers of 2.
 *
 * @param genW    width of each HilbertGen
 * @param genH    height of each HilbertGen
 * @return        a MultiGen consisting of 6 HilbertGens linked together by one signal path
 */
public MultiGen hilbertLoop3x2(int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  genList.add(new HilbertGen(genW, genH, fx270));
  offsetList.add(new int[] {0, 0});
  genList.add(new HilbertGen(genW, genH, nada));
  offsetList.add(new int[] {genW, 0});
  genList.add(new HilbertGen(genW, genH, fx90));
  offsetList.add(new int[] {2 * genW, 0});
  genList.add(new HilbertGen(genW, genH, fx90));
  offsetList.add(new int[] {2 * genW, genH});
  genList.add(new HilbertGen(genW, genH, r180));
  offsetList.add(new int[] {genW, genH});
  genList.add(new HilbertGen(genW, genH, fx270));
  offsetList.add(new int[] {0, genH});
  return new MultiGen(3 * genW, 2 * genH, offsetList, genList);
}

/**
 * Generates a MultiGen with 6 * 4 HilbertGen components and a continuous signal path.
 * @param genW   width of a single PixelMapGen
 * @return a MultiGen with 6 * 4 HilbertGen components
 */
public MultiGen hilbertLoop6x4(int genW) {
  return HilbertGen.hilbertMultigenLoop(6, 4, genW);
}

/**
 * This method creates a MultiGen consisting of a mix of zigzag and Hilbert curves
 * in 6 columns and 4 rows arranged to provide a continuous loop.
 *
 * @param genW   width of a single PixelMapGen composing the MultiGen
 * @param genH   height of a single PixelMapGen composing the MultiGen
 * @return a MultiGen with a signal path composed of HilbertGens and DiagonalZigzagGens.
 */
public MultiGen hilbertZigzagLoop6x4(int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  int[][] locs = {{0, 0}, {0, 1}, {0, 2}, {0, 3}, {1, 3}, {1, 2}, {2, 2}, {2, 3},
    {3, 3}, {3, 2}, {4, 2}, {4, 3}, {5, 3}, {5, 2}, {5, 1}, {5, 0},
    {4, 0}, {4, 1}, {3, 1}, {3, 0}, {2, 0}, {2, 1}, {1, 1}, {1, 0}};
  AffineTransformType[] trans = {r270, r270, nada, r270, r90, fx270, nada, r270,
    r90, r90, fx90, nada, r90, r90, r180, r90,
    r270, fx90, r180, r90, r270, r270, fx270, r180};
  char[] cues = {'H', 'D', 'D', 'H', 'D', 'H', 'D', 'H',
    'H', 'D', 'H', 'D', 'H', 'D', 'D', 'H',
    'D', 'H', 'D', 'H', 'H', 'D', 'H', 'D'};
  for (int i = 0; i < trans.length; i++) {
    offsetList.add(new int[] {locs[i][0] * genW, locs[i][1] * genH});
    if (cues[i] == 'H') {
      genList.add(new HilbertGen(genW, genH, trans[i]));
    } else {
      genList.add(new DiagonalZigzagGen(genW, genH, trans[i]));
    }
  }
  return new MultiGen(6 * genW, 4 * genH, offsetList, genList);
}

/**
 * This method creates a vertical stacks of rows of HilbertGens. Each row
 * begins genH pixels down from the previous row, back at the beginning
 * of the previous row (i.e., in "row major" order, like a bitmap). This
 * method pairs nicely with an image with 3 columns of with 8 rows of words,
 * using the image as a control surface for sampling an audio file with
 * words recorded at the appropriate locations to match the screen order.
 * The signal path jumps from the end of the last gen in each row to the
 * beginning of the first gen in the next row. The path in each row is
 * continuous, which provides some interesting optical effects.
 *
 * @param stacks    the number of stacks
 * @param rows      the number of rows in each stack
 * @param units     the number of gens in each row
 * @param genW      the width of each gen, a power of 2
 * @param genH      the height of each gen, equal to genW
 * @return          a MultiGen consisting of stacks * rows * units PixelMapGens
 */
public MultiGen hilbertStackOrtho(int stacks, int rows, int units, int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int s = 0; s < stacks; s++) {
    for (int r = 0; r < rows; r++) {
      int shift = s * units;
      for (int u = 0; u < units; u++) {
        genList.add(new HilbertGen(genW, genH));
        offsetList.add(new int[] {(u + shift) * genW, r * genH});
      }
    }
  }
  return new MultiGen(stacks * units * genW, rows * genH, offsetList, genList);
}

/**
 * This method creates a vertical stacks of rows of HilbertGens. Each row
 * begins genH pixels down from the previous row. Alternating rows add units
 * in opposite directions. This means path continuity is possible in each
 * stack by changing the orientation of the gens; however, it isn't fully
 * implemented in this example. Hint: choosing the right orientation for
 * each gen will assure path continuity.
 *
 * @param stacks    the number of stacks
 * @param rows      the number of rows in each stack
 * @param units     the number of gens in each row
 * @param genW      the width of each gen, a power of 2
 * @param genH      the height of each gen, equal to genW
 * @return          a MultiGen consisting of stacks * rows * units PixelMapGens
 */
public MultiGen hilbertStackBou(int stacks, int rows, int units, int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int s = 0; s < stacks; s++) {
    for (int r = 0; r < rows; r++) {
      int shift = s * units;
      if (r % 2 == 1) {
        for (int u = 0; u < units; u++) {
          genList.add(new HilbertGen(genW, genH, flipx));
          offsetList.add(new int[] {(u + shift) * genW, r * genH});
        }
      } else {
        for (int u = units; u > 0; u--) {
          genList.add(new HilbertGen(genW, genH, flipy));
          offsetList.add(new int[] {(u + shift - 1) * genW, r * genH});
        }
      }
    }
  }
  return new MultiGen(stacks * units * genW, rows * genH, offsetList, genList);
}

/**
 * This method creates rows of HilbertGens, starting each row from the left
 * and adding gens. The odd rows are flipped vertically and the even rows are
 * unchanged. The unchanged HilbertGen starts at upper left corner and ends at
 * upper right corner, so this provides some possibilities of symmetry between rows.
 * The path is not continuous.
 *
 * @param cols    number of columns of gens wide
 * @param rows    number of rows of gens high
 * @param genW    width of each gen (same as genH and a power of 2)
 * @param genH    height of each gen
 * @return        a MultiGen composed of cols * rows PixelMapGens
 */
public MultiGen hilbertRowOrtho(int cols, int rows, int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int y = 0; y < rows; y++) {
    for (int x = 0; x < cols; x++) {
      genList.add(new HilbertGen(genW, genH, y % 2 == 0 ? nada : flipy));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(cols * genW, rows * genH, offsetList, genList);
}

/**
 * This variation on hilbertRowOrtho arranges the gens vertically, in columns.
 *
 * @param cols    number of columns of gens wide
 * @param rows    number of rows of gens high
 * @param genW    width of each gen (same as genH and a power of 2)
 * @param genH    height of each gen
 * @return        a MultiGen composed of cols * rows PixelMapGens
 */
public MultiGen hilbertColumnOrtho(int cols, int rows, int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int x = 0; x < cols; x++) {
    for (int y = 0; y < rows; y++) {
      genList.add(new HilbertGen(genW, genH, x % 2 == 0 ? r270 : r90));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(cols * genW, rows * genH, offsetList, genList);
}

/**
 * @param genW    width of each zigzag gen
 * @param genH    height of each zigzag gen
 * @return        a looping MultiGen with 6 rows x 4 columns of DiagonalZigzagGen instances
 */
public MultiGen zigzagLoop6x4(int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  int[][] locs = {{0, 0}, {1, 0}, {2, 0}, {3, 0}, {4, 0}, {5, 0},
    {5, 1}, {5, 2}, {5, 3}, {4, 3}, {4, 2}, {4, 1},
    {3, 1}, {3, 2}, {3, 3}, {2, 3}, {2, 2}, {2, 1},
    {1, 1}, {1, 2}, {1, 3}, {0, 3}, {0, 2}, {0, 1}};
  AffineTransformType[] trans = {r90, fx90, r90, fx90, r90, fx90,
    r270, fx90, r270, fx270, r90, fx270,
    r270, fx90, r270, fx270, r90, fx270,
    r270, fx90, r270, fx270, r90, fx270};
  for (int i = 0; i < trans.length; i++) {
    offsetList.add(new int[] {locs[i][0] * genW, locs[i][1] * genH});
    genList.add(new DiagonalZigzagGen(genW, genH, trans[i]));
  }
  return new MultiGen(6 * genW, 4 * genH, offsetList, genList);
}

/**
 * Creates a MultiGen with rows * cols DiagonalZigzagGens.
 * Note that you should set values for such that:
 * (rows * genW) == width and (cols * genH) == height.
 * "Ortho" implies that each row starts at the left edge.
 * The orientation of the the diagonals changes for alternate rows.
 *
 * @param cols    number of vertical columns
 * @param rows    number of horizontal rows
 * @param genW    width of an individual PixelMapGen
 * @param genH    height of an individual PixelMapGen
 * @return        a MultiGen created from rows * cols PixelMapGens
 */
public MultiGen zigzagRowOrtho(int cols, int rows, int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int y = 0; y < rows; y++) {
    for (int x = 0; x < cols; x++) {
      genList.add(new DiagonalZigzagGen(genW, genH, y % 2 == 0 ? flipy : nada));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(cols * genW, rows * genH, offsetList, genList);
}

/**
 * Creates a MultiGen with rows * cols DiagonalZigzagGens.
 * Note that you should set values for such that:
 * (rows * genW) == width and (cols * genH) == height.
 * "Ortho" implies that each row starts at the left edge.
 * The orientation of the the diagonals is more complex than
 * zigzagRowOrtho(), hence the "Alt" in the method name.
 *
 * @param cols    number of vertical columns
 * @param rows    number of horizontal rows
 * @param genW    width of an individual PixelMapGen
 * @param genH    height of an individual PixelMapGen
 * @return        a MultiGen created from rows * cols PixelMapGens
 */
public MultiGen zigzagRowAltOrtho(int cols, int rows, int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int y = 0; y < rows; y++) {
    for (int x = 0; x < cols; x++) {
      boolean flip = (x + y) % 2 == 0;
      genList.add(new DiagonalZigzagGen(genW, genH, flip ? flipy : nada));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(cols * genW, rows * genH, offsetList, genList);
}

/**
 * Creates a MultiGen with rows * cols DiagonalZigzagGens.
 * Note that you should set values for such that:
 * (rows * genW) == width and (cols * genH) == height.
 * The MultiGen steps along columns rather than rows.
 * "Ortho" implies that each column starts at the top edge.
 * The orientation of the diagonals alternates one column to the next.
 *
 * @param cols    number of vertical columns
 * @param rows    number of horizontal rows
 * @param genW    width of an individual PixelMapGen
 * @param genH    height of an individual PixelMapGen
 * @return        a MultiGen created from rows * cols PixelMapGens
 */
public MultiGen zigzagColumnOrtho(int cols, int rows, int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int x = 0; x < cols; x++) {
    for (int y = 0; y < rows; y++) {
      genList.add(new DiagonalZigzagGen(genW, genH, x % 2 == 0 ? fx270 : r90));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(cols * genW, rows * genH, offsetList, genList);
}

/**
 * Creates a MultiGen with rows * cols DiagonalZigzagGens.
 * Note that you should set values for such that:
 * (rows * genW) == width and (cols * genH) == height.
 * The MultiGen steps along columns rather than rows.
 * "Ortho" implies that each column starts at the top edge.
 * The orientation of the diagonals is more complex than zigzagColumnOrtho(),
 * hence "Alt" in the method name.
 *
 * @param cols    number of vertical columns wide
 * @param rows    number of horizontal rows high
 * @param genW    width of an individual PixelMapGen
 * @param genH    height of an individual PixelMapGen
 * @return        a MultiGen created from rows * cols PixelMapGens
 */
public MultiGen zigzagColumnAltOrtho(int cols, int rows, int genW, int genH) {
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int x = 0; x < cols; x++) {
    for (int y = 0; y < rows; y++) {
      boolean useFx270 = x % 2 == y % 2;
      genList.add(new DiagonalZigzagGen(genW, genH, useFx270 ? fx270 : r90));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(cols * genW, rows * genH, offsetList, genList);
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
