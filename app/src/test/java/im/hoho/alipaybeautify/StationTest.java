package im.hoho.alipaybeautify;

import org.junit.Test;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.Assert.*;

public class StationTest {
    private final Path assets = Paths.get(System.getProperty("hanashin.assets"));

    @Test public void everyThemeHasExactlyOneStation() throws IOException {
        Set<String> ids = new HashSet<>();
        for (Station station : Station.values()) {
            assertTrue(ids.add(station.id));
            assertSame(station, Station.find(station.id));
        }
        try (Stream<Path> paths = Files.list(assets.resolve("themes"))) {
            assertEquals(ids, paths.filter(Files::isDirectory)
                    .map(path -> path.getFileName().toString()).collect(Collectors.toSet()));
        }
    }

    @Test public void allCatalogImagesHaveValidPngHeaders() throws IOException {
        for (Station station : Station.values()) {
            assertImage("tickets/" + station.id + ".png");
            assertImage("footers/" + station.id + ".png");
            Set<String> scenes = new HashSet<>();
            for (int scene = 0; scene < 4; scene++) {
                String path = station.preview(scene);
                assertTrue(scenes.add(path));
                assertImage(path);
            }
        }
    }

    private void assertImage(String path) throws IOException {
        try (DataInputStream input = new DataInputStream(Files.newInputStream(assets.resolve(path)))) {
            assertEquals(path, 0x89504e470d0a1a0aL, input.readLong());
            assertEquals(path, 13, input.readInt());
            assertEquals(path, 0x49484452, input.readInt()); // IHDR
            assertTrue(path, input.readInt() > 0 && input.readInt() > 0);
        }
    }

    @Test public void manifestsMatchNonemptyFilesExactly() throws IOException {
        for (Station station : Station.values()) {
            Path root = assets.resolve("themes").resolve(station.id);
            Set<Path> expected = new HashSet<>();
            for (String relative : Files.readAllLines(root.resolve("files.txt"))) {
                Path path = root.resolve(relative).normalize();
                assertTrue(relative, path.startsWith(root) && expected.add(path));
                assertTrue(relative, Files.isRegularFile(path) && Files.size(path) > 0);
            }
            assertTrue(expected.contains(root.resolve("meta.json")));
            assertTrue(expected.contains(root.resolve("ltp/meta.json")));
            try (Stream<Path> paths = Files.walk(root)) {
                Set<Path> actual = paths.filter(Files::isRegularFile).collect(Collectors.toSet());
                actual.remove(root.resolve("files.txt"));
                assertEquals(station.id, expected, actual);
            }
        }
    }
}
