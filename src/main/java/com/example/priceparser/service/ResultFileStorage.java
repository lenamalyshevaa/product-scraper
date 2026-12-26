package com.example.priceparser.service;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import com.example.priceparser.model.Product;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Сохраняет результаты в файл data/results.jsonl: на каждый товар одна строка в формате JSON.
 *
 * Писать в файл могут сразу несколько потоков, а читает его запрос к /api/file-results.
 * ReentrantReadWriteLock разрешает читать нескольким потокам одновременно,
 * но запись идёт строго по одному, и во время записи никто не читает.
 *
 * Что изменилось после профилирования. Раньше readLast читал под блокировкой весь файл
 * (Files.readAllLines), и все потоки, которые хотели записать товар, стояли и ждали;
 * теперь читается только хвост файла. Раньше файл открывался и закрывался на каждую запись,
 * теперь канал открыт всё время.
 */
@Component
public class ResultFileStorage {

    private static final int CHUNK = 64 * 1024;

    private final ObjectMapper objectMapper;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    @Value("${parser.results-file}")
    private String resultsFile;

    // открывается при первой записи, защищён write lock
    private FileChannel channel;

    public ResultFileStorage(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void append(Product product) {
        byte[] line;
        try {
            // JSON собираем до блокировки, под ней только запись на диск
            line = (objectMapper.writeValueAsString(product) + System.lineSeparator())
                    .getBytes(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось записать результат в файл: " + e.getMessage());
        }

        lock.writeLock().lock();
        try {
            ByteBuffer buffer = ByteBuffer.wrap(line);
            FileChannel out = openChannel();
            while (buffer.hasRemaining()) {
                out.write(buffer);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось записать результат в файл: " + e.getMessage());
        } finally {
            lock.writeLock().unlock();
        }
    }

    private FileChannel openChannel() throws IOException {
        if (channel == null) {
            Path path = Path.of(resultsFile);
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            channel = FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                    StandardOpenOption.APPEND);
        }
        return channel;
    }

    /**
     * Последние limit записей из файла, новые сверху.
     */
    public List<Product> readLast(int limit) {
        List<String> lines;
        lock.readLock().lock();
        try {
            lines = readLastLines(Path.of(resultsFile), limit);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать файл с результатами: " + e.getMessage());
        } finally {
            lock.readLock().unlock();
        }

        List<Product> result = new ArrayList<>();
        for (String line : lines) {
            try {
                result.add(objectMapper.readValue(line, Product.class));
            } catch (IOException e) {
                // битую строку пропускаем
            }
        }
        return result;
    }

    /**
     * Читает файл с конца кусками по 64 КБ, пока не наберёт limit строк. Новые строки первыми.
     */
    private List<String> readLastLines(Path path, int limit) throws IOException {
        List<String> lines = new ArrayList<>();
        if (limit <= 0 || !Files.exists(path)) {
            return lines;
        }
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "r")) {
            long end = file.length();
            byte[] tail = new byte[0];
            while (end > 0 && lines.size() < limit) {
                int size = (int) Math.min(CHUNK, end);
                end -= size;
                byte[] chunk = new byte[size + tail.length];
                file.seek(end);
                file.readFully(chunk, 0, size);
                System.arraycopy(tail, 0, chunk, size, tail.length);

                // после последнего перевода строки в куске идут целые строки, а начало куска остаётся на следующий шаг
                int lineEnd = chunk.length;
                for (int i = chunk.length - 1; i >= 0 && lines.size() < limit; i--) {
                    if (chunk[i] == '\n') {
                        addLine(lines, chunk, i + 1, lineEnd);
                        lineEnd = i;
                    }
                }
                tail = java.util.Arrays.copyOfRange(chunk, 0, lineEnd);
            }
            if (end == 0 && lines.size() < limit) {
                addLine(lines, tail, 0, tail.length);
            }
        }
        return lines;
    }

    private void addLine(List<String> lines, byte[] bytes, int from, int to) {
        String line = new String(bytes, from, to - from, StandardCharsets.UTF_8).strip();
        if (!line.isEmpty()) {
            lines.add(line);
        }
    }

    @PreDestroy
    public void close() throws IOException {
        lock.writeLock().lock();
        try {
            if (channel != null) {
                channel.close();
                channel = null;
            }
        } finally {
            lock.writeLock().unlock();
        }
    }
}
