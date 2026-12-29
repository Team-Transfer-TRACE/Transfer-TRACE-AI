package org.sopt.transfertraceai.infra.exam;

import java.util.List;
import java.util.Optional;

import org.sopt.transfertraceai.domain.exam.ExamSchoolStyle;
import org.sopt.transfertraceai.domain.exam.GeneratedExam;
import org.sopt.transfertraceai.domain.exam.GeneratedExam.QuestionType;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

@Component
public class SpringAiExamGenerator {

    private final Optional<ChatClient> client;
    private final Resource prompt;

    public SpringAiExamGenerator(ObjectProvider<ChatModel> model,
                                @Value("classpath:prompts/exam-generation.txt") Resource prompt) {
        this.client = Optional.ofNullable(model.getIfAvailable()).map(ChatClient::create);
        this.prompt = prompt;
    }

    public Optional<GeneratedExam> generate(List<QuestionType> types, ExamSchoolStyle school) {
        if (client.isEmpty()) {
            return Optional.empty();
        }

        GeneratedExam exam;
        String request = "Generate exactly " + types.size() + " questions in this type order: " + types;
        if (school != null) {
            request += "\n\n" + school.guidance();
        }
        try {
            exam = client.get().prompt()
                    .system(prompt)
                    .user(request)
                    .call()
                    .entity(GeneratedExam.class);
        } catch (RuntimeException exception) {
            throw new IllegalStateException("Could not obtain a generated exam from the model.", exception);
        }

        if (exam == null || !exam.matches(types)) {
            throw new IllegalStateException("The model did not return an exam in the requested format.");
        }
        return Optional.of(exam);
    }
}
