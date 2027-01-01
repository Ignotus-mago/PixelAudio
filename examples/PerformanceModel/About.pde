import net.paulhertz.pixelaudio.granular.*;
import net.paulhertz.pixelaudio.granular.GestureGranularConfig.*;
import net.paulhertz.pixelaudio.io.*;
import net.paulhertz.pixelaudio.sampler.*;


/*
 * A reusable real-time PixelAudio performance application with drawing, sampler and granular
 * synthesis, brush editing, presets, JSON session I/O, looping, animation, video export, and
 * optional UDP control. It is a neutral reference model derived from Bagatelle: composition-specific
 * presets and cues have been removed, while OK_PerformancePreset remains as an example and
 * extension point.
 *
 * Bagatelle, TutorialOne_05_GesturePlayground, and PerformanceModel share the brush controls.
 * PerformanceModel is a starting point for standalone sketches. It adds a Performance panel
 * for application-wide settings. Custom controls and performance cues can call shared actions
 * such as toggleAnimation() and stopAllAudio() directly.
 *
 * Number keys 1-4 toggle example presets, and 0 clears the preset stack. Enabling preset 4
 * plays both brush types using the current playback gap and rewrites their timestamps.
 * Use 'o' to load audio, image, brush, or session data. See showHelp() for console help.
 * Customize OK_PerformancePreset, runPerformanceCue(char),
 * loadPerformanceGen(), and initCustomSettings() for a particular performance.
 * WindowedBuffer buffer traversal code is marked with // *** WindowedBuffer support *** //.
 *
 *
 * Performance Panel
 *
 * The right-hand panel shows application-wide state, including changes made by shortcuts
 * and cues. Its controls are grouped by what they affect.
 *
 * - Drawing. Play newly created brushes, play while drawing, and auto-optimize new Granular brushes.
 * - Playback. Apply dynamics, jitter grain pitch, enable Magic click, and start or stop raindrops.
 *   Magic click uses the cursor's rectangle to select a brush. Edit getBrushInRect() to change its behavior.
 * - Interaction. Enter brush drag or reorder mode, and toggle pixel animation.
 *   Turning on pixel animation stops automatic window traversal.
 * - File handling. Link audio and image updates, enable blending for eligible loads,
 *   toggle reversible path coloring, and replace existing brushes when loading a session or brush library.
 *
 * Brush Defaults restores the current edit panel's defaults and deselects its active
 * brush. It has no effect in Play Only. Play Brushes schedules both brush types using their
 * stored timestamps by default. Check Play Brushes with Gap to use the adjacent gap in
 * milliseconds while preserving the stored timestamps.
 * Drag the gap value up or down in 1 ms steps, or hold Shift when starting the drag for 10 ms steps.
 * Positive values leave a gap, zero plays brushes back-to-back, and negative values allow overlap
 * without reversing start order. Stop Audio stops rain and loops, clears pending playback,
 * and releases active voices.
 *
 * Color Path overlays spectrum colors onto the animation base image following the mapper's
 * signal path. Turning it off restores the cached source image at the current shift. Press 'k'
 * to toggle Color Path. Press 'W' to write the signal data to sourceImage as transcoded grayscale values.
 *
 * The mapper menu in the left-hand Brush Settings panel switches among the available
 * PixelMapGens at runtime. Uppercase H cycles through the same list.
 *
 * File Loading
 *
 * File chooser callbacks queue loads through fileActions at the start of draw().
 * Drawing continues while the chooser is open. Loading a large file can delay a frame.
 * Replacing an audio source preserves active loops. The next scheduled pass uses the new audio.
 *
 * KEY COMMANDS
 *
 * ----- Audio Gain -----
 * Press UP ARROW to increase audio output volume by 1.0 or 3.0 dB (+shift).
 * Press DOWN ARROW to decrease audio output volume by 1.0 or 3.0 dB (+shift).
 * Press RIGHT ARROW to increase current instrument gain by 3.0 dB.
 * Press LEFT ARROW to decrease current instrument gain by 3.0 dB.
 * Press '`' to fade out all instruments and cancel all loops.
 *
 * ----- Presets and Cues -----
 * Press 1 through 4 to toggle the example presets, or 0 to clear them. Keys 5 through 9 are reserved.
 *
 * ----- Drawing, Audio Settings, Playback -----
 * Press TAB to deselect the hovered active brush, or select a hovered brush in an editable mode.
 * Press ' ' to (spacebar) trigger a brush if we're hovering over a brush, otherwise trigger a point event.
 * Press 'm' to toggle searching the cursor's rectangle for a brush when pressing Space.
 * Press 'a' to toggle animation, turning off window traversal when enabled.
 * Press 'A' to change the animation shift and window hop size.
 * Press 't' to switch between Granular, Sampler, and Play Only modes.
 * Press 'z' to switch the hovered brush between Granular and Sampler, or use the active brush if none is hovered.
 * Press 'q' to automatically set an active GRANULAR brush to have an optimized number of samples.
 * Press 'u' to toggle granular sample optimization: same as the 'q' command, applied on brushstroke creation.
 * Press 'd' to toggle doPlayOnNewBrush: if true, audio plays when a new brush is created.
 * Press 'D' to toggle doPlayOnDraw: if true, drawing triggers audio while you drag the mouse.
 * Press 'p' to jitter the pitch of granular gestures and point events.
 * Press 'P' to toggle useLinearPointTraversal (granular click event behavior).
 * Press 'k' to toggle Color Path and restore the cached source when off.
 * Press 'r' to reset path and timing on the hovered brush, or the active brush if none is hovered.
 *   In edit mode a hovered brush becomes active. Sampler resets restore the default envelope and Fit to Brush.
 * Press 'c' or 'C' to print the current configuration status to the console.
 *
 * ----- File IO and Mapping -----
 * Press 'f' or 'F' to open a folder with JSON brush data and load all files.
 * Press 'j' to save the active brush curve and config to JSON files.
 * Press 'J' to save all brushes curve and config to JSON Session file.
 * Press 'o' to open an audio file, image file, or JSON file.
 * Press 'b' to toggle linked audio and image updates on file load and window movement.
 * Press 'B' to toggle blending for mapper-sized audio loads and all-channel image loads.
 * Press 'H' to cycle to the next PixelMapGen.
 * Press 'w' to write the display image to the audio buffer.
 * Press 'W' to write the signal data to sourceImage as transcoded grayscale values.
 * Press 's' to save the image buffer as PNG.
 * Press 'S' to save the audio buffer as WAV.
 *
 * ----- Audio Mix Dynamics -----
 * Press 'n' to set noise reduction policy for Sampler instrument audio mix.
 * Press 'E' to toggle calculating envelope duration from brush points or setting it to envDurationMs.
 * Press 'g' to toggle use of dynamics in gainCurve with gesture.
 *
 * ----- Special FX -----
 * Press 'l' to loop the hovered brush 4 times, or active brush if there's no hovered brush.
 * Press 'L' to run an infinite loop on the hovered brush, or active brush if there's no hovered brush.
 * Press ';' to stop loop for the hovered brush, or active brush if there's no hovered brush.
 * Press ':' to stop all loops.
 * Press 'Y' to toggle the brush transform demo. Stopping it or switching brushes restores the previous brush's resting geometry.
 * Press 'y' to toggle brush drag mode. Press and drag a brush to move it. Option-press and drag to duplicate.
 *   In brush drag mode, hold Option/Alt when pressing a brush to drag a copy.
 *   While holding a brush, press 'r' to switch between moving and rotating with
 *   the mouse, 'v' to flip left/right, 'h' to flip top/bottom, or 'b' to reverse playback direction.
 * Press 'O' to pick brushes in playback order. Press 'O' again to commit.
 * Press 'R' to deselect the active brush and restore defaults for new brushes of the current edit type.
 *   This command has no effect in Play Only.
 * Press 'G' to create a beatBrush.
 * Press '.' to turn random raindrops audio events on or off.
 * Press '&' to clear synth events, release voices, and cancel all loops.
 *
 * ----- Windowed Buffer -----
 * These commands require an installed audio window.
 * Press '[' or ']' to move backward or forward one half window.
 * Press '{' or '}' to move backward or forward one full window.
 * Press '\' to rewind the WindowedBuffer.
 * Press '|' to toggle automatic window traversal. Starting traversal turns off image animation.
 *
 * ----- Brush Deletion -----
 * Deletion keys are disabled in brush drag and reorder modes.
 * Press 'x' to delete the hovered brush, or the oldest brush if none is hovered.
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
 * See Bagatelle
 */
