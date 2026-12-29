package org.sopt.transfertraceai.api.exam;

import com.fasterxml.jackson.annotation.JsonAlias;
import org.sopt.transfertraceai.domain.exam.ExamSchoolStyle;
import org.sopt.transfertraceai.domain.exam.GeneratedExam;
import org.sopt.transfertraceai.domain.exam.GeneratedExam.Question;
import org.sopt.transfertraceai.domain.exam.GeneratedExam.QuestionType;
import org.sopt.transfertraceai.infra.exam.SpringAiExamGenerator;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;

@RestController
public class ExamGenerationController {

    private static final int TYPE_QUESTION_COUNT = 5;

    private final SpringAiExamGenerator generator;

    public ExamGenerationController(SpringAiExamGenerator generator) {
        this.generator = generator;
    }

    @PostMapping("/api/v1/exams/generate/by-school")
    public SelectedExamResponse generateBySchool(@RequestBody SchoolExamRequest request) {
        ExamSchoolStyle school = schoolStyle(request.school());
        ExamResponse exam = generateExam(GeneratedExam.schoolTypes(), school);
        return new SelectedExamResponse(exam, school == null ? null : school.schoolName(), null);
    }

    @PostMapping("/api/v1/exams/generate/by-type")
    public SelectedExamResponse generateByType(@RequestBody TypeExamRequest request) {
        QuestionType type = questionType(request.questionType());
        List<QuestionType> types = Collections.nCopies(TYPE_QUESTION_COUNT, type);
        return new SelectedExamResponse(generateExam(types, null), null, type);
    }

    private ExamSchoolStyle schoolStyle(String school) {
        if (school == null || school.isBlank()) {
            return null;
        }
        return switch (school.strip()) {
            case "홍익대학교", "홍익대", "HONGIK" -> ExamSchoolStyle.HONGIK;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported school style.");
        };
    }

    private QuestionType questionType(String type) {
        if (type == null || type.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "questionType is required.");
        }
        return switch (type.strip().toUpperCase(Locale.ROOT)) {
            case "VOCABULARY", "어휘" -> QuestionType.VOCABULARY;
            case "GRAMMAR", "문법" -> QuestionType.GRAMMAR;
            case "LOGIC", "논리" -> QuestionType.LOGIC;
            case "READING", "독해" -> QuestionType.READING;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported question type.");
        };
    }

    private ExamResponse generateExam(List<QuestionType> types, ExamSchoolStyle school) {
        Optional<GeneratedExam> result;
        try {
            result = generator.generate(types, school);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Exam generation failed.", exception);
        }

        GeneratedExam exam = result.orElseThrow(() ->
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No exam generation model is configured."))
                .withShuffledChoices(ThreadLocalRandom.current());
        List<NumberedQuestion> questions = IntStream.range(0, exam.questions().size())
                .mapToObj(index -> new NumberedQuestion(index + 1, exam.questions().get(index)))
                .toList();
        return new ExamResponse(questions.size(), types.contains(QuestionType.READING) ? exam.readingPassage() : null, questions);
    }

    public record SchoolExamRequest(String school) {
    }

    public record TypeExamRequest(@JsonAlias("type") String questionType) {
    }

    public record SelectedExamResponse(int questionCount, String school, QuestionType questionType, String readingPassage,
                                       List<NumberedQuestion> questions) {

        SelectedExamResponse(ExamResponse exam, String school, QuestionType type) {
            this(exam.questionCount(), school, type, exam.readingPassage(), exam.questions());
        }
    }

    public record ExamResponse(int questionCount, String readingPassage, List<NumberedQuestion> questions) {
    }

    public record NumberedQuestion(int number, QuestionType type, String stem,
                                   List<String> choices, int answerNumber, String explanation) {

        NumberedQuestion(int number, Question question) {
            this(number, question.type(), question.stem(), question.choices(), question.answerNumber(),
                    question.explanation());
        }
    }
}
