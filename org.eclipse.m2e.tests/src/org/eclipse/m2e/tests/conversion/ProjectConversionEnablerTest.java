/*******************************************************************************
 * Copyright (c) 2013, 2026 IBM Corporation and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     IBM Corporation - initial API and implementation
 *******************************************************************************/

package org.eclipse.m2e.tests.conversion;

import static org.eclipse.m2e.tests.common.MavenProjectHelpers.createExisting;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.deleteProject;
import static org.eclipse.m2e.tests.common.WorkspaceHelpers.assertNoErrors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;

import org.eclipse.m2e.core.MavenPlugin;
import org.eclipse.m2e.core.project.conversion.IProjectConversionEnabler;
import org.eclipse.m2e.core.project.conversion.IProjectConversionManager;


/**
 * ProjectConversionEnablerTest
 * 
 * @author Roberto Sanchez
 */
public class ProjectConversionEnablerTest extends AbstractProjectConversionTestCase {
  @Test
  public void testProjectCanBeConverted() throws Exception {
    // Looks for a project conversion enabler for project called foo. There are three project conversion enablers
    // configured for this project, each with different weight. We have to retrieve the enabler with the highest weight.
    // The enablers for this project will all say that it is OK to convert the project.

    final String projectName = "foo";

    deleteProject(projectName);
    //Import existing regular Eclipse project
    IProject project = createExisting(projectName, "projects/conversion/" + projectName);
    assertTrue(project.exists(), projectName + " was not created!");
    assertNoErrors(project);

    IProjectConversionManager pcm = MavenPlugin.getProjectConversionManager();
    IProjectConversionEnabler en = pcm.getConversionEnablerForProject(project);
    String className = en.getClass().getSimpleName();
    assertEquals("FooEnabler70", className, "The class found is incorrect:" + className);
    assertNotNull(en.canBeConverted(project));
    assertTrue(en.canBeConverted(project).isOK());
    List<String> packagings = en.getPackagingTypes(project);
    assertEquals(FooEnablerBase.PACKAGING, packagings);
  }

  @Test
  public void testProjectCannotBeConverted() throws Exception {
    // Looks for a project conversion enabler for project called maven-layout. There are three project conversion enablers
    // configured for this project, each with different weight. We have to retrieve the enabler with the highest weight.
    // The enablers for this project will all say that it is NOT OK to convert the project.

    final String projectName = "maven-layout";

    deleteProject(projectName);
    //Import existing regular Eclipse project
    IProject project = createExisting(projectName, "projects/conversion/" + projectName);
    assertTrue(project.exists(), projectName + " was not created!");
    assertNoErrors(project);

    IProjectConversionManager pcm = MavenPlugin.getProjectConversionManager();
    IProjectConversionEnabler en = pcm.getConversionEnablerForProject(project);
    String className = en.getClass().getSimpleName();
    assertEquals("MavenLayoutEnabler60", className, "The class found is incorrect:" + className);
    assertNotNull(en.canBeConverted(project));
    assertEquals(IStatus.ERROR, en.canBeConverted(project).getSeverity());
    assertEquals(MavenLayoutEnablerBase.ERR_MSG, en.canBeConverted(project).getMessage());
    List<String> packagings = en.getPackagingTypes(project);
    assertEquals(FooEnablerBase.PACKAGING, packagings);
  }

  @Test
  public void testEnablerNotFound() throws Exception {
    // Looks for a project conversion enabler for project called custom-layout. Since no enabler has been
    // configured for this project, the no enabler should be found.

    final String projectName = "custom-layout";

    deleteProject(projectName);
    //Import existing regular Eclipse project
    IProject project = createExisting(projectName, "projects/conversion/" + projectName);
    assertTrue(project.exists(), projectName + " was not created!");
    assertNoErrors(project);

    IProjectConversionManager pcm = MavenPlugin.getProjectConversionManager();
    IProjectConversionEnabler en = pcm.getConversionEnablerForProject(project);
    assertNull(en, "An enabler should have not be found");
  }

  // The following are the enablers used by the tests in this class.

  public static abstract class FooEnablerBase implements IProjectConversionEnabler {

    public static final List<String> PACKAGING = List.of("jar", "war", "rar");

    @Override
    public boolean accept(IProject project) {
      return (project != null && project.getName().equals("foo"));
    }

    @Override
    public IStatus canBeConverted(IProject project) {
      return Status.OK_STATUS;
    }

    @Override
    public List<String> getPackagingTypes(IProject project) {
      return PACKAGING;
    }
  }

  public static class FooEnabler30 extends FooEnablerBase {
  }

  public static class FooEnablerDefault extends FooEnablerBase {
  }

  public static class FooEnabler70 extends FooEnablerBase {
  }

  public static abstract class MavenLayoutEnablerBase extends FooEnablerBase {

    public static final String ERR_MSG = "This project cannot be converted to Maven.";

    @Override
    public boolean accept(IProject project) {
      return (project != null && project.getName().equals("maven-layout"));
    }

    @Override
    public IStatus canBeConverted(IProject project) {
      return Status.error(ERR_MSG);

    }
  }

  public static class MavenLayoutEnabler40 extends MavenLayoutEnablerBase {
  }

  public static class MavenLayoutEnablerDefault extends MavenLayoutEnablerBase {
  }

  public static class MavenLayoutEnabler60 extends MavenLayoutEnablerBase {
  }

}
