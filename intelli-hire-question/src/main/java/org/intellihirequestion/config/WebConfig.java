package org.aibles.intellihirequestion.config;

import org.aibles.intellihirequestion.entity.enums.QuestionType;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Lets query params use the same lower-case question types as JSON bodies (?type=coding). */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, QuestionType.class, QuestionType::from);
    }
}
