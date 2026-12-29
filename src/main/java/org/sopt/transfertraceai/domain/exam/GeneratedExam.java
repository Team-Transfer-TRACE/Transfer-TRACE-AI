package org.sopt.transfertraceai.domain.exam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import static org.sopt.transfertraceai.domain.exam.GeneratedExam.QuestionType.*;

public record GeneratedExam(String readingPassage, List<Question> questions) {

    private static final Pattern WHITESPACE = Pattern.compile("(?U)\\s+");

    public static List<QuestionType> schoolTypes() {
        return List.of(VOCABULARY, VOCABULARY, GRAMMAR, GRAMMAR,
                LOGIC, LOGIC, LOGIC, READING, READING, READING);
    }

    public boolean matches(List<QuestionType> expectedTypes) {
        boolean hasReadingPassage = readingPassage != null && !readingPassage.isBlank();
        if (expectedTypes.contains(READING) != hasReadingPassage
                || questions == null || questions.size() != expectedTypes.size()) {
            return false;
        }
        Set<String> stems = new HashSet<>();
        for (int i = 0; i < expectedTypes.size(); i++) {
            Question question = questions.get(i);
            if (question == null || question.type() != expectedTypes.get(i) || !question.isValid()) {
                return false;
            }
            if (!stems.add(normalize(question.stem()))) {
                return false;
            }
        }
        return true;
    }

    public GeneratedExam withShuffledChoices(RandomGenerator random) {
        List<Question> shuffled = new ArrayList<>(questions.size());
        boolean answerPositionChanged = false;
        for (Question original : questions) {
            Question reordered = original.withShuffledChoices(random);
            shuffled.add(reordered);
            answerPositionChanged |= reordered.answerNumber().intValue() != original.answerNumber().intValue();
        }

        if (!answerPositionChanged) {
            int[] movable = IntStream.range(0, shuffled.size())
                    .filter(index -> shuffled.get(index).type() != GRAMMAR)
                    .toArray();
            if (movable.length > 0) {
                int index = movable[random.nextInt(movable.length)];
                Question question = shuffled.get(index);
                int offset = random.nextInt(1, question.choices().size());
                int newAnswerIndex = (question.answerNumber() - 1 + offset) % question.choices().size();
                shuffled.set(index, question.withAnswerAt(newAnswerIndex));
            }
        }
        return new GeneratedExam(readingPassage, List.copyOf(shuffled));
    }

    public enum QuestionType {
        VOCABULARY, GRAMMAR, LOGIC, READING
    }

    private static String normalize(String text) {
        return WHITESPACE.matcher(text.strip()).replaceAll(" ").toLowerCase(Locale.ROOT);
    }

    public record Question(QuestionType type, String stem, List<String> choices, Integer answerNumber,
                           String explanation) {

        private static final Pattern NUMBERED_CHOICE_REFERENCE = Pattern.compile(
                "[①②③④]|(?<!\\d)[1-4]\\s*번(?:째\\s*보기|(?!째))|(?i:\\b(?:option|choice)\\s+)[1-4A-D]\\b");
        private static final Pattern BRACKETED_EXPRESSION = Pattern.compile("\\[([^\\[\\]]*)\\]|[\\[\\]]");

        boolean isValid() {
            if (isBlank(stem) || isBlank(explanation) || NUMBERED_CHOICE_REFERENCE.matcher(explanation).find()) {
                return false;
            }
            if (choices == null || choices.size() != 4 || choices.stream().anyMatch(Question::isBlank)) {
                return false;
            }
            return answerNumber != null && answerNumber >= 1 && answerNumber <= choices.size()
                    && choices.stream().map(GeneratedExam::normalize).distinct().count() == 4
                    && (type != GRAMMAR || grammarChoicesMatchStem());
        }

        public Question withShuffledChoices(RandomGenerator random) {
            String correctChoice = choices.get(answerNumber - 1);
            if (type == GRAMMAR) {
                List<String> ordered = bracketedExpressions();
                return new Question(type, stem, ordered, ordered.indexOf(correctChoice) + 1, explanation);
            }
            List<String> shuffled = new ArrayList<>(choices);
            Collections.shuffle(shuffled, random);
            return new Question(type, stem, List.copyOf(shuffled), shuffled.indexOf(correctChoice) + 1, explanation);
        }

        private boolean grammarChoicesMatchStem() {
            List<String> marked = bracketedExpressions();
            return marked.size() == choices.size() && new HashSet<>(marked).size() == choices.size()
                    && choices.containsAll(marked);
        }

        private List<String> bracketedExpressions() {
            return BRACKETED_EXPRESSION.matcher(stem).results()
                    .map(match -> match.group(1) == null ? "" : match.group(1))
                    .toList();
        }

        private Question withAnswerAt(int answerIndex) {
            List<String> reordered = new ArrayList<>(choices);
            Collections.swap(reordered, answerNumber - 1, answerIndex);
            return new Question(type, stem, List.copyOf(reordered), answerIndex + 1, explanation);
        }

        private static boolean isBlank(String value) {
            return value == null || value.isBlank();
        }
    }
}
