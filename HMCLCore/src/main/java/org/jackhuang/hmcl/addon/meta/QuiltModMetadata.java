// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.addon.meta;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.JsonAdapter;
import kala.compress.archivers.zip.ZipArchiveEntry;
import org.jackhuang.hmcl.addon.LocalAddonFile;
import org.jackhuang.hmcl.addon.mod.LocalModFile;
import org.jackhuang.hmcl.addon.mod.ModLoaderType;
import org.jackhuang.hmcl.addon.mod.ModManager;
import org.jackhuang.hmcl.util.Immutable;
import org.jackhuang.hmcl.util.gson.JsonUtils;
import org.jackhuang.hmcl.util.tree.ZipFileTree;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Immutable
public final class QuiltModMetadata {
    private static final class QuiltLoader {
        /// Optional information about the mod. Every field may be missing.
        private static final class Metadata {
            /// Used when the mod has no `metadata` object.
            private static final Metadata EMPTY = new Metadata(null, null, null, null, null);

            /// Human-readable name of the mod.
            private final @Nullable String name;
            /// Human-readable description of the mod.
            private final @Nullable String description;
            /// Contributor names mapped to a role or an array of roles.
            private final @Nullable JsonObject contributors;
            /// Path of the mod icon.
            @JsonAdapter(ModIconDeserializer.class)
            private final @Nullable String icon;
            /// Contact information, such as `homepage`.
            private final @Nullable JsonObject contact;

            /// Creates the metadata from its optional fields.
            public Metadata(@Nullable String name, @Nullable String description, @Nullable JsonObject contributors, @Nullable String icon, @Nullable JsonObject contact) {
                this.name = name;
                this.description = description;
                this.contributors = contributors;
                this.icon = icon;
                this.contact = contact;
            }
        }

        private final String id;
        private final String version;
        /// Optional information about the mod.
        private final @Nullable Metadata metadata;

        public QuiltLoader(String id, String version, @Nullable Metadata metadata) {
            this.id = id;
            this.version = version;
            this.metadata = metadata;
        }
    }

    private final int schema_version;
    private final QuiltLoader quilt_loader;

    public QuiltModMetadata(int schemaVersion, QuiltLoader quiltLoader) {
        this.schema_version = schemaVersion;
        this.quilt_loader = quiltLoader;
    }

    public static LocalModFile fromFile(ModManager modManager, Path modFile, ZipFileTree tree) throws IOException, JsonParseException {
        ZipArchiveEntry path = tree.getEntry("quilt.mod.json");
        if (path == null) {
            throw new IOException("File " + modFile + " is not a Quilt mod.");
        }

        QuiltModMetadata root = JsonUtils.fromNonNullJsonFully(tree.getInputStream(path), QuiltModMetadata.class);
        if (root.schema_version != 1) {
            throw new IOException("File " + modFile + " is not a supported Quilt mod.");
        }

        QuiltLoader.Metadata metadata = Objects.requireNonNullElse(root.quilt_loader.metadata, QuiltLoader.Metadata.EMPTY);

        return new LocalModFile(
                modManager,
                modManager.getLocalMod(root.quilt_loader.id, ModLoaderType.QUILT),
                modFile,
                Objects.requireNonNullElse(metadata.name, root.quilt_loader.id),
                new LocalAddonFile.Description(Objects.requireNonNullElse(metadata.description, "")),
                formatContributors(metadata.contributors),
                root.quilt_loader.version,
                "",
                Optional.ofNullable(metadata.contact).map(contact -> contact.get("homepage")).map(JsonElement::getAsString).orElse(""),
                metadata.icon
        );
    }

    /// Formats contributors as `name (role, role), name (role)`.
    ///
    /// @param contributors contributor names mapped to a role or an array of roles
    /// @return the formatted contributors, or an empty string if there are none
    private static String formatContributors(@Nullable JsonObject contributors) {
        if (contributors == null)
            return "";

        return contributors.entrySet().stream()
                .map(entry -> String.format("%s (%s)", entry.getKey(), formatRoles(entry.getValue())))
                .collect(Collectors.joining(", "));
    }

    /// Formats a single role or an array of roles.
    private static String formatRoles(JsonElement roles) {
        if (!roles.isJsonArray())
            return roles.getAsString();

        return StreamSupport.stream(roles.getAsJsonArray().spliterator(), false)
                .map(JsonElement::getAsString)
                .collect(Collectors.joining(", "));
    }
}
