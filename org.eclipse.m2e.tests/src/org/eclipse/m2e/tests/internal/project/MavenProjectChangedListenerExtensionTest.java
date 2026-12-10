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

package org.eclipse.m2e.tests.internal.project;

import static org.eclipse.m2e.tests.common.MavenProjectHelpers.importProject;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.waitForJobsToComplete;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import org.eclipse.m2e.tests.common.MavenProjectTest;


@MavenProjectTest
public class MavenProjectChangedListenerExtensionTest {
  @Test
  public void testExtension() throws Exception {
    TestMavenProjectChangedListener.events.clear();
    TestMavenProjectChangedListener.record = true;

    try {
      importProject("projects/projectimport/p001/pom.xml");
      waitForJobsToComplete();

      assertFalse(TestMavenProjectChangedListener.events.isEmpty());
    } finally {
      TestMavenProjectChangedListener.record = false;
    }
  }
}
