package com.learnsmart.models;

import com.learnsmart.questions.Question;
import java.io.Serializable;

/** One answer given during a quiz attempt. */
public record AnswerRecord(Question question, String givenAnswer, boolean correct)
        implements Serializable { }
