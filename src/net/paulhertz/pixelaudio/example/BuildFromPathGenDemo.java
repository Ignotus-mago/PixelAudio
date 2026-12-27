package net.paulhertz.pixelaudio.example;

import processing.core.*;

import java.io.File;
import java.util.ArrayList;

import net.paulhertz.pixelaudio.*;


/**
 * {@code BuildFromPathGenDemo} shows how {@link PixelMapGen} data can be stored in and
 * loaded from a JSON file.
 * <p>
 * There are three JSON files available in the data folder of this sketch:
 * vertical.json, bigDiagonal.json, multigen.json.
 * BuildFromPathGen writes a versioned header with format, version, and type,
 * plus the legacy PXAU/BGEN identifier. It also reads older files.
 * The width, height, and pixelMap fields describe the signal path.
 *
 * <pre>{@code 
 *   "PXAU": "BGEN"
 *   "width": <PixelMapGen width>
 *   "height": <PixelMapGen height>
 *   "pixelMap": [...]
 * }</pre>
 * <p>
 * {@code pixelMap} keys an array of integers that are the values of the indices of the signal path,
 * {@code signalToImageLUT}, from a {@code PixelMapGen}. The signalToImageLUT values can be decoded to (x, y)
 * coordinates and used to initialize the remaining fields of a {@code BuildFromPathGen}. Most of the
 * work gets done by calling {@code importGenDataJSON(JSONObject json)} with the data loaded from the
 * JSON file. The type of PixelMapGen created in importGenDataJSON() is a {@code BuildFromPathGen}.
 * The BuildFromPathGen constructor requires width and height. To complete initialization,
 * you must call {@code BuildFromPathGen.setPixelMap()} with the integer array derived from the JSON
 * data. Then call {@code BuildFromPathGen.generate()} to initialize all remaining variables.
 * </p>
 * <pre>{@code 
 *     BuildFromPathGen myGen = new BuildFromPathGen(w, h);
 *     int[] pixelMap = map.toIntArray();
 *     // always call BuildFromPathGen.setPixelMap() before you call BuildFromPathGen.generate()
 *     myGen.setPixelMap(pixelMap);
 *     myGen.generate();
 * }</pre>
 * <p>
 * For most purposes, the BuildFromPathGen can be handled as PixelMapGen. Note that only the
 * signalToImageLUT data is saved to the JSON. Color data and audio samples are external to the
 * PixelMapGen. You can save them to image or audio files and reload them later.
 * </p>
 */
public class BuildFromPathGenDemo extends PApplet {

	PixelAudio pixelaudio;
	HilbertGen hGen;
	MultiGen multigen;
	int genWidth = 256;          // width of each gen (must be a power of 2 for HilbertGen
	int genHeight = 256;         // height of each gen (must equal width of genO
	int rows = 3;                // number of rows of gens
	int columns = 2;             // number of columns of gens
	PixelAudioMapper mapper;     // PixelAudioMapper to handle mapping of pixels to image

	PImage mapImage;             // A PImage to display
	PImage baseImage;            // A PImage for reference
	int[] colors;                // an array of color values for pixels
	int shift = 512;             // amount to displace pixels for animation
	int totalShift = 0;          // accumulated shift while animating
	boolean isAnimating = false;    // well, are we animating or not?
	boolean oldIsAnimating;

	// for JSON file I/O
	String currentFileName;
	PixelMapGen currentGen;

	public static void main(String[] args) {
		PApplet.main(new String[] { BuildFromPathGenDemo.class.getName() });
	}

	public void settings() {
		size(rows * genWidth, columns * genHeight);
	}

	public void setup() {
		windowResizable(true);
		// 1. initialize PixelAudio
		pixelaudio = new PixelAudio(this);
		// 2. create a multigen for immediate display
		multigen = hilbertLoop3x2(genWidth, genHeight);
		currentGen = multigen;
		// 3. initialize a PixelAudioMapper object with the gen
		mapper = new PixelAudioMapper(currentGen);
		// 4. create an image for display
		mapImage = createImage(width, height, RGB);
		// 5. get colors to display on the signal path of mapImage
		initImages();
	}

	/**
	 * Generates a looping fractal signal path consisting of 6 HilbertGens,
	 * arranged 3 wide and 2 tall, to fit a 3 * genW by 2 * genH image.
	 * This particular MultiGen configuration was used so extensively in
	 * my sample code that I've given it its own static method in HilbertGen.
	 *
	 * Note that genW must be a power of 2 and genH == genW. For the
	 * image size we're using in this example, image width = 3 * genW
	 * and image height = 2 * genH.
	 *
	 * @param genW    width of each HilbertGen
	 * @param genH    height of each HilbertGen
	 * @return
	 */
	public MultiGen hilbertLoop3x2(int genW, int genH) {
		// list of PixelMapGens that create a path through an image using PixelAudioMapper
		ArrayList<PixelMapGen> genList = new ArrayList<PixelMapGen>();
		// list of x,y coordinates for placing gens from genList
		ArrayList<int[]> offsetList = new ArrayList<int[]>();
		genList.add(new HilbertGen(genW, genH, AffineTransformType.FX270));
		offsetList.add(new int[] { 0, 0 });
		genList.add(new HilbertGen(genW, genH, AffineTransformType.NADA));
		offsetList.add(new int[] { genW, 0 });
		genList.add(new HilbertGen(genW, genH, AffineTransformType.FX90));
		offsetList.add(new int[] { 2 * genW, 0 });
		genList.add(new HilbertGen(genW, genH, AffineTransformType.FX90));
		offsetList.add(new int[] { 2 * genW, genH });
		genList.add(new HilbertGen(genW, genH, AffineTransformType.R180));
		offsetList.add(new int[] { genW, genH });
		genList.add(new HilbertGen(genW, genH, AffineTransformType.FX270));
		offsetList.add(new int[] { 0, genH });
		return new MultiGen(3 * genW, 2 * genH, offsetList, genList);
	}

	public int[] getColors() {
		int[] colorWheel = new int[mapper.getSize()];
		pushStyle();
		colorMode(HSB, colorWheel.length, 100, 100);
		int h = 0;
		for (int i = 0; i < colorWheel.length; i++) {
			colorWheel[i] = color(h, 66, 66);
			h++;
		}
		popStyle();
		return colorWheel;
	}

	/**
	 * Initializes mapImage with the colors array, copies mapImage to baseImage.
	 * MapImage handles the color data for mapper and also serves as our display image.
	 * BaseImage is intended as a reference image that typically only changes when you load a new image.
	 */
	public void initImages() {
		mapImage = createImage(width, height, ARGB);
		mapImage.loadPixels();
		colors = getColors();
		mapper.plantPixels(colors, mapImage.pixels, 0, mapper.getSize());
		mapImage.updatePixels();
		baseImage = mapImage.copy();
		totalShift = 0;
	}

	public void draw() {
		image(mapImage, 0, 0, width, height);
		if (isAnimating)
			animate();
	}

	public void keyPressed() {
		switch (key) {
		case '\t': // toggle animation with tab key
			isAnimating = !isAnimating;
			break;
		case 'j': // export signal path to a JSON file
			exportGenData(currentGen);
			break;
		case 'o': // import signal path from a JSON file
			importGenData();
			break;
		case 'h': // show help message in the console
			showHelp();
			break;
		default:
			break;
		}
	}

	public void showHelp() {
		println(" * Press 'TAB' to toggle animation.");
		println(" * Press 'j' to export signal path to a JSON file.");
		println(" * Press 'o' to import signal path from a JSON file.");
		println(" * Press 'h' to show help message in the console.");
	}

	public void animate() {
		totalShift += shift;
		mapImage.loadPixels();
		// PixelAudioMapper has the method we need
		mapper.copyPixelsAlongPathShifted(baseImage.pixels, mapImage.pixels, totalShift);
		mapImage.updatePixels();
	}	

	// -------------------------- //
	//      JSON FILE I/O        //
	//-------------------------- //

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

}
