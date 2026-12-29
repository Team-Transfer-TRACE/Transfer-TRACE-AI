package org.sopt.transfertraceai.api.exam;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Answers;
import org.sopt.transfertraceai.api.exam.ExamGenerationController.SelectedExamResponse;
import org.sopt.transfertraceai.domain.exam.GeneratedExam;
import org.sopt.transfertraceai.domain.exam.GeneratedExam.Question;
import org.sopt.transfertraceai.domain.exam.GeneratedExam.QuestionType;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ExamGenerationControllerTests {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    private MockMvc mvc;

    @MockitoBean(answers = Answers.CALLS_REAL_METHODS)
    private ChatModel model;

    @Test
    void returnsTenSchoolQuestionsWithValidChoicesAndAnswers() throws Exception {
        respondWith(writeExam(GeneratedExam.schoolTypes(), false, "Explanation."));

        byte[] response = mvc.perform(post("/api/v1/exams/generate/by-school").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questionCount").value(10))
                .andExpect(jsonPath("$.readingPassage").value("Shared passage."))
                .andExpect(jsonPath("$.questions.length()").value(10))
                .andExpect(jsonPath("$.questions[0].choices.length()").value(4))
                .andExpect(jsonPath("$.questions[0].explanation").value("Explanation."))
                .andExpect(jsonPath("$.questions[9].type").value("READING"))
                .andReturn().getResponse().getContentAsByteArray();

        for (var question : JSON.readValue(response, SelectedExamResponse.class).questions()) {
            assertThat(question.choices()).containsExactlyInAnyOrder("A", "B", "C", "D");
            assertThat(question.choices().get(question.answerNumber() - 1)).isEqualTo("B");
            if (question.type() == QuestionType.GRAMMAR) {
                assertThat(question.choices()).containsExactly("C", "A", "D", "B");
                assertThat(question.answerNumber()).isEqualTo(4);
            }
        }
    }

    @Test
    void requestsHongikStyleAndReturnsSelectedSchool() throws Exception {
        respondWith(writeExam(GeneratedExam.schoolTypes(), false, "Explanation."));

        mvc.perform(post("/api/v1/exams/generate/by-school").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"school\":\"홍익대\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.school").value("홍익대학교"))
                .andExpect(jsonPath("$.questionCount").value(10))
                .andExpect(jsonPath("$.questions.length()").value(10));

        verify(model).call(argThat((Prompt prompt) -> prompt.getInstructions().stream()
                .anyMatch(message -> message.getText().contains("홍익대학교 편입 인문 영어"))));
    }

    @ParameterizedTest
    @EnumSource(QuestionType.class)
    void generatesOnlyTheSelectedType(QuestionType type) throws Exception {
        respondWith(writeExam(Collections.nCopies(5, type), false, "Explanation."));

        byte[] response = mvc.perform(post("/api/v1/exams/generate/by-type").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionType\":\"" + type + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questionType").value(type.name()))
                .andExpect(jsonPath("$.questionCount").value(5))
                .andReturn().getResponse().getContentAsByteArray();

        SelectedExamResponse exam = JSON.readValue(response, SelectedExamResponse.class);
        assertThat(exam.questions()).hasSize(5).allMatch(question -> question.type() == type);
        for (var question : exam.questions()) {
            assertThat(question.choices()).containsExactlyInAnyOrder("A", "B", "C", "D");
            assertThat(question.choices().get(question.answerNumber() - 1)).isEqualTo("B");
        }
        if (type == QuestionType.READING) {
            assertThat(exam.readingPassage()).isEqualTo("Shared passage.");
        } else {
            assertThat(exam.readingPassage()).isNull();
        }
    }

    @Test
    void schoolExamUsesTenWithoutSchoolOrWithLegacyCount() throws Exception {
        respondWith(writeExam(GeneratedExam.schoolTypes(), false, "Explanation."));
        String path = "/api/v1/exams/generate/by-school";

        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(10));

        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionCount\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(10));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"questionType\":\"문법\"}", "{\"type\":\"문법\",\"questionCount\":10}"})
    void generatesFiveGrammarQuestionsFromKoreanSelection(String request) throws Exception {
        respondWith(writeExam(Collections.nCopies(5, QuestionType.GRAMMAR), false, "Explanation."));

        byte[] response = mvc.perform(post("/api/v1/exams/generate/by-type").contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questionType").value("GRAMMAR"))
                .andExpect(jsonPath("$.questionCount").value(5))
                .andReturn().getResponse().getContentAsByteArray();

        SelectedExamResponse exam = JSON.readValue(response, SelectedExamResponse.class);
        assertThat(exam.questions()).hasSize(5).allMatch(question -> question.type() == QuestionType.GRAMMAR);
        assertThat(exam.readingPassage()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"questionType\":null}", "{\"questionType\":\"  \"}"})
    void rejectsMissingTypeBeforeCallingModel(String request) throws Exception {
        mvc.perform(post("/api/v1/exams/generate/by-type").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(model);
    }

    @Test
    void rejectsSelectionsOutsideTheSupportedSchoolAndTypes() throws Exception {
        mvc.perform(post("/api/v1/exams/generate/by-school").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"school\":\"미등록 학교\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/exams/generate/by-type").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionType\":\"WRITING\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(model);
    }

    @Test
    void neverReturnsTheRepeatedModelAnswerPatternAcrossFiveRequests() throws Exception {
        List<Integer> originalPattern = List.of(3, 2, 4, 1, 3);
        List<Question> originalQuestions = IntStream.range(0, originalPattern.size())
                .mapToObj(index -> new Question(QuestionType.VOCABULARY, "Question " + index + ".",
                        List.of("A", "B", "C", "D"), originalPattern.get(index), "Explanation."))
                .toList();
        respondWith(JSON.writeValueAsString(new GeneratedExam(null, originalQuestions)));

        for (int request = 0; request < 5; request++) {
            byte[] response = mvc.perform(post("/api/v1/exams/generate/by-type").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"questionType\":\"VOCABULARY\"}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsByteArray();
            List<ExamGenerationController.NumberedQuestion> questions = JSON.readValue(response, SelectedExamResponse.class).questions();

            assertThat(questions).extracting(ExamGenerationController.NumberedQuestion::answerNumber)
                    .isNotEqualTo(originalPattern);
            for (int i = 0; i < originalPattern.size(); i++) {
                var before = originalQuestions.get(i);
                var after = questions.get(i);
                assertThat(after.choices().get(after.answerNumber() - 1))
                        .isEqualTo(before.choices().get(before.answerNumber() - 1));
            }
        }
    }

    @Test
    void legacyGenerateEndpointIsUnmapped() throws Exception {
        mvc.perform(post("/api/v1/exams/generate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionCount\":5}"))
                .andExpect(status().isNotFound());
        verifyNoInteractions(model);
    }

    @Test
    void rejectsIncompleteExamFromModel() throws Exception {
        respondWith("{\"readingPassage\":\"Shared passage.\",\"questions\":[]}");

        mvc.perform(post("/api/v1/exams/generate/by-school").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void rejectsQuestionsWithMissingExplanations() throws Exception {
        respondWith(writeExam(GeneratedExam.schoolTypes(), false, null));

        mvc.perform(post("/api/v1/exams/generate/by-school").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void rejectsExplanationThatDependsOnOriginalChoiceNumber() throws Exception {
        respondWith(writeExam(GeneratedExam.schoolTypes(), false, "정답은 2번이다."));

        mvc.perform(post("/api/v1/exams/generate/by-school").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void rejectsRepeatedQuestionStemsDespiteWhitespaceAndCaseDifferences() throws Exception {
        respondWith(writeExam(GeneratedExam.schoolTypes(), true, "Explanation."));

        mvc.perform(post("/api/v1/exams/generate/by-school").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadGateway());
    }

    private String writeExam(List<QuestionType> types, boolean repeatStem, String explanation) {
        List<Question> questions = IntStream.range(0, types.size())
                .mapToObj(index -> new Question(types.get(index),
                        stemFor(types.get(index), repeatStem && index == 1 ? " question   0. " : "Question " + index + "."),
                        List.of("A", "B", "C", "D"), 2, explanation))
                .toList();
        String passage = types.contains(QuestionType.READING) ? "Shared passage." : null;
        return JSON.writeValueAsString(new GeneratedExam(passage, questions));
    }

    private String stemFor(QuestionType type, String base) {
        return type == QuestionType.GRAMMAR ? base + " [C] [A] [D] [B]." : base;
    }

    private void respondWith(String json) {
        doReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(json)))))
                .when(model).call(any(Prompt.class));
    }
}
