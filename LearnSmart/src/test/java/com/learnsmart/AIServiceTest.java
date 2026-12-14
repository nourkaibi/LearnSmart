package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.ai.AIUnavailableException;
import com.learnsmart.ai.OfflineAIService;
import com.learnsmart.ai.PracticeRequest;
import com.learnsmart.ai.ResilientAIService;
import com.learnsmart.ai.SimulatedAIService;
import com.learnsmart.ai.SwitchableAIService;
import com.learnsmart.data.SampleData;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.questions.Question;
import com.learnsmart.questions.QuestionType;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class AIServiceTest {
    private final List<LearningResource> library = SampleData.createSampleStudent().getCourses().stream()
            .flatMap(c -> c.getResources().stream()).toList();
    private final SwitchableAIService provider = new SwitchableAIService(new SimulatedAIService(new Random(2)));
    private final ResilientAIService ai = new ResilientAIService(provider, new OfflineAIService());

    private PracticeRequest request(String topic, Difficulty level, int count) {
        return new PracticeRequest(topic, level, count, library);
    }

    @Test
    void simulatedQuestionsCanBeMarkedAndComeFromTheNotes() {
        List<Question> questions = ai.generateQuestions(request("SQL", Difficulty.ADVANCED, 3));
        assertEquals(3, questions.size());
        assertFalse(ai.usedFallback());
        for (Question q : questions) {
            assertEquals("SQL", q.getTopic());
            assertTrue(q.checkAnswer(q.toDraft().answer()), q.getText());
        }
        // ADVANCED uses multiple-choice questions whenever enough other notes exist.
        assertTrue(questions.stream().allMatch(q -> q.getType() == QuestionType.MULTIPLE_CHOICE));
        String sqlNote = library.stream().filter(r -> r.getTopic().equals("SQL")).findFirst()
                .orElseThrow().getContent();
        assertTrue(sqlNote.contains(questions.get(0).toDraft().options()
                .get(questions.get(0).toDraft().answer().charAt(0) - 'A')));
    }

    @Test
    void shortNotesStillGiveTheRequestedNumberOfQuestions() {
        // The SQL note has only 3 sentences; the old version stopped at 3 questions.
        for (int count = 1; count <= PracticeRequest.MAX_QUESTIONS; count++) {
            List<Question> questions = ai.generateQuestions(request("SQL", Difficulty.BEGINNER, count));
            assertEquals(count, questions.size());
            questions.forEach(q -> assertTrue(q.checkAnswer(q.toDraft().answer())));
        }
        long distinct = ai.generateQuestions(request("SQL", Difficulty.INTERMEDIATE, 10)).stream()
                .map(q -> q.getText() + q.toDraft().options()).distinct().count();
        assertTrue(distinct >= 8, "questions are not simple copies");
    }

    @Test
    void simulatedServiceMakesNothingWithoutNotes() {
        assertTrue(ai.generateQuestions(request("Volcanoes", Difficulty.BEGINNER, 3)).isEmpty());
    }

    @Test
    void switchedOffProviderThrows() {
        provider.setOnline(false);
        assertThrows(AIUnavailableException.class,
                () -> provider.generateQuestions(request("SQL", Difficulty.BEGINNER, 2)));
    }

    @Test
    void fallbackAnswersWhenProviderIsUnavailableAndThenRecovers() {
        LearningResource resource = library.get(0);
        provider.setOnline(false);
        assertTrue(ai.summarizeResource(resource).startsWith("STUDY GUIDE"));
        assertTrue(ai.usedFallback());
        assertTrue(ai.getLastProblem().contains("switched off"));
        List<Question> offline = ai.generateQuestions(request("SQL", Difficulty.ADVANCED, 5));
        assertEquals(5, offline.size(), "the requested number, not only 3");
        assertTrue(offline.stream().allMatch(q -> q.getType() == QuestionType.TRUE_FALSE));
        provider.setOnline(true);
        assertFalse(ai.summarizeResource(resource).startsWith("STUDY GUIDE"));
        assertFalse(ai.usedFallback());
    }

    @Test
    void answersUseTheNotes() {
        String answer = ai.answerQuestion("What does a foreign key protect?",
                library.stream().filter(r -> r.getTopic().equals("Databases")).toList());
        assertTrue(answer.contains("foreign key"));
    }

    @Test
    void invalidRequestsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> request(" ", Difficulty.BEGINNER, 3));
        assertThrows(IllegalArgumentException.class, () -> request("SQL", null, 3));
        assertThrows(IllegalArgumentException.class, () -> request("SQL", Difficulty.BEGINNER, 0));
        assertThrows(IllegalArgumentException.class, () -> request("SQL", Difficulty.BEGINNER, 11));
        assertThrows(IllegalArgumentException.class, () -> ai.summarizeResource(null));
        assertThrows(IllegalArgumentException.class, () -> new SwitchableAIService(null));
    }
}
