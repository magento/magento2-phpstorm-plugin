/*
 * Copyright © Magento, Inc. All rights reserved.
 * See COPYING.txt for license details.
 */

package com.magento.idea.magento2plugin.inspections.validator;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.stubs.StubIndex;
import com.intellij.psi.stubs.StubIndexKey;
import com.intellij.util.indexing.FileBasedIndex;
import com.intellij.util.indexing.ID;
import com.jetbrains.php.PhpIndex;
import com.jetbrains.php.lang.PhpLangUtil;
import com.jetbrains.php.lang.classAlias.PhpClassAliasIndex;
import com.jetbrains.php.lang.psi.stubs.indexes.PhpClassFqnIndex;
import com.jetbrains.php.lang.psi.stubs.indexes.PhpClassIndex;
import com.jetbrains.php.lang.psi.stubs.indexes.PhpInterfaceFqnIndex;
import com.jetbrains.php.lang.psi.stubs.indexes.PhpInterfaceIndex;
import java.util.Iterator;
import org.jetbrains.annotations.NotNull;

public class PhpClassExistenceValidator implements InspectionValidator, ClassExistenceValidator {

    private final Project project;

    public PhpClassExistenceValidator() {
        project = null;
    }

    public PhpClassExistenceValidator(final @NotNull Project project) {
        this.project = project;
    }

    @Override
    public boolean validate(final String value) {
        return value != null && project != null && classExists(project, value);
    }

    @Override
    public boolean classExists(final @NotNull Project project, final @NotNull String fqn) {
        final String qualifiedName = PhpLangUtil.toFQN(fqn);
        final GlobalSearchScope scope = PhpIndex.getInstance(project).getSearchScope();
        return hasDeclaration(project, scope, qualifiedName)
                || PhpClassAliasIndex.getInstance(project).getClassFqnsByAlias(qualifiedName).stream()
                .anyMatch(target -> hasDeclaration(project, scope, target));
    }

    private static boolean hasDeclaration(
            final @NotNull Project project,
            final @NotNull GlobalSearchScope scope,
            final @NotNull String fqn
    ) {
        return hasDeclaration(project, scope, fqn, PhpClassFqnIndex.KEY, PhpClassIndex.KEY)
                || hasDeclaration(project, scope, fqn, PhpInterfaceFqnIndex.KEY, PhpInterfaceIndex.KEY);
    }

    private static boolean hasDeclaration(
            final @NotNull Project project,
            final @NotNull GlobalSearchScope scope,
            final @NotNull String fqn,
            final @NotNull ID<String, Void> qualifiedNames,
            final @NotNull StubIndexKey<String, ?> shortNames
    ) {
        final FileBasedIndex fileIndex = FileBasedIndex.getInstance();
        if (!fileIndex.getContainingFiles(qualifiedNames, fqn, scope).isEmpty()) {
            return true;
        }

        // The FQN index preserves case. Use the short-name index only to narrow the files
        // for a case-insensitive lookup, without reading PHP PSI from the stub tree.
        final String shortName = StringUtil.toLowerCase(PhpLangUtil.toShortName(fqn));
        final Iterator<VirtualFile> files = StubIndex.getInstance()
                .getContainingFilesIterator(shortNames, shortName, project, scope);
        while (files.hasNext()) {
            if (fileIndex.getFileData(qualifiedNames, files.next(), project)
                    .keySet().stream().anyMatch(name -> PhpLangUtil.equalsClassNames(fqn, name))) {
                return true;
            }
        }
        return false;
    }
}
