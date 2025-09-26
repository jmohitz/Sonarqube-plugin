package org.sonarsource.plugins.secai.utils.HelperMethods;

import org.sonarsource.plugins.secai.analysis.cognicrypt.CogniCryptVersion;

import java.io.*;
import java.net.URL;
import java.nio.file.Files;
import java.util.jar.JarFile;


/**
 * NOTE: As this class is Deprecated, there is no need to create TestCases for this core logic!
 */

@Deprecated
public class JarExtraction {

    public String extractCogniCryptJars(String path, String selection) throws IOException {
        String jarPath = null;
        for (CogniCryptVersion ccVersion : CogniCryptVersion.values()) {
            if (ccVersion.version().equals(selection)) {
                jarPath = extractResourceToTemp(path + ccVersion.jar() + ".jar", ccVersion.jar());
            } else {
                extractResourceToTemp(path + ccVersion.jar() + ".jar", ccVersion.jar());
            }
        }
        return jarPath;
    }

    public String extractResourceToTemp(String resourceName, String filename) throws IOException {
        InputStream resourceStream = getClass().getClassLoader().getResourceAsStream(resourceName);
        if (resourceStream == null) {
            throw new FileNotFoundException("Resource not found: " + resourceName);
        }

        System.out.println("resourceStream:- " + resourceStream);

        File tempFile = File.createTempFile(filename, ".jar");
        tempFile.deleteOnExit();

        try (FileOutputStream outStream = new FileOutputStream(tempFile)) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = resourceStream.read(buffer)) != -1) {
                outStream.write(buffer, 0, bytesRead);
            }
        }

        return tempFile.getAbsolutePath();
    }

    public String extractDirectoryToTemp(String resourceDir) throws IOException {
        File tempDir = Files.createTempDirectory("resource-dir-").toFile();
        tempDir.deleteOnExit();

        URL dirURL = getClass().getClassLoader().getResource(resourceDir);
        if (dirURL == null) {
            throw new FileNotFoundException("Resource directory not found: " + resourceDir);
        }

        if (dirURL.getProtocol().equals("jar")) {
            String jarPath = dirURL.getPath().substring(5, dirURL.getPath().indexOf("!"));
            try (JarFile jar = new JarFile(jarPath)) {
                jar.stream()
                        .filter(e -> e.getName().startsWith(resourceDir) && !e.isDirectory())
                        .forEach(e -> {
                            try {
                                File tempFile = new File(tempDir, e.getName().substring(resourceDir.length() + 1));
                                tempFile.getParentFile().mkdirs();
                                try (InputStream is = jar.getInputStream(e);
                                     FileOutputStream fos = new FileOutputStream(tempFile)) {
                                    byte[] buffer = new byte[1024];
                                    int bytesRead;
                                    while ((bytesRead = is.read(buffer)) != -1) {
                                        fos.write(buffer, 0, bytesRead);
                                    }
                                }
                            } catch (IOException ex) {
                                throw new RuntimeException("Failed to extract resource: " + e.getName(), ex);
                            }
                        });
            }
        } else {
            throw new UnsupportedOperationException(
                    "Unsupported protocol for resource directory: " + dirURL.getProtocol());
        }

        return tempDir.getAbsolutePath();
    }
}
