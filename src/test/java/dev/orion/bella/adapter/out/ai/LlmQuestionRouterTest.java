/*
 * Copyright 2026 Rodrigo Prestes Machado
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package dev.orion.bella.adapter.out.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import dev.orion.bella.domain.model.Classification;
import dev.orion.bella.domain.model.Intention;

/**
 * Unit tests for {@link LlmQuestionRouter#parse(String)}.
 *
 * @author Rodrigo Prestes Machado
 */
class LlmQuestionRouterTest {

    /**
     * Ensures a missing model reply stays with the teacher and does not invent a query.
     */
    @Test
    void parse_blank_staysWithTeacher() {
        assertEquals(Intention.DISCIPLINE, LlmQuestionRouter.parse(null).getIntention());
        assertEquals("", LlmQuestionRouter.parse(null).getSearchQuery());
        assertEquals("", LlmQuestionRouter.parse("  ").getSearchQuery());
    }

    /**
     * Ensures a label without a second line keeps the intent and leaves the query blank.
     */
    @Test
    void parse_labelOnly_leavesQueryBlank() {
        assertEquals(Intention.COURSE, LlmQuestionRouter.parse("COURSE").getIntention());
        assertEquals("", LlmQuestionRouter.parse("COURSE").getSearchQuery());
        assertEquals(Intention.DISCIPLINE, LlmQuestionRouter.parse("DISCIPLINE").getIntention());
    }

    /**
     * Ensures the second line is the standalone search query and the label picks the assistant.
     */
    @Test
    void parse_twoLines_splitsLabelAndQuery() {
        Classification course = LlmQuestionRouter.parse("COURSE\ntabela com as disciplinas do primeiro semestre");
        assertEquals(Intention.COURSE, course.getIntention());
        assertEquals("tabela com as disciplinas do primeiro semestre", course.getSearchQuery());

        Classification discipline = LlmQuestionRouter.parse("discipline\ncomo fazer um fetch em JavaScript");
        assertEquals(Intention.DISCIPLINE, discipline.getIntention());
        assertEquals("como fazer um fetch em JavaScript", discipline.getSearchQuery());
    }

    /**
     * Ensures a query written on the label line is kept when there is no second line.
     */
    @Test
    void parse_sameLineQuery_isKept() {
        Classification classification = LlmQuestionRouter.parse("COURSE: ementa de Banco de Dados II");
        assertEquals(Intention.COURSE, classification.getIntention());
        assertEquals("ementa de Banco de Dados II", classification.getSearchQuery());
    }

    /**
     * Ensures extra lines of the query stay together and a fence around the answer is ignored.
     */
    @Test
    void parse_joinsExtraLines_andDropsFence() {
        Classification classification = LlmQuestionRouter.parse("```\nCOURSE\ndisciplinas\ndo primeiro semestre\n```");
        assertEquals(Intention.COURSE, classification.getIntention());
        assertEquals("disciplinas do primeiro semestre", classification.getSearchQuery());
    }

    /**
     * Ensures an unrecognized label stays with the teacher.
     */
    @Test
    void parse_unknownLabel_staysWithTeacher() {
        Classification classification = LlmQuestionRouter.parse("talvez\nalguma coisa");
        assertEquals(Intention.DISCIPLINE, classification.getIntention());
        assertEquals("alguma coisa", classification.getSearchQuery());
    }
}
