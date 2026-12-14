package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.ai.AIConfig;
import com.learnsmart.ai.AIProvider;
import com.learnsmart.ai.AIServiceFactory;
import com.learnsmart.ai.AIUnavailableException;
import com.learnsmart.ai.ClaudeAIService;
import com.learnsmart.ai.GeminiAIService;
import com.learnsmart.ai.OfflineAIService;
import com.learnsmart.ai.OpenAICompatibleAIService;
import com.learnsmart.ai.PracticeRequest;
import com.learnsmart.ai.ResilientAIService;
import com.learnsmart.ai.SimulatedAIService;
import com.learnsmart.ai.http.HttpResult;
import com.learnsmart.ai.http.HttpTransport;
import com.learnsmart.ai.http.Json;
import com.learnsmart.models.Difficulty;
import com.learnsmart.questions.Question;
import com.learnsmart.questions.QuestionType;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The real providers, tested with a fake transport: no network and no key needed. */
class HttpAIServiceTest {

    /** Answers busy several times, then succeeds. */
    private static final class BusyThenOk implements HttpTransport {
        private int busyLeft;
        int calls;

        BusyThenOk(int busyAnswers) { busyLeft = busyAnswers; }

        @Override
        public HttpResult post(URI uri, Map<String, String> headers, String body) {
            calls++;
            if (busyLeft-- > 0) return new HttpResult(503, "{\"error\":{\"message\":\"high demand\"}}");
            return new HttpResult(200, geminiAnswer("OK"));
        }
    }

    @Test
    void busyProviderIsTriedAgainAndTheWaitIsReported() {
        BusyThenOk transport = new BusyThenOk(2);
        GeminiAIService gemini = new GeminiAIService(transport, "k", "m");
        List<Integer> waits = new java.util.ArrayList<>();
        List<String> messages = new java.util.ArrayList<>();
        gemini.setWaiter(waits::add);
        gemini.setStatusListener(messages::add);
        assertEquals("OK", gemini.answerQuestion("Hi?", List.of()));
        assertEquals(3, transport.calls);
        assertEquals(List.of(2, 4), waits);
        assertTrue(messages.get(0).contains("busy"), messages.get(0));
    }

    @Test
    void retriesStopAfterFiveTries() {
        BusyThenOk transport = new BusyThenOk(100);
        GeminiAIService gemini = new GeminiAIService(transport, "k", "m");
        List<Integer> waits = new java.util.ArrayList<>();
        gemini.setWaiter(waits::add);
        AIUnavailableException error = assertThrows(AIUnavailableException.class,
                () -> gemini.answerQuestion("Hi?", List.of()));
        assertEquals(4, waits.size(), "5 tries means 4 waits");
        assertEquals(5, transport.calls);
        assertEquals(20, waits.stream().mapToInt(Integer::intValue).sum());
        assertTrue(error.getMessage().contains("overloaded"), error.getMessage());
        assertTrue(error.getMessage().contains("5 times"), error.getMessage());
    }

    @Test
    void wrongKeyIsNotTriedAgain() {
        FakeTransport transport = new FakeTransport(401, "{}");
        GeminiAIService gemini = new GeminiAIService(transport, "bad", "m");
        gemini.setWaiter(seconds -> fail("should not wait"));
        assertThrows(AIUnavailableException.class, () -> gemini.answerQuestion("Hi?", List.of()));
    }

    /** Records the request and returns a prepared answer. */
    private static final class FakeTransport implements HttpTransport {
        private final int status;
        private final String body;
        private final IOException failure;
        URI uri;
        Map<String, String> headers;
        String sent;

        FakeTransport(int status, String body) {
            this.status = status;
            this.body = body;
            this.failure = null;
        }

        FakeTransport(IOException failure) {
            this.status = 0;
            this.body = null;
            this.failure = failure;
        }

        @Override
        public HttpResult post(URI uri, Map<String, String> headers, String body) throws IOException {
            this.uri = uri;
            this.headers = headers;
            this.sent = body;
            if (failure != null) throw failure;
            return new HttpResult(status, this.body);
        }
    }

    private static String geminiAnswer(String text) {
        return "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":" + Json.quote(text) + "}]}}]}";
    }

    private static final String QUESTION_LINES = String.join("\n",
            "Here are your questions:",
            "1. MCQ|SQL|Which clause filters groups?|WHERE;HAVING;ORDER BY;SELECT|B|HAVING filters groups.",
            "- TF|Databases|A primary key can be null.|false|It cannot.",
            "NUM|SQL|How many rows does COUNT(*) return for 3 rows?|3|It counts rows.",
            "MCQ|SQL|Broken line without enough fields|B");

    private static PracticeRequest request(int count) {
        return new PracticeRequest("SQL", Difficulty.INTERMEDIATE, count, List.of());
    }

    @Test
    void geminiRequestAndQuestionsAreParsed() {
        FakeTransport transport = new FakeTransport(200, geminiAnswer(QUESTION_LINES));
        GeminiAIService gemini = new GeminiAIService(transport, "test-key", "gemini-test");
        List<Question> questions = gemini.generateQuestions(request(5));
        assertEquals(3, questions.size(), "the broken line is skipped");
        assertEquals(QuestionType.MULTIPLE_CHOICE, questions.get(0).getType());
        assertTrue(questions.get(0).checkAnswer("B"));
        assertFalse(questions.get(1).checkAnswer("true"));
        assertTrue(questions.get(2).checkAnswer("3"));
        assertTrue(questions.stream().allMatch(q -> q.getTopic().equals("SQL")), "topic is kept");
        assertTrue(transport.uri.toString().endsWith("/models/gemini-test:generateContent"));
        assertEquals("test-key", transport.headers.get("x-goog-api-key"));
        assertFalse(transport.uri.toString().contains("test-key"), "key not in the URL");
        Object sent = Json.parse(transport.sent);
        assertTrue(((String) Json.path(sent, "contents", 0, "parts", 0, "text")).contains("Topic: SQL"));
    }

    @Test
    void questionCountIsRespected() {
        GeminiAIService gemini = new GeminiAIService(new FakeTransport(200, geminiAnswer(QUESTION_LINES)), "k", "m");
        assertEquals(2, gemini.generateQuestions(request(2)).size());
    }

    @Test
    void claudeSummaryIsRead() {
        FakeTransport transport = new FakeTransport(200,
                "{\"content\":[{\"type\":\"text\",\"text\":\"A short summary.\"}]}");
        ClaudeAIService claude = new ClaudeAIService(transport, "secret", ClaudeAIService.DEFAULT_MODEL);
        var note = new com.learnsmart.models.LearningResource(1, "Keys", "Primary keys are unique.",
                "Databases", "Study note", Difficulty.BEGINNER);
        assertEquals("A short summary.", claude.summarizeResource(note));
        assertEquals("secret", transport.headers.get("x-api-key"));
        assertEquals("2023-06-01", transport.headers.get("anthropic-version"));
        assertEquals("claude-haiku-5-5", Json.path(Json.parse(transport.sent), "model"));
    }

    @Test
    void openAICompatibleUsesBearerKeyAndBaseUrl() {
        FakeTransport transport = new FakeTransport(200,
                "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"Hello\"}}]}");
        var groq = new OpenAICompatibleAIService(transport, "gsk", "model-x", "https://api.groq.com/openai/v1/");
        assertEquals("Hello", groq.answerQuestion("Hi?", List.of()));
        assertEquals("https://api.groq.com/openai/v1/chat/completions", transport.uri.toString());
        assertEquals("Bearer gsk", transport.headers.get("Authorization"));
    }

    @Test
    void localServerNeedsNoKeyButOnlineServersDo() {
        FakeTransport transport = new FakeTransport(200,
                "{\"choices\":[{\"message\":{\"content\":\"Local answer\"}}]}");
        var ollama = new OpenAICompatibleAIService(transport, "", "llama3", "http://localhost:11434/v1");
        assertEquals("Local answer", ollama.answerQuestion("Hi?", List.of()));
        assertTrue(transport.headers.isEmpty());
        var online = new OpenAICompatibleAIService(transport, "", "m", null);
        AIUnavailableException error = assertThrows(AIUnavailableException.class,
                () -> online.answerQuestion("Hi?", List.of()));
        assertTrue(error.getMessage().contains("No API key"));
    }

    @Test
    void httpErrorsBecomeUnavailableWithAReadableReason() {
        String body = "{\"error\":{\"message\":\"API key not valid\"}}";
        var rejected = new GeminiAIService(new FakeTransport(401, body), "bad", "m");
        AIUnavailableException error = assertThrows(AIUnavailableException.class,
                () -> rejected.answerQuestion("Hi?", List.of()));
        assertTrue(error.getMessage().contains("rejected"));
        assertTrue(error.getMessage().contains("API key not valid"));
        var limited = new GeminiAIService(new FakeTransport(429, "not json"), "k", "m");
        limited.setWaiter(seconds -> { });
        assertTrue(assertThrows(AIUnavailableException.class,
                () -> limited.answerQuestion("Hi?", List.of())).getMessage().contains("rate limit"));
    }

    @Test
    void networkFailuresAndUnreadableAnswersBecomeUnavailable() {
        var offline = new GeminiAIService(new FakeTransport(new IOException("wrapper",
                new java.net.UnknownHostException("generativelanguage.googleapis.com"))), "k", "m");
        AIUnavailableException network = assertThrows(AIUnavailableException.class,
                () -> offline.answerQuestion("Hi?", List.of()));
        assertTrue(network.getMessage().contains("UnknownHostException"), network.getMessage());
        var slow = new GeminiAIService(new FakeTransport(
                new java.net.http.HttpTimeoutException("request timed out")), "k", "m");
        slow.setWaiter(seconds -> { });
        assertTrue(assertThrows(AIUnavailableException.class,
                () -> slow.answerQuestion("Hi?", List.of())).getMessage().contains("did not answer in time"));
        var garbage = new GeminiAIService(new FakeTransport(200, "<html>"), "k", "m");
        assertThrows(AIUnavailableException.class, () -> garbage.answerQuestion("Hi?", List.of()));
        var noQuestions = new GeminiAIService(new FakeTransport(200, geminiAnswer("Sorry, I cannot.")), "k", "m");
        assertThrows(AIUnavailableException.class, () -> noQuestions.generateQuestions(request(3)));
    }

    @Test
    void resilientServiceFallsBackWhenTheRealProviderFails() {
        var failing = new ClaudeAIService(new FakeTransport(500, "{}"), "k", "m");
        failing.setWaiter(seconds -> { });
        var ai = new ResilientAIService(failing, new OfflineAIService());
        var note = new com.learnsmart.models.LearningResource(1, "Keys", "Primary keys are unique.",
                "Databases", "Study note", Difficulty.BEGINNER);
        assertTrue(ai.summarizeResource(note).startsWith("STUDY GUIDE"));
        assertTrue(ai.usedFallback());
        assertTrue(ai.getLastProblem().contains("HTTP 500"));
    }

    @Test
    void whenTheRealProviderFailsTheSimulatedAiTakesOver() {
        var context = new com.learnsmart.app.AppContext(com.learnsmart.data.SampleData.createSampleStudent());
        context.configureAI(new AIConfig(AIProvider.GEMINI, "", "", ""));   // no key: fails at once
        var note = context.student().getCourses().get(0).getResources().get(0);
        String summary = context.ai().summarizeResource(note);
        assertTrue(context.ai().usedFallback());
        assertEquals(new SimulatedAIService().getName(), context.ai().getFallbackName());
        assertFalse(summary.startsWith("STUDY GUIDE"), "the simulated AI answers, not the fixed text");
        context.configureAI(AIConfig.simulated());
        context.provider().setOnline(false);
        assertTrue(context.ai().summarizeResource(note).startsWith("STUDY GUIDE"));
    }

    @Test
    void geminiDefaultsToTheLighterModel() {
        assertEquals("gemini-3.5-flash-lite", AIConfig.fromEnvironment(Map.of("GEMINI_API_KEY", "k")).model());
        assertTrue(AIProvider.GEMINI.suggestedModels().contains("gemini-3.8-flash"));
    }

    @Test
    void configurationComesFromTheEnvironmentWithoutShowingTheKey() {
        AIConfig none = AIConfig.fromEnvironment(Map.of());
        assertEquals(AIProvider.SIMULATED, none.provider());
        AIConfig gemini = AIConfig.fromEnvironment(Map.of("GEMINI_API_KEY", "abc"));
        assertEquals(AIProvider.GEMINI, gemini.provider());
        assertEquals(GeminiAIService.DEFAULT_MODEL, gemini.model());
        assertEquals("set", gemini.keyStatus());
        AIConfig groq = AIConfig.fromEnvironment(Map.of("GROQ_API_KEY", "g"));
        assertEquals(OpenAICompatibleAIService.DEFAULT_BASE_URL, groq.baseUrl());
    }

    @Test
    void factoryCreatesTheChosenProvider() {
        AIServiceFactory factory = new AIServiceFactory(new FakeTransport(200, "{}"));
        assertTrue(factory.create(AIConfig.simulated()) instanceof SimulatedAIService);
        assertTrue(factory.create(new AIConfig(AIProvider.GEMINI, "k", "", "")) instanceof GeminiAIService);
        assertTrue(factory.create(new AIConfig(AIProvider.CLAUDE, "k", "", "")) instanceof ClaudeAIService);
        assertTrue(factory.create(new AIConfig(AIProvider.OPENAI_COMPATIBLE, "k", "", ""))
                instanceof OpenAICompatibleAIService);
        assertThrows(IllegalArgumentException.class, () -> factory.create(
                new AIConfig(AIProvider.OPENAI_COMPATIBLE, "k", "m", "ftp://example.com")));
    }
}
