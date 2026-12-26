package dev.livingvillages.diagnostics;

import com.mojang.logging.LogUtils;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/// Пишет UTF-8 журнал мира в фоне с ограничением очереди и размера файлов.
final class WorldDiagnosticLog {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    private static final int MAX_FILES = 5;
    private static final long MAX_BYTES = 2 * 1024 * 1024;
    private final Path directory;
    private final String header;
    private final ArrayBlockingQueue<String> queue = new ArrayBlockingQueue<>(1024);
    private final AtomicInteger dropped = new AtomicInteger();
    private final Thread thread;
    private volatile boolean running = true;

    WorldDiagnosticLog(Path directory, String header) {
        this.directory = directory;
        this.header = header;
        thread = Thread.ofPlatform().daemon().name("Living Villages world log").start(this::write);
    }

    void offer(String line) {
        if (running && !queue.offer(line)) dropped.incrementAndGet();
    }

    void stop() { running = false; }
    boolean alive() { return thread.isAlive(); }

    void awaitStop() {
        try { thread.join(1000); }
        catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
    }

    private void write() {
        try {
            Files.createDirectories(directory);
            try (var file = new Output()) {
                while (running || !queue.isEmpty()) {
                    String line = queue.poll(250, TimeUnit.MILLISECONDS);
                    if (line != null) file.line(line);
                    if (queue.isEmpty()) file.flush();
                }
                file.flush();
            }
        } catch (IOException | SecurityException failure) {
            LOG.error("[Journal] write_failed | directory={}", directory, failure);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } finally {
            running = false;
            queue.clear();
        }
    }

    private Path file(int index) {
        return directory.resolve(index == 0 ? "residents.txt" : "residents." + index + ".txt");
    }

    private final class Output implements AutoCloseable {
        private BufferedOutputStream stream;
        private long size;

        private Output() throws IOException {
            var path = file(0);
            if (Files.exists(path) && Files.size(path) != 0 && !matchesHeader(path)) rotate();
            open();
        }

        private boolean matchesHeader(Path path) throws IOException {
            if (Files.size(path) > MAX_BYTES) return false;
            try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                return header.equals(reader.readLine());
            }
        }

        private void open() throws IOException {
            var path = file(0);
            size = Files.exists(path) ? Files.size(path) : 0;
            stream = new BufferedOutputStream(Files.newOutputStream(path, StandardOpenOption.CREATE, StandardOpenOption.APPEND));
            if (size == 0) {
                byte[] bytes = (header + "\n").getBytes(StandardCharsets.UTF_8);
                stream.write(bytes);
                size = bytes.length;
            }
        }

        private void line(String value) throws IOException {
            byte[] bytes = (value + "\n").getBytes(StandardCharsets.UTF_8);
            if (size + bytes.length > MAX_BYTES) {
                stream.close();
                rotate();
                open();
            }
            stream.write(bytes);
            size += bytes.length;
        }

        private void rotate() throws IOException {
            for (int index = MAX_FILES - 2; index >= 0; index--) {
                if (Files.exists(file(index))) Files.move(file(index), file(index + 1), StandardCopyOption.REPLACE_EXISTING);
            }
        }

        private void flush() throws IOException {
            int count = dropped.getAndSet(0);
            if (count != 0) line(ResidentDiagnostics.line(java.time.OffsetDateTime.now().toString(),
                ResidentDiagnostics.Severity.WARNING, ResidentDiagnostics.Category.JOURNAL, "queue_full", "dropped=" + count));
            stream.flush();
        }

        /// {@inheritDoc}
        @Override
        public void close() throws IOException { stream.close(); }
    }
}
