package org.sonarsource.plugins.secai.analysis.cognicrypt;

public enum CogniCryptVersion {
    LATEST ("HeadlessJavaScanner-4.2.0-jar-with-dependencies", "4.2.0"),
    FOUR_ONE_ONE ("HeadlessJavaScanner-4.1.1-jar-with-dependencies", "4.1.1"),
    FOUR_ONE_ZERO ("HeadlessJavaScanner-4.1.0-jar-with-dependencies", "4.1.0"),
    FOUR_ZERO_ONE ("HeadlessJavaScanner-4.0.1-jar-with-dependencies", "4.0.1");

    private final String jarName;
    private final String version;

    CogniCryptVersion(String jarName, String version) {
        this.jarName = jarName;
        this.version = version;
    }

    public String jar() {
        return jarName;
    }

    public String version() {
        return version;
    }

    public static CogniCryptVersion getByVersion(String version) {
        for (CogniCryptVersion ccVersion : CogniCryptVersion.values()) {
            if (ccVersion.version().equals(version)) {
                return ccVersion;
            }
        }
        return null;
    }
}
