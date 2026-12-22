package dev.livingvillages;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** Выбирает одно ограниченное игровое намерение через FunctionGemma и llama.cpp. */
final class ResidentFunctionGemma implements AutoCloseable {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    private static final Pattern NATIVE_CALL = Pattern.compile("<start_function_call>call:([a-z_]+)\\{\\s*}<end_function_call>");
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(4), Thread.ofVirtual().name("Living Villages FunctionGemma").factory());
    private final ResidentModelProcess process = new ResidentModelProcess();
    private final String token = UUID.randomUUID().toString();
    private final Future<URI> startup;

    ResidentFunctionGemma(ResidentVoiceConfig.Model config) {
        startup = worker.submit(() -> {
            try {
                var uri = process.start(config.executable(), config.weights(), "", List.of("--jinja", "--ctx-size", "2048",
                    "--parallel", "1", "--n-gpu-layers", "0", "--threads", Integer.toString(config.threads()), "--api-key", token));
                if (decide(uri, "Do you have food?", "none", false).isEmpty()) throw new IOException("FunctionGemma tool format is unavailable");
                return uri;
            } catch (InterruptedException cancelled) {
                process.close();
                throw cancelled;
            } catch (IOException | RuntimeException startupError) {
                process.close();
                LOG.warn("Resident voice model did not start: {}", startupError.getMessage());
                throw startupError;
            }
        });
    }

    boolean ready() { return startup.state() == Future.State.SUCCESS && process.alive(); }

    boolean failed() {
        return startup.state() == Future.State.FAILED || startup.state() == Future.State.CANCELLED
            || startup.state() == Future.State.SUCCESS && !process.alive();
    }

    Future<ResidentVoiceActions.Intent> submit(String utterance, String shown, boolean foodDiscussed) {
        if (!ready()) return null;
        var followUp = foodFollowUp(utterance, shown, foodDiscussed);
        if (followUp != null) return CompletableFuture.completedFuture(followUp);
        try {
            return worker.submit(() -> decide(startup.resultNow(), utterance, shown, foodDiscussed)
                .orElse(ResidentVoiceActions.Intent.IGNORE));
        } catch (RejectedExecutionException full) {
            return null;
        }
    }

    void cancel(Future<?> request) {
        request.cancel(true);
        if (request instanceof Runnable task) worker.remove(task);
    }

    @Override
    public void close() {
        startup.cancel(true);
        worker.shutdownNow();
        process.close();
    }

    private static ResidentVoiceActions.Intent foodFollowUp(String utterance, String shown, boolean foodDiscussed) {
        String phrase = utterance.strip().toLowerCase(Locale.ROOT).replaceFirst("[.!?…]+$", "");
        return switch (phrase) {
            case "show me food", "show me your food", "покажи еду", "какая еда", "what food do you have" ->
                ResidentVoiceActions.Intent.SHOW_FOOD;
            case "what kind", "which one", "show me", "какая", "какую", "покажи" ->
                foodDiscussed ? ResidentVoiceActions.Intent.SHOW_FOOD : null;
            case "give me one", "can you give me one", "дай одну", "дай один", "дай мне одно" ->
                !shown.equals("none") ? ResidentVoiceActions.Intent.REQUEST_FOOD : null;
            default -> null;
        };
    }

    private Optional<ResidentVoiceActions.Intent> decide(URI uri, String utterance, String shown, boolean foodDiscussed)
            throws IOException, InterruptedException {
        var messages = new JsonArray();
        messages.add(message("system", "Choose one function for a village resident. Food was discussed: " + foodDiscussed
            + ". The last shown food is " + shown
            + ". Choose ignore for unrelated or unclear speech. Never grant items directly. A request for more than one item is not supported."));
        messages.add(message("user", utterance));
        var tools = new JsonArray();
        tool(tools, "check_food", "Check if the resident has food. The player asks about availability or says they are hungry.");
        tool(tools, "show_food", "Show food currently carried by the resident. The player asks what kind of food is available.");
        if (!shown.equals("none")) {
            tool(tools, "request_one_shown_food", "The player explicitly asks to receive one of the previously shown food item.");
        }
        tool(tools, "acknowledge", "Acknowledge thanks or a greeting.");
        tool(tools, "ignore", "Ignore unrelated, unclear or unsupported speech, including requests for multiple items.");
        var body = new JsonObject();
        body.add("messages", messages);
        body.add("tools", tools);
        body.addProperty("tool_choice", "required");
        body.addProperty("parallel_tool_calls", false);
        body.addProperty("temperature", 0);
        body.addProperty("max_tokens", 64);
        var stop = new JsonArray();
        stop.add("<start_function_response>");
        body.add("stop", stop);
        var request = HttpRequest.newBuilder(URI.create(uri + "/v1/chat/completions")).timeout(Duration.ofSeconds(12))
            .header("Content-Type", "application/json").header("Authorization", "Bearer " + token)
            .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
        return parse(process.send(request), !shown.equals("none"));
    }

    private static JsonObject message(String role, String text) {
        var message = new JsonObject();
        message.addProperty("role", role);
        message.addProperty("content", text);
        return message;
    }

    private static void tool(JsonArray tools, String name, String description) {
        var parameters = new JsonObject();
        parameters.addProperty("type", "object");
        parameters.add("properties", new JsonObject());
        parameters.addProperty("additionalProperties", false);
        var function = new JsonObject();
        function.addProperty("name", name);
        function.addProperty("description", description);
        function.add("parameters", parameters);
        var tool = new JsonObject();
        tool.addProperty("type", "function");
        tool.add("function", function);
        tools.add(tool);
    }

    private static Optional<ResidentVoiceActions.Intent> parse(String response, boolean hasShownFood) {
        try {
            var choices = JsonParser.parseString(response).getAsJsonObject().getAsJsonArray("choices");
            if (choices.size() != 1) return Optional.empty();
            var message = choices.get(0).getAsJsonObject().getAsJsonObject("message");
            String name = functionName(message);
            if (name == null) return Optional.empty();
            return Optional.ofNullable(switch (name) {
                case "check_food" -> ResidentVoiceActions.Intent.CHECK_FOOD;
                case "show_food" -> ResidentVoiceActions.Intent.SHOW_FOOD;
                case "request_one_shown_food" -> hasShownFood ? ResidentVoiceActions.Intent.REQUEST_FOOD : null;
                case "acknowledge" -> ResidentVoiceActions.Intent.AGREE;
                case "ignore" -> ResidentVoiceActions.Intent.IGNORE;
                default -> null;
            });
        } catch (RuntimeException malformed) {
            return Optional.empty();
        }
    }

    private static String functionName(JsonObject message) {
        var calls = message.get("tool_calls");
        if (calls != null && !calls.isJsonNull()) {
            var entries = calls.getAsJsonArray();
            if (entries.size() != 1) return null;
            var function = entries.get(0).getAsJsonObject().getAsJsonObject("function");
            var arguments = JsonParser.parseString(function.get("arguments").getAsString()).getAsJsonObject();
            return arguments.isEmpty() ? function.get("name").getAsString() : null;
        }
        var content = message.get("content");
        if (content == null || !content.isJsonPrimitive() || !content.getAsJsonPrimitive().isString()) return null;
        var match = NATIVE_CALL.matcher(content.getAsString().strip());
        return match.matches() ? match.group(1) : null;
    }
}
