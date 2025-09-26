package org.sonarsource.plugins.secai.connectorapi;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

//import com.fasterxml.jackson.core.JsonProcessingException;
//import com.fasterxml.jackson.databind.ObjectMapper;

public class GPTApiConnector {

    // when this program works make this key secret...
    private static final String OPEN_AI_API_KEY = "${{secrets.API_KEY_FOR_CHAT_GPT}}";
    private static final String OPEN_AI_API_URL = "https://api.openai.com/v1/chat/completions";



    /**
     * POSTs a prompt to the OpenAI ChatGPT API and returns the response
     * @param prompt To send to ChatGPT api
     * @return The response from the ChatGPT API
     * @throws IOException If an error occurs while sending the request, thrown because of the possible connection issue or the API key issue
     */

    public static String postToChatgpt(String prompt) throws IOException {
        // Create the JSON payload
        String jsonPayload = "{\n" +
                "  \"model\": \"gpt-4\",\n" +
                "  \"messages\": [\n" +
                "    {\"role\": \"system\", \"content\": \"You are a helpful assistant that provides solutions to cryptographic API misuse.\"},\n" +
                "    {\"role\": \"user\", \"content\": \"" + escapeJson(prompt) + "\"}\n" +
                "  ]\n" +
                "}";

        // Open connection
        URL url = new URL(OPEN_AI_API_URL);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();


        try {
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Authorization", "Bearer " + OPEN_AI_API_KEY);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);

        // Write JSON payload to request body
        try (OutputStream os = connection.getOutputStream()) {
            os.write(jsonPayload.getBytes());
            os.flush();
        }

        // Read the response
        int responseCode = connection.getResponseCode();
        InputStream inputStream = (responseCode >= 200 && responseCode < 300) ? connection.getInputStream() : connection.getErrorStream();
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            response.append(line);
        }
        reader.close();

        return response.toString();
        } 
        
        finally {
            connection.disconnect();
        }
        
    }


    // Escapes special characters in a string for JSON for safe prompt inclusion for processing
    private static String escapeJson(String input) {
        return input.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }


}
