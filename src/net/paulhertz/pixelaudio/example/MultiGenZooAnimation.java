package net.paulhertz.pixelaudio.example;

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
import processing.core.PApplet;
import processing.core.PImage;
import processing.event.KeyEvent;

/**
 * Testing ground for the visual effects of different PixelMapGens. 
 * Shift a picture along the signal paths from MultiGenZoo. Try the same picture
 * and shift with several generators, then keep a frame and animate it again
 * along a different path. Open a sound file to see how its waveform folds.
 * <pre>{@code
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
 * }</pre>
 * 
 */
public class MultiGenZooAnimation extends PApplet {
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
    
	String performanceBasePath;
	String daPath;   // path derived from performanceBasePath
	String daFilename = "crane_pattern.png";    // file to load


    public static void main(String[] args) {
        PApplet.main(MultiGenZooAnimation.class.getName());
    }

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
        
		performanceBasePath = sketchPath("examples/examples_data") + File.separator;
		println("-- performanceBasePath = "+ performanceBasePath);
		File source = new File(performanceBasePath + daFilename);
		fileSelected(source);
        showHelp();
    }


    /* ------------------------------ ANIMATION ------------------------------ */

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
            if (pathColors == null) buildPathColors();
            tint(255, 120);
            image(pathColors, 0, 0);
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

    
    /* -------------------------------- FILE I/O -------------------------------- */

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
            } catch (IOException e) {
                println("--->> There was an error outputting the audio file " + fileName + ", " + e.getMessage());
            }
        });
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
        });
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

    /* ------------------------- PATTERNS FROM MULTIGENZOO ------------------------- */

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
}
