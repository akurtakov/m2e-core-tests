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

package org.eclipse.m2e.tests.ui.editing;

import static org.eclipse.m2e.core.ui.internal.editing.PomEdits.findChild;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.w3c.dom.Element;

import org.eclipse.wst.sse.core.StructuredModelManager;
import org.eclipse.wst.xml.core.internal.provisional.document.IDOMModel;

import org.apache.maven.model.Dependency;

import org.eclipse.m2e.core.embedder.ArtifactKey;
import org.eclipse.m2e.core.ui.internal.editing.PomEdits;
import org.eclipse.m2e.core.ui.internal.editing.PomHelper;


public class PomHelperTest {

  private IDOMModel tempModel;

  @BeforeEach
  public void setUp() throws Exception {
    tempModel = (IDOMModel) StructuredModelManager.getModelManager().createUnManagedStructuredModelFor(
        "org.eclipse.m2e.core.pomFile");
  }

  @Test
  public void testFindDependency() {
    tempModel.getStructuredDocument().setText(StructuredModelManager.getModelManager(), //
        "<project><dependencies>" + //
            "<dependency><groupId>AAA</groupId><artifactId>BBB</artifactId><version>1.0</version></dependency>" + //
            "<dependency><groupId>AAAB</groupId><artifactId>BBB</artifactId><version>1.0</version></dependency>" + //
            "<dependency><groupId>AAA</groupId><artifactId>BBBB</artifactId><version>1.0</version></dependency>" + //
            "</dependencies></project>");

    Dependency dependency = new Dependency();
    dependency.setArtifactId("BBB");
    dependency.setGroupId("AAA");
    dependency.setVersion("1.0");

    Element depElement = PomHelper.findDependency(tempModel.getDocument(), dependency);
    assertDependencyChild("Dependency", "AAA", "BBB", "1.0", depElement);
  }

  @Test
  public void testCreateDependency() {
    tempModel.getStructuredDocument().setText(StructuredModelManager.getModelManager(), //
        "<project><dependencies>" + //
            "<dependency><groupId>AAA</groupId><artifactId>BBB</artifactId><version>1.0</version></dependency>" + //
            "<dependency><groupId>AAAB</groupId><artifactId>BBB</artifactId><version>1.0</version></dependency>" + //
            "<dependency><groupId>AAA</groupId><artifactId>BBBB</artifactId><version>1.0</version></dependency>" + //
            "</dependencies></project>");

    Dependency dep = new Dependency();
    dep.setArtifactId("BB2B");
    dep.setGroupId("AAA");
    dep.setVersion("2.0");

    PomHelper.createDependency(findChild(tempModel.getDocument().getDocumentElement(), "dependencies"),
        dep.getGroupId(), dep.getArtifactId(), dep.getVersion());

    assertNotNull(PomHelper.findDependency(tempModel.getDocument(), dep));
  }

  @Test
  public void testCreateDependencyInEmptyList() {
    tempModel.getStructuredDocument().setText(StructuredModelManager.getModelManager(),
        "<project><dependencies/></project>");

    Dependency dep = new Dependency();
    dep.setArtifactId("BB2B");
    dep.setGroupId("AAA");
    dep.setVersion("2.0");

    PomHelper.createDependency(findChild(tempModel.getDocument().getDocumentElement(), "dependencies"),
        dep.getGroupId(), dep.getArtifactId(), dep.getVersion());

    assertNotNull(PomHelper.findDependency(tempModel.getDocument(), dep));
  }

  @Test
  public void testCreatePlugin() {
    tempModel.getStructuredDocument().setText(StructuredModelManager.getModelManager(), //
        "<project><plugins>" + //
            "<plugin><groupId>AAA</groupId><artifactId>BBB</artifactId><version>1.0</version></plugin>" + //
            "<plugin><groupId>AAAB</groupId><artifactId>BBB</artifactId><version>1.0</version></plugin>" + //
            "<plugin><groupId>AAA</groupId><artifactId>BBBB</artifactId><version>1.0</version></plugin>" + //
            "</plugins></project>");

    ArtifactKey dep = new ArtifactKey("AAA", "BB2B", "2.0", null);

    PomHelper.createPlugin(findChild(tempModel.getDocument().getDocumentElement(), "plugins"), dep.groupId(),
        dep.artifactId(), dep.version());

    assertNotNull(findPlugin(findChild(tempModel.getDocument().getDocumentElement(), "plugins"), dep));
  }

  @Test
  public void testCreatePluginInEmptyList() {
    tempModel.getStructuredDocument()
        .setText(StructuredModelManager.getModelManager(), "<project><plugins/></project>");

    ArtifactKey dep = new ArtifactKey("AAA", "BB2B", "2.0", null);

    PomHelper.createPlugin(findChild(tempModel.getDocument().getDocumentElement(), "plugins"), dep.groupId(),
        dep.artifactId(), dep.version());

    assertNotNull(findPlugin(findChild(tempModel.getDocument().getDocumentElement(), "plugins"), dep));
  }

  static void assertDependencyChild(String msg, String groupId, String artifactId, String version, Element dep) {
    assertEquals("dependency", dep.getLocalName(), msg + ": element name");
    if(groupId != null) {
      assertEquals(groupId, PomEdits.getTextValue(findChild(dep, "groupId")), msg + ":groupId");
    } else {
      assertNull(findChild(dep, "groupId"), msg + ":groupId");
    }
    if(artifactId != null) {
      assertEquals(artifactId, PomEdits.getTextValue(findChild(dep, "artifactId")), msg + ":artifactId");
    } else {
      assertNull(findChild(dep, "artifactId"), msg + ":artifactId");
    }
    if(version != null) {
      assertEquals(version, PomEdits.getTextValue(findChild(dep, "version")), msg + ":version");
    } else {
      assertNull(findChild(dep, "version"), msg + ":version");
    }
  }

  private static Element findPlugin(Element parent, ArtifactKey key) {
    return findChild(parent, "plugin", PomEdits.childEquals("groupId", key.groupId()),
        PomEdits.childEquals("artifactId", key.artifactId()), PomEdits.childEquals("version", key.version()));
  }
}
