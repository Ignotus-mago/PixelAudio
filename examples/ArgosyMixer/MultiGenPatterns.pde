/*----------------------------------------------------------------*/
/*                                                                */
/*                 BEGIN PATTERN MAKING METHODS                   */
/*                                                                */
/*      Generalized version of these methods are available        */
/*      in the PixelAudio library. Use these as examples          */
/*      of how to roll your own MultiGens.                        */
/*                                                                */
/*----------------------------------------------------------------*/

/**
 *
 * NAMING CONVENTIONS
 *
 * A tiled pattern creates a MultiGen instance
 * from a list of PixelMapGen objects (genList) and coordinate points (offsetList)
 * where they will be displayed. MultiGen creates a single signal path over all
 * the PixelMapGen objects. The path may be *continuous*, which is to say that
 * the path through each PixelMapGen object ("gen" for short) only has to step
 * one pixel up, down, left, or right to connect to the next gen. It may even
 * create a loop, where the last pixel in the path is one step away from the
 * first pixel. This is reflected in the naming conventions.
 *
 * In the method names, "ortho" refers to gens that are aligned in rows (or
 * columns) where each new row begins one unit down from the previous row,
 * always adding new gens in the same direction. In the "bou" methods
 * (named for boustrophodon, a method of writing text in alternating directions),
 * each successive row or column goes in the opposite direction from the previous
 * one. The bou methods may provide continuous paths, the ortho methods are
 * inherently discontinous, like row major bitmaps or video scanlines.
 *
 * Looping methods are are almost always more complex than bou and necessarily
 * more complex than ortho methods. Like the Hilbert curve, they involve
 * changes in direction reminiscent of folding. Looping methods often have
 * constraints on the numbers of rows and columns that can produce a loop.
 * The constraints arise from the connectivity offered by the different
 * PixelMapGen child classes: Hilbert gens have connections at two adjacent
 * corners, DiagonalZigzag gens have connections at opposite corners.
 * Moore gens are loops to begin with, and have no connections, but are
 * good for very symmetrical pattern-making.
 *
 */

/**
 * Creates a MultiGen with rows * cols DiagonalZigzagGens.
 * Note that you should set values for such that:
 * (rows * genW) == width and (cols * genH) == height.
 * The MultiGen steps along rows.
 * "Ortho" implies that each row starts at the left edge.
 * The orientation of the diagonals is randomized.
 *
 * @param cols    number of vertical columns
 * @param rows    number of horiaontal rows
 * @param genW    width of an individual PixelMapGen
 * @param genH    height of an indvidual PixelMapGen
 * @return        a MultiGen created from rows * cols PixelMapGens
 */
public MultiGen zigzagRowRandomFlip(int cols, int rows, int genW, int genH) {
  // list of PixelMapGens that create an image using mapper
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  // list of x,y coordinates for placing gens from genList
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int y = 0; y < rows; y++) {
    for (int x = 0; x < cols; x++) {
      genList.add(new DiagonalZigzagGen(genW, genH, randomTransform()));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(width, height, offsetList, genList);
}

/**
 * Creates a MultiGen with rows * cols BoustropheGens.
 * Note that you should set values for such that:
 * (rows * genW) == width and (cols * genH) == height.
 *
 * @param cols    number of vertical columns wide
 * @param rows    number of horiaontal rows high
 * @param genW    width of an individual PixelMapGen
 * @param genH    height of an indvidual PixelMapGen
 * @return        a MultiGen created from rows * cols PixelMapGens
 */
public MultiGen boustrophRowRandom(int cols, int rows, int genW, int genH) {
  // list of PixelMapGens that create an image using mapper
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  // list of x,y coordinates for placing gens from genList
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int y = 0; y < rows; y++) {
    for (int x = 0; x < cols; x++) {
      genList.add(new BoustropheGen(genW, genH, randomTransform()));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(width, height, offsetList, genList);
}

/**
 * Creates a MultiGen with rows * cols HilbertGens.
 * Note that you should set values for such that:
 * (rows * genW) == width and (cols * genH) == height
 * and that genH == genW and both are powers of 2.
 * The orientation of the HilbertGens is randomized.
 *
 * @param cols    number of vertical columns wide
 * @param rows    number of horiaontal rows high
 * @param genW    width of an individual PixelMapGen
 * @param genH    height of an indvidual PixelMapGen
 * @return        a MultiGen created from rows * cols PixelMapGens
 */
public MultiGen hilbertRowRandomFlip(int cols, int rows, int genW, int genH) {
  // list of PixelMapGens that create an image using mapper
  ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
  // list of x,y coordinates for placing gens from genList
  ArrayList<int[]> offsetList = new ArrayList<int[]>();
  for (int y = 0; y < rows; y++) {
    for (int x = 0; x < cols; x++) {
      genList.add(new HilbertGen(genW, genH, randomTransform()));
      offsetList.add(new int[] {x * genW, y * genH});
    }
  }
  return new MultiGen(width, height, offsetList, genList);
}

/**
 * Returns a randomly selected AffineTransformType. @see PixelMapGen.
 * @return    a random element from transArray
 */
public AffineTransformType randomTransform() {
  return this.transArray[rand.nextInt(this.transArray.length)];
}


/**
 * A method for creating a PixelMapGen (MultiGen) to initialize and return a PixelAudioMapper,
 * called by the GUI methods genMenu1_hit() and genMenu2_hit().
 *
 * @param selector    number to select a particular method to create MultiGen, keyed to GUI.
 * @param gen         a PixelMapGen object that will contain the new PixelMapGen on completion
 * @return            a PixelAudioMapper created with the new PixelMapGen
 */
public PixelAudioMapper selectMapper(int selector, PixelMapGen gen) {
  switch (selector) {
    case(0):
      gen = HilbertGen.hilbertLoop3x2(width/3, height/2);
      break;
    case(1):
      gen = HilbertGen.hilbertMultigenLoop(6, 4, width/6);
      break;
    case(2):
      gen = MultiGen.hilbertZigzagLoop6x4(width/6, height/4);
      break;
    case(3):
      gen = HilbertGen.hilbertVerticalStackOrtho(3, 8, 4, imageWidth/12, imageHeight/8);
      break;
    case(4):
      gen = HilbertGen.hilbertVerticalStackBou(3, 8, 4, imageWidth/12, imageHeight/8);
      break;
    case(5):
      gen = HilbertGen.hilbertRowOrtho(6, 4, height/4, width/6);
      break;
    case(6):
      gen = HilbertGen.hilbertColumnOrtho(6, 4, height/4, width/6);
      break;
    case(7):
      gen = DiagonalZigzagGen.zigzagLoop6x4(width/6, height/4);
      break;
    case(8):
      gen = DiagonalZigzagGen.zigzagRowOrtho(6, 4, width/6, height/4);
      break;
    case(9):
      gen = DiagonalZigzagGen.zigzagRowAltOrtho(6, 4, width/6, height/4);
      break;
    case(10):
      gen = DiagonalZigzagGen.zigzagColumnOrtho(6, 4, width/6, height/4);
      break;
    case(11):
      gen = DiagonalZigzagGen.zigzagColumnAltOrtho(6, 4, width/6, height/4);
      break;
    case(12):
      gen = zigzagRowRandomFlip(6, 4, width/6, height/4);
      break;
    case(13):
      gen = zigzagRowRandomFlip(12, 8, width/12, height/8);
      break;
    case(14):
      gen = boustrophRowRandom(6, 4, width/6, height/4);
      break;
    case(15):
      gen = hilbertRowRandomFlip(6, 4, width/6, height/4);
      break;
    case(16):
      gen = hilbertRowRandomFlip(12, 8, width/12, height/8);
      break;
    case(17):
      gen = hilbertRowRandomFlip(24, 16, width/24, height/16);
      break;
    default:
      gen = HilbertGen.hilbertLoop3x2(width/3, height/2);
      break;
  }
  return new PixelAudioMapper(gen);
}

/*------------------------------------------------------------------*/
/*                                                                  */
/*                    END PATTERN MAKING METHODS                    */
/*                                                                  */
/*------------------------------------------------------------------*/
