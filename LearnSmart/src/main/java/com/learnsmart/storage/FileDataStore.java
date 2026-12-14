package com.learnsmart.storage;

import com.learnsmart.models.StudentRegistry;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.StreamCorruptedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Saves all profiles in one file with Java serialization. The file is first
 * written next to the real one and then moved, so a crash never leaves half a file.
 * Only LearnSmart and JDK classes may be read back (deserialization filter).
 */
public class FileDataStore implements DataStore {
    private static final ObjectInputFilter ONLY_OUR_CLASSES =
            ObjectInputFilter.Config.createFilter("com.learnsmart.**;java.**;!*");

    private final Path file;

    public FileDataStore(Path file) {
        if (file == null) throw new IllegalArgumentException("A file is required.");
        this.file = file.toAbsolutePath();
    }

    /** ~/.learnsmart/learnsmart-data.ser, or the path in the system property learnsmart.data. */
    public static FileDataStore defaultLocation() {
        String custom = System.getProperty("learnsmart.data");
        if (custom != null && !custom.isBlank()) return new FileDataStore(Path.of(custom));
        return new FileDataStore(Path.of(System.getProperty("user.home"), ".learnsmart",
                "learnsmart-data.ser"));
    }

    public Path getFile() { return file; }

    @Override
    public Optional<StudentRegistry> load() throws IOException {
        if (!Files.exists(file)) return Optional.empty();
        try (InputStream raw = new BufferedInputStream(Files.newInputStream(file));
             ObjectInputStream in = new ObjectInputStream(raw)) {
            in.setObjectInputFilter(ONLY_OUR_CLASSES);
            return Optional.of((StudentRegistry) in.readObject());
        } catch (ClassNotFoundException | ClassCastException | InvalidClassException
                 | StreamCorruptedException ex) {
            throw new IOException("The saved data was made by another version of LearnSmart"
                    + " or is damaged.", ex);
        }
    }

    @Override
    public void save(StudentRegistry registry) throws IOException {
        Path folder = file.getParent();
        if (folder != null) Files.createDirectories(folder);
        Path temp = Files.createTempFile(folder, "learnsmart", ".tmp");
        try {
            try (OutputStream raw = new BufferedOutputStream(Files.newOutputStream(temp));
                 ObjectOutputStream out = new ObjectOutputStream(raw)) {
                out.writeObject(registry);
            }
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** Renames an unreadable file so that the program can start with fresh data. */
    @Override
    public String recoverFromUnreadableData() throws IOException {
        return "The saved data could not be read, so LearnSmart started with fresh data."
                + " The old file was kept as " + backUpUnreadableFile();
    }

    private Path backUpUnreadableFile() throws IOException {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path backup = file.resolveSibling(file.getFileName() + "." + stamp + ".bak");
        Files.move(file, backup);
        return backup;
    }

    @Override
    public String describe() { return file.toString(); }
}
