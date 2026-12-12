package edu.cs2001.catan.persistence;

import edu.cs2001.catan.model.GameState;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Set;

/**
 * Reads and writes save files (UTF-8 JSON).
 * <ul>
 *   <li>Saving writes a temporary file in the same folder first and only then replaces the
 *       target (atomic move when the file system supports it), so the last valid save is
 *       never overwritten by incomplete data.</li>
 *   <li>Loading parses and fully validates into a new {@link GameState}; the caller replaces
 *       its current game only if loading succeeded.</li>
 * </ul>
 */
public final class GameFileStore {

    public static final String EXTENSION = "json";
    /** Save files are small (about 10 KB); anything above this is rejected as not a save file. */
    public static final long MAX_FILE_BYTES = 2L * 1024 * 1024;

    /** Default folder: {@code <user home>/Catan/saves}. Created on first save. */
    public static Path defaultDirectory() {
        return Path.of(System.getProperty("user.home"), "Catan", "saves");
    }

    /** Serialises the state to the JSON text that {@link #save} writes. */
    public String toJson(GameState state) {
        return Json.write(GameStateCodec.encode(state));
    }

    /**
     * Writes JSON text to {@code target} safely.
     *
     * @throws IOException with a user-facing message if writing fails; the old file is untouched
     */
    public void writeJson(Path target, String json) throws IOException {
        Path absolute = target.toAbsolutePath();
        Path dir = absolute.getParent();
        if (dir == null) {
            throw new IOException("Cannot determine the folder of " + target + ".");
        }
        Files.createDirectories(dir);
        Path temp = Files.createTempFile(dir, absolute.getFileName().toString() + ".", ".tmp");
        try {
            Files.writeString(temp, json, StandardCharsets.UTF_8);
            // read back to make sure the complete document reached the disk
            if (!Files.readString(temp, StandardCharsets.UTF_8).equals(json)) {
                throw new IOException("The temporary save file could not be verified.");
            }
            try {
                load(temp);
            } catch (SaveFormatException error) {
                throw new IOException("Cannot replace the previous save: " + error.getMessage(), error);
            }
            applyNormalPermissions(temp, absolute);
            try {
                Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (AccessDeniedException e) {
            throw new IOException("Permission denied while writing " + absolute + ".", e);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /**
     * Temporary files are created owner-only; give the new save the permissions of the file it
     * replaces, or ordinary rw-r--r-- for a new file (POSIX systems only).
     */
    private static void applyNormalPermissions(Path temp, Path target) throws IOException {
        if (!Files.getFileStore(temp).supportsFileAttributeView(PosixFileAttributeView.class)) {
            return;
        }
        Set<PosixFilePermission> perms = Files.exists(target)
                ? Files.getPosixFilePermissions(target)
                : PosixFilePermissions.fromString("rw-r--r--");
        Files.setPosixFilePermissions(temp, perms);
    }

    public void save(Path target, GameState state) throws IOException {
        writeJson(target, toJson(state));
    }

    /**
     * Reads, parses and validates a save file. Pure: does not touch any running game.
     *
     * @throws SaveFormatException if the file is missing, unreadable, malformed, unsupported or
     *                             inconsistent (message explains which)
     */
    public GameState load(Path source) throws SaveFormatException {
        return GameStateCodec.decode(Json.parse(readText(source)));
    }

    static String readText(Path source) throws SaveFormatException {
        try {
            if (Files.isDirectory(source)) {
                throw new SaveFormatException(source + " is a folder, not a save file.");
            }
            long size = Files.size(source);
            if (size == 0) {
                throw new SaveFormatException("The file " + source.getFileName() + " is empty.");
            }
            if (size > MAX_FILE_BYTES) {
                throw new SaveFormatException("The file " + source.getFileName() + " is too large to be a save file.");
            }
            byte[] bytes = Files.readAllBytes(source);
            String text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
            // Some editors (e.g. Windows Notepad) prepend a UTF-8 byte order mark; it is not content.
            return text.startsWith("\uFEFF") ? text.substring(1) : text;
        } catch (NoSuchFileException e) {
            throw new SaveFormatException("The file " + source + " does not exist.", e);
        } catch (CharacterCodingException e) {
            throw new SaveFormatException("The file " + source.getFileName() + " is not valid UTF-8 text.", e);
        } catch (AccessDeniedException e) {
            throw new SaveFormatException("Permission denied while reading " + source + ".", e);
        } catch (IOException e) {
            throw new SaveFormatException("Could not read " + source + ": " + e.getMessage(), e);
        }
    }
}
