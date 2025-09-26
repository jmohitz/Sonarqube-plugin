package org.sonarsource.plugins.secai.utils.jargeneration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;  // ADDED: For creating test POM files
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;   // ADDED: For file operations
import java.nio.file.Path;    // ADDED: For modern file handling
import java.util.ArrayList;
import java.util.concurrent.TimeUnit; // ADDED: For timeout testing

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;     // ADDED: For performance testing
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;  // ADDED: For temporary directory testing
import org.sonarsource.plugins.secai.settings.SecAISettings;
import org.sonarsource.plugins.secai.utils.exceptions.JarGenerationException;
import org.sonarsource.plugins.secai.utils.exceptions.MavenNotFoundException;

import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

@ExtendWith(SystemStubsExtension.class)
class MavenGeneratorTest1 {

    private MavenGenerator mavenGenerator;
    private EnvironmentVariables environmentVariables = new EnvironmentVariables();

    @BeforeEach
    void setUp() throws Exception {
        mavenGenerator = new MavenGenerator();
        JarGenerator.getInstance().setBaseDir(new File("").getAbsolutePath() + "/src/test/files/".replace("/", File.separator));

        System.out.println("BaseDir of JarGen :"+ JarGenerator.getInstance().getBaseDir()); 

        // CHANGED: Enhanced mock setup with BuildSystem
        SecAISettings secAISettings = mock(SecAISettings.class);
        when(secAISettings.getMavenHome()).thenReturn(new String[]{});
        when(secAISettings.getBuildSystem()).thenReturn(BuildSystem.MAVEN); // ADDED: Mock BuildSystem
        resetJarGeneratorSingleton(secAISettings);  // CHANGED: New helper method
    }

    // ========== YOUR ORIGINAL TESTS (WITH IMPROVEMENTS) ==========
    
    @Test
    void testGetGeneratedJarsInitiallyEmpty() {
        // UNCHANGED: Your original test
        assertNotNull(mavenGenerator.getGeneratedJars());
        assertTrue(mavenGenerator.getGeneratedJars().isEmpty());
    }

    @Test
    void testSetAndGetSelectedJar() {
        // UNCHANGED: Your original logic
        mavenGenerator.setSelectedJar("my-custom-jar.jar");
        assertEquals("my-custom-jar.jar", mavenGenerator.getSelectedJar());
        
        // ADDED: Null handling test
        mavenGenerator.setSelectedJar(null);
        assertNull(mavenGenerator.getSelectedJar());
    }

    @Test
    void testFindMavenHomeFromLibraryPath() throws Exception {
        // UNCHANGED: Your original test
        Method method = MavenGenerator.class.getDeclaredMethod("findMavenHome");
        method.setAccessible(true);
        assertDoesNotThrow(() -> method.invoke(mavenGenerator));
    }

    // ========== NEW CRITICAL TESTS ADDED ==========

    @Test
    void testStartThrowsIfNoMavenHome() {
        clearAllMavenSources();
        Exception ex = assertThrows(MavenNotFoundException.class, () -> mavenGenerator.start());
        assertNotNull(ex.getMessage()); // ADDED: Verify exception has message
    }



    // COMPLETELY NEW TEST: Maven build failure scenario
    @Test
    void testStartWithMavenBuildFailure(@TempDir Path tempDir) throws Exception {
        createInvalidMavenProject(tempDir);  // ADDED: Helper method
        setValidMavenHome(tempDir);          // ADDED: Helper method
        setBaseDirInJarGenerator(tempDir.toString()); // ADDED: Helper method

        assertThrows(JarGenerationException.class, () -> mavenGenerator.start());
    }

    // COMPLETELY NEW TEST: Selected jar not found
    @Test
    void testStartWithSelectedJarNotFound(@TempDir Path tempDir) throws Exception {
        createValidMavenProject(tempDir);
        setValidMavenHome(tempDir);
        setBaseDirInJarGenerator(tempDir.toString());
        
        mavenGenerator.setSelectedJar("nonexistent-jar");
        mockSuccessfulMavenOutput(tempDir, "different-jar.jar");
        
        assertThrows(JarGenerationException.class, () -> mavenGenerator.start());
    }

    // COMPLETELY NEW TEST: Non-existent jars filtering
    @Test
    void testGetJarPathsWithNonExistentFiles() throws Exception {
        String fakeOutput = "Building jar: /fake/path/nonexistent.jar\nBUILD SUCCESS";
        Method getJarPaths = MavenGenerator.class.getDeclaredMethod("getJarPaths", String.class);
        getJarPaths.setAccessible(true);
        
        @SuppressWarnings("unchecked")
        ArrayList<String> jars = (ArrayList<String>) getJarPaths.invoke(mavenGenerator, fakeOutput);
        
        assertTrue(jars.isEmpty(), "Should filter out non-existent jars");
        assertTrue(mavenGenerator.getGeneratedJars().isEmpty(), "Generated jars list should be empty");
    }

    // ENHANCED VERSION of your getJarPaths test with @TempDir
    @Test
    void testGetJarPathsWithValidJars(@TempDir Path tempDir) throws Exception {
        // CHANGED: Using @TempDir instead of System.getProperty temp dir
        Path jar1 = tempDir.resolve("test1.jar");
        Path jar2 = tempDir.resolve("test2.jar");
        Files.createFile(jar1);  // CHANGED: Using Files.createFile
        Files.createFile(jar2);
        
        String output = "Building jar: " + jar1.toString() + "\n" +
                       "Building jar: " + jar2.toString() + "\n" +
                       "BUILD SUCCESS";
        
        Method getJarPaths = MavenGenerator.class.getDeclaredMethod("getJarPaths", String.class);
        getJarPaths.setAccessible(true);
        
        @SuppressWarnings("unchecked")
        ArrayList<String> jars = (ArrayList<String>) getJarPaths.invoke(mavenGenerator, output);
        
        assertEquals(2, jars.size());
        assertTrue(jars.contains(jar1.toString().replace("\\", "/")));
        assertTrue(jars.contains(jar2.toString().replace("\\", "/")));
        assertEquals(2, mavenGenerator.getGeneratedJars().size()); // ADDED: Check generatedJars too
    }

    // ENHANCED VERSION of your clean test
    @Test
    void testCleanWithIOException(@TempDir Path tempDir) throws Exception {
        // CHANGED: Using helper method instead of direct field access
        setInvalidMavenHome();
        
        Method clean = MavenGenerator.class.getDeclaredMethod("clean", String.class);
        clean.setAccessible(true);
        
        InvocationTargetException ex = assertThrows(InvocationTargetException.class, 
            () -> clean.invoke(mavenGenerator, tempDir.toString()));
        
        assertTrue(ex.getCause() instanceof RuntimeException);
    }

    // ENHANCED VERSION of your manual cleanup test
    @Test
    void testManualTargetCleanupDeletesFilesButPreservesSonar(@TempDir Path tempDir) throws Exception {
        // CHANGED: Using @TempDir and Files API instead of File API
        Path targetDir = tempDir.resolve("target");
        Path sonarDir = targetDir.resolve("sonar");
        Path deleteDir = targetDir.resolve("classes");
        Path deleteFile = targetDir.resolve("test.jar");
        
        Files.createDirectories(sonarDir);  // CHANGED: Using Files API
        Files.createDirectories(deleteDir);
        Files.createFile(deleteFile);
        
        Method manualCleanup = MavenGenerator.class.getDeclaredMethod("manualTargetCleanup", String.class);
        manualCleanup.setAccessible(true);
        manualCleanup.invoke(mavenGenerator, tempDir.toString());
        
        assertTrue(Files.exists(sonarDir), "Sonar directory should be preserved");      // CHANGED: Files.exists
        assertFalse(Files.exists(deleteDir), "Classes directory should be deleted");
        assertFalse(Files.exists(deleteFile), "Test jar should be deleted");
    }

    // COMPLETELY NEW TEST: Locked files handling
    @Test
    void testManualTargetCleanupHandlesLockedFiles(@TempDir Path tempDir) throws Exception {
        Path targetDir = tempDir.resolve("target");
        Path sonarDir = targetDir.resolve("sonar");
        Path lockedFile = targetDir.resolve("locked.txt");
        
        Files.createDirectories(sonarDir);
        Files.createFile(lockedFile);
        
        // Keep file locked during cleanup attempt
        try (FileOutputStream fos = new FileOutputStream(lockedFile.toFile())) {
            Method manualCleanup = MavenGenerator.class.getDeclaredMethod("manualTargetCleanup", String.class);
            manualCleanup.setAccessible(true);
            
            // Should not throw even with locked file
            assertDoesNotThrow(() -> manualCleanup.invoke(mavenGenerator, tempDir.toString()));
            assertTrue(Files.exists(sonarDir), "Sonar directory should remain");
        }
    }

    // COMPLETELY NEW TEST: Corrupted environment
    @Test
    void testFindMavenHomeWithCorruptedEnvironment() throws Exception {
        environmentVariables.set("MAVEN_HOME", "/invalid/nonexistent/path");
        System.setProperty("java.library.path", "corrupted;path;with;no;maven");
        
        MavenGenerator generator = new MavenGenerator();
        SecAISettings mockSettings = mock(SecAISettings.class);
        when(mockSettings.getMavenHome()).thenReturn(new String[]{"/another/invalid/path"});
        resetJarGeneratorSingleton(mockSettings);
        
        Method method = MavenGenerator.class.getDeclaredMethod("findMavenHome");
        method.setAccessible(true);
        method.invoke(generator);
        
        // Maven home should remain null, causing start() to fail
        assertThrows(MavenNotFoundException.class, () -> generator.start());
    }

    // ENHANCED VERSION of your environment variable test
    @Test
    void testFindMavenHomeViaEnvironmentVariable(@TempDir Path tempDir) throws Exception {
        environmentVariables.set("MAVEN_HOME", tempDir.toString());
        
        MavenGenerator generator = new MavenGenerator();
        SecAISettings mockSettings = mock(SecAISettings.class);
        when(mockSettings.getMavenHome()).thenReturn(new String[]{});
        resetJarGeneratorSingleton(mockSettings);  // CHANGED: Using new helper method
        
        Method method = MavenGenerator.class.getDeclaredMethod("findMavenHome");
        method.setAccessible(true);
        method.invoke(generator);
        
        // ADDED: Verify maven home was actually set
        Field mavenHomeField = MavenGenerator.class.getDeclaredField("mavenHome");
        mavenHomeField.setAccessible(true);
        assertEquals(tempDir.toString(), mavenHomeField.get(generator));
    }

    // COMPLETELY NEW TEST: Missing POM file
    @Test
    void testCreateInvocationRequestWithMissingPomFile() throws Exception {
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        String nonExistentDir = "/completely/nonexistent/path";
        
        Method createRequest = MavenGenerator.class.getDeclaredMethod("createInvocationRequest", 
            ByteArrayOutputStream.class, String.class);
        createRequest.setAccessible(true);
        
        // Should handle missing pom.xml appropriately
        assertThrows(InvocationTargetException.class, 
            () -> createRequest.invoke(mavenGenerator, err, nonExistentDir));
    }

    // COMPLETELY NEW TEST: Performance testing
    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)  // ADDED: Timeout annotation
    void testGetJarPathsWithMassiveOutput() throws Exception {
        // Generate large Maven output to test performance
        StringBuilder massiveOutput = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            massiveOutput.append("Building jar: /tmp/jar").append(i).append(".jar\n");
        }
        massiveOutput.append("BUILD SUCCESS");
        
        Method getJarPaths = MavenGenerator.class.getDeclaredMethod("getJarPaths", String.class);
        getJarPaths.setAccessible(true);
        
        long startTime = System.currentTimeMillis();  // ADDED: Performance measurement
        @SuppressWarnings("unchecked")
        ArrayList<String> jars = (ArrayList<String>) getJarPaths.invoke(mavenGenerator, massiveOutput.toString());
        long duration = System.currentTimeMillis() - startTime;
        
        // Should handle large outputs efficiently (all jars filtered out since files don't exist)
        assertTrue(jars.isEmpty());
        assertTrue(duration < 1000, "Should process large output in reasonable time");
    }

    // COMPLETELY NEW TEST: Multiple jars selection
    @Test
    void testStartWithMultipleJarsSelectsFirst(@TempDir Path tempDir) throws Exception {
        createValidMavenProject(tempDir);
        setValidMavenHome(tempDir);
        setBaseDirInJarGenerator(tempDir.toString());
        
        // Create multiple jars
        Path jar1 = tempDir.resolve("target").resolve("first.jar");
        Path jar2 = tempDir.resolve("target").resolve("second.jar");
        Files.createDirectories(jar1.getParent());
        Files.createFile(jar1);
        Files.createFile(jar2);
        
        mockSuccessfulMavenOutput(tempDir, "first.jar", "second.jar");
        
        String result = mavenGenerator.start();
        assertEquals(jar1.toString().replace("\\", "/"), result);
    }

    // COMPLETELY NEW TEST: Selected jar found
    @Test
    void testStartWithSelectedJarFound(@TempDir Path tempDir) throws Exception {
        createValidMavenProject(tempDir);
        setValidMavenHome(tempDir);
        setBaseDirInJarGenerator(tempDir.toString());
        
        mavenGenerator.setSelectedJar("selected");
        
        Path jar1 = tempDir.resolve("target").resolve("other.jar");
        Path jar2 = tempDir.resolve("target").resolve("selected-1.0.jar");
        Files.createDirectories(jar1.getParent());
        Files.createFile(jar1);
        Files.createFile(jar2);
        
        mockSuccessfulMavenOutput(tempDir, "other.jar", "selected-1.0.jar");
        
        String result = mavenGenerator.start();
        assertEquals(jar2.toString().replace("\\", "/"), result);
    }

    // ========== ALL HELPER METHODS ARE COMPLETELY NEW ==========
    
    // COMPLETELY NEW: Proper singleton reset
    private void resetJarGeneratorSingleton(SecAISettings settings) throws Exception {
        Field instanceField = JarGenerator.class.getDeclaredField("INSTANCE");
        instanceField.setAccessible(true);
        instanceField.set(null, null);
        
        JarGenerator instance = JarGenerator.getInstance(settings);
        Field settingsField = JarGenerator.class.getDeclaredField("secAISettings");
        settingsField.setAccessible(true);
        settingsField.set(instance, settings);
    }
    
    // COMPLETELY NEW: Set base directory
    private void setBaseDirInJarGenerator(String baseDir) throws Exception {
        JarGenerator instance = JarGenerator.getInstance();
        Field baseDirField = JarGenerator.class.getDeclaredField("baseDir");
        baseDirField.setAccessible(true);
        baseDirField.set(instance, baseDir);
    }
    
    // COMPLETELY NEW: Clear Maven sources
    private void clearAllMavenSources() {
        environmentVariables.set("MAVEN_HOME", null);
        System.setProperty("java.library.path", "no;maven;anywhere");
        System.clearProperty("maven.home");
    }
    
    // COMPLETELY NEW: Set valid Maven home
    private void setValidMavenHome(Path tempDir) throws Exception {
        Field mavenHomeField = MavenGenerator.class.getDeclaredField("mavenHome");
        mavenHomeField.setAccessible(true);
        mavenHomeField.set(mavenGenerator, tempDir.toString());
    }
    
    // COMPLETELY NEW: Set invalid Maven home
    private void setInvalidMavenHome() throws Exception {
        Field mavenHomeField = MavenGenerator.class.getDeclaredField("mavenHome");
        mavenHomeField.setAccessible(true);
        mavenHomeField.set(mavenGenerator, "/completely/invalid/maven/home");
    }
    
    // COMPLETELY NEW: Create valid Maven project
    private void createValidMavenProject(Path projectDir) throws IOException {
        Files.createDirectories(projectDir);
        Path pomFile = projectDir.resolve("pom.xml");
        
        try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(pomFile))) {
            writer.println("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
            writer.println("<project xmlns=\"http://maven.apache.org/POM/4.0.0\"");
            writer.println("         xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"");
            writer.println("         xsi:schemaLocation=\"http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd\">");
            writer.println("    <modelVersion>4.0.0</modelVersion>");
            writer.println("    <groupId>test</groupId>");
            writer.println("    <artifactId>test</artifactId>");
            writer.println("    <version>1.0</version>");
            writer.println("</project>");
        }
    }
    
    // COMPLETELY NEW: Create invalid Maven project
    private void createInvalidMavenProject(Path projectDir) throws IOException {
        Files.createDirectories(projectDir);
        Path pomFile = projectDir.resolve("pom.xml");
        
        try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(pomFile))) {
            writer.println("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
            writer.println("<invalid-xml>");
            writer.println("    <this-will-cause-maven-to-fail/>");
            writer.println("</broken>");
        }
    }
    
    // COMPLETELY NEW: Mock successful Maven output
    private void mockSuccessfulMavenOutput(Path tempDir, String... jarNames) throws Exception {
        StringBuilder output = new StringBuilder();
        for (String jarName : jarNames) {
            Path jarPath = tempDir.resolve("target").resolve(jarName);
            output.append("Building jar: ").append(jarPath.toString()).append("\n");
        }
        output.append("BUILD SUCCESS\n");
        
        Method getJarPaths = MavenGenerator.class.getDeclaredMethod("getJarPaths", String.class);
        getJarPaths.setAccessible(true);
        getJarPaths.invoke(mavenGenerator, output.toString());
    }
}
