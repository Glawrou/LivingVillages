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
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** Выбирает одно ограниченное игровое намерение через FunctionGemma и llama.cpp. */
final class ResidentFunctionGemma implements AutoCloseable {
    record Decision(ResidentVoiceActions.Intent intent, boolean validToolCall) {}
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
                var example = new ResidentVoiceContext(new ResidentGaze.Context(0, null, 0), new VillageReputation.Rating(VillageReputation.MAX));
                if (decide(uri, "Do you have food?", "none", false, example).isEmpty())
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
        var followUp = context.usesDefaultTrust() ? directIntent(utterance, shown, foodDiscussed) : null;
        try {
            return worker.submit(() -> {
                var suggested = decide(startup.resultNow(), utterance, shown, foodDiscussed, context);
                var intent = followUp == null ? suggested.orElse(ResidentVoiceActions.Intent.IGNORE) : followUp;
                return new Decision(intent, suggested.isPresent());
            });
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

    private static ResidentVoiceActions.Intent directIntent(String utterance, String shown, boolean foodDiscussed) {
        String phrase = utterance.strip().toLowerCase(Locale.ROOT).replaceFirst("[.!?…]+$", "");
        return switch (phrase) {
            case "show me food", "show me your food", "покажи еду", "какая еда", "what food do you have" ->
                ResidentVoiceActions.Intent.SHOW_FOOD;
            case "what kind", "which one", "show me", "какая", "какую", "покажи" ->
                foodDiscussed ? ResidentVoiceActions.Intent.SHOW_FOOD : null;
            case "give me one", "can you give me one", "дай одну", "дай один", "дай мне одно" ->
                !shown.equals("none") ? ResidentVoiceActions.Intent.REQUEST_FOOD : null;
            case "break this block", "cut this block", "cut down this block", "chop this block", "chop down this block",
                "сломай этот блок", "сруби этот блок" ->
                ResidentVoiceActions.Intent.BREAK_TARGET;
            case "cut down this tree", "cut this tree", "chop down this tree", "chop this tree", "fell this tree",
                "сруби это дерево", "спили это дерево" ->
                ResidentVoiceActions.Intent.FELL_TARGET;
            default -> null;
        };
    }

    private Optional<ResidentVoiceActions.Intent> decide(URI uri, String utterance, String shown, boolean foodDiscussed,
            ResidentVoiceContext context)
            throws IOException, InterruptedException {
        var messages = new JsonArray();
        messages.add(message("system", "Choose one function for a village resident. Food was discussed: " + foodDiscussed
            + ". The last shown food is " + shown + ". Server context: " + context.describe()
            + ". 'This' refers to the player's sustained gaze target. Village reputation ranges from -1000000000 (hostile)"
            + " to 1000000000 (trusted). Consider it when choosing whether to help or refuse."
            + " Choose ignore for unclear speech. Never invent coordinates or grant items."));
        messages.add(message("user", utterance));
        var tools = new JsonArray();
        tool(tools, "check_food", "Check if the resident has food. The player asks about availability or says they are hungry.");
        tool(tools, "show_food", "Show food currently carried by the resident. The player asks what kind of food is available.");
        if (!shown.equals("none")) {
            tool(tools, "request_one_shown_food", "The player explicitly asks to receive one of the previously shown food item.");
        }
        if (context.gaze().canBreak()) tool(tools, "break_gazed_block", "Break the single block the player looked at, when explicitly requested.");
        if (context.gaze().canFell()) tool(tools, "fell_gazed_tree", "Fell the tree the player looked at, when explicitly requested.");
        if (!context.usesDefaultTrust()) tool(tools, "refuse", "Decline an understood request when the player's village reputation warrants it.");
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
        return parse(process.send(request), !shown.equals("none"), context);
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

    private static Optional<ResidentVoiceActions.Intent> parse(String response, boolean hasShownFood, ResidentVoiceContext context) {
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
                case "break_gazed_block" -> context.gaze().canBreak() ? ResidentVoiceActions.Intent.BREAK_TARGET : null;
                case "fell_gazed_tree" -> context.gaze().canFell() ? ResidentVoiceActions.Intent.FELL_TARGET : null;
                case "acknowledge" -> ResidentVoiceActions.Intent.AGREE;
                case "refuse" -> context.usesDefaultTrust() ? null : ResidentVoiceActions.Intent.REFUSE;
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
