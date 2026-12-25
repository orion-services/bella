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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Map;

import org.junit.jupiter.api.Test;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.orion.bella.adapter.in.ai.TeacherSchedulingTools;
import dev.langchain4j.agent.tool.ToolMemoryId;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;

/**
 * Parser checks for the office-hour tool texts.
 *
 * @author Rodrigo Prestes Machado
 */
class SchedulingToolTextsTest {

    @Test
    void parseJoinsWrappedLinesAndSkipsComments() {
        Map<String, String> entries = SchedulingToolTexts.parse("""
                # comentario

                [schedule_meeting]
                Marca o atendimento.
                Peça o e-mail do convite.

                [schedule_meeting.attendeeEmails]
                E-mail escolhido pelo estudante.
                """);

        assertEquals("Marca o atendimento. Peça o e-mail do convite.", entries.get("schedule_meeting"));
        assertEquals("E-mail escolhido pelo estudante.", entries.get("schedule_meeting.attendeeEmails"));
    }

    @Test
    void parseRejectsADuplicateBlock() {
        assertThrows(IllegalStateException.class, () -> SchedulingToolTexts.parse("""
                [schedule_meeting]
                um
                [schedule_meeting]
                dois
                """));
    }

    @Test
    void fileCoversEverySchedulingToolAndDoesNotAskForAnEmail() {
        SchedulingToolTexts texts = SchedulingToolTexts.tools();
        String instructions = SchedulingToolTexts.instructions();
        assertTrue(instructions.contains("Não peça e-mail"));

        for (Method method : TeacherSchedulingTools.class.getDeclaredMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool == null) {
                continue;
            }
            assertTrue(texts.keys().contains(tool.name()), tool.name());
            for (Parameter parameter : method.getParameters()) {
                if (parameter.isAnnotationPresent(ToolMemoryId.class)) {
                    continue;
                }
                if (!parameter.isAnnotationPresent(P.class)) {
                    continue;
                }
                String key = tool.name() + "." + parameter.getName();
                assertTrue(texts.keys().contains(key), key);
            }
        }
        assertTrue(texts.text("schedule_meeting.attendeeEmails").contains("Deixe vazio"));
        assertTrue(texts.text("suggest_meeting_slots").contains("Não peça e-mail"));
        assertFalse(texts.text("suggest_meeting_slots").contains("peça o e-mail"));
    }

    @Test
    void describeReplacesTheAnnotationText() {
        SchedulingToolTexts texts = SchedulingToolTexts.tools();
        ToolSpecification described = texts.describe(ToolSpecification.builder()
                .name("schedule_meeting")
                .description("anotação")
                .parameters(JsonObjectSchema.builder()
                        .addStringProperty("attendeeEmails", "anotação")
                        .required("attendeeEmails")
                        .build())
                .build());

        assertEquals(texts.text("schedule_meeting"), described.description());
        assertEquals(texts.text("schedule_meeting.attendeeEmails"),
                described.parameters().properties().get("attendeeEmails").description());
    }
}
