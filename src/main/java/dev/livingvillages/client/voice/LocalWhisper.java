package dev.livingvillages.client.voice;

import com.mojang.logging.LogUtils;
import dev.livingvillages.resident.voice.ResidentModelProcess;
import dev.livingvillages.resident.voice.ResidentVoiceConfig;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/// Поддерживает один прогретый экземпляр whisper.cpp на клиенте, передавая WAV по loopback.
final class LocalWhisper implements AutoCloseable {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(Thread.ofVirtual().name("Living Villages Whisper").factory());
    private final ResidentModelProcess process = new ResidentModelProcess();
    private final Future<URI> startup;

    LocalWhisper(ResidentVoiceConfig.Input input) {
        startup = worker.submit(() -> start(input));
    }

    boolean ready() {
        return startup.state() == Future.State.SUCCESS && process.alive();
    }

    boolean failed() {
        return startup.state() == Future.State.FAILED || startup.state() == Future.State.CANCELLED
            || startup.state() == Future.State.SUCCESS && !process.alive();
    }

    Future<String> recognize(byte[] pcm) {
        return worker.submit(() -> recognize(startup.get(), pcm));
    }

    /// {@inheritDoc}
    @Override
    public void close() {
        startup.cancel(true);
        worker.shutdownNow();
        process.close();
    }

    private URI start(ResidentVoiceConfig.Input input) throws IOException, InterruptedException {
        String route = "/" + UUID.randomUUID();
        try {
            var uri = process.start(input.executable(), input.model(), route, List.of("--request-path", route,
                "--language", input.language(), "--suppress-nst", "--threads", "2", "--no-gpu"));
            recognize(uri, new byte[ResidentAudioInput.SAMPLE_RATE * Short.BYTES]);
            return uri;
        } catch (InterruptedException cancelled) {
            process.close();
            throw cancelled;
        } catch (IOException | RuntimeException startupError) {
            process.close();
            LOG.error("[Speech recognition] engine_failed", startupError);
            throw startupError;
        }
    }

    private String recognize(URI uri, byte[] pcm) throws IOException, InterruptedException {
        String boundary = UUID.randomUUID().toString();
        var head = ascii("--" + boundary + "\r\nContent-Disposition: form-data; name=\"response_format\"\r\n\r\ntext\r\n"
            + "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"speech.wav\"\r\n"
            + "Content-Type: audio/wav\r\n\r\n");
        var end = ascii("\r\n--" + boundary + "--\r\n");
        var body = HttpRequest.BodyPublishers.ofByteArrays(List.of(head, wavHeader(pcm.length), pcm, end));
        var request = HttpRequest.newBuilder(URI.create(uri + "/inference")).timeout(Duration.ofSeconds(15))
            .header("Content-Type", "multipart/form-data; boundary=" + boundary).POST(body).build();
        var text = process.send(request).strip().replaceAll("\\s+", " ");
        return text.length() <= 320 ? text : "";
    }

    private static byte[] wavHeader(int bytes) {
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).put(ascii("RIFF")).putInt(bytes + 36)
            .put(ascii("WAVEfmt ")).putInt(16).putShort((short) 1).putShort((short) 1)
            .putInt(ResidentAudioInput.SAMPLE_RATE).putInt(ResidentAudioInput.SAMPLE_RATE * Short.BYTES)
            .putShort((short) 2).putShort((short) 16).put(ascii("data")).putInt(bytes).array();
    }

    private static byte[] ascii(String value) { return value.getBytes(StandardCharsets.US_ASCII); }
}
