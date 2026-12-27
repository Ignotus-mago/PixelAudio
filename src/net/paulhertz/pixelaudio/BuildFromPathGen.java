/*
 * Copyright (c) 2024 - 2027 by Paul Hertz <ignotus@gmail.com>
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package net.paulhertz.pixelaudio;

import java.util.ArrayList;
import processing.data.JSONArray;
import processing.data.JSONObject;

/**
 * A PixelMapGen that loads data from an external {@code PixelMapGen.pixelMap}, such as might be saved in a JSON file.
 * When you instantiate a BuildFromPathGen, set the pixelMap field before you call generate().  
 * {@code PixelMapGen.pixelMap} corresponds to signalToImageLUT in a PixelAudioMapper, i.e., the Signal Path. 
 * See the example sketch BuildFromPathGenDemo, which shows how to save and load JSON-format data 
 * to instantiate a BuildFromPathGen object. 
 * 
 * <pre>
 *	BuildFromPathGen myGen = new BuildFromPathGen(w, h);
 *	myGen.setPixelMap(newPixelMap);
 *	myGen.generate();
 * </pre>
 * 
 * The int[] array that you supply to setPixelMap must have length = w * h and contain the
 * ordinal numbers from 0..(w * h - 1) in any order. Its values are the index numbers in
 * a w * h bitmap in signal path order. BuildFromPathGen makes it easy to create arbitrary
 * signal paths that do not depend on numerical calculations. 
 * 
 * See Processing example sketch BuildFromPathGenDemo.
 * 
 * 
 */
public class BuildFromPathGen extends PixelMapGen {
	/** Format identifier for stored signal paths. */
	public static final String FORMAT = "net.paulhertz.pixelaudio.buildfrompathgen";
	/** Version of the JSON format written by this class. */
	public static final int VERSION = 1;

	/** Serializes a generator's current signal path. */
	public static JSONObject toJson(PixelMapGen gen) {
		JSONObject header = new JSONObject();
		header.setString("PXAU", "BGEN");
		header.setString("format", FORMAT);
		header.setInt("version", VERSION);
		header.setString("type", "BuildFromPathGen");

		JSONObject root = new JSONObject();
		root.setJSONObject("header", header);
		root.setString("PXAU", "BGEN");
		root.setInt("width", gen.getWidth());
		root.setInt("height", gen.getHeight());
		JSONArray map = new JSONArray();
		for (int index : gen.getPixelMap()) map.append(index);
		root.setJSONArray("pixelMap", map);
		return root;
	}

	/** Rebuilds a generator from versioned JSON or a legacy signal path. */
	public static BuildFromPathGen fromJson(JSONObject root) {
		if (root == null) throw new IllegalArgumentException("Missing signal path JSON");
		JSONObject header = root.isNull("header") ? null : root.getJSONObject("header");
		if (header != null && !header.isNull("format")) {
			if (!FORMAT.equals(header.getString("format"))) {
				throw new IllegalArgumentException("Unexpected signal path format");
			}
			if (header.getInt("version", -1) != VERSION) {
				throw new IllegalArgumentException("Unsupported signal path version");
			}
		}

		int width = root.getInt("width", 0);
		int height = root.getInt("height", 0);
		JSONArray map = root.isNull("pixelMap") ? null : root.getJSONArray("pixelMap");
		if (width < 2 || height < 2 || map == null || (long) width * height != map.size()) {
			throw new IllegalArgumentException("Pixel map length must match the generator dimensions");
		}
		int[] path = map.toIntArray();
		boolean[] seen = new boolean[path.length];
		for (int index : path) {
			if (index < 0 || index >= path.length || seen[index]) {
				throw new IllegalArgumentException("Invalid or repeated pixel index: " + index);
			}
			seen[index] = true;
		}
		BuildFromPathGen gen = new BuildFromPathGen(width, height);
		gen.setPixelMap(path);
		gen.generate();
		return gen;
	}

	public final static String description = "A PixelMapGen that loads data from an external PixelMapGen.pixelMap, such as might be saved in a JSON file."
			                                 +"\nWhen you instantiate a BuildFromPathGen, set the pixelMap field before you call generate().";

	public BuildFromPathGen(int width, int height, AffineTransformType type) {
		super(width, height, type);
	}

	public BuildFromPathGen(int width, int height) {
		super(width, height);
	}

	@Override
	public String describe() {
		return BuildFromPathGen.description;
	}

	@Override
	protected void requireValidDimensions(int width, int height) {
		if (width < 2 || height < 2) {
			throw new IllegalArgumentException("BuildFromPathGen: width and height must be greater than 1.");
		}
	}

	/**
	 * @throws IllegalArgumentException if {@code this.pixelMap == null && this.coords == null}.
	 * You need to call {@code setPixelMap(int[] newPixelMap)} 
	 * or {@code setCoords(ArrayList<int[]> newCoords)} before calling generate().
	 */
	@Override
	public int[] generate() {
		if (this.pixelMap == null && this.coords == null) {
			throw new IllegalArgumentException("BuildFromPathGen: You need to call setPixelMap(int[] newPixelMap) or "
					+ "setCoords(ArrayList<int[]> newCoords) before calling generate().");
		}
		if (this.pixelMap != null && this.coords == null) {
			this.coords = new ArrayList<int[]>(pixelMap.length);
			for (int i = 0; i < pixelMap.length; i++) {
				int pos = pixelMap[i];
				int[] xy = new int[] { pos % this.w, pos / this.w };
				coords.add(xy);
			}
			if (this.transformType != AffineTransformType.NADA) transformCoords(coords, this.transformType);
		}
		this.loadIndexMaps();
		return this.pixelMap;
	}

	/**
	 * Sets the value of the pixelMap field. PixelMap corresponds to signalToImageLUT in a PixelAudioMapper, 
	 * an int[] array where the value at each index is the unique index of a pixel in a bitmap. 
	 * The array that you supply to setPixelMap must have length = w * h and contain the ordinal numbers 
	 * from 0..(w * h - 1) in any order. 
	 * 
	 * @param newPixelMap
	 */
	public void setPixelMap(int[] newPixelMap) {
		this.pixelMap = newPixelMap;
	}

}
