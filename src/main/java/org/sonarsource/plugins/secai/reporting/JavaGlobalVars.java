package org.sonarsource.plugins.secai.reporting;

import org.apache.commons.io.FileUtils;
import sootup.java.core.JavaSootField;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class JavaGlobalVars {

    private static final Map<String, JavaGlobalVars> classMap = new HashMap<>();

    private final Map<String, Location> vars = new HashMap<>();

    public static JavaGlobalVars getGlobalsForClass(String fullyQualifiedName) {
        try {
            if (!classMap.containsKey(fullyQualifiedName)) {
                classMap.put(fullyQualifiedName, new JavaGlobalVars(fullyQualifiedName));
            }

            return classMap.get(fullyQualifiedName);
        } catch (CentralSootUp.NoCentralSootUpInstanceException | IOException e) {
            return null;
        }
    }

    private JavaGlobalVars(String fullyQualifiedName) throws CentralSootUp.NoCentralSootUpInstanceException, IOException {
        CentralSootUp centralSootUp = CentralSootUp.getInstance();
        List<String> contents = FileUtils.readLines(centralSootUp.getFile(fullyQualifiedName), StandardCharsets.UTF_8);
        String filePath = centralSootUp.getPath(fullyQualifiedName);

        int bodyStart = 0;
        while (!contents.get(bodyStart)
                .contains("class " + fullyQualifiedName.substring(fullyQualifiedName.lastIndexOf(".") + 1))) {
            bodyStart++;
        }

        for (JavaSootField field : centralSootUp.getSootClass(fullyQualifiedName).getFields()) {
            String type = field.getType().toString();
            // no fully qualified names, only class names: javax.crypto.Cipher -> Cipher
            type = type.substring(type.lastIndexOf(".") + 1);
            String name = field.getName();

            int line = bodyStart;
            int counter = 0;
            boolean found = false;
            while (!found) {
                if (contents.get(line).matches(".*\\s" + toRegExPattern(type + " " + name) + "[\\s;].*")) {
                    found = true;

                    StringBuilder snippet = new StringBuilder(contents.get(line));
                    boolean lineClosed = snippet.toString().contains(";");
                    boolean openBracket = snippet.lastIndexOf("{") > snippet.lastIndexOf("}");
                    while(!lineClosed || openBracket) {
                        counter++;
                        snippet.append("\n").append(contents.get(line + counter));
                        openBracket = snippet.lastIndexOf("{") > snippet.lastIndexOf("}");
                        lineClosed = snippet.toString().contains("}")
                                ? snippet.lastIndexOf(";") > snippet.lastIndexOf("}")
                                : snippet.toString().contains(";");
                    }
                } else if (line == contents.size() - 1) {
                    break;
                }
                line++;
            }

            vars.put(name, new Location(line, LocaterUtils.skipWhitespaces(contents.get(line - 1), 0, false),
                    line + counter + 1, -1,
                    fullyQualifiedName, filePath));
        }
    }

    /**
     * Changes strings such as "char[] variable" to "char\\s*[\\s*]\\s* variable" to account for alternative spacing.
     * @param s
     * @return
     */
    private String toRegExPattern(String s) {
        s = s.replaceAll("\\[", "\\\\s*\\\\[\\\\s*");
        s = s.replaceAll("\\]", "\\\\s*\\\\]\\\\s*");
        s = s.replaceAll("\\(", "\\\\s*\\\\(\\\\s*");
        s = s.replaceAll("\\)", "\\\\s*\\\\)\\\\s*");
        s = s.replaceAll("\\{", "\\\\s*\\\\{\\\\s*");
        s = s.replaceAll("}", "\\\\s*\\\\}\\\\s*");
        s = s.replaceAll("<", "\\\\s*<\\\\s*");
        s = s.replaceAll(">", "\\\\s*>\\\\s*");
        s = s.replaceAll(",", "\\\\s*,\\\\s*");
        s = s.replaceAll("\\.", "\\\\s*\\\\.\\\\s*");
        s = s.replaceAll(" ", "\\\\s+");
        return s;
    }

    public Location getVariable(String name) {
        return vars.get(name);
    }
}
