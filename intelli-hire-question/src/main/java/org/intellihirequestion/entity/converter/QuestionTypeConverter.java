package org.aibles.intellihirequestion.entity.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.aibles.intellihirequestion.entity.enums.QuestionType;

/** questions.question_type holds the lower-case value the CHECK constraint allows. */
@Converter
public class QuestionTypeConverter implements AttributeConverter<QuestionType, String> {

    @Override
    public String convertToDatabaseColumn(QuestionType type) {
        return type == null ? null : type.getValue();
    }

    @Override
    public QuestionType convertToEntityAttribute(String value) {
        return QuestionType.from(value);
    }
}
