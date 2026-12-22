/*
 * Copyright (C) 2012-present the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.pf4j.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.pf4j.test.PluginZip;

import java.io.*;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FileUtilsTest {

    @TempDir
    Path pluginsPath;

    @Test
    public void expandIfZipForZipWithOnlyModuleDescriptor() throws Exception {
        PluginZip pluginZip = new PluginZip.Builder(pluginsPath.resolve("my-plugin-1.2.3.zip"), "myPlugin")
                .pluginVersion("1.2.3")
                .build();

        Path unzipped = FileUtils.expandIfZip(pluginZip.path());
        assertEquals(pluginZip.unzippedPath(), unzipped);
        assertTrue(Files.exists(unzipped.resolve("plugin.properties")));
    }

    @Test
    public void expandIfZipForZipWithResourceFile() throws Exception {
        PluginZip pluginZip = new PluginZip.Builder(pluginsPath.resolve("my-second-plugin-1.2.3.zip"), "myPlugin")
                .pluginVersion("1.2.3")
                .addFile(Paths.get("classes/META-INF/plugin-file"), "plugin")
                .build();

        Path unzipped = FileUtils.expandIfZip(pluginZip.path());
        assertEquals(pluginZip.unzippedPath(), unzipped);
        assertTrue(Files.exists(unzipped.resolve("classes/META-INF/plugin-file")));
    }

    @Test
    public void expandIfZipNonZipFiles() throws Exception {
        // File without .suffix
        Path extra = pluginsPath.resolve("extra");
        assertEquals(extra, FileUtils.expandIfZip(extra));

        // Folder
        Path folder = pluginsPath.resolve("folder");
        assertEquals(folder, FileUtils.expandIfZip(folder));
    }

    @Test
    public void readLinesIgnoreCommentTest() throws IOException {
        File file = createSampleFile("test");

        // ignoreComments = true
        List<String> ignoreCommentsLines = FileUtils.readLines(file.toPath(), true);
        assertEquals("1 content", ignoreCommentsLines.get(0));
        assertEquals(2, ignoreCommentsLines.size());

        // ignoreComments = false
        List<String> lines = FileUtils.readLines(file.toPath(), false);
        assertEquals("# 1 comment", lines.get(0));
        assertEquals(4, lines.size());
        file.deleteOnExit();
    }

    @Test
    public void deleteFolderThatContainsSymlinks() throws Exception {
        Path target = Files.createDirectory(pluginsPath.resolve("target"));
        Path targetFile = Files.createFile(target.resolve("file.txt"));

        Path folder = Files.createDirectory(pluginsPath.resolve("my-plugin"));
        Files.createSymbolicLink(folder.resolve("linked-file"), targetFile);
        Files.createSymbolicLink(folder.resolve("linked-folder"), target);

        FileUtils.delete(folder);

        assertFalse(Files.exists(folder));
        assertTrue(Files.exists(targetFile));
    }

    /**
     * The archive of a plugin is reached through its whole path, and the directories above it
     * belong to whoever deploys the application. Every character a uri gives a meaning to has to
     * come back as it was.
     */
    @Test
    public void getPathOfAnEntryOfAnArchiveInAnyDirectory() throws Exception {
        for (String directory : new String[]{ "plugins", "plug ins", "c#1", "100%", "a+b" }) {
            Path directoryPath = Files.createDirectories(pluginsPath.resolve(directory));
            PluginZip pluginZip = new PluginZip.Builder(directoryPath.resolve("my-plugin-1.2.3.zip"), "myPlugin")
                    .pluginVersion("1.2.3")
                    .build();

            Path propertiesPath = FileUtils.getPath(pluginZip.path(), "plugin.properties");
            try {
                assertTrue(Files.exists(propertiesPath), directory);
            } finally {
                FileUtils.closePath(propertiesPath);
            }
        }
    }

    @Test
    public void getRealPathOfAResourceInAJar() throws Exception {
        // a space in the name, the path of a jar is encoded in the url of a resource it holds
        Path jarPath = Files.createFile(pluginsPath.resolve("my plugin.jar"));
        URL url = new URL("jar:" + jarPath.toUri().toURL() + "!/META-INF/extensions.idx");

        assertEquals(FileUtils.getRealPath(jarPath), FileUtils.getRealPath(url));
    }

    @Test
    public void getRealPathOfAResourceInANestedJar() throws Exception {
        URL url = new URL("jar:file:/app.jar!/BOOT-INF/lib/my-plugin.jar!/META-INF/extensions.idx");

        assertNull(FileUtils.getRealPath(url));
    }

    @Test
    public void getRealPathOfAResourceThatIsNotAFile() throws Exception {
        URL url = new URL("http://localhost/META-INF/extensions.idx");

        assertNull(FileUtils.getRealPath(url));
    }

    /**
     * Whether a letter is upper or lower case is a question the default locale
     * answers. Turkish and Azerbaijani lower case "I" to "ı", so "PLUGIN.ZIP"
     * becomes "plugın.zıp" and stops looking like a zip file.
     */
    @Test
    public void recognisesZipAndJarWhateverTheDefaultLocaleIs() throws Exception {
        Path lowerZip = Files.createFile(pluginsPath.resolve("alpha.zip"));
        Path upperZip = Files.createFile(pluginsPath.resolve("BETA.ZIP"));
        Path lowerJar = Files.createFile(pluginsPath.resolve("gamma.jar"));
        Path upperJar = Files.createFile(pluginsPath.resolve("DELTA.JAR"));

        Locale previous = Locale.getDefault();
        try {
            for (String tag : new String[]{"en-US", "tr-TR", "az-AZ", "lt-LT"}) {
                Locale.setDefault(Locale.forLanguageTag(tag));

                assertTrue(FileUtils.isZipFile(lowerZip), tag);
                assertTrue(FileUtils.isZipFile(upperZip), tag);
                assertFalse(FileUtils.isZipFile(lowerJar), tag);

                assertTrue(FileUtils.isJarFile(lowerJar), tag);
                assertTrue(FileUtils.isJarFile(upperJar), tag);
                assertFalse(FileUtils.isJarFile(lowerZip), tag);
            }
        } finally {
            Locale.setDefault(previous);
        }
    }

    public File createSampleFile(String fileName) throws IOException {
        File file = File.createTempFile(fileName, ".txt");
        file.deleteOnExit();

        try (Writer writer = new OutputStreamWriter(Files.newOutputStream(file.toPath()))) {
            writer.write("# 1 comment\n");
            writer.write("1 content\n");
            writer.write("2 content\n");
            writer.write("# 2 comment\n");
        }
        return file;
    }

}
