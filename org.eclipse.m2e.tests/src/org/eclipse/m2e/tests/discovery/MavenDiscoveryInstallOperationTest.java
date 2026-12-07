
package org.eclipse.m2e.tests.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Collections;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.equinox.internal.p2.discovery.model.CatalogItem;
import org.eclipse.equinox.p2.metadata.IInstallableUnit;
import org.eclipse.equinox.p2.metadata.Version;

import org.eclipse.m2e.internal.discovery.operation.MavenDiscoveryInstallOperation;
import org.eclipse.m2e.tests.common.HttpServer;


public class MavenDiscoveryInstallOperationTest extends AbstractDiscoveryTest {

  private static HttpServer httpServer;

  private static final IProgressMonitor monitor = new NullProgressMonitor();

  @BeforeAll
  public static void prep() throws Exception {
    httpServer = new HttpServer();
    httpServer.addResources("/", "resources/p2discoveryRepo");
    httpServer.setHttpPort(10123);
    httpServer.start();
  }

  @Override
  @BeforeEach
  public void setUp() throws Exception {
    super.setUp();
    updateMavenCatalog();
  }

  @AfterAll
  public static void tear() throws Exception {
      if(httpServer != null) {
        httpServer.stop();
      }
  }

  @Test
  public void testMatchNoVersion() throws Exception {
    MavenDiscoveryInstallOperation operation = new MavenDiscoveryInstallOperation(
        Collections.singletonList(getCatalogItem("iu.with.no.version")), null, false, true, null);
    IInstallableUnit[] ius = operation.computeInstallableUnits(monitor);
    assertEquals(1, ius.length, "# IUs");
    assertEquals("test.iu", ius[0].getId(), "IU id");
    assertEquals(Version.parseVersion("2.0.0.201102231450"), ius[0].getVersion(), "IU version");
  }

  @Test
  public void testMatchHighestVersion() throws Exception {
    MavenDiscoveryInstallOperation operation = new MavenDiscoveryInstallOperation(
        Collections.singletonList(getCatalogItem("iu.with.highest.version")), null, false, true, null);
    IInstallableUnit[] ius = operation.computeInstallableUnits(monitor);
    assertEquals(1, ius.length, "# IUs");
    assertEquals("test.iu", ius[0].getId(), "IU id");
    assertEquals(Version.parseVersion("2.0.0.201102231450"), ius[0].getVersion(), "IU version");
  }

  @Test
  public void testMatchLowestVersion() throws Exception {
    MavenDiscoveryInstallOperation operation = new MavenDiscoveryInstallOperation(
        Collections.singletonList(getCatalogItem("iu.with.lowest.version")), null, false, true, null);
    IInstallableUnit[] ius = operation.computeInstallableUnits(monitor);
    assertEquals(1, ius.length, "# IUs");
    assertEquals("test.iu", ius[0].getId(), "IU id");
    assertEquals(Version.parseVersion("1.0.0.201102231450"), ius[0].getVersion(), "IU version");
  }

  @Test
  public void testMissingRepository() throws Exception {
    MavenDiscoveryInstallOperation operation = new MavenDiscoveryInstallOperation(
        Collections.singletonList(getCatalogItem("missing.repository")), null, false, true, null);
    try {
      operation.computeInstallableUnits(monitor);
    } catch(CoreException e) {
      IStatus status = e.getStatus();
      assertEquals("Error(s) occurred gathering items for installation", status.getMessage(), "Status Message");
      assertEquals(2, status.getChildren().length, "Children Status");
      assertEquals("No repository found at http://localhost:10123/missingrepository/.",
          status.getChildren()[0].getMessage(), "Child Status Message");
      assertEquals("Error installing MissingRepository contacting repository http://localhost:10123/missingrepository/",
          status.getChildren()[1].getMessage(), "Child Status Message");
      return;
    }
    fail("Expected CoreException");
  }

  @Test
  public void testMissingIU() throws Exception {
    MavenDiscoveryInstallOperation operation = new MavenDiscoveryInstallOperation(
        Collections.singletonList(getCatalogItem("missing.iu")), null, false, true, null);
    try {
      operation.computeInstallableUnits(monitor);
    } catch(CoreException e) {
      IStatus status = e.getStatus();
      assertEquals("Error(s) occurred gathering items for installation", status.getMessage(), "Status Message");
      assertEquals(1, status.getChildren().length, "Children Status");
      assertEquals("Error installing MissingIU unable to locate installable unit missing.iu/1.0.0.201102231450",
          status.getChildren()[0].getMessage(), "Child Status Message");
      return;
    }
    fail("Expected CoreException");
  }

  private CatalogItem getCatalogItem(String id) {
    for(CatalogItem item : catalog.getItems()) {
      if(item.getId().equals(id)) {
        return item;
      }
    }
    throw new IllegalArgumentException("Failed to find CatalogItem with id: " + id);
  }
}
