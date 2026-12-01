/*
 * Copyright © Magento, Inc. All rights reserved.
 * See COPYING.txt for license details.
 */

package com.magento.idea.magento2plugin.util.magento;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileManager;
import com.intellij.openapi.vfs.VirtualFileSystem;
import com.intellij.openapi.vfs.VirtualFileVisitor;
import com.intellij.util.indexing.FileContent;
import com.magento.idea.magento2plugin.magento.packages.Package;
import com.magento.idea.magento2plugin.project.Settings;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class MagentoVfsUtil {
    public static final List<String> MAGENTO_SCAN_ROOTS = List.of(
            Package.packagesRoot,
            Package.packagesDesignRoot,
            Package.vendor,
            Package.libWebRoot
    );

    private MagentoVfsUtil() {
    }

    /**
     * Reads text from an indexed {@link FileContent}, falling back to byte decoding when the host maps
     * {@code .js} or {@code .php} to {@code UnknownFileType} ({@code isBinary() == true}), such as in HCE.
     */
    public static @NotNull CharSequence getContentAsText(final @NotNull FileContent content) {
        if (!content.getFileType().isBinary()) {
            try {
                return content.getContentAsText();
            } catch (final UnsupportedOperationException ignored) {
                // Substituted binary file types still throw from FileContentImpl.getContentAsText().
            }
        }
        return normalizeLineSeparators(decodeBytes(content.getContent(), content.getFile().getCharset()));
    }

    private static @NotNull String decodeBytes(final byte @NotNull [] bytes, final @Nullable Charset fallbackCharset) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xEF
                && (bytes[1] & 0xFF) == 0xBB
                && (bytes[2] & 0xFF) == 0xBF) {
            return new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
        }
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFE && (bytes[1] & 0xFF) == 0xFF) {
            return new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16BE);
        }
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xFE) {
            return new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16LE);
        }
        return new String(bytes, fallbackCharset != null ? fallbackCharset : StandardCharsets.UTF_8);
    }

    private static @NotNull String normalizeLineSeparators(final @NotNull String text) {
        final int firstCr = text.indexOf('\r');
        if (firstCr < 0) {
            return text;
        }
        final int length = text.length();
        final StringBuilder normalized = new StringBuilder(length);
        normalized.append(text, 0, firstCr);
        for (int i = firstCr; i < length; i++) {
            final char ch = text.charAt(i);
            if (ch == '\r') {
                if (i + 1 < length && text.charAt(i + 1) == '\n') {
                    i++;
                }
                normalized.append('\n');
            } else {
                normalized.append(ch);
            }
        }
        return normalized.toString();
    }

    public static @NotNull Collection<VirtualFile> findMagentoFiles(
            final @NotNull Project project,
            final @NotNull Predicate<VirtualFile> predicate
    ) {
        final Set<VirtualFile> result = new LinkedHashSet<>();

        for (final VirtualFile root : getMagentoScanRoots(project)) {
            VfsUtilCore.visitChildrenRecursively(root, new VirtualFileVisitor<>() {
                @Override
                public boolean visitFile(final @NotNull VirtualFile file) {
                    if (!file.isDirectory() && predicate.test(file)) {
                        result.add(file);
                    }

                    return true;
                }
            });
        }

        return result;
    }

    public static @Nullable VirtualFile findByPath(final @NotNull String path) {
        final VirtualFile file = VirtualFileManager.getInstance().findFileByUrl("file://" + path);

        if (file != null) {
            return file;
        }
        // HCE supplies a snapshot VFS for the file protocol, rather than LocalFileSystem.
        final VirtualFileSystem fileSystem = VirtualFileManager.getInstance().getFileSystem("file");
        return fileSystem == null ? null : fileSystem.findFileByPath(path);
    }

    public static @NotNull Collection<VirtualFile> getMagentoScanRoots(final @NotNull Project project) {
        final String magentoPath = Settings.getMagentoPath(project);
        final Collection<VirtualFile> roots = new ArrayList<>();

        if (magentoPath == null) {
            return roots;
        }

        for (final String relativeRoot : MAGENTO_SCAN_ROOTS) {
            final VirtualFile root = findByPath(magentoPath + "/" + relativeRoot);

            if (root != null && root.isDirectory()) {
                roots.add(root);
            }
        }

        return roots;
    }
}
