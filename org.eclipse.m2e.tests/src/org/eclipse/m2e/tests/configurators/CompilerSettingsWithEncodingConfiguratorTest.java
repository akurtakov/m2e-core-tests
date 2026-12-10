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

import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IPath;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.JavaCore;

import org.eclipse.m2e.core.MavenPlugin;
import org.eclipse.m2e.tests.common.MavenProjectTest;
import org.eclipse.m2e.tests.common.WorkspaceHelpers;


@MavenProjectTest
public class CompilerSettingsWithEncodingConfiguratorTest {
  @Test
  public void test001_shouldSetEncodingForBasicProject() throws Exception {
    IProject project = importProject("projects/compilerSettingsWithEncoding/p001/pom.xml");
    IJavaProject javaProject = JavaCore.create(project);
    WorkspaceHelpers.assertNoErrors(project);

    String encoding = javaProject.getProject().getFolder(IPath.fromOSString("src/main/java")).getDefaultCharset();
    assertEquals("ISO-8859-1", encoding, "Encoding should match");

    copyContent(project, new File("projects/compilerSettingsWithEncoding/p001/pom-UTF-16.xml"), "pom.xml");

    MavenPlugin.getProjectConfigurationManager().updateProjectConfiguration(project, monitor);

    String encodingChanged = javaProject.getProject().getFolder(IPath.fromOSString("src/main/java"))
        .getDefaultCharset();
    assertEquals("UTF-16", encodingChanged, "Encoding (changed) should match");
  }

  @Test
  public void test002_shouldResetToContainerDefinedEncoding() throws Exception {
    IProject project = importProject("projects/compilerSettingsWithEncoding/p002/pom.xml");
    IJavaProject javaProject = JavaCore.create(project);
    WorkspaceHelpers.assertNoErrors(project);

    String containerMainJavaEncoding = javaProject.getProject().getFolder(IPath.fromOSString("src/main/java"))
        .getDefaultCharset();
    String containerTestJavaEncoding = javaProject.getProject().getFolder(IPath.fromOSString("src/test/java"))
        .getDefaultCharset();

    copyContent(project, new File("projects/compilerSettingsWithEncoding/p002/pom2.xml"), "pom.xml");
    MavenPlugin.getProjectConfigurationManager().updateProjectConfiguration(project, monitor);

    String mainJavaEncodingChanged = javaProject.getProject().getFolder(IPath.fromOSString("src/main/java"))
        .getDefaultCharset();
    assertEquals("ISO-8859-1", mainJavaEncodingChanged, "Encoding configured for plugin not set on folder");
    String testJavaEncodingChanged = javaProject.getProject().getFolder(IPath.fromOSString("src/test/java"))
        .getDefaultCharset();
    assertEquals("UTF-16", testJavaEncodingChanged, "Encoding configured for plugin not set on folder");

    copyContent(project, new File("projects/compilerSettingsWithEncoding/p002/pom.xml"), "pom.xml");
    MavenPlugin.getProjectConfigurationManager().updateProjectConfiguration(project, monitor);

    String mainJavaEncodingReverted = javaProject.getProject().getFolder(IPath.fromOSString("src/main/java"))
        .getDefaultCharset();
    assertEquals(containerMainJavaEncoding,
        mainJavaEncodingReverted, "Folder encoding not reverted to container defined");
    String testJavaEncodingReverted = javaProject.getProject().getFolder(IPath.fromOSString("src/test/java"))
        .getDefaultCharset();
    assertEquals(containerTestJavaEncoding,
        testJavaEncodingReverted, "Folder encoding not reverted to container defined");
  }

  protected IFolder getFolder(IProject project, String absolutePath) {
    return project.getFolder(getProjectRelativePath(project, absolutePath));
  }

  protected IPath getProjectRelativePath(IProject project, String absolutePath) {
    File basedir = project.getLocation().toFile();
    String relative;
    if(absolutePath.equals(basedir.getAbsolutePath())) {
      relative = "."; //$NON-NLS-1$
    } else if(absolutePath.startsWith(basedir.getAbsolutePath())) {
      relative = absolutePath.substring(basedir.getAbsolutePath().length() + 1);
    } else {
      relative = absolutePath;
    }
    return IPath.fromOSString(relative.replace('\\', '/')); //$NON-NLS-1$ //$NON-NLS-2$
  }

}
