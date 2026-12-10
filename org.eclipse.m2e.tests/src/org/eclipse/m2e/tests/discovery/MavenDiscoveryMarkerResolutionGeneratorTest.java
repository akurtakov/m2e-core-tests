
package org.eclipse.m2e.tests.discovery;

import static org.eclipse.m2e.tests.common.LifecycleMappingHelpers.getNotCoveredMojoExecutions;
import static org.eclipse.m2e.tests.common.LifecycleMappingHelpers.importMavenProject;
import static org.eclipse.m2e.tests.common.LifecycleMappingHelpers.loadLifecycleMappingMetadataSource;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.importProjects;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.monitor;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.waitForJobsToComplete;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.ui.IMarkerResolution;
import org.eclipse.ui.IMarkerResolutionGenerator2;
import org.eclipse.ui.views.markers.WorkbenchMarkerResolution;

import org.eclipse.m2e.core.MavenPlugin;
import org.eclipse.m2e.core.internal.IMavenConstants;
import org.eclipse.m2e.core.internal.lifecyclemapping.LifecycleMappingFactory;
import org.eclipse.m2e.core.internal.lifecyclemapping.model.LifecycleMappingMetadataSource;
import org.eclipse.m2e.core.project.IMavenProjectFacade;
import org.eclipse.m2e.core.project.IMavenProjectRegistry;
import org.eclipse.m2e.core.project.ResolverConfiguration;
import org.eclipse.m2e.core.project.configurator.MojoExecutionKey;
import org.eclipse.m2e.internal.discovery.markers.MavenDiscoveryMarkerResolutionGenerator;
import org.eclipse.m2e.tests.common.MavenProjectTest;
import org.eclipse.m2e.tests.common.RequireMavenExecutionContext;
import org.eclipse.m2e.tests.common.WorkspaceHelpers;


@MavenProjectTest
@RequireMavenExecutionContext
public class MavenDiscoveryMarkerResolutionGeneratorTest {

  private final IMavenProjectRegistry mavenProjectManager = MavenPlugin.getMavenProjectRegistry();

  IMarkerResolutionGenerator2 generator;

  @BeforeEach
  public void setUp() throws Exception {
    generator = new MavenDiscoveryMarkerResolutionGenerator();
  }

  @Test
  public void testCanResolveConfiguratorMarker() throws Exception {
    LifecycleMappingMetadataSource defaultMetadata = loadLifecycleMappingMetadataSource("projects/discovery/defaultMetadata.xml");
    LifecycleMappingFactory.setDefaultLifecycleMappingMetadataSource(defaultMetadata);

    IMavenProjectFacade facade = importMavenProject("projects/discovery", "configurator/pom.xml");
    assertNotNull(facade, "Expected not null MavenProjectFacade");
    IProject project = facade.getProject();

    IMarker[] errorMarkers = project.findMarkers(IMavenConstants.MARKER_LIFECYCLEMAPPING_ID, true,
        IResource.DEPTH_INFINITE);
    assertEquals(1, errorMarkers.length, "Error markers : " + WorkspaceHelpers.toString(errorMarkers));

    String expectedErrorMessage = "Project configurator \"no such project configurator id for test-lifecyclemapping-plugin:test-goal-for-eclipse-extension2 - embedded from pom\" required by plugin execution \"org.eclipse.m2e.test.lifecyclemapping:test-lifecyclemapping-plugin:1.0.0:test-goal-for-eclipse-extension2 (execution: default-test-goal-for-eclipse-extension2, phase: compile)\" is not available. To enable full functionality, install the project configurator and run Maven->Update Project Configuration.";
    IMarker marker = WorkspaceHelpers.assertMarker(IMavenConstants.MARKER_LIFECYCLEMAPPING_ID, -1, expectedErrorMessage,
        null /*lineNumber*/, "pom.xml", project);
    WorkspaceHelpers
        .assertConfiguratorErrorMarkerAttributes(marker,
            "no such project configurator id for test-lifecyclemapping-plugin:test-goal-for-eclipse-extension2 - embedded from pom");
    assertTrue(generator.hasResolutions(marker), "Resolve configurator marker");
    IMarkerResolution[] resolutions = generator.getResolutions(marker);
    assertEquals(1, resolutions.length);
  }

  @Test
  public void testCanResolveLifecycleIdMarker() throws Exception {
    LifecycleMappingMetadataSource defaultMetadata = loadLifecycleMappingMetadataSource("projects/discovery/defaultMetadata.xml");
    LifecycleMappingFactory.setDefaultLifecycleMappingMetadataSource(defaultMetadata);

    IMavenProjectFacade facade = importMavenProject("projects/discovery", "lifecycleId/pom.xml");
    assertNotNull(facade, "Expected not null MavenProjectFacade");
    IProject project = facade.getProject();

    List<IMarker> errorMarkers = WorkspaceHelpers.findErrorMarkers(project);
    assertEquals(1, errorMarkers.size(), "Error markers :" + WorkspaceHelpers.toString(errorMarkers));

    String expectedErrorMessage = "Lifecycle mapping \"lifecycleId\" is not available. To enable full functionality, install the lifecycle mapping and run Maven->Update Project Configuration.";
    IMarker marker = WorkspaceHelpers.assertErrorMarker(IMavenConstants.MARKER_LIFECYCLEMAPPING_ID,
        expectedErrorMessage, null /*lineNumber*/, project);
    WorkspaceHelpers.assertLifecycleIdErrorMarkerAttributes(marker, "lifecycleId");
    assertTrue(generator.hasResolutions(marker), "Resolve packaging marker");
  }

  @Test
  public void testCanResolveMojoExecutionMarker() throws Exception {
    IMavenProjectFacade facade = importMavenProject("projects/discovery", "mojoExecutions/pom.xml");
    assertNotNull(facade, "Expected not null MavenProjectFacade");
    IProject project = facade.getProject();

    List<IMarker> errorMarkers = List
        .of(project.findMarkers(IMavenConstants.MARKER_LIFECYCLEMAPPING_ID, true, IResource.DEPTH_INFINITE));
    assertEquals(2, errorMarkers.size(), "Error markers");

    List<MojoExecutionKey> notCoveredMojoExecutions = getNotCoveredMojoExecutions(facade);
    assertFalse(notCoveredMojoExecutions.isEmpty());

    String expectedErrorMessage = "Plugin execution not covered by lifecycle configuration: org.eclipse.m2e.test.lifecyclemapping:test-lifecyclemapping-plugin:1.0.0:test-goal-1 (execution: default-test-goal-1, phase: process-resources)";
    IMarker marker = WorkspaceHelpers.assertMarker(IMavenConstants.MARKER_LIFECYCLEMAPPING_ID, -1, expectedErrorMessage,
        null /*lineNumber*/, "pom.xml", project);
    WorkspaceHelpers.assertErrorMarkerAttributes(marker, notCoveredMojoExecutions.get(0));
    assertTrue(generator.hasResolutions(marker), "Resolve MojoExecution marker");
  }

  @Test
  public void testResolveMultipleMarkers() throws Exception {
    ResolverConfiguration configuration = new ResolverConfiguration();
    IProject[] projects = importProjects("projects/discovery", new String[] {"configurator/pom.xml",
        "lifecycleId/pom.xml", "mojoExecutions/pom.xml"}, configuration);
    waitForJobsToComplete();

    List<IMarker> errorMarkers = new ArrayList<>();
    for(IProject project : projects) {
      IMavenProjectFacade facade = mavenProjectManager.create(project, monitor);
      IProject p = facade.getProject();
      errorMarkers
          .addAll(List.of(p.findMarkers(IMavenConstants.MARKER_LIFECYCLEMAPPING_ID, true, IResource.DEPTH_INFINITE)));
    }

    IMarkerResolution m = generator.getResolutions(errorMarkers.get(0))[0];

    IMarker[] resolvable = assertInstanceOf(WorkbenchMarkerResolution.class, m).findOtherMarkers(errorMarkers
        .toArray(new IMarker[errorMarkers.size()]));
    //Two fewer marker than the total otherwise the marker used to generate the resolution will be shown twice
    //we have a MavenDiscoveryMarkerResolution instance per resource because of 335299, 335490
    //that means we cannot pinpoint exactly the ONE marker that is associated with the findOtherMarkers() call,
    //so we exclude all associated with the file. thus 6->5 in the assert
    assertEquals(3, resolvable.length);
    assertFalse(Arrays.asList(resolvable).contains(errorMarkers.get(0)));
  }
}
