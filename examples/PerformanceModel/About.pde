import net.paulhertz.pixelaudio.granular.*;
import net.paulhertz.pixelaudio.granular.GestureGranularConfig.*;
import net.paulhertz.pixelaudio.io.*;
import net.paulhertz.pixelaudio.sampler.*;


/**
 * A reusable real-time PixelAudio performance application with drawing, sampler and granular
 * synthesis, brush editing, presets, JSON session I/O, looping, animation, video export, and
 * optional UDP control. It is a neutral reference model derived from Bagatelle: composition-specific
 * presets and cues have been removed, while {@link OK_PerformancePreset} remains as an example and
 * extension point.
 * <p>
 * See {@link Bagatelle} for a detailed description of how PerformanceModel works. Otherwise, I'm
 * leaving this space open for your own performance notes.
 * </p><p>
 * Number keys 1-4 toggle example presets, and 0 clears the preset stack. Use the o key to load
 * audio, image, brush, or session data. The remaining commands are printed by {@link #showHelp()}.
 * Customize {@link OK_PerformancePreset}, {@link #runPerformanceCue(char)},
 * {@link #loadPerformanceGen()}, and {@link #initCustomSettings()} for a particular performance.
 * {@link WindowedBuffer} buffer traversal code is marked with {@code // *** WindowedBuffer support *** //}.
 * </p>
 *
 * KEY COMMANDS 
 *
 * ----- Audio Gain -----
 * Press UP ARROW to increase audio output volume by 1.0 or 3.0 dB (+shift).
 * Press DOWN ARROW to decrease audio output volume by 1.0 or 3.0 dB (+shift).
 * Press RIGHT ARROW to increase current instrument gain by 3.0 dB.
 * Press LEFT ARROW to decrease current instrument gain by 3.0 dB.
 * Press '`' to fade out all instruments.
 *
 * ----- Presets and Cues -----
 * Keys 1 through 9 are reserved for triggering Performance Presets 1-9, '0' will clear all presets.
 *
 * ----- Drawing, Audio Settings, Playback -----
 * Press TAB to set brush to active, if cursor is over a brush.
 * Press ' ' to (spacebar) trigger a brush if we're hovering over a brush, otherwise trigger a point event.
 * Press 'm' to toggle doMagicClick, play brushstroke in same rectangle as mouse on click or spacebar.
 * Press 'a' to toggle animation.
 * Press 'A' to change animation shift  or automatic window traversal rate.
 * Press 't' to switch between Granular, Sampler, and Play Only modes.
 * Press 'z' to change the drawing mode of the hover brush.
 * Press 'q' to automatically set an active GRANULAR brush to have an optimized number of samples.
 * Press 'u' to toggle granular sample optimization: same as the 'q' command, applied on brushstroke creation.
 * Press 'd' to toggle doPlayOnNewBrush: if true, audio plays when a new brush is created.
 * Press 'D' to toggle doPlayOnDraw: if true, drawing triggers audio while you drag the mouse.
 * Press 'p' to jitter the pitch of granular gestures and point events.
 * Press 'P' to toggle useLinearPointTraversal (granular click event behavior).
 * Press 'k' to apply the hue and saturation in the colors array to mapImage (not to baseImage).
 * Press 'K' to apply hue and saturation in colors to baseImage and mapImage.
 * Press '*' to turn automatic audio path coloring on file load on and off.
 * Press 'r' to reset instrument configuration to defaults in GUI.
 * Press 'c' or 'C' to print the current configuration status to the console.
 *
 * ----- File IO and Mapping -----
 * Press 'f' or 'F' to open a folder with JSON brush data and load all files.
 * Press 'j' to save the active brush curve and config to JSON files.
 * Press 'J' to save all brushes curve and config to JSON Session file.
 * Press 'o' to open an audio file, image file, or JSON file.
 * Press 'b' to toggle loading data to both image and audio buffers when you open a file.
 * Press 'B' to toggle buffer blending with new files.
 * Press 'w' to write the display image to the audio buffer.
 * Press 'W' to write the audio buffer to the display image.
 *
 * ----- Audio Mix Dynamics -----
 * Press 'n' to set noise reduction policy for Sampler instrument audio mix.
 * Press 'E' to toggle calculating envelope duration from brush points or setting it to envDurationMs.
 * Press 'g' to toggle use of dynamics in gainCurve with gesture.
 *
 * ----- Special FX -----
 * Press 'l' to loop the hovered brush 4 times.
 * Press 'L' to run an infinite loop on the hovered brush.
 * Press ';' to stop loop for the hovered brush.
 * Press ':' to stop all loops.
 * Press 'y' to toggle transform animation test.
 * Press 'Y' to freeze / unfreeze brush geometric transform animation.
 * Press 'R' to reset geometric transform of active brush, if it has a transform.
 * Press 'G' to create a beatBrush.
 * Press '.' to turn random raindrops audio events on or off.
 * Press '`' to fade out all instruments.
 * Press '&' to clear events in granular and sample synths.
 *
 * ----- Windowed Buffer -----
 * Press '[' or ']' to move backward or forward one half window.
 * Press '{' or '}' to move backward or forward one full window.
 * Press '\' to rewind the WindowedBuffer.
 * Press '|' to toggle automatic WindowedBuffer traversal.
 *
 * ----- Brush Deletion -----
 * Press 'x' to delete the current active brush shape or the oldest brush shape.
 * Press 'X' to delete the most recent brush shape.
 * Press '≈' to option-x on MacOS keyboard, clear all brushes.
 *
 * ----- Network -----
 * Press '=' to send UDP message to Max (simpleAudioIO.maxpat): reverb ON.
 * Press '-' to send UDP message to Max (simpleAudioIO.maxpat): reverb OFF.
 * Press '+' to send UDP message to Max (simpleAudioIO.maxpat): unused.
 * Press '_' to send UDP message to Max (simpleAudioIO.maxpat): unused.
 * Press 'v' to send UDP message to Max (simpleAudioIO.maxpat): small reverb settings.
 * Press 'V' to send UDP message to Max (simpleAudioIO.maxpat): big reverb settings.
 *
 * ----- Help -----
 * Press 'h' to show help message.
 *
 *
 * MacOS AUDIO TO MAX SETUP (optional)
 *
 * In MacOS:
 *   Ignore Sound.inputDevice() and Sound.outputDevice(), use the System Settings instead.
 *   Set Output to BlackHole 16ch
 *   Set Input to your external audio hardware, for an external mic: mine is Volt2
 *   
 * Then in Max Audio Status control panel:
 *   Set Input Device to BlackHole 16ch
 *   Set Output Device to your external audio hardware, e.g. Volt2
 *   To receive audio from Processing, create a patcher that gets signals
 *   from an adc~, route the adc~ to some sort of effects and out to a dac~.
 * 
 * @see Bagatelle
 */
