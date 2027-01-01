/*----------------------------------------------------------------*/
/*                                                                */
/*                       UTILITY METHODS                          */
/*                                                                */
/*----------------------------------------------------------------*/

// ------------- HISTOGRAM AND GAMMA ADJUSTMENTS ------------- //

public int[] getHistoBounds(int[] source) {
    int min = 255;
    int max = 0;
    for (int i = 0; i < source.length; i++) {
      int[] comp = PixelAudioMapper.rgbComponents(source[i]);
      for (int j = 0; j < comp.length; j++) {
        if (comp[j] > max) max = comp[j];
        if (comp[j] < min) min = comp[j];
      }
    }
    println("--- min", min, " max ", max);
    return new int[]{min, max};
}

// histogram stretch -- run getHistoBounds to determine low and high
public int[] stretch(int[] source, int low, int high) {
  if (low >= high) return source.clone();
  int[] out = new int[source.length];
  int r = 0, g = 0, b = 0;
  for (int i = 0; i < out.length; i++) {
    int[] comp = PixelAudioMapper.rgbComponents(source[i]);
    r = comp[0];
    g = comp[1];
    b = comp[2];
    r = constrain(round(map(r, low, high, 0, 255)), 0, 255);
    g = constrain(round(map(g, low, high, 0, 255)), 0, 255);
    b = constrain(round(map(b, low, high, 0, 255)), 0, 255);
    out[i] = PixelAudioMapper.composeColor(r, g, b, 255);
  }
  return out;
}

/**
 * Adds a scaled four-neighbor 3×3 Laplacian to HSB brightness, repeating the
 * nearest pixel at the borders. Hue and saturation are retained.
 *
 * @param pixels    source pixels in row-major order
 * @param width     image width
 * @param height    image height
 * @return the sharpened image pixels
 */
public int[] filterImage(int[] pixels, int width, int height) {
  float[] brightness = new float[pixels.length];
  float[] hsb = new float[3];
  for (int i = 0; i < pixels.length; i++) {
    brightness[i] = PixelAudioMapper.brightness(pixels[i], hsb);
  }
  int[] filtered = new int[pixels.length];
  for (int y = 0; y < height; y++) {
    int row = y * width;
    int above = max(0, y - 1) * width;
    int below = min(height - 1, y + 1) * width;
    for (int x = 0; x < width; x++) {
      int i = row + x;
      float center = brightness[i];
      float response = (center - brightness[row + max(0, x - 1)])
        + (center - brightness[row + min(width - 1, x + 1)])
        + (center - brightness[above + x])
        + (center - brightness[below + x]);
      // The response spans -4 to 4 for brightness in [0, 1].
      float sharpened = center + response * 0.25f;
      filtered[i] = PixelAudioMapper.applyBrightness(2.0f * sharpened - 1.0f, pixels[i], hsb);
    }
  }
  return filtered;
}

/**
 * Adds the response of [-1, 2, -1] / 4 to the source, repeating the nearest
 * sample at either end. Reduces overall gain if the result exceeds full scale.
 *
 * @param signal    source samples in the range [-1, 1]
 * @return the filtered audio signal
 */
public float[] filterAudio(float[] signal) {
  float[] filtered = new float[signal.length];
  for (int i = 0; i < signal.length; i++) {
    float left = signal[max(0, i - 1)];
    float right = signal[min(signal.length - 1, i + 1)];
    float response = ((signal[i] - left) + (signal[i] - right)) * 0.25f;
    filtered[i] = signal[i] + response;
  }
  float peakProtectionGain = AudioUtility.protectPeak(filtered, 1.0f);
  if (isDebugging) {
    float rms = AudioUtility.computeRMS(filtered);
    println("Audio filter | peak protection gain:", peakProtectionGain, "| output RMS:", rms);
  }
  return filtered;
}

public void setGamma(float gamma) {
  if (gamma != 1.0) {
    this.gammaTable = new int[256];
    for (int i = 0; i < gammaTable.length; i++) {
      float c = i/(float)(gammaTable.length - 1);
      gammaTable[i] = (int) Math.round(Math.pow(c, gamma) * (gammaTable.length - 1));
    }
  }
}

public int[] adjustGamma(int[] source) {
  int[] out = new int[source.length];
  int r = 0, g = 0, b = 0;
  for (int i = 0; i < out.length; i++) {
    int[] comp = PixelAudioMapper.rgbComponents(source[i]);
    r = comp[0];
    g = comp[1];
    b = comp[2];
    r = gammaTable[r];
    g = gammaTable[g];
    b = gammaTable[b];
    out[i] = PixelAudioMapper.composeColor(r, g, b, 255);
  }
  return out;
}

/**
 * Copies an audio signal and normalizes the copy to a peak of 0 dBFS.
 * This has the effect of making its transcoded image range from 0..255.
 *
 * @param signal    the source audio samples
 * @return a peak-normalized copy of the signal
 */
public float[] normalize(float[] signal, float peak) {
  float[] normalized = signal.clone();
  AudioUtility.normalizePeakDb(normalized, peak);
  return normalized;
}
