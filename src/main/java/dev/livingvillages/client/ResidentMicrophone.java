package dev.livingvillages.client;

import dev.livingvillages.ResidentVoiceConfig;
import dev.livingvillages.ResidentVoicePackets.Volume;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javax.sound.sampled.LineUnavailableException;

/** Читает локальный PCM и отделяет реплику от шума и пауз. */
final class ResidentMicrophone implements AutoCloseable {
    private static final int FRAME_BYTES = ResidentAudioInput.FRAME_BYTES;
    private static final int MAX_FRAMES = 400;
    private static final int END_SILENCE_FRAMES = 24;
    private static final int MIN_SPEECH_FRAMES = 6;

    record Phrase(byte[] pcm, Volume volume, long endedAt) {}

    private final Thread worker;
    private final AtomicReference<Phrase> phrase = new AtomicReference<>();
    private volatile boolean recording;
    private volatile boolean failed;
    private volatile double level = -100;

    ResidentMicrophone(ResidentVoiceConfig.Input input) {
        worker = Thread.ofVirtual().name("Living Villages microphone").start(() -> listen(input, value -> phrase.compareAndSet(null, value)));
    }

    Phrase takePhrase() { return phrase.getAndSet(null); }
    boolean recording() { return recording; }
    boolean failed() { return failed; }
    double level() { return level; }

    @Override
    public void close() { worker.interrupt(); }

    private void listen(ResidentVoiceConfig.Input input, Consumer<Phrase> captured) {
        try (var line = ResidentAudioInput.open(input.microphone())) {
            if (Thread.currentThread().isInterrupted()) return;
            line.start();
            recording = true;
            byte[] frame = new byte[FRAME_BYTES];
            var collector = new Speech(input, captured);
            while (!Thread.currentThread().isInterrupted()) {
                if (!line.read(frame)) {
                    Thread.sleep(8);
                    continue;
                }
                level = dbfs(frame);
                collector.accept(frame, level);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException error) {
            failed = true;
        } finally {
            recording = false;
        }
    }

    private static double dbfs(byte[] pcm) {
        double energy = 0;
        for (int i = 0; i < pcm.length; i += 2) {
            double sample = (short) ((pcm[i] & 0xff) | (pcm[i + 1] << 8)) / 32768.0;
            energy += sample * sample;
        }
        return 10.0 * Math.log10(Math.max(1e-10, energy / (pcm.length / 2)));
    }

    private static final class Speech {
        private final ResidentVoiceConfig.Input input;
        private final Consumer<Phrase> captured;
        private final ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        private int spoken;
        private int silence;
        private double sumDb;
        private long lastSpeech;

        private Speech(ResidentVoiceConfig.Input input, Consumer<Phrase> captured) {
            this.input = input;
            this.captured = captured;
        }

        private void accept(byte[] frame, double volume) {
            if (volume >= input.floor()) {
                spoken++;
                sumDb += volume;
                silence = 0;
                lastSpeech = System.nanoTime();
            } else if (spoken == 0) return;
            else silence++;
            pcm.writeBytes(frame);
            if (silence >= END_SILENCE_FRAMES || pcm.size() >= FRAME_BYTES * MAX_FRAMES) finish();
        }

        private void finish() {
            if (spoken >= MIN_SPEECH_FRAMES) {
                double mean = sumDb / spoken;
                var volume = mean >= input.shoutFrom() ? Volume.SHOUT : mean >= input.normalFrom() ? Volume.NORMAL : Volume.WHISPER;
                captured.accept(new Phrase(pcm.toByteArray(), volume, lastSpeech));
            }
            spoken = 0;
            silence = 0;
            sumDb = 0;
            pcm.reset();
        }
    }
}
