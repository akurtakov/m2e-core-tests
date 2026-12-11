
package org.eclipse.m2e.tests.internal.refactoring;

import static org.eclipse.m2e.core.ui.internal.editing.PomEdits.ARTIFACT_ID;
import static org.eclipse.m2e.core.ui.internal.editing.PomEdits.DEPENDENCIES;
import static org.eclipse.m2e.core.ui.internal.editing.PomEdits.DEPENDENCY;
import static org.eclipse.m2e.core.ui.internal.editing.PomEdits.EXCLUSION;
import static org.eclipse.m2e.core.ui.internal.editing.PomEdits.EXCLUSIONS;
import static org.eclipse.m2e.core.ui.internal.editing.PomEdits.GROUP_ID;
import static org.eclipse.m2e.core.ui.internal.editing.PomEdits.VERSION;
import static org.eclipse.m2e.core.ui.internal.editing.PomEdits.childEquals;
import static org.eclipse.m2e.core.ui.internal.editing.PomEdits.findChild;
import static org.eclipse.m2e.core.ui.internal.editing.PomEdits.performOnDOMDocument;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.importProjects;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.monitor;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.waitForJobsToComplete;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.w3c.dom.Element;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.jface.text.IDocument;
import org.eclipse.ltk.core.refactoring.Change;
import org.eclipse.ltk.core.refactoring.CompositeChange;
import org.eclipse.ltk.core.refactoring.DocumentChange;
import org.eclipse.ltk.core.refactoring.RefactoringStatus;
import org.eclipse.ltk.core.refactoring.RefactoringStatusEntry;
import org.eclipse.ltk.core.refactoring.TextFileChange;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.internal.ErrorEditorPart;
import org.eclipse.ui.part.FileEditorInput;
import org.eclipse.wst.sse.core.StructuredModelManager;
import org.eclipse.wst.sse.core.internal.provisional.IStructuredModel;

import org.apache.maven.model.Dependency;
import org.apache.maven.model.Exclusion;
import org.apache.maven.model.Model;

import org.eclipse.m2e.core.MavenPlugin;
import org.eclipse.m2e.core.embedder.ArtifactKey;
import org.eclipse.m2e.core.project.IMavenProjectFacade;
import org.eclipse.m2e.core.project.ResolverConfiguration;
import org.eclipse.m2e.core.ui.internal.editing.PomEdits.OperationTuple;
import org.eclipse.m2e.core.ui.internal.util.ParentGatherer;
import org.eclipse.m2e.core.ui.internal.util.ParentHierarchyEntry;
import org.eclipse.m2e.editor.pom.MavenPomEditor;
import org.eclipse.m2e.refactoring.exclude.ExcludeArtifactRefactoring;
import org.eclipse.m2e.tests.common.MavenProjectTest;


@MavenProjectTest
public class ExcludeArtifactRefactoringTest {

  private static final String EXCLUDE_PATH = "projects/refactoring/exclude";

  private static final ArtifactKey MISSING = new ArtifactKey("a-fake-artifact", "that-should-never-exist", "1.2.3",
      null);

  private static final ArtifactKey VALID = new ArtifactKey("commons-logging", "commons-logging", "1.1.1", null);

  private static final ArtifactKey VALID2 = new ArtifactKey("commons-lang", "commons-lang", "1.0", null);

  private static final ArtifactKey VALID3 = new ArtifactKey("commons-beanutils", "commons-beanutils", "1.6", null);

  private static final ArtifactKey ROOT = new ArtifactKey("commons-cli", "commons-cli", "1.0", null);

  private static final ArtifactKey ROOT2 = new ArtifactKey("commons-digester", "commons-digester", "1.6", null);

  private MavenPomEditor editor = null;

  @AfterEach
  public void tearDown() throws Exception {
    if(editor != null) {
      Runnable syncCloseEditor = () -> editor.getSite().getPage().closeEditor(editor, false);
      if(Display.getCurrent() != null) {
        syncCloseEditor.run();
      } else {
        PlatformUI.getWorkbench().getDisplay().asyncExec(syncCloseEditor);
      }
      editor = null;
    }
  }

  /*
   * A pom with no parent, told to exclude an artifact that does not exist
   */
  @Test
  public void testSingleArtifactMissing() throws Exception {
    IProject project = importProjects(EXCLUDE_PATH, new String[] {"noParent/pom.xml"}, new ResolverConfiguration())[0];
    waitForJobsToComplete();

    new FindEditorRunnable(project.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(project.getFile("pom.xml"), new ArtifactKey[] {MISSING});
    RefactoringStatus status = refactoring.checkInitialConditions(monitor);
    assertEquals(RefactoringStatus.OK, status.getSeverity(), "Expected OK status from checkInitialConditions: ");

    status = refactoring.checkFinalConditions(monitor);
    assertEquals(RefactoringStatus.FATAL, status.getSeverity(), "Expected FATAL status from checkFinalConditions: ");
    assertTrue(hasMessage("Unable to locate source for dependency.", status), "Refactoring Message");
  }

  /*
   * A pom without a parent and a valid exclusion
   */
  @Test
  public void testSingleArtifactNoParent() throws Exception {
    IProject project = importProjects(EXCLUDE_PATH, new String[] {"noParent/pom.xml"}, new ResolverConfiguration())[0];
    waitForJobsToComplete();

    new FindEditorRunnable(project.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(project.getFile("pom.xml"), new ArtifactKey[] {VALID});
    RefactoringStatus status = refactoring.checkInitialConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkInitialConditions: " + status.toString());

    status = refactoring.checkFinalConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkFinalConditions: " + status.toString());

    Change change = refactoring.createChange(monitor);
    assertTrue(change.isEnabled());

    assertTrue(isAffected(project.getFile("pom.xml"), change), "Expected change to affect pom.xml");
    Change undo = change.perform(monitor);
    assertNotNull(undo, "Undo Operation");

    assertTrue(hasExclusionSet(editor, ROOT, VALID), "pom has exclusion set");
  }

  /*
   * A pom without a parent and a valid exclusion, but with inconsistent whitespace formatting
   */
  @Test
  public void testSingleArtifactNoParentBadFormat() throws Exception {
    IProject project = importProjects(EXCLUDE_PATH, new String[] {"noParentBadFormat/pom.xml"},
        new ResolverConfiguration())[0];
    waitForJobsToComplete();

    new FindEditorRunnable(project.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(project.getFile("pom.xml"), new ArtifactKey[] {VALID});
    RefactoringStatus status = refactoring.checkInitialConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkInitialConditions: " + status.toString());

    status = refactoring.checkFinalConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkFinalConditions: " + status.toString());

    Change change = refactoring.createChange(monitor);
    assertTrue(change.isEnabled());

    assertTrue(isAffected(project.getFile("pom.xml"), change), "Expected change to affect pom.xml");
    Change undo = change.perform(monitor);
    assertNotNull(undo, "Undo Operation");

    assertTrue(hasExclusionSet(editor, ROOT, VALID), "pom has exclusion set");
  }

  /*
   * A pom with a workspace parent and a single valid exclude
   */
  @Test
  public void testSingleArtifactKeyWorkspaceParent() throws Exception {
    IProject[] projects = importProjects(EXCLUDE_PATH + "/workspaceParent",
        new String[] {"workspaceParentProject/pom.xml", "workspaceParentModule/pom.xml"}, new ResolverConfiguration());
    waitForJobsToComplete();
    IProject project = getProject(projects, "workspaceParentModule");

    new FindEditorRunnable(project.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(project.getFile("pom.xml"), new ArtifactKey[] {VALID});
    RefactoringStatus status = refactoring.checkInitialConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkInitialConditions: " + status.toString());

    status = refactoring.checkFinalConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkFinalConditions: " + status.toString());

    Change change = refactoring.createChange(monitor);
    assertTrue(change.isEnabled());

    assertTrue(isAffected(project.getFile("pom.xml"), change), "Expected change to affect module's pom.xml");
    Change undo = change.perform(monitor);
    assertNotNull(undo, "Undo Operation");

    assertTrue(hasExclusionSet(editor, ROOT, VALID), "pom has exclusion set");
  }

  /*
   * A pom with a workspace parent and an exclude which takes place on the
   * parent.
   */
  @Test
  public void testSingleArtifactKeyInWorkspaceParent() throws Exception {
    IProject[] projects = importProjects(EXCLUDE_PATH + "/workspaceParentWithDependency",
        new String[] {"workspaceParentWithDependencyProject/pom.xml", "workspaceParentWithDependencyModule/pom.xml"},
        new ResolverConfiguration());
    waitForJobsToComplete();
    IProject project = getProject(projects, "workspaceParentWithDependencyModule");
    new FindEditorRunnable(project.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(project.getFile("pom.xml"), new ArtifactKey[] {VALID});
    RefactoringStatus status = refactoring.checkInitialConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkInitialConditions: " + status.toString());

    status = refactoring.checkFinalConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkFinalConditions: " + status.toString());

    Change change = refactoring.createChange(monitor);
    assertTrue(change.isEnabled());
    assertTrue(isAffected(getProject(projects, "workspaceParentWithDependencyModule").getFile("pom.xml"), change), "Expected parent to be changed");

    Change undo = change.perform(monitor);
    assertNotNull(undo, "Undo Operation");

    assertTrue(hasExclusionSet(getProject(projects, "workspaceParentWithDependencyModule"), ROOT, VALID), "pom has exclusion set");
  }

  /*
   * A pom with a remote parent and a valid exclude
   */
  @Test
  public void testSingleArtifactKeyRemoteParent() throws Exception {
    IProject project = importProjects(EXCLUDE_PATH, new String[] {"hasRemoteParent/pom.xml"},
        new ResolverConfiguration())[0];
    waitForJobsToComplete();

    new FindEditorRunnable(project.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(project.getFile("pom.xml"), new ArtifactKey[] {VALID});
    RefactoringStatus status = refactoring.checkInitialConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkInitialConditions: " + status.toString());

    status = refactoring.checkFinalConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkFinalConditions: " + status.toString());

    Change change = refactoring.createChange(monitor);
    assertTrue(change.isEnabled());

    assertTrue(isAffected(project.getFile("pom.xml"), change), "Expected change to affect local pom.xml");
    Change undo = change.perform(monitor);
    assertNotNull(undo, "Undo Operation");

    assertTrue(hasExclusionSet(editor, ROOT, VALID), "pom has exclusion set");
  }

  /*
   * A pom without a parent, a missing dependency and a valid dependency
   */
  @Test
  public void testMultipleArtifactWithMissing() throws Exception {
    IProject project = importProjects(EXCLUDE_PATH, new String[] {"noParent/pom.xml"}, new ResolverConfiguration())[0];
    waitForJobsToComplete();

    new FindEditorRunnable(project.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(project.getFile("pom.xml"),
        new ArtifactKey[] {VALID, MISSING});
    RefactoringStatus status = refactoring.checkInitialConditions(monitor);
    assertEquals(RefactoringStatus.OK, status.getSeverity(), "Expected OK status from checkInitialConditions: ");

    status = refactoring.checkFinalConditions(monitor);
    assertEquals(RefactoringStatus.ERROR, status.getSeverity(), "Expected FATAL status from checkFinalConditions: ");
    assertTrue(hasMessage(
            "Unable to locate source for dependency a-fake-artifact:that-should-never-exist:1.2.3 in the workspace.",
            status), "Missing Dependency Expected");

    Change change = refactoring.createChange(monitor);
    assertTrue(change.isEnabled());

    assertTrue(isAffected(project.getFile("pom.xml"), change), "Expected change to affect pom.xml");
    Change undo = change.perform(monitor);
    assertNotNull(undo, "Undo Operation");

    assertTrue(hasExclusionSet(editor, ROOT, VALID), "pom has exclusion set");
  }

  /*
   * A pom with a workspace parent with exclusions in both
   */
  @Test
  public void testArtifactsInMultiplePom() throws Exception {
    IProject[] projects = importProjects(EXCLUDE_PATH + "/workspaceParent2",
        new String[] {"workspaceParent2Module/pom.xml", "workspaceParent2Project/pom.xml"},
        new ResolverConfiguration());
    waitForJobsToComplete();

    IProject module = getProject(projects, "workspaceParent2Module");
    new FindEditorRunnable(module.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(module.getFile("pom.xml"),
        new ArtifactKey[] {VALID, VALID3});
    RefactoringStatus status = refactoring.checkInitialConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkInitialConditions: " + status.toString());

    status = refactoring.checkFinalConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkFinalConditions: " + status.toString());

    Change change = refactoring.createChange(monitor);
    assertTrue(change.isEnabled());

    assertTrue(isAffected(module.getFile("pom.xml"), change), "Expected change to affect pom.xml");
    Change undo = change.perform(monitor);
    assertNotNull(undo, "Undo Operation");

    assertTrue(hasExclusionSet(editor, ROOT, VALID), "pom has exclusion set");
    assertTrue(hasExclusionSet(editor, ROOT2, VALID3), "pom has exclusion set");
  }

  /*
   * A single pom with multiple exclusions
   */
  @Test
  public void testMultipleArtifactKeySinglePom() throws Exception {
    IProject project = importProjects(EXCLUDE_PATH, new String[] {"noParent/pom.xml"}, new ResolverConfiguration())[0];
    waitForJobsToComplete();

    new FindEditorRunnable(project.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(project.getFile("pom.xml"),
        new ArtifactKey[] {VALID, VALID2});
    RefactoringStatus status = refactoring.checkInitialConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkInitialConditions: " + status.toString());

    status = refactoring.checkFinalConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkFinalConditions: " + status.toString());

    Change change = refactoring.createChange(monitor);
    assertTrue(change.isEnabled());

    assertTrue(isAffected(project.getFile("pom.xml"), change), "Expected change to affect pom.xml");
    Change undo = change.perform(monitor);
    assertNotNull(undo, "Undo Operation");

    assertTrue(hasExclusionSet(editor, ROOT, VALID), "pom has exclusion set");
    assertTrue(hasExclusionSet(editor, ROOT, VALID2), "pom has exclusion set");
  }

  /*
   * A pom with strange name
   */
  @Test
  public void testStrangePomName() throws Exception {
    IProject project = importProjects(EXCLUDE_PATH, new String[] {"noParent/test-pom.xml"},
        new ResolverConfiguration())[0];
    waitForJobsToComplete();

    new FindEditorRunnable(project.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(project.getFile("pom.xml"), new ArtifactKey[] {VALID});
    RefactoringStatus status = refactoring.checkInitialConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkInitialConditions: " + status.toString());

    status = refactoring.checkFinalConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkFinalConditions: " + status.toString());

    Change change = refactoring.createChange(monitor);
    assertTrue(change.isEnabled());

    assertTrue(isAffected(project.getFile("pom.xml"), change), "Expected change to affect test-pom.xml");
    Change undo = change.perform(monitor);
    assertNotNull(undo, "Undo Operation");

    assertTrue(hasExclusionSet(editor, ROOT, VALID), "pom has exclusion set");
  }

  @Test
  public void testCopyDown() throws Exception {
    IProject[] projects = importProjects(EXCLUDE_PATH + "/workspaceParentWithDependency",
        new String[] {"workspaceParentWithDependencyProject/pom.xml", "workspaceParentWithDependencyModule/pom.xml"},
        new ResolverConfiguration());
    waitForJobsToComplete();
    IProject module = getProject(projects, "workspaceParentWithDependencyModule");
    new FindEditorRunnable(module.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(module.getFile("pom.xml"), new ArtifactKey[] {VALID});
    RefactoringStatus status = refactoring.checkInitialConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkInitialConditions: " + status.toString());

    status = refactoring.checkFinalConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkFinalConditions: " + status.toString());

    Change change = refactoring.createChange(monitor);
    assertTrue(change.isEnabled());
    assertTrue(isAffected(module.getFile("pom.xml"), change), "Expected module to be changed");

    Change undo = change.perform(monitor);
    assertNotNull(undo, "Undo Operation");

    assertTrue(hasExclusionSet(module, ROOT, VALID), "project has exclusion set");
  }

  @Test
  public void testPullUp() throws Exception {
    IProject[] projects = importProjects(EXCLUDE_PATH + "/workspaceParent",
        new String[] {"workspaceParentProject/pom.xml", "workspaceParentModule/pom.xml"}, new ResolverConfiguration());
    waitForJobsToComplete();
    IProject module = getProject(projects, "workspaceParentModule");
    IProject project = getProject(projects, "workspaceParentProject");
    new FindEditorRunnable(module.getFile("pom.xml")).open();
    ExcludeArtifactRefactoring refactoring = createRefactoring(module.getFile("pom.xml"), new ArtifactKey[] {VALID},
        project.getFile("pom.xml"));
    RefactoringStatus status = refactoring.checkFinalConditions(monitor);
    assertTrue(status.isOK(), "Expected OK status from checkFinalConditions: " + status.toString());

    Change change = refactoring.createChange(monitor);
    assertTrue(change.isEnabled());
    assertTrue(isAffected(module.getFile("pom.xml"), change), "Expected module to be changed");
    assertTrue(isAffected(project.getFile("pom.xml"), change), "Expected module to be changed");

    Change undo = change.perform(monitor);
    assertNotNull(undo, "Undo Operation");

    assertTrue(hasExclusionSet(project, ROOT, VALID), "project has exclusion set");

  }

  private static ExcludeArtifactRefactoring createRefactoring(IFile pomFile, ArtifactKey[] keys) throws CoreException {
    return createRefactoring(pomFile, keys, pomFile);
  }

  private static ExcludeArtifactRefactoring createRefactoring(IFile pomFile, ArtifactKey[] keys, IFile exclusionPoint)
      throws CoreException {
    ExcludeArtifactRefactoring refactoring = new ExcludeArtifactRefactoring(keys);
    IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create(pomFile, true, monitor);
    ParentGatherer g = new ParentGatherer(facade);
    List<ParentHierarchyEntry> hierarchy = g.getParentHierarchy(monitor);
    refactoring.setHierarchy(hierarchy);

    ParentHierarchyEntry exclusionModel = null;
    for(ParentHierarchyEntry model : hierarchy) {
      if(exclusionPoint.equals(model.getResource())) {
        exclusionModel = model;
        break;
      }
    }

    assertNotNull(exclusionModel, "Exclusion point is not present in project parent hierarchy");

    refactoring.setExclusionPoint(exclusionModel);
    return refactoring;
  }

  private class FindEditorRunnable implements Runnable {
    private IEditorInput editorInput;

    private PartInitException exception;

    FindEditorRunnable(IFile file) {
      editorInput = new FileEditorInput(file);
    }

    @SuppressWarnings("synthetic-access")
    MavenPomEditor open() throws CoreException, InterruptedException {
      if(Display.getDefault().getThread() == Thread.currentThread()) {
        run();
      } else {
        Display.getDefault().syncExec(this);
      }
      if(exception != null) {
        throw new CoreException(exception.getStatus());
      }
      waitForJobsToComplete();
      return editor;
    }

    @Override
    public void run() {
      try {
        IEditorPart editorPart = getActivePage().openEditor(editorInput, "org.eclipse.m2e.editor.MavenPomEditor", true);
        if(editorPart instanceof MavenPomEditor) {
          editor = (MavenPomEditor) editorPart;
          return;
        } else if(editorPart instanceof ErrorEditorPart) {
          ErrorEditorPart errorEditorPart = (ErrorEditorPart) editorPart;
          try {
            Field field = ErrorEditorPart.class.getDeclaredField("error");
            field.setAccessible(true);
            IStatus status = (IStatus) field.get(errorEditorPart);
            this.exception = new PartInitException(status);
            return;
          } catch(NoSuchFieldException | SecurityException | IllegalArgumentException | IllegalAccessException ex) {
            // can't get the cause then...
          }
        }
        this.exception = new PartInitException("invalid editor returned: " + editor);
      } catch(PartInitException e) {
        this.exception = e;
      }
    }
  }

  protected static IWorkbenchPage getActivePage() {
    return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
  }

  protected static IProject getProject(IProject[] projects, String name) {
    for(IProject project : projects) {
      if(project.getName().equals(name)) {
        return project;
      }
    }
    fail("Failed to locate project " + name);
    return null;
  }

  /*
   * Assert that a Change affects the given file
   */
  protected static boolean isAffected(IFile file, Change change) {
    if(change instanceof CompositeChange) {
      IDocument open = getOpenDocument(file);
      for(Change chg : ((CompositeChange) change).getChildren()) {
        if(chg instanceof TextFileChange && file.equals(((TextFileChange) chg).getModifiedElement())) {
          return true;
        } else if(chg instanceof DocumentChange && chg.getModifiedElement().equals(open)) {
          return true;
        }
      }
    }
    return false;
  }

  private static IDocument getOpenDocument(IFile file) {
    IStructuredModel model = StructuredModelManager.getModelManager().getExistingModelForEdit(file);
    if(model != null) {
      return model.getStructuredDocument();
    }
    return null;
  }

  /*
   * Assert the expected message on RefactoringStatus entry.
   */
  protected static boolean hasMessage(String msg, RefactoringStatus status) {
    return Arrays.stream(status.getEntries()).map(RefactoringStatusEntry::getMessage).anyMatch(msg::equals);
  }

  /*
   * The editor has the given exclusion set
   */
  protected static boolean hasExclusionSet(MavenPomEditor editor, final ArtifactKey dependencyKey,
      final ArtifactKey excluded) throws Exception {
    final boolean[] found = new boolean[1];
    found[0] = false;
    performOnDOMDocument(new OperationTuple(editor.getDocument(), document -> {
      Element dep = findChild(findChild(document.getDocumentElement(), DEPENDENCIES), DEPENDENCY,
          childEquals(GROUP_ID, dependencyKey.groupId()), childEquals(ARTIFACT_ID, dependencyKey.artifactId()),
          childEquals(VERSION, dependencyKey.version()));
      if(dep != null) {
        Element exclusion = findChild(findChild(dep, EXCLUSIONS), EXCLUSION,
            childEquals(GROUP_ID, excluded.groupId()), childEquals(ARTIFACT_ID, excluded.artifactId()));
        found[0] = exclusion != null;

      }
    }, true));

    return found[0];
  }

  /*
   * The editor has the given exclusion set
   */
  protected static boolean hasExclusionSet(IProject project, ArtifactKey dependencyKey, ArtifactKey excluded)
      throws Exception {
    Model model = MavenPlugin.getMavenModelManager().readMavenModel(project.getFile("pom.xml"));
    Dependency d = null;
    for(Dependency dep : model.getDependencies()) {
      if(dep.getArtifactId().equals(dependencyKey.artifactId())
          && dep.getGroupId().equals(dependencyKey.groupId())
          && dep.getVersion().equals(dependencyKey.version())) {
        d = dep;
        break;
      }
    }
    if(d == null) {
      return false;
    }
    for(Exclusion ex : d.getExclusions()) {
      if(ex.getArtifactId().equals(excluded.artifactId()) && ex.getGroupId().equals(excluded.groupId())) {
        return true;
      }
    }
    return false;
  }
}
