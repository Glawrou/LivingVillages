package dev.livingvillages;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ProxySelector;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Управляет жизненным циклом нативного модельного процесса и локальным HTTP. */
public final class ResidentModelProcess implements AutoCloseable {
    private static final String LOOPBACK = "127.0.0.1";
    private final HttpClient http = HttpClient.newBuilder().proxy(ProxySelector.of(null))
        .connectTimeout(Duration.ofSeconds(1)).build();
    private volatile Process process;
    private boolean closed;

    /** Создаёт локальный HTTP-клиент. Модель запускается отдельным вызовом. */
    public ResidentModelProcess() {}

    /**
     * Запускает нативную модель и ждёт готовности в фоновом потоке.
     * @param executable путь к установленному исполняемому файлу
     * @param model путь к локальному файлу весов
     * @param route префикс HTTP-маршрутов с начальным слешем или пустая строка
     * @param options дополнительные параметры запуска процесса
     * @return локальный URI готовой модели
     * @throws IOException если процесс не запустился или не ответил
     * @throws InterruptedException если ожидание отменено
     */
    public URI start(String executable, String model, String route, List<String> options) throws IOException, InterruptedException {
        var binary = Path.of(executable).toAbsolutePath();
        var weights = Path.of(model).toAbsolutePath();
        if (!Files.isRegularFile(binary) || !Files.isRegularFile(weights)) throw new IOException("Model files are missing");
        int port;
        try (var socket = new ServerSocket(0, 1, InetAddress.getByName(LOOPBACK))) {
            port = socket.getLocalPort();
        }
        var command = new ArrayList<>(List.of(binary.toString(), "--model", weights.toString(), "--host", LOOPBACK,
            "--port", Integer.toString(port)));
        command.addAll(options);
        var child = new ProcessBuilder(command)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        synchronized (this) {
            if (closed) {
                child.destroyForcibly();
                throw new InterruptedException();
            }
            process = child;
        }
        var uri = URI.create("http://" + LOOPBACK + ":" + port + route);
        try {
            awaitHealth(uri, child);
            return uri;
        } catch (IOException | InterruptedException error) {
            child.destroyForcibly();
            throw error;
        }
    }

    /** @return работает ли запущенный процесс модели */
    public boolean alive() { return process != null && process.isAlive(); }

    /**
     * Отправляет запрос принадлежащему этому объекту модельному процессу.
     * @param request локальный HTTP-запрос с заданным тайм-аутом
     * @return тело успешного ответа UTF-8
     * @throws IOException если процесс остановился или ответил ошибкой
     * @throws InterruptedException если запрос отменён
     */
    public String send(HttpRequest request) throws IOException, InterruptedException {
        if (!alive()) throw new IOException("Model process is stopped");
        var response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) throw new IOException("Model request failed: " + response.statusCode());
        return response.body();
    }

    /** Останавливает нативный процесс и отменяет локальные HTTP-запросы. */
    @Override
    public void close() {
        synchronized (this) {
            closed = true;
            if (process != null) process.destroyForcibly();
        }
        http.shutdownNow();
    }

    private void awaitHealth(URI uri, Process child) throws IOException, InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(45).toNanos();
        var health = HttpRequest.newBuilder(URI.create(uri + "/health")).timeout(Duration.ofSeconds(1)).GET().build();
        while (child.isAlive() && System.nanoTime() < deadline) {
            try {
                if (http.send(health, HttpResponse.BodyHandlers.discarding()).statusCode() == 200 && child.isAlive()) return;
            } catch (IOException unavailable) {
                if (!child.isAlive()) throw unavailable;
            }
            Thread.sleep(150);
        }
        if (!child.isAlive()) throw new IOException("Model process exited with code " + child.exitValue());
        throw new IOException("Model did not become ready within 45 seconds");
    }
}
