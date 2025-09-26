package org.sonarsource.plugins.secai.reporting;

import org.sonar.api.batch.fs.InputFile;
import org.sonar.api.batch.sensor.SensorContext;
import org.sonar.api.batch.sensor.issue.NewIssue;
import org.sonar.api.batch.sensor.issue.fix.NewInputFileEdit;
import org.sonar.api.batch.sensor.issue.fix.NewQuickFix;

import java.util.HashMap;
import java.util.Map;

public class QuickFix {

    private final String textEdit;
    private final Location location;
    private final String message;

    public QuickFix(String textEdit, Location location, String message) {
        this.textEdit = textEdit;
        this.location = location;
        this.message = message;
    }

    public Map<String, Object> getAsMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("textEdit", textEdit);
        map.put("message", message);
        map.put("location", location.getAsMap());
        return map;
    }

    /**
     * Report the quickfix to SonarQube.
     * @param inputFile
     * @param issue
     */
    public void report(InputFile inputFile, NewIssue issue) {
        NewQuickFix quickFix = issue.newQuickFix().message(message);
        NewInputFileEdit inputFileEdit = quickFix.newInputFileEdit().on(inputFile);
        inputFileEdit.addTextEdit(inputFileEdit.newTextEdit().withNewText(textEdit).at(location.getTextRange(inputFile)));
        issue.addQuickFix(quickFix.addInputFileEdit(inputFileEdit));
    }

    public String getTextEdit() {
        return textEdit;
    }

    public Location getLocation() {
        return location;
    }

    public String getMessage() {
        return message;
    }
}
