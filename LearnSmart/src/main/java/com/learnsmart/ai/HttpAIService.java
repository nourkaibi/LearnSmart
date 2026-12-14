package com.learnsmart.ai;

import com.learnsmart.ai.http.HttpResult;
import com.learnsmart.ai.http.HttpTransport;
import com.learnsmart.ai.http.Json;
import com.learnsmart.data.QuestionLines;
import com.learnsmart.models.LearningResource;
import com.learnsmart.questions.Question;
import com.learnsmart.questions.QuestionDraft;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Base class of the real AI providers (template method pattern). It writes the
 * prompts, sends them and turns the answers into questions. A subclass only
 * says how its provider's request looks and where the text is in the answer.
 */
public abstract class HttpAIService implements AIService {
    private static final int MAX_NOTE_CHARS = 16000;

    /**
     * Seconds to wait before each new try when the provider is busy: 5 tries in
     * total (20 seconds of waiting). After that, the simulated AI takes over.
     */
    static final int[] RETRY_WAITS = {2, 4, 6, 8};

    /** Waits between tries. Tests replace it so they do not really wait. */
    public interface Waiter {
        void waitSeconds(int seconds) throws InterruptedException;
    }

    private final HttpTransport transport;
    private final String apiKey;
    private final String model;
    private volatile Consumer<String> statusListener = message -> { };
    private volatile Waiter waiter = seconds -> Thread.sleep(seconds * 1000L);

    protected HttpAIService(HttpTransport transport, String apiKey, String model) {
        if (transport == null) throw new IllegalArgumentException("A transport is required.");
        if (model == null || model.isBlank()) throw new IllegalArgumentException("Enter a model name.");
        this.transport = transport;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model.trim();
    }

    protected String getApiKey() { return apiKey; }
    protected String getModel() { return model; }

    /** The provider's name, such as "Google Gemini". */
    protected abstract String providerName();

    /** The address to send the prompt to. */
    protected abstract URI endpoint();

    /** Extra headers, usually the API key. */
    protected abstract Map<String, String> headers();

    /** The JSON request body for one prompt. */
    protected abstract String requestBody(String prompt);

    /** The generated text inside the parsed JSON answer, or null if it is missing. */
    protected abstract String extractText(Object json);

    /** Receives messages such as "Gemini is busy, trying again in 10 s". */
    @Override
    public void setStatusListener(Consumer<String> listener) {
        this.statusListener = listener == null ? message -> { } : listener;
    }

    public void setWaiter(Waiter waiter) {
        if (waiter != null) this.waiter = waiter;
    }

    /** False if the provider cannot work without a key. */
    protected boolean needsKey() { return true; }

    @Override
    public String getName() { return providerName() + " (" + model + ")"; }

    // ---------- the three AI tasks ----------

    @Override
    public List<Question> generateQuestions(PracticeRequest request) {
        String reply = complete(questionPrompt(request));
        List<Question> questions = new ArrayList<>();
        for (String raw : reply.split("\\R")) {
            String line = raw.replaceAll("^[\\s`*>-]*(\\d+[.)]\\s*)?", "").trim();
            if (!QuestionLines.isQuestionLine(line)) continue;
            try {
                QuestionDraft d = QuestionLines.parse(line);
                // Keep the requested topic so recommendations can find matching notes.
                questions.add(new QuestionDraft(d.type(), request.topic(), d.text(), d.options(),
                        d.answer(), d.explanation(), d.points()).build());
            } catch (IllegalArgumentException ignored) {
                // skip a badly formed line and keep the others
            }
            if (questions.size() == request.count()) break;
        }
        if (questions.isEmpty())
            throw new AIUnavailableException(providerName() + " answered, but no question could be read.");
        return questions;
    }

    /** Long lectures are cut to this many characters before they are sent. */
    static final int MAX_SOURCE_CHARS = 24000;

    @Override
    public String summarizeResource(LearningResource resource) {
        if (resource == null) throw new IllegalArgumentException("Please choose a resource.");
        String content = resource.getContent();
        if (content.length() > MAX_SOURCE_CHARS) content = content.substring(0, MAX_SOURCE_CHARS);
        String instructions = content.length() < 1500
                ? "Summarise this study note for a university student in at most 4 short"
                  + " sentences, then give one tip on how to revise it. Plain text, no markdown."
                : "Summarise this lecture for a university student. Plain text, no markdown."
                  + " Use exactly these sections: MAIN IDEA (2 sentences), KEY POINTS (5 to 8 lines"
                  + " starting with '- '), KEY TERMS (term: short definition, one per line),"
                  + " and REVISION TIP (1 sentence).";
        return complete(instructions + "\n\nTitle: " + resource.getTitle() + "\nTopic: "
                + resource.getTopic() + "\n\n" + content);
    }

    @Override
    public String answerQuestion(String question, List<LearningResource> notes) {
        if (question == null || question.isBlank())
            throw new IllegalArgumentException("Type a question first.");
        StringBuilder prompt = new StringBuilder("You are a patient study assistant for a"
                + " university student. Answer the question in at most 6 sentences, plain text,"
                + " no markdown. Use the student's notes below when they are relevant and say"
                + " so; if they do not cover the question, answer from general knowledge.\n\n");
        appendNotes(prompt, notes);
        return complete(prompt.append("\nQuestion: ").append(question.trim()).toString());
    }

    @Override
    public com.learnsmart.models.MindMapNode generateMindMap(String title, String content) {
        String text = content.length() > MAX_SOURCE_CHARS ? content.substring(0, MAX_SOURCE_CHARS) : content;
        String reply = complete("Make a mind map of this study material for a university student."
                + " Reply with an indented outline only: first line = the main idea (max 6 words),"
                + " then 4 to 7 branches written as '- branch', each with 2 to 4 details written as"
                + " '  - detail' (two spaces before the dash). Short phrases of at most 6 words."
                + " No other text.\n\nTitle: " + title + "\n\n" + text);
        com.learnsmart.models.MindMapNode root = MindMapOutline.parse(reply, title);
        if (root == null) throw new AIUnavailableException(providerName() + " answered, but no mind map could be read.");
        return root;
    }

    String questionPrompt(PracticeRequest request) {
        String topic = QuestionLines.clean(request.topic());
        StringBuilder prompt = new StringBuilder()
                .append("Write exactly ").append(request.count())
                .append(" practice questions for a university student.\n")
                .append("Topic: ").append(topic).append('\n')
                .append("Difficulty: ").append(request.difficulty()).append('\n')
                .append("Reply with the questions only, one per line, using exactly these formats:\n")
                .append("MCQ|").append(topic).append("|question|option 1;option 2;option 3;option 4|correct letter A-D|short explanation\n")
                .append("TF|").append(topic).append("|statement|true or false|short explanation\n")
                .append("NUM|").append(topic).append("|question with a numeric answer|the number only|short explanation\n")
                .append("Never use the characters | or ; inside a text. Mix the types."
                        + " Each question must have one clearly correct answer.\n");
        appendNotes(prompt, request.topicNotes());
        return prompt.toString();
    }

    private static void appendNotes(StringBuilder prompt, List<LearningResource> notes) {
        if (notes.isEmpty()) return;
        prompt.append("\nThe student's notes (base the questions on them):\n");
        int used = 0;
        for (LearningResource note : notes) {
            String entry = "- " + note.getTitle() + ": " + note.getContent() + "\n";
            if (used + entry.length() > MAX_NOTE_CHARS) {
                prompt.append(entry, 0, Math.max(0, MAX_NOTE_CHARS - used));
                break;
            }
            prompt.append(entry);
            used += entry.length();
        }
    }

    // ---------- sending ----------

    /** Sends a prompt and returns the generated text. Every failure becomes AIUnavailableException. */
    protected String complete(String prompt) {
        if (needsKey() && apiKey.isEmpty())
            throw new AIUnavailableException("No API key is set for " + providerName() + ".");
        for (int attempt = 0; ; attempt++) {
            HttpResult result = send(prompt, attempt);
            if (result != null && result.isSuccess()) return read(result);
            boolean busy = result == null || isTemporary(result.status());
            if (!busy || attempt >= RETRY_WAITS.length) {
                if (result == null)
                    throw new AIUnavailableException(providerName() + " did not answer in time,"
                            + " even after " + (RETRY_WAITS.length + 1) + " tries.");
                throw new AIUnavailableException(describeError(result)
                        + (busy ? " Tried " + (RETRY_WAITS.length + 1) + " times." : ""));
            }
            int seconds = RETRY_WAITS[attempt];
            statusListener.accept(providerName() + " is busy" + (result == null ? ""
                    : " (HTTP " + result.status() + ")") + ". Trying again in " + seconds
                    + " s (try " + (attempt + 2) + " of " + (RETRY_WAITS.length + 1) + ")...");
            try {
                waiter.waitSeconds(seconds);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new AIUnavailableException("The request was interrupted.", ex);
            }
        }
    }

    /** Sends once. Returns null after a timeout, so that it can be tried again. */
    private HttpResult send(String prompt, int attempt) {
        try {
            return transport.post(endpoint(), headers(), requestBody(prompt));
        } catch (java.net.http.HttpTimeoutException ex) {
            return null;
        } catch (IOException ex) {
            throw new AIUnavailableException("Could not reach " + providerName()
                    + ". Check the internet connection, VPN, proxy or antivirus. Details: "
                    + describeNetworkProblem(ex), ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AIUnavailableException("The request was interrupted.", ex);
        }
    }

    /** Busy or overloaded answers that usually work again after a short wait. */
    static boolean isTemporary(int status) {
        return status == 429 || status == 500 || status == 502 || status == 503 || status == 504;
    }

    private String read(HttpResult result) {
        try {
            String text = extractText(Json.parse(result.body()));
            if (text == null || text.isBlank())
                throw new AIUnavailableException(providerName() + " returned an empty answer.");
            return text.trim();
        } catch (IllegalArgumentException ex) {
            throw new AIUnavailableException(providerName() + " returned an answer that could not be read.", ex);
        }
    }

    /** The technical reason of a network failure, such as "UnknownHostException: ..." */
    static String describeNetworkProblem(Throwable ex) {
        Throwable root = ex;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        String message = root.getMessage() == null ? "" : ": " + root.getMessage();
        return root.getClass().getSimpleName() + message;
    }

    private String describeError(HttpResult result) {
        String detail = "";
        try {
            Object message = Json.path(Json.parse(result.body()), "error", "message");
            if (message instanceof String text && !text.isBlank())
                detail = " " + (text.length() > 200 ? text.substring(0, 200) + "..." : text);
        } catch (IllegalArgumentException ignored) {
            // the body was not JSON; the status code is enough
        }
        String reason = switch (result.status()) {
            case 401, 403 -> "The API key was rejected.";
            case 404 -> "Model \"" + model + "\" was not found.";
            case 429 -> "The rate limit or daily quota was reached.";
            case 503 -> "The model is overloaded right now.";
            default -> result.status() >= 500 ? "The provider has a problem."
                    : "The request was refused.";
        };
        return providerName() + ": " + reason + " (HTTP " + result.status() + ")" + detail;
    }

    /** Joins the "text" fields of a list of parts. */
    protected static String joinTexts(Object parts) {
        if (!(parts instanceof List<?> list)) return null;
        StringBuilder text = new StringBuilder();
        for (Object part : list)
            if (Json.path(part, "text") instanceof String s) text.append(s);
        return text.toString();
    }
}
