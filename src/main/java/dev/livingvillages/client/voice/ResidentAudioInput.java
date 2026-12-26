package dev.livingvillages.client.voice;

import java.util.Arrays;
import java.util.List;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;

/// Открывает подходящий формат микрофона и возвращает моно PCM 16 кГц.
final class ResidentAudioInput implements AutoCloseable {
    static final int SAMPLE_RATE = 16_000;
    private static final int OUTPUT_SAMPLES = SAMPLE_RATE / 50;
    static final int FRAME_BYTES = OUTPUT_SAMPLES * Short.BYTES;
    private static final int[] INPUT_RATES = {SAMPLE_RATE, 48_000, 44_100};

    private final TargetDataLine line;
    private final int inputSamples;
    private final int channels;
    private final byte[] input;

    private ResidentAudioInput(TargetDataLine line, int inputSamples, int channels) {
        this.line = line;
        this.inputSamples = inputSamples;
        this.channels = channels;
        input = new byte[inputSamples * channels * Short.BYTES];
    }

    static ResidentAudioInput open(String name) throws LineUnavailableException, InterruptedException {
        Mixer mixer = name.isBlank() ? null : Arrays.stream(AudioSystem.getMixerInfo())
            .filter(info -> info.getName().equals(name)).findFirst().map(AudioSystem::getMixer)
            .orElseThrow(() -> new IllegalArgumentException("Configured microphone was not found"));
        Exception lastFailure = null;
        for (int rate : INPUT_RATES) {
            for (int channels = 1; channels <= 2; channels++) {
                if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
                try {
                    return open(mixer, rate, channels);
                } catch (LineUnavailableException | IllegalArgumentException unsupported) {
                    lastFailure = unsupported;
                }
            }
        }
        var error = new LineUnavailableException("Microphone cannot capture supported PCM formats");
        if (lastFailure != null) error.initCause(lastFailure);
        throw error;
    }

    private static ResidentAudioInput open(Mixer mixer, int rate, int channels) throws LineUnavailableException {
        var format = new AudioFormat(rate, 16, channels, true, false);
        var info = new DataLine.Info(TargetDataLine.class, format);
        var line = (TargetDataLine) (mixer == null ? AudioSystem.getLine(info) : mixer.getLine(info));
        int samples = rate / 50;
        try {
            line.open(format, samples * format.getFrameSize() * 8);
            return new ResidentAudioInput(line, samples, channels);
        } catch (LineUnavailableException | RuntimeException error) {
            line.close();
            throw error;
        }
    }

    static List<String> names() {
        return Arrays.stream(AudioSystem.getMixerInfo()).filter(info -> Arrays.stream(AudioSystem.getMixer(info).getTargetLineInfo())
            .anyMatch(line -> TargetDataLine.class.isAssignableFrom(line.getLineClass())))
            .map(Mixer.Info::getName).distinct().sorted().toList();
    }

    void start() { line.start(); }

    boolean read(byte[] output) {
        if (line.available() < input.length || line.read(input, 0, input.length) != input.length) return false;
        if (inputSamples == OUTPUT_SAMPLES && channels == 1) {
            System.arraycopy(input, 0, output, 0, FRAME_BYTES);
            return true;
        }
        for (int frame = 0; frame < OUTPUT_SAMPLES; frame++) {
            int from = frame * inputSamples / OUTPUT_SAMPLES * channels;
            int to = (frame + 1) * inputSamples / OUTPUT_SAMPLES * channels;
            int sum = 0;
            for (int sample = from; sample < to; sample++) {
                int offset = sample * Short.BYTES;
                sum += (short) ((input[offset] & 0xff) | (input[offset + 1] << 8));
            }
            int value = sum / (to - from);
            output[frame * Short.BYTES] = (byte) value;
            output[frame * Short.BYTES + 1] = (byte) (value >> 8);
        }
        return true;
    }

    /// {@inheritDoc}
    @Override
    public void close() { line.close(); }
}
