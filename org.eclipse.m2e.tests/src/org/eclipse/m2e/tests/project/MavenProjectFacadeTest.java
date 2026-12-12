
package org.eclipse.m2e.tests.project;

import static org.eclipse.m2e.tests.common.MavenProjectHelpers.deserializeFromWorkspaceState;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.getPomFiles;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.importProject;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.monitor;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.waitForJobsToComplete;
import static org.eclipse.m2e.tests.common.WorkspaceHelpers.assertNoErrors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;

import org.junit.jupiter.api.Test;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IPath;

import org.apache.maven.plugin.MojoExecution;

import org.eclipse.m2e.core.MavenPlugin;
import org.eclipse.m2e.core.internal.MavenPluginActivator;
import org.eclipse.m2e.core.internal.embedder.MavenImpl;
import org.eclipse.m2e.core.internal.project.registry.ProjectRegistryManager;
import org.eclipse.m2e.core.project.IMavenProjectFacade;
import org.eclipse.m2e.core.project.configurator.AbstractProjectConfigurator;
import org.eclipse.m2e.core.project.configurator.ILifecycleMapping;
import org.eclipse.m2e.core.project.configurator.MojoExecutionKey;
import org.eclipse.m2e.jdt.internal.JavaProjectConfigurator;
import org.eclipse.m2e.tests.common.MavenProjectTest;
import org.eclipse.m2e.tests.common.RequireMavenExecutionContext;


@RequireMavenExecutionContext
@MavenProjectTest
public class MavenProjectFacadeTest {
  @Test
  public void testGetMojoExecution() throws Exception {
    IProject project = importProject("projects/getmojoexecution/pom.xml");
    assertNoErrors(project);

    IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create(project, monitor);

    MojoExecutionKey compileKey = null;
    for(MojoExecutionKey executionKey : facade.getMojoExecutionMapping().keySet()) {
      if("maven-compiler-plugin".equals(executionKey.artifactId()) && "compile".equals(executionKey.goal())) {
        compileKey = executionKey;
        break;
      }
    }

    assertNotNull(compileKey);
    MojoExecution compileMojo = facade.getMojoExecution(compileKey, monitor);

    assertEquals("1.8", facade.getMojoParameterValue(compileMojo, "source", String.class, monitor));
    assertEquals("1.6", facade.getMojoParameterValue(compileMojo, "target", String.class, monitor));
  }

  @Test
  public void testGetMojoExecutionAfterWorkspaceRestart() throws Exception {
    IProject project = importProject("projects/getmojoexecution/pom.xml");
    assertNoErrors(project);

    IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create(project, monitor);
    deserializeFromWorkspaceState(facade);

    MojoExecutionKey compileKey = null;
    for(MojoExecutionKey executionKey : facade.getMojoExecutionMapping().keySet()) {
      if("maven-compiler-plugin".equals(executionKey.artifactId()) && "compile".equals(executionKey.goal())) {
        compileKey = executionKey;
        break;
      }
    }

    assertNotNull(compileKey);
    MojoExecution compileMojo = facade.getMojoExecution(compileKey, monitor);

    assertEquals("1.8", facade.getMojoParameterValue(compileMojo, "source", String.class, monitor));
    assertEquals("1.6", facade.getMojoParameterValue(compileMojo, "target", String.class, monitor));
  }

  @Test
  public void testGetMojoExecutions() throws Exception {
    IProject project = importProject("projects/getmojoexecution/pom.xml");
    assertNoErrors(project);

    IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create(project, monitor);

    List<MojoExecution> executions = facade.getMojoExecutions("org.apache.maven.plugins", "maven-compiler-plugin",
        monitor, "compile");
    assertEquals(1, executions.size(), executions.toString());

    assertEquals("1.8", facade.getMojoParameterValue(executions.get(0), "source", String.class, monitor));
    assertEquals("1.6", facade.getMojoParameterValue(executions.get(0), "target", String.class, monitor));
  }

  @RequireMavenExecutionContext(require = false)
  @Test
  public void testGetMojoExecutionsWithoutMavenExecutionContext() throws Exception {
    IProject project = importProject("projects/getmojoexecution/pom.xml");
    assertNoErrors(project);

    IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create(project, monitor);

    List<MojoExecution> executions = facade.getMojoExecutions("org.apache.maven.plugins", "maven-compiler-plugin",
        monitor, "compile");
    assertEquals(1, executions.size(), executions.toString());

    // in backward compat mode MavenProject is not disposed
    assertSame(facade.getMavenProject(monitor), facade.getMavenProject(monitor));
  }

  @Test
  public void testGetMojoExecutionsAfterWorkspaceRestart() throws Exception {
    IProject project = importProject("projects/getmojoexecution/pom.xml");
    assertNoErrors(project);

    IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create(project, monitor);
    deserializeFromWorkspaceState(facade);

    List<MojoExecution> executions = facade.getMojoExecutions("org.apache.maven.plugins", "maven-compiler-plugin",
        monitor, "compile");
    assertEquals(1, executions.size(), executions.toString());

    assertEquals("1.8", facade.getMojoParameterValue(executions.get(0), "source", String.class, monitor));
    assertEquals("1.6", facade.getMojoParameterValue(executions.get(0), "target", String.class, monitor));
  }

  @Test
  public void testGetProjectConfigurators() throws Exception {
    IProject project = importProject("projects/getmojoexecution/pom.xml");
    assertNoErrors(project);

    IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create(project, monitor);
    assertNotNull(facade, "Expected not null MavenProjectFacade");
    ILifecycleMapping lifecycleMapping = MavenPlugin.getProjectConfigurationManager().getLifecycleMapping(facade);
    assertNotNull(lifecycleMapping, "Expected not null LifecycleMapping");

    List<AbstractProjectConfigurator> projectConfigurators = lifecycleMapping.getProjectConfigurators(facade, monitor);
    assertNotNull(projectConfigurators, "Expected not null projectConfigurators");
    assertHasJavaConfiguratior(projectConfigurators);
  }

  /**
   * @param projectConfigurators
   */
  private void assertHasJavaConfiguratior(List<AbstractProjectConfigurator> projectConfigurators) {
    for(AbstractProjectConfigurator configurator : projectConfigurators) {
      if(configurator instanceof JavaProjectConfigurator) {
        return;
      }
    }
    fail("Java Project configurator not found!");

  }

  @Test
  public void testGetProjectConfiguratorsAfterWorkspaceRestart() throws Exception {
    IProject project = importProject("projects/getmojoexecution/pom.xml");
    assertNoErrors(project);

    IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create(project, monitor);
    assertNotNull(facade, "Expected not null MavenProjectFacade");
    deserializeFromWorkspaceState(facade);

    ILifecycleMapping lifecycleMapping = MavenPlugin.getProjectConfigurationManager().getLifecycleMapping(facade);
    assertNotNull(lifecycleMapping, "Expected not null LifecycleMapping");

    List<AbstractProjectConfigurator> projectConfigurators = lifecycleMapping.getProjectConfigurators(facade, monitor);
    assertNotNull(projectConfigurators, "Expected not null projectConfigurators");
    assertHasJavaConfiguratior(projectConfigurators);
  }

  @Test
  public void testIsStale() throws Exception {
    IProject project = importProject("projects/testIsStale/pom.xml");
    waitForJobsToComplete();
    assertNoErrors(project);

    testIsStale(project, "pom.xml");
    for(IPath filename : ProjectRegistryManager.METADATA_PATH) {
      MavenImpl.execute(MavenPlugin.getMaven(), true /*offline*/, false /*updateSnapshots*/, (c, m) -> {
        ProjectRegistryManager projectManager = MavenPluginActivator.getDefault().getMavenProjectManagerImpl();
        projectManager.refresh(getPomFiles(project), monitor);
        return null;
      }, monitor);

      testIsStale(project, filename.toString());
    }
  }

  @Test
  public void test436668_EclipseProjectMetadataNotStale() throws Exception {
    IProject project = importProject("projects/testIsStale/pom.xml");
    waitForJobsToComplete();
    assertNoErrors(project);

    testIsNotStale(project, ".classpath");
    testIsNotStale(project, ".project");
  }

  private void testIsStale(IProject project, String filename) throws Exception {
    testStale(project, filename, true);
  }

  private void testIsNotStale(IProject project, String filename) throws Exception {
    testStale(project, filename, false);
  }

  private void testStale(IProject project, String filename, boolean staleIfFileModified) throws Exception {
    IMavenProjectFacade projectFacade = MavenPlugin.getMavenProjectRegistry().create(project, monitor);
    assertFalse(projectFacade.isStale(), "Expected not stale MavenProjectFacade before changing the " + filename + " file");

    project.getFile(filename).touch(monitor);
    if(staleIfFileModified) {
      assertTrue(projectFacade.isStale(), "Expected stale MavenProjectFacade after changing the " + filename + " file");
    } else {
      assertFalse(projectFacade.isStale(), "Expected not stale MavenProjectFacade after changing the " + filename + " file");
    }
  }
}
