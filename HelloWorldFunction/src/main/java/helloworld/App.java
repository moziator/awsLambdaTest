package helloworld;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Handler for requests to Lambda function.
 */
public class App implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    public APIGatewayProxyResponseEvent handleRequest(final APIGatewayProxyRequestEvent input, final Context context) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("X-Custom-Header", "application/json");

        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent()
                .withHeaders(headers);
        try {
            final String pageContents = this.getPageContents("https://checkip.amazonaws.com");

            // Build a richer response body with request details and timestamp
            Map<String, Object> body = new HashMap<>();
            // Personalized greeting: prefer querystring 'name' if provided
            String greeting = "hello world";
            if (input != null && input.getQueryStringParameters() != null) {
                String nameParam = input.getQueryStringParameters().get("name");
                if (nameParam != null && !nameParam.trim().isEmpty()) {
                    greeting = String.format("hello buddy %s", nameParam.trim());
                }
            }
            body.put("message", greeting);
            body.put("location", pageContents != null ? pageContents.trim() : null);
            body.put("timestamp", Instant.now().toString());
            if (input != null) {
                body.put("path", input.getPath());
                body.put("queryStringParameters", input.getQueryStringParameters());
                body.put("requestHeaders", input.getHeaders());
                body.put("requestBody", input.getBody());
            }

            ObjectMapper mapper = new ObjectMapper();
            String output = mapper.writeValueAsString(body);

            return response
                    .withStatusCode(200)
                    .withBody(output);
        } catch (Exception e) {
            // Log to CloudWatch via the provided context logger if available
            if (context != null) {
                context.getLogger().log("Error in handler: " + e.getMessage());
            }
            return response
                    .withBody("{\"error\":\"internal server error\"}")
                    .withStatusCode(500);
        }
    }

    private String getPageContents(String address) throws IOException{
        URL url = new URL(address);
        try(BufferedReader br = new BufferedReader(new InputStreamReader(url.openStream()))) {
            return br.lines().collect(Collectors.joining(System.lineSeparator()));
        }
    }
}