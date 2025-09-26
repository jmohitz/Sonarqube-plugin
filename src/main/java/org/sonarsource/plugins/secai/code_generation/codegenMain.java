package org.sonarsource.plugins.secai.code_generation;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import io.github.cdimascio.dotenv.Dotenv;

public class codegenMain {

   static Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();

    // Try .env first, fallback to system env
    private static final String OPEN_AI_API_KEY = getEnvVariable("OPEN_AI_API_KEY");

    private static String getEnvVariable(String key) {
        String value = dotenv.get(key);
        if (value == null || value.isEmpty()) {
            value = System.getenv(key); // fallback to system env (e.g., from Docker)
        }
        if (value == null || value.isEmpty()) {
            throw new RuntimeException("Missing required environment variable: " + key);
        }
        return value;
    }

    public static String runPipeline(String userQuery) throws Exception
    {
        Path workDir = Files.createTempDirectory("secai_codegen_");
        documentProcessor doc = new documentProcessor(workDir);
        cogniCryptRunner cc = new cogniCryptRunner(workDir);
        openAI_LLM llm_obj = new openAI_LLM(OPEN_AI_API_KEY);
        try{
        String context = "";
        Path classpath;
        Path jarpath;
        String processedReport = "";
        Integer iterations = 0;
        Boolean flag = false;
        String generatedCode = "";
        Set<String> rules = new HashSet<>();

        context = doc.readAllCryslRules();
        generatedCode = doc.splitGPTResponse(llm_obj.Generate(userQuery, context));
        doc.saveCodeToJava(generatedCode);
        classpath = cc.compileJavaFile(workDir.resolve("demo.java"));
        jarpath = cc.createJar(classpath);
        cc.runCC(jarpath);
        ++iterations;

        processedReport = doc.processCCReport();
        if (processedReport.equals("No violations detected"))
        {
            System.out.println("No violations detected");
            flag = true;
        }
        else
        {
            context = "";
            context += processedReport;
            rules = doc.cryslViolations(context);
            context += doc.readErrorDescriptions(doc.extractInfo());
            context += doc.readCryslRules(rules);
        }

        if (!flag)
        {
            for(;iterations<4;++iterations)
            {
                generatedCode = doc.splitGPTResponse(llm_obj.GenerateIterations(userQuery, context));
                doc.saveCodeToJava(generatedCode);
                classpath = cc.compileJavaFile(workDir.resolve("demo.java"));
                jarpath = cc.createJar(classpath);
                cc.runCC(jarpath);

                context = "";
                rules.clear();
                processedReport = doc.processCCReport();
                if (processedReport.equals("No violations detected"))
                {
                    System.out.println("No violations detected");
                    flag = true;
                }
                else
                {
                    context += processedReport;
                    rules = doc.cryslViolations(context);
                    context += doc.readErrorDescriptions(doc.extractInfo());
                    context += doc.readCryslRules(rules);
                }
                if (flag) { break; }

            }
        }
        return generatedCode;
        }
        finally {
            
        /* ------------------------------------------------------------ */
        /* 2 · clean up the workspace                                  */
        /* ------------------------------------------------------------ */
        try {
            Files.walk(workDir)
                 .sorted(Comparator.reverseOrder())   // children before parent
                 .map(Path::toFile)
                 .forEach(File::delete);
        } catch (IOException ioEx) {
            // optional: log but don’t mask the original exception
            System.err.println("Could not delete temp dir " + workDir + ": " + ioEx);
        }
    }
    }
    
    
    public static void main(String[] args) throws Exception {
        String finalCode = runPipeline("Write a program to securely encrypt strings");
        System.out.println(finalCode);
    }
}
