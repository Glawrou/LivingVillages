package dev.livingvillages.client.voice;

import com.mojang.logging.LogUtils;
import dev.livingvillages.resident.voice.ResidentVoiceConfig;
import dev.livingvillages.resident.voice.ResidentVoicePackets.Volume;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.ArrayBlockingQueue;
import javax.sound.sampled.LineUnavailableException;

/// Читает локальный PCM и отделяет реплику от шума и пауз.
final class ResidentMicrophone implements AutoCloseable {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    private static final int FRAME_BYTES = ResidentAudioInput.FRAME_BYTES;
    private static final int MAX_FRAMES = 400;
    private static final int END_SILENCE_FRAMES = 30;
    private static final int MIN_SPEECH_FRAMES = 4;
    private static final int PRE_ROLL_FRAMES = 12;

    record Phrase(byte[] pcm, Volume volume, long startedAt, long endedAt) {}

    private final Thread worker;
    private final ArrayBlockingQueue<Phrase> phrases = new ArrayBlockingQueue<>(3);
    private final ResidentVoiceConfig.Input input;
    private volatile boolean recording;
    private volatile boolean failed;
    private volatile double level = -100;
    private volatile long speechStartedAt;

    ResidentMicrophone(ResidentVoiceConfig.Input input) {
        this.input = input;
        worker = Thread.ofVirtual().name("Living Villages microphone").start(() -> listen(input));
    }

    Phrase takePhrase() { return phrases.poll(); }
    boolean recording() { return recording; }
    boolean failed() { return failed; }
    double level() { return level; }

    Volume speechVolume() {
        double current = level;
        return speechStartedAt == 0 || current < input.floor() ? null : classify(current);
    }

    boolean hasSpeechBefore(long deadline) {
        long start = speechStartedAt;
        var completed = phrases.peek();
        return start != 0 && start - deadline < 0 || completed != null && completed.startedAt() - deadline < 0;
    }

    private Volume classify(double volume) {
        return volume >= input.shoutFrom() ? Volume.SHOUT : volume >= input.normalFrom() ? Volume.NORMAL : Volume.WHISPER;
    }

    /// {@inheritDoc}
    @Override
    public void close() { worker.interrupt(); }

    private void listen(ResidentVoiceConfig.Input input) {
        try (var line = ResidentAudioInput.open(input.microphone())) {
            if (Thread.currentThread().isInterrupted()) return;
            line.start();
            recording = true;
            byte[] frame = new byte[FRAME_BYTES];
            var collector = new Speech(input);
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
            LOG.error("[Speech recognition] microphone_failed", error);
            failed = true;
        } finally {
            speechStartedAt = 0;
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

    private final class Speech {
        private final ResidentVoiceConfig.Input input;
        private final ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        private final byte[][] preRoll = new byte[PRE_ROLL_FRAMES][FRAME_BYTES];
        private int preRollCount;
        private int preRollNext;
        private int spoken;
        private int silence;
        private double sumDb;
        private long lastSpeech;

        private Speech(ResidentVoiceConfig.Input input) {
            this.input = input;
        }

        private void accept(byte[] frame, double volume) {
            if (volume >= input.floor()) {
                long now = System.nanoTime();
                if (spoken == 0) {
                    speechStartedAt = now;
                    int first = Math.floorMod(preRollNext - preRollCount, PRE_ROLL_FRAMES);
                    for (int offset = 0; offset < preRollCount; offset++) {
                        pcm.writeBytes(preRoll[(first + offset) % PRE_ROLL_FRAMES]);
                    }
                    preRollCount = 0;
                }
                spoken++;
                sumDb += volume;
                silence = 0;
                lastSpeech = now;
            } else if (spoken == 0) {
                System.arraycopy(frame, 0, preRoll[preRollNext], 0, FRAME_BYTES);
                preRollNext = (preRollNext + 1) % PRE_ROLL_FRAMES;
                preRollCount = Math.min(PRE_ROLL_FRAMES, preRollCount + 1);
                return;
            } else silence++;
            pcm.writeBytes(frame);
            if (silence >= END_SILENCE_FRAMES || pcm.size() >= FRAME_BYTES * MAX_FRAMES) finish();
        }

        private void finish() {
            if (spoken >= MIN_SPEECH_FRAMES) {
                double mean = sumDb / spoken;
                if (phrases.remainingCapacity() > 0) {
                    phrases.offer(new Phrase(amplify(pcm.toByteArray(), mean), classify(mean), speechStartedAt, lastSpeech));
                }
            }
            speechStartedAt = 0;
            spoken = 0;
            silence = 0;
            sumDb = 0;
            pcm.reset();
        }
    }

    private static byte[] amplify(byte[] audio, double meanDb) {
        double gain = Math.clamp(Math.pow(10, (-22 - meanDb) / 20), 1, 4);
        if (gain == 1) return audio;
        for (int i = 0; i < audio.length; i += 2) {
            int sample = (short)((audio[i] & 0xff) | audio[i + 1] << 8);
            int scaled = (int)Math.clamp(Math.round(sample * gain), Short.MIN_VALUE, Short.MAX_VALUE);
            audio[i] = (byte)scaled;
            audio[i + 1] = (byte)(scaled >> 8);
        }
        return audio;
    }
}
