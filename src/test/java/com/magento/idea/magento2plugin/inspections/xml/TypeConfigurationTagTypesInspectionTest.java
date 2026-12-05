/*
 * Copyright © Magento, Inc. All rights reserved.
 * See COPYING.txt for license details.
 */

package com.magento.idea.magento2plugin.inspections.xml;

import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.impl.PsiManagerEx;
import com.intellij.psi.impl.file.impl.FileManager;
import com.magento.idea.magento2plugin.inspections.validator.PhpClassExistenceValidator;
import com.magento.idea.magento2plugin.magento.files.ModuleDiXml;

public class TypeConfigurationTagTypesInspectionTest extends InspectionXmlFixtureTestCase {

    private static final String CLASS_DOES_NOT_EXIST = "inspection.warning.class.does.not.exist";
    private static final String NOT_EXISTENT_CLASS = "Not\\Existent\\Class";
    private static final String NOT_EXISTENT_VIRTUAL_TYPE = "NotExistentVirtualType";
    // This virtual type is created in the scope of this inspection and
    // it is in the ./src/test/testData/project/magento2/app/code/Foo/Bar/etc/di.xml file.
    private static final String EXISTENT_VIRTUAL_TYPE = "VirtualProductRepository";

    @Override
    public void setUp() throws Exception {
        super.setUp();
        myFixture.enableInspections(InvalidDependencyInjectionTypeInspection.class);
    }

    /**
     * Test type doesn't exists highlighting: <type name="TestingType"/>.
     */
    public void testNameAttributeValueTypeDoesNotExist() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                NOT_EXISTENT_CLASS
        );

        assertHasHighlighting(errorMessage);
    }

    /**
     * Test type exists: <type name="TestingType"/>.
     */
    public void testNameAttributeValueTypeExists() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                "Magento\\Catalog\\Api\\ProductRepositoryInterface"
        );

        assertHasNoHighlighting(errorMessage);
    }

    public void testTypeExistenceDoesNotLoadPhpPsi() {
        final VirtualFile phpFile = myFixture.addFileToProject("IndexedDeclarations.php", """
                <?php
                namespace MagentoRegression;
                class StubLookupProof {}
                interface StubLookupContract {}
                """).getVirtualFile();
        final FileManager fileManager = PsiManagerEx.getInstanceEx(getProject()).getFileManager();
        WriteAction.run(() -> fileManager.setViewProvider(phpFile, null));
        assertNull(fileManager.findCachedViewProvider(phpFile));

        final PhpClassExistenceValidator validator = new PhpClassExistenceValidator(getProject());
        assertTrue(validator.validate("MagentoRegression\\StubLookupProof"));
        assertTrue(validator.classExists(getProject(), "\\magentoregression\\stublookupcontract"));
        assertFalse(validator.validate("DifferentNamespace\\StubLookupProof"));
        assertNull("Existence checks should not load the declaration's PHP PSI",
                fileManager.findCachedViewProvider(phpFile));
    }

    public void testTypeExistenceRecognizesClassAlias() {
        myFixture.addFileToProject("IndexedAlias.php", """
                <?php
                class StubLookupAliasTarget {}
                class_alias(StubLookupAliasTarget::class, 'StubLookupAlias');
                """);

        assertTrue(new PhpClassExistenceValidator(getProject()).validate("StubLookupAlias"));
    }

    /**
     * Test argument factory type exists: <argument xsi:type="object">TestingTypeFactory</argument>.
     */
    public void testArgumentFactoryTypeExists() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                "Magento\\Catalog\\Api\\ProductRepositoryInterfaceFactory"
        );

        assertHasNoHighlighting(errorMessage);
    }

    /**
     * Test proxy type doesn't exist highlighting:
     * <item name="element2" xsi:type="object">TestType\Proxy</item>.
     */
    public void testRecursivelyArgumentProxyTypeDoesNotExist() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                NOT_EXISTENT_CLASS.concat("\\Proxy")
        );

        assertHasHighlighting(errorMessage);
    }

    /**
     * Test proxy type exists.
     * <item name="element2" xsi:type="object">TestType\Proxy</item>
     */
    public void testRecursivelyArgumentProxyTypeExists() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                "Magento\\Catalog\\Api\\ProductRepositoryInterfaceFactory\\Proxy"
        );

        assertHasNoHighlighting(errorMessage);
    }

    /**
     * Test proxy type doesn't exist highlighting:
     * <item name="element2" xsi:type="object">TestType\Proxy</item>.
     */
    public void testRecursivelyArgumentVirtualTypeDoesNotExist() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                NOT_EXISTENT_VIRTUAL_TYPE
        );

        assertHasHighlighting(errorMessage);
    }

    /**
     * Test virtual type exists.
     * <item name="element2" xsi:type="object">TestVirtualType</item>
     */
    public void testRecursivelyArgumentVirtualTypeExists() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                EXISTENT_VIRTUAL_TYPE
        );

        assertHasNoHighlighting(errorMessage);
    }

    public void testArgumentHandwrittenFactoryExists() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                "Foo\\Bar\\Model\\HandwrittenFactory"
        );

        assertHasNoHighlighting(errorMessage);
    }

    public void testArgumentHandwrittenFactoryProxyExists() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                "Foo\\Bar\\Model\\HandwrittenFactory\\Proxy"
        );

        assertHasNoHighlighting(errorMessage);
    }

    public void testArgumentClassInFactoryNamespaceExists() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                "Foo\\Bar\\Model\\Factory\\Worker"
        );

        assertHasNoHighlighting(errorMessage);
    }

    public void testArgumentClassNamedProxyExists() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                "Foo\\Bar\\Model\\Proxy"
        );

        assertHasNoHighlighting(errorMessage);
    }

    public void testArgumentProxyFactoryExists() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                "Foo\\Bar\\Model\\SimpleModelOne\\ProxyFactory"
        );

        assertHasNoHighlighting(errorMessage);
    }

    public void testArgumentProxyFactoryWithoutSourceDoesNotExist() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                "Foo\\Bar\\Model\\Missing\\ProxyFactory"
        );

        assertHasHighlighting(errorMessage);
    }

    public void testArgumentFactoryWithoutSourceDoesNotExist() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                "Foo\\Bar\\Model\\MissingFactory"
        );

        assertHasHighlighting(errorMessage);
    }

    public void testArgumentFactoryInsideClassNameDoesNotExist() {
        configureFixture();

        final String errorMessage =  inspectionBundle.message(
                CLASS_DOES_NOT_EXIST,
                "Foo\\Bar\\Model\\SimpleFactoryModelOne"
        );

        assertHasHighlighting(errorMessage);
    }

    private void configureFixture() {
        myFixture.configureByFile(getFixturePath(ModuleDiXml.FILE_NAME));
    }
}
