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

import java.util.List;
import java.util.function.Supplier;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import dev.orion.bella.adapter.ConversationContext;
import dev.orion.bella.domain.port.in.CancelMeetingUseCase;
import dev.orion.bella.domain.port.in.FindMeetingsUseCase;
import dev.orion.bella.domain.port.in.RescheduleMeetingUseCase;
import dev.orion.bella.domain.port.in.ScheduleMeetingUseCase;
import dev.orion.bella.domain.port.in.SuggestMeetingSlotsUseCase;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * LangChain4j tools the teacher agent uses to book online office hours.
 * Each method delegates to a driving port. Meetings are always Google Meet.
 * The texts the model sees are in {@code prompts/scheduling.md} and
 * {@code prompts/scheduling-tools.txt}, not in these annotations.
 *
 * @author Rodrigo Prestes Machado
 */
@ApplicationScoped
public class TeacherSchedulingTools {

    private final SuggestMeetingSlotsUseCase suggestMeetingSlotsUseCase;
    private final ScheduleMeetingUseCase scheduleMeetingUseCase;
    private final FindMeetingsUseCase findMeetingsUseCase;
    private final RescheduleMeetingUseCase rescheduleMeetingUseCase;
    private final CancelMeetingUseCase cancelMeetingUseCase;

    /**
     * Creates the tools with the scheduling use cases.
     *
     * @param suggestMeetingSlotsUseCase use case that chooses which free times to show
     * @param scheduleMeetingUseCase     use case that books an online meeting
     * @param findMeetingsUseCase        use case that finds meetings Bella already booked
     * @param rescheduleMeetingUseCase   use case that moves a meeting Bella booked
     * @param cancelMeetingUseCase       use case that cancels a meeting Bella booked
     */
    @Inject
    public TeacherSchedulingTools(SuggestMeetingSlotsUseCase suggestMeetingSlotsUseCase,
            ScheduleMeetingUseCase scheduleMeetingUseCase, FindMeetingsUseCase findMeetingsUseCase,
            RescheduleMeetingUseCase rescheduleMeetingUseCase, CancelMeetingUseCase cancelMeetingUseCase) {
        this.suggestMeetingSlotsUseCase = suggestMeetingSlotsUseCase;
        this.scheduleMeetingUseCase = scheduleMeetingUseCase;
        this.findMeetingsUseCase = findMeetingsUseCase;
        this.rescheduleMeetingUseCase = rescheduleMeetingUseCase;
        this.cancelMeetingUseCase = cancelMeetingUseCase;
    }

    /**
     * Lists free Friday slots the student must see before a meeting is booked or moved.
     *
     * @param fromDate       inclusive start date ({@code AAAA-MM-DD}), or blank to start today
     * @param toDate         inclusive end date ({@code AAAA-MM-DD}), or blank for the configured window
     * @param excludeEventId event being moved, or blank when booking a new meeting
     * @return the options to present, or an explanation when there are none
     */
    @Tool(name = "suggest_meeting_slots", value = """
            Lista horários livres de atendimento online com o professor. \
            Chame antes de marcar ou remarcar. Não peça e-mail. Mostre ao estudante exatamente as opções \
            devolvidas e espere a escolha. Não invente horários. As reuniões são só online, sextas, \
            60 minutos, entre 15:00 e 17:00 no fuso America/Sao_Paulo, se o horário estiver livre.""")
    public String suggestMeetingSlots(
            @P("Data inicial inclusiva AAAA-MM-DD, ou vazio para começar hoje") String fromDate,
            @P("Data final inclusiva AAAA-MM-DD, ou vazio para a janela configurada") String toDate,
            @P("ID do evento que está sendo remarcado, ou vazio para um atendimento novo") String excludeEventId) {
        Log.info("suggest_meeting_slots from=" + fromDate + " to=" + toDate + " exclude=" + excludeEventId);
        return suggestMeetingSlotsUseCase.suggest(fromDate, toDate, excludeEventId);
    }

    /**
     * Books the slot the student chose. Always requests a Google Meet link.
     *
     * @param startDateTime  start returned by {@link #suggestMeetingSlots}, {@code AAAA-MM-DDTHH:mm}
     * @param title          ignored; the calendar event is always "Horário de Atendimento ao Estudante"
     * @param attendeeEmails ignored; the account e-mail is the only attendee when one exists
     * @param notes          subject the student chose to share; blank when they declined
     * @param memoryId       chat id, hidden from the model
     * @return confirmation with date, time, time zone and the Meet link
     */
    @Tool(name = "schedule_meeting", value = """
            Marca um atendimento online no horário escolhido em suggest_meeting_slots. \
            Deixe attendeeEmails vazio: o convite vai para o e-mail da conta.""")
    public String scheduleMeeting(
            @P("Início AAAA-MM-DDTHH:mm devolvido por suggest_meeting_slots") String startDateTime,
            @P("Deixe vazio. O título gravado é sempre Horário de Atendimento ao Estudante") String title,
            @P("Deixe vazio. O convite usa o e-mail da conta") List<String> attendeeEmails,
            @P("Assunto que o estudante quis adiantar, ou vazio") String notes,
            @ToolMemoryId Object memoryId) {
        Log.info("schedule_meeting start=" + startDateTime + " title=" + title);
        return duringConversation(memoryId, () -> scheduleMeetingUseCase.schedule(startDateTime, title,
                joinEmails(attendeeEmails), notes));
    }

    /**
     * Finds future meetings Bella created for this student, in any conversation.
     *
     * @param attendeeEmail ignored; the account e-mail or the phone identifies the student
     * @param fromDate      optional inclusive start date
     * @param toDate        optional inclusive end date
     * @param titleQuery    optional fragment of the title
     * @param memoryId      chat id, hidden from the model
     * @return matching meetings
     */
    @Tool(name = "find_meetings", value = """
            Localiza atendimentos futuros deste estudante, em qualquer conversa, \
            para remarcar ou cancelar sem o estudante saber o id. Não peça e-mail.""")
    public String findMeetings(
            @P("Deixe vazio. O e-mail da conta já identifica o estudante") String attendeeEmail,
            @P("Data inicial inclusiva AAAA-MM-DD, ou vazio") String fromDate,
            @P("Data final inclusiva AAAA-MM-DD, ou vazio") String toDate,
            @P("Trecho do título, ou vazio") String titleQuery,
            @ToolMemoryId Object memoryId) {
        Log.info("find_meetings");
        return duringConversation(memoryId,
                () -> findMeetingsUseCase.find(attendeeEmail, fromDate, toDate, titleQuery));
    }

    /**
     * Moves a Bella meeting. The id and the Meet link stay the same.
     *
     * @param eventId          id from {@link #findMeetings} or {@link #scheduleMeeting}
     * @param newStartDateTime a start offered by {@link #suggestMeetingSlots}
     * @param memoryId         chat id, hidden from the model
     * @return the previous time, the new time and the same link
     */
    @Tool(name = "reschedule_meeting", value = """
            Remarca um atendimento que a Bella marcou. O link do Google Meet permanece. \
            O novo início tem de vir de suggest_meeting_slots, passando o id em excludeEventId.""")
    public String rescheduleMeeting(
            @P("ID obtido em find_meetings ou schedule_meeting") String eventId,
            @P("Novo início AAAA-MM-DDTHH:mm devolvido por suggest_meeting_slots") String newStartDateTime,
            @ToolMemoryId Object memoryId) {
        Log.info("reschedule_meeting eventId=" + eventId + " start=" + newStartDateTime);
        return duringConversation(memoryId, () -> rescheduleMeetingUseCase.reschedule(eventId, newStartDateTime));
    }

    /**
     * Cancels a Bella meeting after the student confirms.
     *
     * @param eventId         id from {@link #findMeetings} or {@link #scheduleMeeting}
     * @param reason          optional reason
     * @param confirmedByUser true only after the student explicitly agreed
     * @param memoryId        chat id, hidden from the model
     * @return confirmation of the cancelled meeting, or a request to confirm first
     */
    @Tool(name = "cancel_meeting", value = """
            Cancela um atendimento que a Bella marcou. confirmedByUser só pode ser true \
            depois que o estudante confirmar, já sabendo o título e o horário.""")
    public String cancelMeeting(
            @P("ID obtido em find_meetings ou schedule_meeting") String eventId,
            @P("Motivo, ou vazio") String reason,
            @P("true somente depois da confirmação explícita do estudante") boolean confirmedByUser,
            @ToolMemoryId Object memoryId) {
        Log.info("cancel_meeting eventId=" + eventId + " confirmed=" + confirmedByUser);
        return duringConversation(memoryId, () -> cancelMeetingUseCase.cancel(eventId, reason, confirmedByUser));
    }

    private String duringConversation(Object memoryId, Supplier<String> call) {
        ConversationContext.set(memoryId == null ? null : memoryId.toString());
        try {
            return call.get();
        } finally {
            ConversationContext.clear();
        }
    }

    private static String joinEmails(List<String> attendeeEmails) {
        if (attendeeEmails == null || attendeeEmails.isEmpty()) {
            return "";
        }
        return String.join(",", attendeeEmails);
    }
}
