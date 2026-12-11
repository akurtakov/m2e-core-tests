package org.eclipse.m2e.tests.mavenarchiver;

import static org.eclipse.m2e.tests.common.MavenProjectHelpers.copyContent;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.importProject;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.importProjects;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.monitor;
import static org.eclipse.m2e.tests.common.MavenProjectHelpers.waitForJobsToComplete;
import static org.eclipse.m2e.tests.common.WorkspaceHelpers.assertNoErrors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IWorkspace;
import org.eclipse.core.resources.IncrementalProjectBuilder;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;

import org.eclipse.m2e.core.MavenPlugin;
import org.eclipse.m2e.core.embedder.ArtifactKey;
import org.eclipse.m2e.core.internal.IMavenConstants;
import org.eclipse.m2e.core.project.IMavenProjectFacade;
import org.eclipse.m2e.core.project.ResolverConfiguration;
import org.eclipse.m2e.tests.common.MavenProjectTest;
import org.eclipse.m2e.tests.conversion.AbstractProjectConversionTestCase;

@MavenProjectTest
public class MavenArchiverTest
{

  private final IWorkspace workspace = ResourcesPlugin.getWorkspace();

  @Test
    public void test001_pomProperties()
        throws Exception
    {
        IProject project =
            importProject( "projects/pomproperties/pomproperties-p001/pom.xml", new ResolverConfiguration() );
        waitForJobsToComplete();

        IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create( project, monitor );
        ArtifactKey key = facade.getArtifactKey();

        IPath pomPath =
            project.getFolder("target/classes/META-INF/maven/" + key.groupId() + "/" + key.artifactId()
                                   + "/pom.xml" ).getFullPath();

        IPath pomPropertiesPath =
            project.getFolder("target/classes/META-INF/maven/" + key.groupId() + "/" + key.artifactId()
                                   + "/pom.properties" ).getFullPath();

        workspace.getRoot().getFile( pomPath ).delete( true, monitor );
        workspace.getRoot().getFile( pomPropertiesPath ).delete( true, monitor );
        project.build( IncrementalProjectBuilder.FULL_BUILD, monitor );

        // pom.xml
        assertTrue(workspace.getRoot().getFile( pomPath ).isAccessible() , pomPath + " is not accessible");

        // standard maven properties
        Properties properties = loadProperties( pomPropertiesPath );
        assertEquals(key.groupId(), properties.getProperty("groupId"));
        assertEquals(key.artifactId(), properties.getProperty("artifactId"));
        assertEquals(key.version(), properties.getProperty("version"));

        // m2e specific properties
        assertEquals( project.getName(), properties.getProperty( "m2e.projectName" ) );
        assertEquals( project.getLocation().toOSString(), properties.getProperty( "m2e.projectLocation" ) );
    }
    
    @Test
    @Disabled("nedds to be adjusted")
    public void testIncrementalBuild() throws Exception {
      IProject project = importProject("projects/pomproperties/pomproperties-p001/pom.xml",
          new ResolverConfiguration());

      IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create(project, monitor);
      ArtifactKey key = facade.getArtifactKey();

      IPath pomPath = project
          .getFolder("target/classes/META-INF/maven/" + key.groupId() + "/" + key.artifactId() + "/pom.xml")
          .getFullPath();

      IPath pomPropertiesPath = project
          .getFolder(
              "target/classes/META-INF/maven/" + key.groupId() + "/" + key.artifactId() + "/pom.properties")
          .getFullPath();

      long pomTimestamp = workspace.getRoot().getFile(pomPath).getModificationStamp();
      long pomPropertiesTimestamp = workspace.getRoot().getFile(pomPropertiesPath).getModificationStamp();

      project.build(IncrementalProjectBuilder.FULL_BUILD, monitor);
      waitForJobsToComplete();
      assertNotEquals(pomTimestamp, workspace.getRoot().getFile(pomPath).getModificationStamp(), pomPath + " hasn't been changed");
      assertNotEquals(pomPropertiesTimestamp, workspace.getRoot().getFile(pomPropertiesPath).getModificationStamp(), pomPropertiesPath + " hasn't been changed");

      pomTimestamp = workspace.getRoot().getFile(pomPath).getModificationStamp();
      pomPropertiesTimestamp = workspace.getRoot().getFile(pomPropertiesPath).getModificationStamp();

      IFile file = null;
      InputStream is = null;
      try {
        is = new ByteArrayInputStream(
            "public class HelloWorld {public static void main(String[] args) {System.out.println(\"Hello, world!\");}}"
                .getBytes());
        file = project.getFile("src/main/java/HelloWorld.java");
        IFolder folder = project.getFolder("src/main/java");
        if(!folder.exists()) {
          folder.create(true, true, null);
        }
        file.create(is, true, monitor);
        project.build(IncrementalProjectBuilder.INCREMENTAL_BUILD, monitor);
        waitForJobsToComplete();
        assertEquals(pomTimestamp, workspace.getRoot().getFile(pomPath).getModificationStamp(), pomPath + " has been changed");
        assertEquals(pomPropertiesTimestamp, workspace.getRoot().getFile(pomPropertiesPath).getModificationStamp(), pomPropertiesPath + " has been changed");

        project.getFile(IMavenConstants.POM_FILE_NAME).touch(monitor);
        project.build(IncrementalProjectBuilder.INCREMENTAL_BUILD, monitor);
        waitForJobsToComplete();
        assertNotEquals(pomTimestamp, workspace.getRoot().getFile(pomPath).getModificationStamp(), pomPath + " hasn't been changed");
        assertNotEquals(pomPropertiesTimestamp, workspace.getRoot().getFile(pomPropertiesPath).getModificationStamp(), pomPropertiesPath + " hasn't been changed");
      } finally {
        if(is != null) {
          try {
            is.close();
          } catch(Exception e) {
          }
        }
        if(file != null && file.exists()) {
          file.delete(true, monitor);
        }
      }
    }

        @Test
    public void test002_jarmanifest()
            throws Exception
    {
        test_jarmanifest("projects/mavenarchiver/mavenarchiver-p001/pom.xml");
    }
    
    public void test_jarmanifest(String pom)
            throws Exception
    {
        IProject project = importProject( pom);
        waitForJobsToComplete();
        assertNoErrors(project);
        IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create( project, monitor );
        ArtifactKey key = facade.getArtifactKey();
        
        IFile manifestFile = project.getFile( "target/classes/META-INF/MANIFEST.MF");
        IPath manifestPath = manifestFile.getFullPath();
        assertTrue(manifestFile.isAccessible() , manifestFile + " is not accessible");

        String manifestContent = getAsString(manifestPath);
        /* We expect something like : 
        Built-By: fbricon
        Build-Jdk: 1.6.0_22
        Specification-Title: mavenarchiver-p001
        Specification-Version: 0.0.1-SNAPSHOT
        Implementation-Title: mavenarchiver-p001
        Implementation-Version: 0.0.1-SNAPSHOT
        Implementation-Vendor-Id: org.eclipse.m2e.tests.mavenarchiver.tests
        Created-By: Maven Integration for Eclipse
        */

        assertTrue(manifestContent.contains("Specification-Version: "), "Specification-Version is missing : "+manifestContent);
        assertTrue(manifestContent.contains("Specification-Title: " + key.artifactId()), "Specification-Title is missing : "+manifestContent);
        assertTrue(manifestContent.contains("Implementation-Title: " + key.artifactId()), "Implementation-Title is missing : "+manifestContent);
        assertTrue(manifestContent.contains("Implementation-Version: " + key.version()), "Implementation-Version is missing : "+manifestContent);
        assertTrue(manifestContent.contains("Created-By: Maven Integration for Eclipse"), "Created-By is missing");
        assertFalse(manifestContent.contains("Class-Path:"), "Classpath: should be missing");
        
        manifestFile.delete(true, monitor);
        project.build( IncrementalProjectBuilder.FULL_BUILD, monitor );

        // Check the manifest is recreated
        assertTrue(workspace.getRoot().getFile( manifestPath ).isAccessible() , manifestPath + " is not accessible");
    }

    @Test
    public void test003_jarmanifest_classpath()
            throws Exception
    {
        IProject[] projects = importProjects( "projects/mavenarchiver/",
				        		new String[]
				        				{
        								"mavenarchiver-p002/pom.xml",
				        				"mavenarchiver-p001/pom.xml"
        								}, 
				        		new ResolverConfiguration());
        waitForJobsToComplete();
        IProject project = projects[0];
        IProject dependency = projects[1];
        
        assertNoErrors(project);
        assertNoErrors(dependency);
        
        assertNotNull( MavenPlugin.getMavenProjectRegistry().create( project, monitor ) );
        assertNotNull( MavenPlugin.getMavenProjectRegistry().create( dependency, monitor ) );
        
        IFile manifestFile = project.getFile( "target/classes/META-INF/MANIFEST.MF");
        IPath manifestPath = manifestFile.getFullPath();
        assertTrue(manifestFile.isAccessible() , manifestFile + " is not accessible");

        String manifestContent = getAsString(manifestPath);

        assertFalse(manifestContent.contains("Specification-Version"), "Specification-Version should be missing : "+manifestContent);
        assertFalse(manifestContent.contains("Implementation-Version"), "Implementation-Version should be missing : "+manifestContent);
        assertTrue(manifestContent.contains("Created-By: Maven Integration for Eclipse"), "Created-By is missing");
        assertFalse(manifestContent.contains("Class-Path:"), "Invalid Classpath: "+manifestContent);
                
        copyContent(project, "pom2.xml", "pom.xml", true);
        project.build( IncrementalProjectBuilder.INCREMENTAL_BUILD, monitor );
        waitForJobsToComplete();
        
        // Check the manifest is updated
        manifestContent = getAsString(manifestPath);
        assertTrue(manifestContent.contains("Class-Path: junit-3.8.1.jar mavenarchiver-p001-0.0.1-SNAPSHOT.jar"), "Invalid Classpath in manifest : " + manifestContent);

        assertTrue(manifestContent.contains("Created-By: My beloved IDE"), "Created-By is invalid");

    }
    
    @Test
    public void test003_ProvidedManifest() throws Exception 
    {
      // against maven-jar-plugin:2.2 which uses plexus-archiver:1.0-alpha-9
      _testProvidedManifest("projects/mavenarchiver/mavenarchiver-p003/pom.xml");
    }
    
    @Test
    public void test005_ProvidedManifest() throws Exception 
    {
      // against maven-jar-plugin:2.4 which uses plexus-archiver:2.1
      _testProvidedManifest("projects/mavenarchiver/mavenarchiver-p005/pom.xml");      
    }

    @Test
    public void test006_mavenjarplugin300()
            throws Exception
    {
        test_jarmanifest("projects/mavenarchiver/mavenarchiver-p006/pom.xml");
    }
    
    @Test
    public void test007_mavenjarplugin301()
            throws Exception
    {
        test_jarmanifest("projects/mavenarchiver/mavenarchiver-p007/pom.xml");
    }
    
    @Test
    public void test008_mavenjarplugin312()
            throws Exception
    {
        test_jarmanifest("projects/mavenarchiver/mavenarchiver-p008/pom.xml");
    }
    
    private void _testProvidedManifest(String pomLocation) throws Exception
    {
    	IProject project = importProject(pomLocation);
        waitForJobsToComplete();
        
        IFile manifestFile = project.getFile("src/main/resources/META-INF/MANIFEST.MF");
        assertTrue(manifestFile.exists(), "The manifest was deleted");
        
        IFile generatedManifestFile = project.getFile("target/classes/META-INF/MANIFEST.MF");
        assertTrue(generatedManifestFile.exists(), "The generated manifest is missing");
        
        IMavenProjectFacade facade = MavenPlugin.getMavenProjectRegistry().create( project, monitor );
        ArtifactKey key = facade.getArtifactKey();
        
        String manifest = AbstractProjectConversionTestCase.getAsString(generatedManifestFile);
        assertTrue(manifest.contains("You know who"), "Built-By is invalid :"+manifest);
        assertTrue(manifest.contains("Implementation-Title: " + key.artifactId()), "Implementation-Title is invalid :" + manifest);
        assertTrue(manifest.contains("Class-Path: custom.jar"), "Invalid Classpath in manifest : " + manifest);
    }
    
    @Test
    public void testMECLIPSEWTP163_ParentMustBeResolved()
            throws Exception
    {
        IProject[] projects = importProjects( "projects/mavenarchiver/parent-contextsession/", 
        									new String[]{"pom.xml", "child-contextsession/pom.xml"}, 
        									new ResolverConfiguration());
        waitForJobsToComplete();
        IProject parent = projects[0];
        IProject child = projects[1];
        assertNoErrors(parent);
        assertNoErrors(child);
        
        IFile generatedManifestFile = child.getFile("target/classes/META-INF/MANIFEST.MF");
        assertTrue(generatedManifestFile.exists(), "The generated manifest is missing");

        IMavenProjectFacade parentFacade = MavenPlugin.getMavenProjectRegistry().create( parent, monitor );
        String parentUrl = parentFacade.getMavenProject( monitor ).getModel().getUrl();

        String manifest = AbstractProjectConversionTestCase.getAsString(generatedManifestFile);
        assertTrue(manifest.contains("Implementation-URL: "+parentUrl), "Implementation-Url is invalid :"+manifest);
    }
    
    @Test
    public void test004_workspaceProjectsInClasspath()
            throws Exception
    {
        IProject[] projects = importProjects( "projects/mavenarchiver/",
				        		new String[]
				        				{
        								"mavenarchiver-p004/pom.xml",
				        				"mavenarchiver-p001/pom.xml"
        								}, 
				        		new ResolverConfiguration());
        waitForJobsToComplete();
        IProject project = projects[0];
        IProject dependency = projects[1];
        
        assertNoErrors(project);
        assertNoErrors(dependency);
        
        assertNotNull( MavenPlugin.getMavenProjectRegistry().create( project, monitor ) );
        assertNotNull( MavenPlugin.getMavenProjectRegistry().create( dependency, monitor ) );
        
        IFile manifestFile = project.getFile( "target/classes/META-INF/MANIFEST.MF");
        IPath manifestPath = manifestFile.getFullPath();
        assertTrue(manifestFile.isAccessible() , manifestFile + " is not accessible");

        String manifestContent = getAsString(manifestPath);

        assertTrue(manifestContent.contains("Class-Path: mavenarchiver-p001-0.0.1-SNAPSHOT.jar"), "Invalid Classpath in manifest : " + manifestContent);
    }

    private Properties loadProperties(IPath aPath) throws CoreException, IOException {
      Properties properties = new Properties();
      try (InputStream contents = workspace.getRoot().getFile(aPath).getContents()) {
        properties.load(contents);
      }
      return properties;
    }

    protected String getAsString(IPath path) throws IOException, CoreException {
      return AbstractProjectConversionTestCase.getAsString(workspace.getRoot().getFile(path));
    }
  }
