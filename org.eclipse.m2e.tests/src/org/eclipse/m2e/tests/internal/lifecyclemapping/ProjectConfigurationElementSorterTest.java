/*******************************************************************************
 * Copyright (c) 2015, 2026 Red Hat, Inc.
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

package org.eclipse.m2e.tests.internal.lifecyclemapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import org.eclipse.core.runtime.IConfigurationElement;

import org.codehaus.plexus.util.dag.CycleDetectedException;

import org.eclipse.m2e.core.internal.lifecyclemapping.ProjectConfigurationElementSorter;
import org.eclipse.m2e.core.lifecyclemapping.model.IPluginExecutionMetadata;


/**
 * Sorts a list of {@link IPluginExecutionMetadata}s
 */
public class ProjectConfigurationElementSorterTest {
  @Test
  public void testSortConfigurators_HappyPath() throws Exception {

    ConfiguratorMock c0 = ConfiguratorMock.create("c0", "c1, c2", "c4,");
    ConfiguratorMock c1 = ConfiguratorMock.create("c1", "     c3,   ,   ");
    ConfiguratorMock c2 = ConfiguratorMock.create("c2");
    ConfiguratorMock c3 = ConfiguratorMock.createLegacy("c3", "c2");
    ConfiguratorMock c4 = ConfiguratorMock.create("c4");
    Map<String, IConfigurationElement> configElements = new HashMap<>(5);
    for(ConfiguratorMock c : Arrays.asList(c0, c1, c2, c3, c4)) {
      configElements.put(c.id, c);
    }

    ProjectConfigurationElementSorter sorter = new ProjectConfigurationElementSorter(configElements);

    List<String> sortedConfigurators = sorter.getSortedConfigurators();

    assertNotNull(sortedConfigurators);
    assertEquals(configElements.size(), sortedConfigurators.size());
    String msg = "invalid configurator position in " + sortedConfigurators.toString();
    assertEquals(c2.id, sortedConfigurators.get(0), msg);
    assertEquals(c3.id, sortedConfigurators.get(1), msg);
    assertEquals(c1.id, sortedConfigurators.get(2), msg);
    assertEquals(c0.id, sortedConfigurators.get(3), msg);
    assertEquals(c4.id, sortedConfigurators.get(4), msg);

    assertEquals(0, sorter.getIncompleteConfigurators().size());
  }

  @Test
  public void testSortConfigurators_CycleDetected() throws Exception {

    ConfiguratorMock c0 = ConfiguratorMock.create("c0", "c1, c2", "c4");
    ConfiguratorMock c1 = ConfiguratorMock.create("c1", "     c3,      ");
    ConfiguratorMock c2 = ConfiguratorMock.create("c2", null, "c4");
    ConfiguratorMock c3 = ConfiguratorMock.createLegacy("c3", "c2");
    ConfiguratorMock c4 = ConfiguratorMock.create("c4", "", "c1");
    Map<String, IConfigurationElement> configElements = new HashMap<>(5);
    for(ConfiguratorMock c : Arrays.asList(c0, c1, c2, c3, c4)) {
      configElements.put(c.id, c);
    }

    try {
      new ProjectConfigurationElementSorter(configElements);
      fail("Should have failed with CycleDetectedException");
    } catch(CycleDetectedException e) {
      //expected
    }
  }

  @Test
  public void testSortConfigurators_MissingFollowingConfigurator() throws Exception {

    ConfiguratorMock c0 = ConfiguratorMock.create("c0");
    ConfiguratorMock c1 = ConfiguratorMock.create("c1", "c0", "required*");
    ConfiguratorMock c2 = ConfiguratorMock.create("c2", "c1", "optional");
    Map<String, IConfigurationElement> configElements = new HashMap<>();
    for(ConfiguratorMock c : Arrays.asList(c0, c1, c2)) {
      configElements.put(c.id, c);
    }

    ProjectConfigurationElementSorter sorter = new ProjectConfigurationElementSorter(configElements);

    List<String> sortedConfigurators = sorter.getSortedConfigurators();

    assertNotNull(sortedConfigurators);
    assertEquals(1, sortedConfigurators.size(), sortedConfigurators + " has an unexpected size");
    String msg = "invalid configurator position in " + sortedConfigurators;
    assertEquals(c0.id, sortedConfigurators.get(0), msg);

    Set<String> missingConfigurators = sorter.getMissingConfigurators();
    assertEquals(1, missingConfigurators.size());
    assertEquals("required", missingConfigurators.iterator().next());

    Map<String, String> incompleteMetadatasMap = sorter.getIncompleteConfigurators();
    Set<String> incompleteMetadatas = incompleteMetadatasMap.keySet();
    String result = incompleteMetadatas.toString();
    assertEquals(2, incompleteMetadatas.size(), result);
    assertTrue(incompleteMetadatas.contains(c1.id), c1.id + " is missing from " + result);
    assertTrue(incompleteMetadatas.contains(c2.id), c2.id + " is missing from " + result);
  }

  @Test
  public void testSortConfigurators_MissingPreviousConfigurator() throws Exception {

    ConfiguratorMock c0 = ConfiguratorMock.create("c0", "optional?");
    ConfiguratorMock c1 = ConfiguratorMock.create("c1", "c0", "c2");
    ConfiguratorMock c2 = ConfiguratorMock.create("c2", "required");
    ConfiguratorMock c3 = ConfiguratorMock.create("c3", "c2", "c5");
    ConfiguratorMock c4 = ConfiguratorMock.create("c4", "c1");
    ConfiguratorMock c5 = ConfiguratorMock.create("c5", "c4");
    ConfiguratorMock c6 = ConfiguratorMock.create("c6", "c3");
    Map<String, IConfigurationElement> configElements = new HashMap<>();
    for(ConfiguratorMock c : Arrays.asList(c0, c1, c2, c3, c4, c5, c6)) {
      configElements.put(c.id, c);
    }

    ProjectConfigurationElementSorter sorter = new ProjectConfigurationElementSorter(configElements);
    List<String> sortedConfigurators = sorter.getSortedConfigurators();

    assertNotNull(sortedConfigurators);
    assertEquals(3,
        sorter.getIncompleteConfigurators().size(), sorter.getIncompleteConfigurators() + " has an unexpected size");//c2 (missing required), c3 (depends on c2), c6 (depends on c3)
    String msg = "invalid configurator position in " + sortedConfigurators.toString();
    assertEquals(c0.id, sortedConfigurators.get(0), msg);
    assertEquals(c1.id, sortedConfigurators.get(1), msg);
    assertEquals(c4.id, sortedConfigurators.get(2), msg);
    assertEquals(c5.id, sortedConfigurators.get(3), msg);

    Set<String> missingConfigurators = sorter.getMissingConfigurators();
    assertEquals(1, missingConfigurators.size());
    assertEquals("required", missingConfigurators.iterator().next());

    Map<String, String> incompleteMetadatasMap = sorter.getIncompleteConfigurators();
    Set<String> incompleteMetadatas = incompleteMetadatasMap.keySet();
    String result = incompleteMetadatas.toString();
    assertEquals(3, incompleteMetadatas.size(), result);
    assertTrue(incompleteMetadatas.contains(c2.id), c2.id + " is missing from " + result);
    assertTrue(incompleteMetadatas.contains(c3.id), c3.id + " is missing from " + result);
    assertTrue(incompleteMetadatas.contains(c6.id), c6.id + " is missing from " + result);
  }

  @Test
  public void testSortConfigurators_isRoot() throws Exception {

    ConfiguratorMock jdt = ConfiguratorMock.create("jdt");
    ConfiguratorMock android = ConfiguratorMock.create("android", "jdt?");
    Map<String, IConfigurationElement> configElements = new HashMap<>();
    for(ConfiguratorMock c : Arrays.asList(jdt, android)) {
      configElements.put(c.id, c);
    }

    ProjectConfigurationElementSorter sorter = new ProjectConfigurationElementSorter(Arrays.asList(android.id),
        configElements);
    List<String> sortedConfigurators = sorter.getSortedConfigurators();

    assertNotNull(sortedConfigurators);
    String msg = "invalid configurator position in " + sortedConfigurators.toString();
    assertEquals(android.id, sortedConfigurators.get(0), msg);

    assertTrue(sorter.isRootConfigurator(android.id), android.id + " should be found as root configurator");
  }

  @Test
  public void testSortConfigurators_471840() throws Exception {

    ConfiguratorMock jdt = ConfiguratorMock.create("jdt");
    ConfiguratorMock jpa = ConfiguratorMock.create("jpa", "jdt?,wtp?");
    ConfiguratorMock weirdo = ConfiguratorMock.create("weirdo", "jdt?,wtp?");
    ConfiguratorMock groovy = ConfiguratorMock.create("groovy");
    Map<String, IConfigurationElement> configElements = new HashMap<>();
    for(ConfiguratorMock c : Arrays.asList(jdt, jpa, groovy, weirdo)) {
      configElements.put(c.id, c);
    }

    ProjectConfigurationElementSorter sorter = new ProjectConfigurationElementSorter(
        Arrays.asList(jpa.id, groovy.id, weirdo.id), configElements);
    List<String> sortedConfigurators = sorter.getSortedConfigurators();

    assertEquals(3, sortedConfigurators.size());
    assertFalse(sortedConfigurators.contains("jdt"));

    assertTrue(sorter.isRootConfigurator(groovy.id), groovy.id + " should be found as root configurator");
    assertFalse(sorter.isRootConfigurator(jpa.id), jpa.id + " should not be found as root configurator");
    assertFalse(sorter.isRootConfigurator(weirdo.id), weirdo.id + " should not be found as root configurator");
  }

  public static abstract class ConfiguratorMock implements IConfigurationElement {

    String id;

    static ConfiguratorMock create(String id) {
      ConfiguratorMock mock = Mockito.mock(ConfiguratorMock.class);
      mock.id = id;
      Mockito.when(mock.toString()).thenCallRealMethod();
      return mock;
    }

    static ConfiguratorMock createLegacy(String id, String secondaryTo) {
      ConfiguratorMock mock = create(id);
      Mockito.when(mock.getAttribute("secondaryTo")).thenReturn(secondaryTo);
      return mock;
    }

    static ConfiguratorMock create(String id, String runsAfter) {
      ConfiguratorMock mock = create(id);
      Mockito.when(mock.getAttribute("runsAfter")).thenReturn(runsAfter);
      return mock;
    }

    static ConfiguratorMock create(String id, String runsAfter, String runsBefore) {
      ConfiguratorMock mock = create(id, runsAfter);
      Mockito.when(mock.getAttribute("runsBefore")).thenReturn(runsBefore);
      return mock;
    }

    @Override
    public String toString() {
      return id;
    }
  }

}
