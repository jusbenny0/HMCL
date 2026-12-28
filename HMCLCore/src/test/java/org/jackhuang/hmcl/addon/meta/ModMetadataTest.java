// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.addon.meta;

import org.jackhuang.hmcl.addon.mod.LocalModFile;
import org.jackhuang.hmcl.addon.mod.ModManager;
import org.jackhuang.hmcl.util.io.CompressingUtils;
import org.jackhuang.hmcl.util.tree.ZipFileTree;
import org.jetbrains.annotations.NotNullByDefault;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// Tests reading the metadata of Fabric and Quilt mods.
@NotNullByDefault
public final class ModMetadataTest {

    /// Directory for the generated mod files.
    @TempDir
    private Path tempDir;

    /// The largest icon is used when a Fabric mod provides several.
    @Test
    public void testFabricIcons() throws IOException {
        LocalModFile mod = readFabric("""
                {
                  "schemaVersion": 1,
                  "id": "example",
                  "version": "1.0.0",
                  "name": "Example",
                  "icon": {"16": "small.png", "128": "large.png", "64": "medium.png"}
                }
                """);

        assertEquals("example", mod.getId());
        assertEquals("Example", mod.getName());
        assertEquals("large.png", loadIcon(mod));
    }

    /// A single icon path still works.
    @Test
    public void testFabricSingleIcon() throws IOException {
        LocalModFile mod = readFabric("""
                {"schemaVersion": 1, "id": "example", "version": "1.0.0", "icon": "small.png"}
                """);

        assertEquals("small.png", loadIcon(mod));
    }

    /// Everything in `metadata` is optional, as well as the object itself.
    @Test
    public void testQuiltOptionalFields() throws IOException {
        for (String metadata : new String[]{"", ", \"metadata\": {}"}) {
            LocalModFile mod = readQuilt("""
                    {"schema_version": 1, "quilt_loader": {"id": "example", "version": "1.0.0"%s}}
                    """.formatted(metadata));

            assertEquals("example", mod.getId());
            assertEquals("example", mod.getName());
            assertEquals("1.0.0", mod.getVersion());
            assertEquals("", mod.getAuthors());
            assertEquals("", mod.getUrl());
        }
    }

    /// A contributor has either one role or an array of roles.
    @Test
    public void testQuiltMetadata() throws IOException {
        LocalModFile mod = readQuilt("""
                {
                  "schema_version": 1,
                  "quilt_loader": {
                    "id": "example",
                    "version": "1.0.0",
                    "metadata": {
                      "name": "Example",
                      "contributors": {"Alice": "Owner", "Bob": ["Developer", "Artist"]},
                      "contact": {"homepage": "https://example.com/"},
                      "icon": {"16": "small.png", "128": "large.png"}
                    }
                  }
                }
                """);

        assertEquals("Example", mod.getName());
        assertEquals("Alice (Owner), Bob (Developer, Artist)", mod.getAuthors());
        assertEquals("https://example.com/", mod.getUrl());
        assertEquals("large.png", loadIcon(mod));
    }

    /// Reads a Fabric mod with the given `fabric.mod.json`.
    private LocalModFile readFabric(String json) throws IOException {
        Path file = createMod("fabric.mod.json", json);
        try (ZipFileTree tree = CompressingUtils.openZipTree(file)) {
            return FabricModMetadata.fromFile(new ModManager(null), file, tree);
        }
    }

    /// Reads a Quilt mod with the given `quilt.mod.json`.
    private LocalModFile readQuilt(String json) throws IOException {
        Path file = createMod("quilt.mod.json", json);
        try (ZipFileTree tree = CompressingUtils.openZipTree(file)) {
            return QuiltModMetadata.fromFile(new ModManager(null), file, tree);
        }
    }

    /// Creates a mod file whose icons contain their own names.
    private Path createMod(String metadataName, String json) throws IOException {
        Path file = tempDir.resolve("example.jar");
        try (ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(file))) {
            output.putNextEntry(new ZipEntry(metadataName));
            output.write(json.getBytes(StandardCharsets.UTF_8));
            for (String icon : new String[]{"small.png", "medium.png", "large.png"}) {
                output.putNextEntry(new ZipEntry(icon));
                output.write(icon.getBytes(StandardCharsets.UTF_8));
            }
        }
        return file;
    }

    /// Returns the name of the icon used by the mod.
    private static String loadIcon(LocalModFile mod) {
        return mod.<String>loadIcon((input, name, width, height, preserveRatio, smooth) ->
                new String(input.readAllBytes(), StandardCharsets.UTF_8));
    }
}
