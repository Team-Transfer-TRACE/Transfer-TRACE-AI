package org.sopt.transfertraceai.domain.exam;

import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.sopt.transfertraceai.domain.exam.GeneratedExam.Question;
import org.sopt.transfertraceai.domain.exam.GeneratedExam.QuestionType;

import static org.assertj.core.api.Assertions.assertThat;

class GeneratedExamTests {

    @Test
    void shuffledChoicesMoveTheAnswerWithoutChangingItsText() {
        var question = new Question(QuestionType.VOCABULARY, "Choose the closest meaning.",
                List.of("First", "Correct", "Third", "Fourth"), 2, "Correct fits the context.");

        Question shuffled = question.withShuffledChoices(new Random(0));

        assertThat(shuffled.choices()).containsExactlyInAnyOrderElementsOf(question.choices());
        assertThat(shuffled.answerNumber()).isNotEqualTo(question.answerNumber());
        assertThat(shuffled.choices().get(shuffled.answerNumber() - 1)).isEqualTo("Correct");
        assertThat(shuffled.explanation()).isEqualTo(question.explanation());
        assertThat(question.choices()).containsExactly("First", "Correct", "Third", "Fourth");
    }

    @Test
    void movesAnAnswerWhenRandomShuffleLeavesTheWholePatternUnchanged() {
        var question = new Question(QuestionType.VOCABULARY, "Choose the closest meaning.",
                List.of("First", "Correct", "Third", "Fourth"), 2, "Correct fits the context.");
        var grammar = new Question(QuestionType.GRAMMAR, "Which is incorrect? [A] [B] [C] [D].",
                List.of("A", "B", "C", "D"), 2, "Explanation.");
        var exam = new GeneratedExam("A reading passage.", List.of(question, grammar));
        RandomGenerator keepOriginalOrder = new Random(0) {
            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        };

        List<Question> reordered = exam.withShuffledChoices(keepOriginalOrder).questions();

        assertThat(reordered.getFirst().answerNumber()).isNotEqualTo(question.answerNumber());
        assertThat(reordered.getFirst().choices().get(reordered.getFirst().answerNumber() - 1)).isEqualTo("Correct");
        assertThat(reordered.getLast()).isEqualTo(grammar);
    }

    @ParameterizedTest
    @ValueSource(strings = {"[A] [B] [C]", "[A] [B] [C] [X]", "[A] [B] [C] [C]", "[a] [B] [C] [D]", "[A] [B] [C] [D] ["})
    void rejectsUnmatchedOrDuplicateGrammarExpressions(String stem) {
        var question = new Question(QuestionType.GRAMMAR, stem, List.of("A", "B", "C", "D"), 2, "Explanation.");
        var exam = new GeneratedExam(null, List.of(question));

        assertThat(exam.matches(List.of(QuestionType.GRAMMAR))).isFalse();
    }
}
