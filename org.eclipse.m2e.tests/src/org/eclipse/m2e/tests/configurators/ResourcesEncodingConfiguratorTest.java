/*******************************************************************************
 * Copyright (c) 2008-2026 Sonatype, Inc.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *      Sonatype, Inc. - initial API and implementation
 *******************************************************************************/

package org.eclipse.m2e.tests.configurators;

import static org.eclipse.m2e.tests.common.MavenProjectHelpers.copyContent;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.importProject;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.monitor;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;

import org.junit.jupiter.api.Test;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IPath;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.JavaCore;

import org.eclipse.m2e.core.MavenPlugin;
import org.eclipse.m2e.tests.common.MavenProjectTest;
import org.eclipse.m2e.tests.common.WorkspaceHelpers;


/**
 * Tests of settings file encoding for Maven project resource folders based on encoding configuration of
 * maven-resources-plugin.
 */
@MavenProjectTest
public class ResourcesEncodingConfiguratorTest {
  @Test
  public void test001_shouldConfigureEncodingForBasicProject() throws Exception {
    IProject project = importProject("projects/resourcesEncoding/p001/pom.xml");
    IJavaProject javaProject = JavaCore.create(project);
    WorkspaceHelpers.assertNoErrors(project);

    String mainResourceEncoding = javaProject.getProject().getFolder(IPath.fromOSString("src/main/resources"))
        .getDefaultCharset();
    assertEquals("ISO-8859-1", mainResourceEncoding, "Encoding configured for plugin not set on folder");
    String testResourceEncoding = javaProject.getProject().getFolder(IPath.fromOSString("src/test/resources"))
        .getDefaultCharset();
    assertEquals("ISO-8859-1", testResourceEncoding, "Encoding configured for plugin not set on folder");

    copyContent(project, new File("projects/resourcesEncoding/p001/pom2.xml"), "pom.xml");

    MavenPlugin.getProjectConfigurationManager().updateProjectConfiguration(project, monitor);

    String mainResourceEncodingChanged = javaProject.getProject().getFolder(IPath.fromOSString("src/main/resources"))
        .getDefaultCharset();
    assertEquals("UTF-16", mainResourceEncodingChanged, "Encoding configured for plugin not set on folder");
    String testResourceEncodingChanged = javaProject.getProject().getFolder(IPath.fromOSString("src/test/resources"))
        .getDefaultCharset();
    assertEquals("UTF-16", testResourceEncodingChanged, "Encoding configured for plugin not set on folder");
  }

  @Test
  public void test002_shouldConfigureEncodingForProjectWithSeveralResourceFolders() throws Exception {
    IProject project = importProject("projects/resourcesEncoding/p002/pom.xml");
    IJavaProject javaProject = JavaCore.create(project);
    WorkspaceHelpers.assertNoErrors(project);

    String mainResource1Encoding = javaProject.getProject().getFolder(IPath.fromOSString("src/main/resources"))
        .getDefaultCharset();
    assertEquals("ISO-8859-1", mainResource1Encoding, "Encoding configured for plugin not set on folder");
    String mainResource2Encoding = javaProject.getProject().getFolder(IPath.fromOSString("extra-resources")).getDefaultCharset();
    assertEquals("ISO-8859-1", mainResource2Encoding, "Encoding configured for plugin not set on folder");
    String testResource1Encoding = javaProject.getProject().getFolder(IPath.fromOSString("src/test/resources"))
        .getDefaultCharset();
    assertEquals("ISO-8859-1", testResource1Encoding, "Encoding configured for plugin not set on folder");
    String testResource2Encoding = javaProject.getProject().getFolder(IPath.fromOSString("extra-test-resources"))
        .getDefaultCharset();
    assertEquals("ISO-8859-1", testResource2Encoding, "Encoding configured for plugin not set on folder");

    copyContent(project, new File("projects/resourcesEncoding/p002/pom2.xml"), "pom.xml");

    MavenPlugin.getProjectConfigurationManager().updateProjectConfiguration(project, monitor);

    String mainResource1EncodingChanged = javaProject.getProject().getFolder(IPath.fromOSString("src/main/resources"))
        .getDefaultCharset();
    assertEquals("UTF-16", mainResource1EncodingChanged, "Encoding configured for plugin not set on folder");
    String mainResource2EncodingChanged = javaProject.getProject().getFolder(IPath.fromOSString("extra-resources"))
        .getDefaultCharset();
    assertEquals("UTF-16", mainResource2EncodingChanged, "Encoding configured for plugin not set on folder");
    String testResource1EncodingChanged = javaProject.getProject().getFolder(IPath.fromOSString("src/test/resources"))
        .getDefaultCharset();
    assertEquals("UTF-16", testResource1EncodingChanged, "Encoding configured for plugin not set on folder");
    String testResource2EncodingChanged = javaProject.getProject().getFolder(IPath.fromOSString("extra-test-resources"))
        .getDefaultCharset();
    assertEquals("UTF-16", testResource2EncodingChanged, "Encoding configured for plugin not set on folder");
  }

  @Test
  public void test003_shouldResetToContainerDefinedEncoding() throws Exception {
    IProject project = importProject("projects/resourcesEncoding/p003/pom.xml");
    IJavaProject javaProject = JavaCore.create(project);
    WorkspaceHelpers.assertNoErrors(project);

    String containerMainResourceEncoding = javaProject.getProject().getFolder(IPath.fromOSString("src/main/resources"))
        .getDefaultCharset();
    String containerTestResourceEncoding = javaProject.getProject().getFolder(IPath.fromOSString("src/test/resources"))
        .getDefaultCharset();

    copyContent(project, new File("projects/resourcesEncoding/p003/pom2.xml"), "pom.xml");

    MavenPlugin.getProjectConfigurationManager().updateProjectConfiguration(project, monitor);

    String mainResourceEncodingChanged = javaProject.getProject().getFolder(IPath.fromOSString("src/main/resources"))
        .getDefaultCharset();
    assertEquals("ISO-8859-1", mainResourceEncodingChanged, "Encoding configured for plugin not set on folder");
    String testResourceEncodingChanged = javaProject.getProject().getFolder(IPath.fromOSString("src/test/resources"))
        .getDefaultCharset();
    assertEquals("UTF-16", testResourceEncodingChanged, "Encoding configured for plugin not set on folder");

    copyContent(project, new File("projects/resourcesEncoding/p003/pom.xml"), "pom.xml");

    MavenPlugin.getProjectConfigurationManager().updateProjectConfiguration(project, monitor);

    String mainResourceEncodingReverted = javaProject.getProject().getFolder(IPath.fromOSString("src/main/resources"))
        .getDefaultCharset();
    assertEquals(containerMainResourceEncoding,
        mainResourceEncodingReverted, "Folder encoding not reverted to container defined");
    String testResourceEncodingReverted = javaProject.getProject().getFolder(IPath.fromOSString("src/test/resources"))
        .getDefaultCharset();
    assertEquals(containerTestResourceEncoding,
        testResourceEncodingReverted, "Folder encoding not reverted to container defined");
  }
}
