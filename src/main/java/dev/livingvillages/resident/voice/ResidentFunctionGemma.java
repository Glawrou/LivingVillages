package dev.livingvillages.resident.voice;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import dev.livingvillages.diagnostics.ResidentDiagnostics;
import dev.livingvillages.village.VillageReputation;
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
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/// Выбирает одно ограниченное игровое намерение через FunctionGemma и llama.cpp.
final class ResidentFunctionGemma implements AutoCloseable {
    record Decision(ResidentVoiceActions.Intent intent, boolean validToolCall, ResidentVoiceCommand command) {}
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    private static final String END_FUNCTION_CALL = "<end_function_call>";
    private static final Pattern NATIVE_CALL = Pattern.compile(
        "<start_function_call>call(?:\\s*:\\s*|\\s+)([a-z_]+)\\s*\\{\\s*}(" + END_FUNCTION_CALL + ")?");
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
                var example = new ResidentVoiceContext(new ResidentGaze.Context(0, null, 0), new VillageReputation.Rating(VillageReputation.MAX));
                if (decide(uri, "Do you have food?", "none", false, example, null).isEmpty())
                    throw new IOException("FunctionGemma tool format is unavailable");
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

    String failureDetail() {
        return startup.state() == Future.State.FAILED ? ResidentDiagnostics.exception(startup.exceptionNow())
            : "reason=model_process_stopped";
    }

    Future<Decision> submit(String utterance, String shown, boolean foodDiscussed, ResidentVoiceContext context) {
        if (!ready()) return null;
        var command = ResidentVoiceCommand.parse(utterance);
        var followUp = fallback(utterance, shown, foodDiscussed, context, command);
        try {
            return worker.submit(() -> {
                var suggested = decide(startup.resultNow(), utterance, shown, foodDiscussed, context, command);
                var intent = followUp == null ? suggested.orElseGet(() -> invalidOrderFallback(command, context)) : followUp;
                return new Decision(intent, suggested.isPresent(), command);
            });
        } catch (RejectedExecutionException full) {
            return null;
        }
    }

    private static ResidentVoiceActions.Intent invalidOrderFallback(ResidentVoiceCommand command, ResidentVoiceContext context) {
        if (command == null) return ResidentVoiceActions.Intent.IGNORE;
        return context.reputation() != null && context.reputation().score() < 0 ? ResidentVoiceActions.Intent.REFUSE
            : ResidentVoiceActions.Intent.COMMAND;
    }

    private static ResidentVoiceActions.Intent fallback(String utterance, String shown, boolean foodDiscussed,
                                                        ResidentVoiceContext context, ResidentVoiceCommand command) {
        if (command != null) return context.usesDefaultTrust() || command.action() == ResidentVoiceCommand.Action.RETURN
            ? ResidentVoiceActions.Intent.COMMAND : null;
        return context.usesDefaultTrust() ? directIntent(utterance, shown, foodDiscussed) : null;
    }

    void cancel(Future<?> request) {
        request.cancel(true);
        if (request instanceof Runnable task) worker.remove(task);
    }

    /// {@inheritDoc}
    @Override
    public void close() {
        startup.cancel(true);
        worker.shutdownNow();
        process.close();
    }

    private static ResidentVoiceActions.Intent directIntent(String utterance, String shown, boolean foodDiscussed) {
        String phrase = utterance.strip().toLowerCase(Locale.ROOT).replaceFirst("[.!?…]+$", "");
        return switch (phrase) {
            case "do you have food", "есть еда", "у тебя есть еда", "есть ли у тебя еда", "у тебя есть что поесть" ->
                ResidentVoiceActions.Intent.CHECK_FOOD;
            case "hello", "hi", "thanks", "thank you", "привет", "здравствуй", "спасибо" -> ResidentVoiceActions.Intent.AGREE;
            case "show me food", "show me your food", "покажи еду", "какая еда", "what food do you have" ->
                ResidentVoiceActions.Intent.SHOW_FOOD;
            case "what kind", "which one", "show me", "какая", "какую", "покажи" ->
                foodDiscussed ? ResidentVoiceActions.Intent.SHOW_FOOD : null;
            case "give me one", "can you give me one", "дай одну", "дай один", "дай мне одно" ->
                !shown.equals("none") ? ResidentVoiceActions.Intent.REQUEST_FOOD : null;
            default -> null;
        };
    }

    private Optional<ResidentVoiceActions.Intent> decide(URI uri, String utterance, String shown, boolean foodDiscussed,
            ResidentVoiceContext context, ResidentVoiceCommand command)
            throws IOException, InterruptedException {
        var messages = new JsonArray();
        String contextText = " Server context: " + context.describe() + ".";
        String reputation = " Village reputation ranges from -1000000000 (hostile) to 1000000000 (trusted).";
        String instruction = command == null ? "Choose one function for a village resident. Food was discussed: " + foodDiscussed
            + ". The last shown food is " + shown + "." + contextText
            + " 'This' refers to the player's sustained gaze target." + reputation + " Consider it when choosing whether to help or refuse."
            + " Choose ignore for unclear speech. Never invent coordinates or grant items."
            : "You are a model that can do function calling with the following functions."
                + contextText + (context.usesDefaultTrust() ? "" : reputation + " Consider reputation when accepting or refusing the request.");
        messages.add(message(command == null ? "system" : "developer", instruction));
        messages.add(message("user", utterance));
        var tools = new JsonArray();
        if (command != null) tool(tools, command.action().tool, command.action().description);
        else {
            tool(tools, "check_food", "Check if the resident has food. The player asks about availability or says they are hungry.");
            tool(tools, "show_food", "Show food currently carried by the resident. The player asks what kind of food is available.");
            if (!shown.equals("none")) tool(tools, "request_one_shown_food", "The player explicitly asks to receive one of the previously shown food item.");
            tool(tools, "acknowledge", "Acknowledge thanks or a greeting.");
            tool(tools, "ignore", "Ignore unrelated, unclear or unsupported speech, including requests for multiple items.");
        }
        if (!context.usesDefaultTrust()) tool(tools, "refuse", "Decline an understood request when the player's village reputation warrants it.");
        var body = new JsonObject();
        body.add("messages", messages);
        body.add("tools", tools);
        body.addProperty("tool_choice", "required");
        body.addProperty("parallel_tool_calls", false);
        body.addProperty("temperature", 0);
        body.addProperty("max_tokens", 64);
        var stop = new JsonArray();
        stop.add(END_FUNCTION_CALL);
        stop.add("<start_function_response>");
        body.add("stop", stop);
        var request = HttpRequest.newBuilder(URI.create(uri + "/v1/chat/completions")).timeout(Duration.ofSeconds(12))
            .header("Content-Type", "application/json").header("Authorization", "Bearer " + token)
            .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
        return parse(process.send(request), !shown.equals("none"), context, command);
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

    private static Optional<ResidentVoiceActions.Intent> parse(String response, boolean hasShownFood, ResidentVoiceContext context,
                                                              ResidentVoiceCommand command) {
        try {
            var choices = JsonParser.parseString(response).getAsJsonObject().getAsJsonArray("choices");
            if (choices.size() != 1) return Optional.empty();
            var choice = choices.get(0).getAsJsonObject();
            var reason = choice.get("finish_reason");
            boolean stopped = reason != null && reason.isJsonPrimitive() && reason.getAsString().equals("stop");
            String name = functionName(choice.getAsJsonObject("message"), stopped);
            if (name == null) return Optional.empty();
            if (name.equals("ignore") && command == null) return Optional.of(ResidentVoiceActions.Intent.IGNORE);
            if (name.equals("refuse") && !context.usesDefaultTrust()) return Optional.of(ResidentVoiceActions.Intent.REFUSE);
            if (command != null) return name.equals(command.action().tool) ? Optional.of(ResidentVoiceActions.Intent.COMMAND) : Optional.empty();
            return Optional.ofNullable(switch (name) {
                case "check_food" -> ResidentVoiceActions.Intent.CHECK_FOOD;
                case "show_food" -> ResidentVoiceActions.Intent.SHOW_FOOD;
                case "request_one_shown_food" -> hasShownFood ? ResidentVoiceActions.Intent.REQUEST_FOOD : null;
                case "acknowledge" -> ResidentVoiceActions.Intent.AGREE;
                default -> null;
            });
        } catch (RuntimeException malformed) {
            return Optional.empty();
        }
    }

    private static String functionName(JsonObject message, boolean stopped) {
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
        return match.matches() && (stopped || match.group(2) != null) ? match.group(1) : null;
    }
}
