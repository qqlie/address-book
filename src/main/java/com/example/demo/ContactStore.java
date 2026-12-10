package com.example.demo;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.NoSuchFileException;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.UUID;

final class ContactStore {
    private final Path file;
    private String revision;

    ContactStore(Path file) {
        this.file = file.toAbsolutePath();
    }

    static Path defaultFile() {
        String override = System.getProperty("addressbook.file");
        if (override != null && !override.isEmpty()) return Paths.get(override);
        String local = System.getenv("LOCALAPPDATA");
        if (local == null || local.isEmpty()) {
            return Paths.get(System.getProperty("user.home"), ".address-book", "contacts.xml");
        }
        return Paths.get(local, "AddressBookData", "contacts.xml");
    }

    List<Person> load() throws IOException {
        migrateLegacyFile();
        Properties data = read();
        List<Person> contacts = new ArrayList<>();
        if (data == null) {
            revision = null;
            return contacts;
        }

        int count;
        try {
            count = Integer.parseInt(required(data, "count"));
        } catch (NumberFormatException exception) {
            throw new IOException("Invalid contact count", exception);
        }
        if (count < 0 || count > data.size() / 2) throw new IOException("Invalid contact count");
        for (int i = 0; i < count; i++) {
            String prefix = i + ".";
            contacts.add(new Person(required(data, prefix + "name"), required(data, prefix + "phone"),
                    data.getProperty(prefix + "email", ""), data.getProperty(prefix + "address", ""),
                    data.getProperty(prefix + "notes", "")));
        }
        revision = required(data, "revision");
        return contacts;
    }

    private void migrateLegacyFile() throws IOException {
        if (!System.getProperty("addressbook.file", "").isEmpty()) return;
        String local = System.getenv("LOCALAPPDATA");
        if (local == null || local.isEmpty() || Files.exists(file)) return;
        Path legacy = Paths.get(local, "AddressBook", "contacts.xml");
        if (Files.notExists(legacy)) return;

        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "contacts-migration-", ".tmp");
        try {
            Files.copy(legacy, temp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, file);
        } catch (FileAlreadyExistsException ignored) {
            // Another instance has already migrated the contacts.
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    void save(List<Person> contacts) throws IOException {
        Path folder = file.getParent();
        Files.createDirectories(folder);
        Path lockPath = folder.resolve(file.getFileName() + ".lock");
        try (FileChannel channel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock lock = channel.tryLock()) {
            if (lock == null) throw new IOException("Contact file is busy");
            Properties previous = read();
            String currentRevision = previous == null ? null : required(previous, "revision");
            if (!Objects.equals(revision, currentRevision)) {
                throw new IOException("Contacts changed in another instance");
            }

            Properties data = new Properties();
            String newRevision = UUID.randomUUID().toString();
            data.setProperty("revision", newRevision);
            data.setProperty("count", Integer.toString(contacts.size()));
            for (int i = 0; i < contacts.size(); i++) {
                Person contact = contacts.get(i);
                String prefix = i + ".";
                data.setProperty(prefix + "name", contact.getPip());
                data.setProperty(prefix + "phone", contact.getPhone());
                data.setProperty(prefix + "email", contact.getEmail());
                data.setProperty(prefix + "address", contact.getAddress());
                data.setProperty(prefix + "notes", contact.getNotes());
            }
            Path temp = Files.createTempFile(folder, "address-book-", ".tmp");
            try {
                try (OutputStream output = Files.newOutputStream(temp)) {
                    data.storeToXML(output, null, "UTF-8");
                }
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                revision = newRevision;
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (OverlappingFileLockException exception) {
            throw new IOException("Contact file is busy", exception);
        }
    }

    String location() {
        return file.toString();
    }

    private Properties read() throws IOException {
        try (InputStream input = Files.newInputStream(file)) {
            Properties data = new Properties();
            data.loadFromXML(input);
            return data;
        } catch (NoSuchFileException exception) {
            return null;
        }
    }

    private static String required(Properties data, String key) throws IOException {
        String value = data.getProperty(key);
        if (value == null || value.trim().isEmpty()) throw new IOException("Missing contact field: " + key);
        return value;
    }
}
