
package org.eclipse.m2e.tests.lifecycle;

import static org.eclipse.m2e.tests.common.LifecycleMappingHelpers.calculateLifecycleMapping;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.createExisting;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.monitor;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.CoreException;

import org.eclipse.m2e.core.internal.lifecyclemapping.LifecycleMappingFactory;
import org.eclipse.m2e.core.internal.lifecyclemapping.LifecycleMappingResult;
import org.eclipse.m2e.core.internal.project.LifecycleMappingConfiguration;
import org.eclipse.m2e.core.internal.project.registry.MavenProjectFacade;
import org.eclipse.m2e.tests.common.LifecycleMappingHelpers;
import org.eclipse.m2e.tests.common.MavenProjectTest;
import org.eclipse.m2e.tests.common.RequireMavenExecutionContext;


@MavenProjectTest
@RequireMavenExecutionContext
public class LifecycleComparisonTest {
  @Test
  public void testSameProject() throws Exception {
    IProject project = createExisting("LifecycleComparisonTest", "projects/lifecyclemapping/lifecyclecomparison");
    LifecycleMappingConfiguration facadeA = LifecycleMappingConfiguration.newLifecycleMappingConfiguration(
        newMavenProjectFacade(project, "pom.xml"), monitor);
    MavenProjectFacade facadeB = newMavenProjectFacade(project, "pom.xml");

    assertFalse(LifecycleMappingFactory.isLifecycleMappingChanged(facadeB, facadeA, monitor));
  }

  @Test
  public void testPluginVersionChange() throws Exception {
    IProject project = createExisting("LifecycleComparisonTest", "projects/lifecyclemapping/lifecyclecomparison");
    LifecycleMappingConfiguration facadeA = LifecycleMappingConfiguration.newLifecycleMappingConfiguration(
        newMavenProjectFacade(project, "pom.xml"), monitor);
    MavenProjectFacade facadeB = newMavenProjectFacade(project, "pom-plugin-version-change.xml");

    assertTrue(LifecycleMappingFactory.isLifecycleMappingChanged(facadeB, facadeA, monitor));
  }

  @Test
  public void testPluginConfigurationChange() throws Exception {
    IProject project = createExisting("LifecycleComparisonTest", "projects/lifecyclemapping/lifecyclecomparison");
    LifecycleMappingConfiguration facadeA = LifecycleMappingConfiguration.newLifecycleMappingConfiguration(
        newMavenProjectFacade(project, "pom.xml"), monitor);
    MavenProjectFacade facadeB = newMavenProjectFacade(project, "pom-plugin-configuration-change.xml");

    assertTrue(LifecycleMappingFactory.isLifecycleMappingChanged(facadeB, facadeA, monitor));
  }

  private static MavenProjectFacade newMavenProjectFacade(IProject project, String path) throws CoreException {
    MavenProjectFacade facade = LifecycleMappingHelpers.newMavenProjectFacade(project.getFile(path));
    LifecycleMappingResult mappingResult = calculateLifecycleMapping(facade);
    assertFalse(mappingResult.hasProblems(), mappingResult.getProblems().toString());
    facade.setLifecycleMappingId(mappingResult.getLifecycleMappingId());
    facade.setMojoExecutionMapping(mappingResult.getMojoExecutionMapping());
    return facade;
  }
}
