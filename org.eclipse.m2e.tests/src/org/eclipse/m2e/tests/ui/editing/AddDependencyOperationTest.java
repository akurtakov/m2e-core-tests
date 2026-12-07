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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.eclipse.wst.sse.core.StructuredModelManager;
import org.eclipse.wst.sse.core.internal.provisional.text.IStructuredDocument;
import org.eclipse.wst.xml.core.internal.provisional.document.IDOMModel;

import org.apache.maven.model.Dependency;
import org.apache.maven.model.Exclusion;

import org.eclipse.m2e.core.embedder.ArtifactKey;
import org.eclipse.m2e.core.ui.internal.editing.AddDependencyOperation;
import org.eclipse.m2e.core.ui.internal.editing.PomEdits;
import org.eclipse.m2e.core.ui.internal.editing.PomEdits.OperationTuple;


public class AddDependencyOperationTest extends AbstractOperationTest {
  private IDOMModel tempModel;

  private Dependency d;

  private IStructuredDocument document;

  @BeforeEach
  public void setUp() throws Exception {
    tempModel = (IDOMModel) StructuredModelManager.getModelManager().createUnManagedStructuredModelFor(
        "org.eclipse.m2e.core.pomFile");
    document = tempModel.getStructuredDocument();
    d = new Dependency();
    d.setArtifactId("BBBB");
    d.setGroupId("AAA");
    d.setVersion("1.0");
  }

  @Test
  public void testNoDependenciesElement() throws Exception {
    document.setText(StructuredModelManager.getModelManager(), //
        "<project></project>");
    PomEdits.performOnDOMDocument(new OperationTuple(tempModel, new AddDependencyOperation(d)));
    assertEquals(1, dependencyCount(tempModel, d), "Expected dependency: " + d.toString() + "\n" + document.getText());
    assertEquals(1, getDependencyCount(tempModel), "Dependency Count: \n" + document.getText());
  }

  @Test
  public void testEmptyDependenciesElement() throws Exception {
    document.setText(StructuredModelManager.getModelManager(), //
        "<project><dependencies>" + //
            "</dependencies></project>");
    PomEdits.performOnDOMDocument(new OperationTuple(tempModel, new AddDependencyOperation(d)));
    assertEquals(1, dependencyCount(tempModel, d), "Expected dependency: " + d.toString() + "\n" + document.getText());
    assertEquals(1, getDependencyCount(tempModel), "Dependency Count: \n" + document.getText());
  }

  @Test
  public void testWithDependencies() throws Exception {
    document.setText(StructuredModelManager.getModelManager(), //
        "<project><dependencies>" + //
            "<dependency><groupId>AAA</groupId><artifactId>BBB</artifactId><version>1.0</version></dependency>" + //
            "<dependency><groupId>AAAB</groupId><artifactId>BBB</artifactId><version>1.0</version></dependency>" + //
            "</dependencies></project>");
    PomEdits.performOnDOMDocument(new OperationTuple(tempModel, new AddDependencyOperation(d)));
    assertEquals(1, dependencyCount(tempModel, d), "Expected dependency: " + d.toString() + "\n" + document.getText());
    assertEquals(3, getDependencyCount(tempModel), "Dependency Count: \n" + document.getText());
  }

  @Test
  public void testDuplicatedDependency() throws Exception {
    document.setText(StructuredModelManager.getModelManager(), //
        "<project><dependencies>" + //
            "<dependency><groupId>AAA</groupId><artifactId>BBB</artifactId><version>1.0</version></dependency>" + //
            "<dependency><groupId>AAAB</groupId><artifactId>BBB</artifactId><version>1.0</version></dependency>" + //
            "<dependency><groupId>AAA</groupId><artifactId>BBBB</artifactId><version>1.0</version></dependency>" + //
            "</dependencies></project>");
    PomEdits.performOnDOMDocument(new OperationTuple(tempModel, new AddDependencyOperation(d)));
    assertEquals(1, dependencyCount(tempModel, d), "Expected dependency: " + d.toString() + "\n" + document.getText());
    assertEquals(3, getDependencyCount(tempModel), "Dependency Count: \n" + document.getText());
  }

  @Test
  public void testExclusionsAdded() throws Exception {
    Exclusion e = new Exclusion();
    e.setArtifactId("E");
    e.setGroupId("G");
    d.setExclusions(Collections.singletonList(e));

    document.setText(StructuredModelManager.getModelManager(), //
        "<project><dependencies>" + //
            "<dependency><groupId>AAA</groupId><artifactId>BBB</artifactId><version>1.0</version></dependency>" + //
            "<dependency><groupId>AAAB</groupId><artifactId>BBB</artifactId><version>1.0</version></dependency>" + //
            "</dependencies></project>");
    PomEdits.performOnDOMDocument(new OperationTuple(tempModel, new AddDependencyOperation(d)));
    assertEquals(3, getDependencyCount(tempModel), "Dependency Count: \n" + document.getText());
    assertEquals(1, dependencyCount(tempModel, d), "Expected dependency: " + d.toString() + "\n" + document.getText());
    assertTrue(hasExclusion(tempModel, d, toArtifactKey(e)), "Missing exclusion:\n" + document.getText());
  }

  private static ArtifactKey toArtifactKey(Exclusion ex) {
    return new ArtifactKey(ex.getGroupId(), ex.getArtifactId(), null, null);
  }
}
