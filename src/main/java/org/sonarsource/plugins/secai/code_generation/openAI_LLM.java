package org.sonarsource.plugins.secai.code_generation;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.chat.ChatModel;

public class openAI_LLM {

    private final ChatModel model;

    public openAI_LLM(String apiKey) {
        if (apiKey == null || apiKey.isBlank())
        {
            throw new IllegalStateException("OPEN_AI_API_KEY not set");
        }
        this.model = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName("gpt-4o")
                .temperature(0.2)
                .build();
    }

    public String Generate(String query, String context)
    {
        String prompt = """
        You are a Java Cryptographic Architecture developer.
        
        Your task:
        - Create a secure Java class based on the following user request.
        - The class must be valid, compile without errors, and follow best practices in cryptography.
        - Use only Java for all tasks. Do not include any other language.
        - Ensure the code complies with secure programming principles (e.g., strong keys, secure cipher modes).
        - Class name must be: demo
        - Do not include any text explanations.
        - Only generate a single, standalone Java file.
        Query: %s
        
        Cognicrypt, a static analysis tool which specializes in cryptograhpy uses 51 CrySL rules to ensure that any code is
        compliant with security standards. Using these rules generate your code such that it is secure.
        Ensure all the rules are followed

        All 51 CrySL rules: %s

        """.formatted(query, context);
        String response = model.chat(prompt);
        return response;
    }

    public String GenerateIterations(String previous, String context)
    {
        String prompt = """
        You are a Java Cryptographic Architecture expert.

        Task:
        You previously generated a Java class. However, CrySL-based static analysis (using CogniCrypt) has reported security violations.

        Your goal is to:
        - Fix **all reported issues** in the code below.
        - Follow the CrySL rules mentioned in the context.
        - Use the error description to inform how to proceed further
        - Ensure the revised code is fully compliant with Java cryptographic standards.
        - Do not modify functionality unrelated to the violations unless required for security.
        - Only generate one valid, standalone Java file with class name: demo.
        - Do not generate any text explanations.
        Previously generated code:
        %s

        Violation and rule context:
        %s
        """.formatted(previous, context);
        String response = model.chat(prompt);
        return response;
    }

}
