package dev.livingvillages.client;

import dev.livingvillages.ResidentVoiceConfig;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ProxySelector;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Поддерживает один прогретый экземпляр whisper.cpp на клиенте, передавая WAV по loopback. */
final class LocalWhisper implements AutoCloseable {
    private static final String LOOPBACK = "127.0.0.1";
    private final ExecutorService worker = Executors.newSingleThreadExecutor(Thread.ofVirtual().name("Living Villages Whisper").factory());
    private final HttpClient http = HttpClient.newBuilder().proxy(ProxySelector.of(null))
        .connectTimeout(Duration.ofSeconds(1)).build();
    private final Future<URI> startup;
    private volatile Process process;
    private boolean closed;

    LocalWhisper(ResidentVoiceConfig.Input input) {
        startup = worker.submit(() -> start(input));
    }

    boolean ready() {
        return startup.state() == Future.State.SUCCESS && process.isAlive();
    }

    boolean failed() {
        return startup.state() == Future.State.FAILED || startup.state() == Future.State.CANCELLED
            || startup.state() == Future.State.SUCCESS && !process.isAlive();
    }

    Future<String> recognize(byte[] pcm) {
        return worker.submit(() -> recognize(startup.get(), pcm));
    }

    @Override
    public void close() {
        synchronized (this) {
            closed = true;
            if (process != null) process.destroyForcibly();
        }
        startup.cancel(true);
        worker.shutdownNow();
        http.shutdownNow();
    }

    private URI start(ResidentVoiceConfig.Input input) throws IOException, InterruptedException {
        var executable = Path.of(input.executable()).toAbsolutePath();
        var model = Path.of(input.model()).toAbsolutePath();
        if (!Files.isRegularFile(executable) || !Files.isRegularFile(model)) throw new IOException("Whisper files are missing");
        int port;
        try (var socket = new ServerSocket(0, 1, InetAddress.getByName(LOOPBACK))) {
            port = socket.getLocalPort();
        }
        String route = "/" + UUID.randomUUID();
        URI uri = URI.create("http://" + LOOPBACK + ":" + port + route);
        var child = new ProcessBuilder(executable.toString(), "--model", model.toString(), "--host", LOOPBACK,
            "--port", Integer.toString(port), "--request-path", route, "--language", input.language(),
            "--translate", "--threads", "2", "--no-gpu")
            .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        synchronized (this) {
            if (closed) {
                child.destroyForcibly();
                throw new InterruptedException();
            }
            process = child;
        }
        try {
            waitUntilReady(uri, child);
            recognize(uri, new byte[ResidentMicrophone.SAMPLE_RATE * 2]);
            return uri;
        } catch (IOException | InterruptedException error) {
            child.destroyForcibly();
            throw error;
        }
    }

    private void waitUntilReady(URI uri, Process child) throws IOException, InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(45).toNanos();
        var health = HttpRequest.newBuilder(URI.create(uri + "/health")).timeout(Duration.ofSeconds(1)).GET().build();
        while (child.isAlive() && System.nanoTime() < deadline) {
            try {
                if (http.send(health, HttpResponse.BodyHandlers.discarding()).statusCode() == 200) return;
            } catch (IOException unavailable) {
                if (!child.isAlive()) throw unavailable;
            }
            Thread.sleep(150);
        }
        throw new IOException("Whisper did not become ready");
    }

    private String recognize(URI uri, byte[] pcm) throws IOException, InterruptedException {
        String boundary = UUID.randomUUID().toString();
        var head = ascii("--" + boundary + "\r\nContent-Disposition: form-data; name=\"response_format\"\r\n\r\ntext\r\n"
            + "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"speech.wav\"\r\n"
            + "Content-Type: audio/wav\r\n\r\n");
        var end = ascii("\r\n--" + boundary + "--\r\n");
        var body = HttpRequest.BodyPublishers.ofByteArrays(java.util.List.of(head, wavHeader(pcm.length), pcm, end));
        var request = HttpRequest.newBuilder(URI.create(uri + "/inference")).timeout(Duration.ofSeconds(15))
            .header("Content-Type", "multipart/form-data; boundary=" + boundary).POST(body).build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) throw new IOException("Whisper inference failed");
        var text = response.body().strip().replaceAll("\\s+", " ");
        return text.length() <= 320 ? text : "";
    }

    private static byte[] wavHeader(int bytes) {
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).put(ascii("RIFF")).putInt(bytes + 36)
            .put(ascii("WAVEfmt ")).putInt(16).putShort((short) 1).putShort((short) 1)
            .putInt(ResidentMicrophone.SAMPLE_RATE).putInt(ResidentMicrophone.SAMPLE_RATE * 2)
            .putShort((short) 2).putShort((short) 16).put(ascii("data")).putInt(bytes).array();
    }

    private static byte[] ascii(String value) { return value.getBytes(StandardCharsets.US_ASCII); }
}
