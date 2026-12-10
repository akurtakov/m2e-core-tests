/*******************************************************************************
 * Copyright (c) 2011, 2026 Sonatype, Inc.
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

package org.eclipse.m2e.tests.discovery;

import static org.eclipse.m2e.tests.common.FileHelpers.copyDir;
import static org.eclipse.m2e.tests.common.LifecycleMappingHelpers.importMavenProject;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.monitor;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.waitForJobsToComplete;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.ui.internal.Workbench;

import org.eclipse.m2e.internal.discovery.DiscoveryActivator;
import org.eclipse.m2e.internal.discovery.startup.UpdateConfigurationStartup;
import org.eclipse.m2e.tests.common.MavenProjectTest;
import org.eclipse.m2e.tests.common.RequireMavenExecutionContext;


@MavenProjectTest
@RequireMavenExecutionContext
public class ConfigurationUpdateStartupTest {

  private static final String BASE_DIR = "projects/updateConfigurationStartupTest/";

  @BeforeEach
  public void setUp() throws Exception {
    UpdateConfigurationStartup.enableStartup();
    UpdateConfigurationStartup.clearSavedProjects();
  }

  @AfterEach
  public void tearDown() throws Exception {
    UpdateConfigurationStartup.clearSavedProjects();
    UpdateConfigurationStartup.enableStartup();
  }

  @Test
  public void testEmptyWorkspace() {
    assertEquals(0, UpdateConfigurationStartup.getSavedProjects().size(), "Expected no projects");
    UpdateConfigurationStartup.saveMarkedProjects();
    assertEquals(0, UpdateConfigurationStartup.getSavedProjects().size(), "Expected no projects");
  }

  @Test
  public void testNoMavenProjects() throws Exception {
    // Java errors (not selected)
    importProject("javaError", BASE_DIR);
    // Java no error
    importProject("javaNoError", BASE_DIR);
    waitForJobsToComplete();

    assertEquals(0, UpdateConfigurationStartup.getSavedProjects().size(), "Expected no projects");
    UpdateConfigurationStartup.saveMarkedProjects();
    assertEquals(0, UpdateConfigurationStartup.getSavedProjects().size(), "Expected no projects");
  }

  @Test
  public void testMavenProjectsNoErrors() throws Exception {
    // Simple maven
    importMavenProject(BASE_DIR, "simple-pom/pom.xml");
    // Java errors (not selected)
    importProject("javaError", BASE_DIR);
    // Java no error
    importProject("javaNoError", BASE_DIR);
    waitForJobsToComplete();

    assertEquals(0, UpdateConfigurationStartup.getSavedProjects().size(), "Expected no projects");
    UpdateConfigurationStartup.saveMarkedProjects();
    assertEquals(0, UpdateConfigurationStartup.getSavedProjects().size(), "Expected no projects");
  }

  @Test
  public void testMavenProjectsErrors() throws Exception {
    assertEquals(0, UpdateConfigurationStartup.getSavedProjects().size(), "Expected no projects");

    // Simple maven
    importMavenProject(BASE_DIR, "simple-pom/pom.xml");
    // Configuration Errors
    importMavenProject(BASE_DIR, "notCoveredMojoExecutions/pom.xml");
    // Other Maven errors (not selected)
    importMavenProject(BASE_DIR, "buildError/pom.xml");

    // Java errors (not selected)
    importProject("javaError", BASE_DIR);
    // Java (not selected)
    importProject("javaNoError", BASE_DIR);
    waitForJobsToComplete();

    UpdateConfigurationStartup.saveMarkedProjects();
    assertEquals(1, UpdateConfigurationStartup.getSavedProjects().size(), "Expected no projects");
  }

  @Test
  public void testConfigureSpecifiedProjects() throws Exception {
    assertEquals(0, UpdateConfigurationStartup.getSavedProjects().size(), "Expected no projects");

    String[] projects = new String[] {"projectA", "projectB", "projectC"};
    UpdateConfigurationStartup.enableStartup(Arrays.asList(projects));

    List<IProject> persisted = UpdateConfigurationStartup.getSavedProjects();
    assertEquals(projects.length, persisted.size(), "Expected no projects");

    for(String projectName : projects) {
      assertTrue(hasProject(persisted, projectName), "Missing Project:" + projectName);
    }
  }

  @Test
  public void testToggleEarlyStartup() {
    assertFalse(pluginDisabled(), "Plugin Disabled");
    UpdateConfigurationStartup.disableStartup();
    assertTrue(pluginDisabled(), "Plugin Enabled");
    UpdateConfigurationStartup.enableStartup();
    assertFalse(pluginDisabled(), "Plugin Disabled");
  }

  private static boolean hasProject(List<IProject> projects, String name) {
    return projects.stream().anyMatch(p -> name.equals(p.getName()));
  }

  private static void importProject(String name, String base) throws Exception {
    IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
    // copy
    File src = new File(base);
    File dst = new File(root.getLocation().toFile(), name);
    copyDir(src, dst);

    IProject project = root.getProject(name);
    project.create(monitor);

    if(!project.isOpen()) {
      project.open(monitor);
    }
  }

  private static boolean pluginDisabled() {
    for(String disabled : Workbench.getInstance().getDisabledEarlyActivatedPlugins()) {
      if(DiscoveryActivator.PLUGIN_ID.equals(disabled)) {
        return true;
      }
    }
    return false;
  }
}
