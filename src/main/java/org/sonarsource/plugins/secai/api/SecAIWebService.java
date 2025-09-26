package org.sonarsource.plugins.secai.api;

import java.io.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.sonar.api.server.ws.WebService;
import org.sonarsource.plugins.secai.analysis.Analyzer;
import org.sonarsource.plugins.secai.settings.SecAISettings;
import org.sonarsource.plugins.secai.utils.ResourceService;
import org.sonarsource.plugins.secai.code_generation.codegenMain;

public class SecAIWebService implements WebService {

    private static String escapeJson(String s) {  // helper used elsewhere
    return "\"" + s.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n") + "\"";
    }

    @Override
    public void define(Context context) {
        NewController controller = context.createController("api/secai");

        controller.createAction("triggerAnalysis")
                .setHandler((request, response) -> {
                    response.stream().setMediaType("text/event-stream");
                    response.setHeader("Connection", "keep-alive");
                    response.setHeader("Cache-Control", "no-cache");

                    SecAISettings settings = SecAISettings.newInstance(request);
                    Analyzer analyzer = new Analyzer(settings, request);
                    analyzer.runAnalysis(response.stream().output());
                })
                .setDescription("Triggers CogniCrypt analysis for the specified JAR file");

        controller.createAction("getFullSarifReport")
                .setDescription("Returns the full SARIF analysis report from the generated file")
                .setHandler((request, response) -> {
                    try {
                        // Get the report file path
                        ResourceService resourceService = ResourceService.getInstance();

                        String reportPath = resourceService.getReportDirectory();
                        File sarifFile = new File(reportPath, "CryptoAnalysis-Report.json");

                        System.out.println(sarifFile.getAbsolutePath() + " " + sarifFile.exists());

                        if (!sarifFile.exists()) {
                            response.stream().setStatus(404);
                            response.stream().setMediaType("application/json");

                            PrintWriter writer = new PrintWriter(response.stream().output());
                            writer.println("{\"error\": \"SARIF file not found\"}");
                            writer.flush();
                            return;
                        }

                        // Read and return full SARIF file as JSON
                        JsonElement json = JsonParser.parseReader(new FileReader(sarifFile));

                        response.stream().setStatus(200);
                        response.stream().setMediaType("application/json");

                        PrintWriter writer = new PrintWriter(response.stream().output());
                        writer.println(json.toString()); // full SARIF JSON
                        writer.flush();

                    } catch (Exception e) {

                        response.stream().setStatus(404);
                        response.stream().setMediaType("application/json");

                        PrintWriter writer = new PrintWriter(response.stream().output());
                        writer.println("{\"error\": \"Internal server error: " + e.getMessage() + "\"}");
                        writer.flush();
                    }
                });
        
        NewAction run = controller.createAction("runCodeGeneration")
        .setDescription("Run the full SecAI code-generation pipeline")
        .setSince("1.0")
        .setPost(true);

        run.createParam("prompt")               // 1 required parameter
        .setRequired(true)
        .setDescription("Natural-language prompt for the generator");
        
        run.setHandler((req, res) -> {
            String prompt = req.mandatoryParam("prompt");
            try {
                String code = codegenMain.runPipeline(prompt);   // ← your new pipeline

                res.stream().setMediaType("application/json");
                try (PrintWriter out = new PrintWriter(res.stream().output())) {
                    out.printf("{\"code\":%s}", escapeJson(code));   // {"code":"…"}
                }
            } catch (Exception ex) {
                res.stream().setStatus(500);
                res.stream().setMediaType("application/json");
                try (PrintWriter out = new PrintWriter(res.stream().output())) {
                    out.printf("{\"error\":%s}", escapeJson(ex.getMessage()));
                }
            }
        });

        controller.done();
           
    }
}

