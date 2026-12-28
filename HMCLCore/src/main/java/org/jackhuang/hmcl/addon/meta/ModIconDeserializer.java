// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.addon.meta;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import org.jackhuang.hmcl.util.Lang;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Type;
import java.util.Map;

/// Reads the `icon` field of Fabric and Quilt mods.
///
/// The field is either the path of a single icon or an object that maps icon widths to paths.
@NotNullByDefault
final class ModIconDeserializer implements JsonDeserializer<String> {

    /// Returns the path of the icon, or of the largest one if there are several.
    ///
    /// @return the path, or `null` if the object contains no valid width
    @Override
    public @Nullable String deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        if (!json.isJsonObject())
            return json.getAsString();

        @Nullable String path = null;
        int maxWidth = 0;
        for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) {
            @Nullable Integer width = Lang.toIntOrNull(entry.getKey());
            if (width != null && width > maxWidth) {
                maxWidth = width;
                path = entry.getValue().getAsString();
            }
        }
        return path;
    }
}
