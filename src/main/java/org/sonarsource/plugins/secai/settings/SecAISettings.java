package org.sonarsource.plugins.secai.settings;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.sonar.api.config.Configuration;
import org.sonar.api.server.ws.Request;
import org.sonarqube.ws.Settings;
import org.sonarqube.ws.client.WsClient;
import org.sonarqube.ws.client.WsClientFactories;
import org.sonarqube.ws.client.settings.ValuesRequest;
import org.sonarsource.plugins.secai.analysis.AnalysisTool;
import org.sonarsource.plugins.secai.features.ai.AIModel;
import org.sonarsource.plugins.secai.utils.jargeneration.BuildSystem;

public class SecAISettings {

    private static SecAISettings INSTANCE;

    private BuildSystem buildSystem;
    private String[] mavenHome;
    private String projectKey;
    private ArrayList<AnalysisTool> tools = new ArrayList<>();
    private AIModel aiModel;
    private int iterations;
    private String ccMessageType;

    private SecAISettings(Configuration config) {
        buildSystem = BuildSystem.valueOf(config.get("sonar.secai.build.system").orElse("AUTO"));
        String[] mavenArr = config.getStringArray("sonar.secai.maven.home");
        mavenHome = (mavenArr != null) ? mavenArr : new String[0];
        projectKey = config.get("sonar.projectKey").orElse("UNKNOWN_PROJECT");
        String[] toolArr = config.getStringArray("sonar.secai.tools");
        if (toolArr != null) {
            for (String entry : toolArr) {
                tools.add(AnalysisTool.getByDisplayName(entry));
            }
        }
        aiModel = AIModel.getByDisplayName(config.get("sonar.secai.ai.model").orElse("ChatGPT 4"));
        iterations = Integer.parseInt(config.get("sonar.secai.ai.iterations").orElse("2"));
        ccMessageType = config.get("sonar.secai.cognicrypt.messages").orElse("Shortened");
    }

    private SecAISettings(Request request) {
        projectKey = getProjectKey(request);
        WsClient wsClient = WsClientFactories.getLocal().newClient(request.localConnector());
        Settings.ValuesWsResponse valuesWsResponse = wsClient.settings()
                .values(new ValuesRequest().setComponent(projectKey));

        for (Settings.Setting setting : valuesWsResponse.getSettingsList()) {
            switch (setting.getKey()) {
                case "sonar.secai.build.system":
                    buildSystem = BuildSystem.valueOf(Optional.ofNullable(setting.getValue()).orElse("AUTO"));
                    break;
                case "sonar.secai.maven.home":
                    List<String> values = new ArrayList<>();
                    for (int i = 0; i < setting.getValues().getValuesCount(); i++) {
                        values.add(setting.getValues().getValues(i));
                    }
                    mavenHome = values.toArray(new String[0]);
                    break;
                case "sonar.secai.tools":
                    for (int i = 0; i < setting.getValues().getValuesCount(); i++) {
                        AnalysisTool tool = AnalysisTool.getByDisplayName(setting.getValues().getValues(i));
                        if (!tools.contains(tool)) {
                            tools.add(tool);
                        }
                    }
                    break;
                case "sonar.secai.ai.model":
                    aiModel = AIModel.getByDisplayName(Optional.ofNullable(setting.getValue()).orElse("ChatGPT 4"));
                    break;
                case "sonar.secai.ai.iterations":
                    try {
                        iterations = Integer.parseInt(Optional.ofNullable(setting.getValue()).orElse("2"));
                    } catch (NumberFormatException e) {
                        iterations = 1;
                    }
                    break;
                case "sonar.secai.cognicrypt.messages":
                    ccMessageType = Optional.ofNullable(setting.getValue()).orElse("Shortened");
                    break;
            }
        }
        // Defensive defaulting for missing settings
        if (buildSystem == null) buildSystem = BuildSystem.AUTO;
        if (mavenHome == null) mavenHome = new String[0];
        if (aiModel == null) aiModel = AIModel.getByDisplayName("ChatGPT 4");
        if (ccMessageType == null) ccMessageType = "Shortened";
    }

    public static SecAISettings newInstance(Configuration configuration) {
        INSTANCE = new SecAISettings(configuration);
        return INSTANCE;
    }

    public static SecAISettings newInstance(Request request) {
        INSTANCE = new SecAISettings(request);
        return INSTANCE;
    }

    public static SecAISettings getInstance() {
        return INSTANCE;
    }

    public BuildSystem getBuildSystem() {
        return buildSystem;
    }

    public String[] getMavenHome() {
        return mavenHome;
    }

    public String getProjectKey() {
        return projectKey;
    }

    public ArrayList<AnalysisTool> getTools() {
        return tools;
    }

    public AIModel getAiModel() {
        return aiModel;
    }

    public int getIterations() {
        return iterations;
    }

    public String getCcMessageType() {
        return ccMessageType;
    }

    /**
     * Derives the projectKey from the Request.
     * @param request Request
     * @return projectKey
     */
    public String getProjectKey(Request request) {
        String projectKey = request.getHeaders().get("referer");
        projectKey = projectKey.substring(projectKey.indexOf("id=") + 3);
        return URLDecoder.decode(projectKey.split("&")[0], StandardCharsets.UTF_8);
    }
}
