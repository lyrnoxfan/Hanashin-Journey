package im.hoho.alipaybeautify;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.*;

public class ConfigStoreTest {
    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    @Test public void firstLaunchUsesDefaultsWithoutWriting() throws IOException {
        File file = new File(folder.getRoot(), "config.txt");
        ConfigStore.Config config = ConfigStore.read(file);
        assertEquals("anime_sakura", config.theme);
        assertTrue(config.hidePull && config.hideWealth && config.hideMessage);
        assertFalse(file.exists());
    }

    @Test public void legacyFormatHandlesWhitespaceAndUnknownKeys() throws IOException {
        File file = folder.newFile();
        String text = " theme = anime_mint \r\nhide_pullup=0\r\nextra=a=b\r\n"
                + "hide_wealth=1\r\ninvalid\r\nhide_message=0";
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
        ConfigStore.Config config = ConfigStore.read(file);
        assertEquals("anime_mint", config.theme);
        assertFalse(config.hidePull);
        assertTrue(config.hideWealth);
        assertFalse(config.hideMessage);
    }

    @Test public void malformedValuesDoNotOverrideValidSettings() throws IOException {
        File file = folder.newFile();
        String text = "theme=../other\nhide_pullup=bad\nhide_message=0\nhide_message=\n";
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
        ConfigStore.Config config = ConfigStore.read(file);
        assertEquals(Station.SAKURA.id, config.theme);
        assertTrue(config.hidePull);
        assertFalse(config.hideMessage);
    }

    @Test public void replacesExistingSettingsAndCleansTempFiles() throws IOException {
        File file = new File(folder.getRoot(), "nested/config.txt");
        for (Station station : Station.values()) {
            ConfigStore.Config config = new ConfigStore.Config();
            config.theme = station.id;
            config.hideWealth = false;
            ConfigStore.write(file, config);
            ConfigStore.Config saved = ConfigStore.read(file);
            assertEquals(station.id, saved.theme);
            assertFalse(saved.hideWealth);
            assertTrue(saved.hideMessage && saved.hidePull);
        }
        assertArrayEquals(new String[]{"config.txt"}, file.getParentFile().list());
    }

    @Test public void invalidThemeCannotOverwriteLastGoodFile() throws IOException {
        File file = folder.newFile();
        ConfigStore.Config config = new ConfigStore.Config();
        ConfigStore.write(file, config);
        byte[] before = Files.readAllBytes(file.toPath());
        config.theme = "anime_sunset\nhide_message=0";
        assertThrows(IOException.class, () -> ConfigStore.write(file, config));
        assertArrayEquals(before, Files.readAllBytes(file.toPath()));
    }

    @Test public void failedRenameLeavesDestinationIntactAndNoTempFile() throws IOException {
        File target = folder.newFolder("config.txt");
        assertThrows(IOException.class, () -> ConfigStore.write(target, new ConfigStore.Config()));
        assertTrue(target.isDirectory());
        assertArrayEquals(new String[]{"config.txt"}, folder.getRoot().list());
    }

    @Test public void oversizedFileIsRejected() throws IOException {
        File file = folder.newFile();
        Files.write(file.toPath(), new byte[4097]);
        assertThrows(IOException.class, () -> ConfigStore.read(file));
    }
}
