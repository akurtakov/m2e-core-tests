/*******************************************************************************
 * Copyright (c) 2012, 2026 Red Hat, Inc.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *      Red Hat, Inc. - initial API and implementation
 *******************************************************************************/

package org.eclipse.m2e.tests.ui;

import static org.eclipse.m2e.tests.common.MavenProjectHelpers.importProjects;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;

import org.eclipse.m2e.core.project.ResolverConfiguration;
import org.eclipse.m2e.core.ui.internal.actions.MavenPropertyTester;
import org.eclipse.m2e.tests.common.MavenProjectTest;
import org.eclipse.m2e.tests.common.RequireMavenExecutionContext;


@RequireMavenExecutionContext
@MavenProjectTest
public class MavenPropertyTesterTest {

  private static final String IS_BUILD_DIRECTORY = "isBuildDirectory"; //$NON-NLS-1$

  @RequireMavenExecutionContext
  @Test
  public void testIsBuildDirectory() throws Exception {
    IProject[] projects = importProjects("projects/385422_filterMavenBuildDir/", new String[] {"simple/pom.xml",
        "nonDefaultBuildDir/pom.xml"}, new ResolverConfiguration());

    IProject p1 = projects[0];
    IProject p2 = projects[1];
    IFolder targetDir;
    IFolder buildDir;

    MavenPropertyTester propertyTester = new MavenPropertyTester();

    //check default build directory :
    targetDir = p1.getFolder("target");
    buildDir = p1.getFolder("build");

    assertTrue(propertyTester.test(targetDir, IS_BUILD_DIRECTORY, null, null), targetDir + " should be identified as build dir");
    assertFalse(propertyTester.test(buildDir, IS_BUILD_DIRECTORY, null, null), buildDir + " should not be identified as build dir");

    //Check for custom build directory
    targetDir = p2.getFolder("target");
    buildDir = p2.getFolder("build");

    assertTrue(propertyTester.test(buildDir, IS_BUILD_DIRECTORY, null, null), buildDir + " should be identified as build dir");
    assertFalse(propertyTester.test(targetDir, IS_BUILD_DIRECTORY, null, null), targetDir + " should not be identified as build dir");

  }

}
