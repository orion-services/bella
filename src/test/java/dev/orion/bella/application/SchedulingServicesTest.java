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
package dev.orion.bella.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.orion.bella.domain.model.CalendarEvent;
import dev.orion.bella.domain.model.NewMeeting;
import dev.orion.bella.domain.model.SchedulingRules;
import dev.orion.bella.domain.model.TimeSlot;
import dev.orion.bella.domain.model.TimeWindow;
import dev.orion.bella.domain.port.out.CalendarAccessException;
import dev.orion.bella.domain.port.out.CalendarConflictException;
import dev.orion.bella.domain.port.out.CalendarPort;
import dev.orion.bella.domain.port.out.CurrentStudent;
import dev.orion.bella.domain.scheduling.SlotPlanner;

/**
 * Unit tests for online office hours. The calendar is in memory; Quarkus is not started.
 *
 * @author Rodrigo Prestes Machado
 */
class SchedulingServicesTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    /** Monday 14 Dec 2026, 10:00 in São Paulo. The next office hours are Friday 18 Dec. */
    private static final Instant NOW = ZonedDateTime.of(2026, 12, 14, 10, 0, 0, 0, ZONE).toInstant();

    private RecordingCalendar calendar;
    private Clock clock;
    private SchedulingRules rules;

    @BeforeEach
    void setUp() {
        calendar = new RecordingCalendar();
        clock = Clock.fixed(NOW, ZONE);
        rules = fridayRules();
    }

    @Test
    void suggest_showsFreeFridaySlotsAndHidesAnOverlap() {
        String offered = new SuggestMeetingSlotsService(calendar, rules, clock).suggest("2026-12-18", "2026-12-18",
                null);

        assertTrue(offered.contains("Aguarde a escolha"));
        assertTrue(offered.contains("Qual opção você escolhe?"));
        assertTrue(offered.contains("| Data | Horário | Dia |"));
        assertTrue(offered.contains("| 18/12/2026 | 15:00 às 16:00 | Sexta-feira |"));
        assertTrue(offered.contains("| 18/12/2026 | 16:00 às 17:00 | Sexta-feira |"));
        assertTrue(offered.contains("2026-12-18T15:00"));
        assertTrue(offered.contains("2026-12-18T16:00"));
        assertFalse(offered.contains("2026-12-17"));

        calendar.events.add(event("busy", "Ocupado", "2026-12-18T15:00", "2026-12-18T16:00", false, null, List.of()));
        String withConflict = new SuggestMeetingSlotsService(calendar, rules, clock).suggest("2026-12-18",
                "2026-12-18", null);

        assertFalse(withConflict.contains("2026-12-18T15:00"));
        assertTrue(withConflict.contains("2026-12-18T16:00"));
    }

    @Test
    void planner_offersTwoHourlySlotsOnFridayAndSkipsABusyOne() {
        SlotPlanner planner = new SlotPlanner();
        List<TimeSlot> free = planner.availableSlots(rules, clock, List.of(),
                instant("2026-12-18T00:00"), instant("2026-12-19T00:00"), null);
        assertEquals(2, free.size());
        assertEquals(instant("2026-12-18T15:00"), free.get(0).getStart());
        assertEquals(instant("2026-12-18T16:00"), free.get(1).getStart());

        List<TimeSlot> remaining = planner.availableSlots(rules, clock,
                List.of(event("busy", "Ocupado", "2026-12-18T15:00", "2026-12-18T16:00", false, null, List.of())),
                instant("2026-12-18T00:00"), instant("2026-12-19T00:00"), null);
        assertEquals(1, remaining.size());
        assertEquals(instant("2026-12-18T16:00"), remaining.get(0).getStart());
    }

    @Test
    void schedule_invitesTheAccountEmailAndDoesNotDuplicateIt() {
        ScheduleMeetingService service = new ScheduleMeetingService(calendar, rules, clock,
                CurrentStudent.of(null, "Ana@Aluno.edu"));

        String created = service.schedule("2026-12-18T15:00", "Atendimento CPW2", "outro@exemplo.com", null);

        assertEquals(1, calendar.createCalls);
        assertTrue(calendar.lastCreateNotified);
        assertEquals(List.of("ana@aluno.edu"), calendar.lastMeeting.getAttendeeEmails());
        assertTrue(created.contains("Reunião marcada"));
        assertTrue(created.contains("ana@aluno.edu"));
        assertTrue(created.contains("https://meet.google.com/abc-defg-hij"));
        assertTrue(created.contains("created-1"));

        String again = service.schedule("2026-12-18T15:00", "atendimento cpw2", "ainda@exemplo.com", null);
        assertEquals(1, calendar.createCalls);
        assertTrue(again.contains("já estava marcada"));
    }

    @Test
    void schedule_rejectsATakenSlotAndAMissingIdentity() {
        calendar.events.add(event("busy", "Ocupado", "2026-12-18T15:00", "2026-12-18T16:00", false, null, List.of()));

        String taken = new ScheduleMeetingService(calendar, rules, clock, CurrentStudent.of(null, "ana@aluno.edu"))
                .schedule("2026-12-18T15:00", "Atendimento CPW2", "outro@exemplo.com", null);
        String missing = new ScheduleMeetingService(calendar, rules, clock, CurrentStudent.none())
                .schedule("2026-12-18T16:00", "Atendimento CPW2", "inventado@exemplo.com", null);

        assertEquals(0, calendar.createCalls);
        assertTrue(taken.contains("não está mais livre"));
        assertTrue(taken.contains("2026-12-18T16:00"));
        assertTrue(missing.contains("e-mail"));
    }

    @Test
    void schedule_acceptsAWhatsAppPhoneWithoutEmail() {
        String created = new ScheduleMeetingService(calendar, rules, clock, CurrentStudent.of("5553999999999", null))
                .schedule("2026-12-18T16:00", "", null, "dúvida de Vue");

        assertEquals(1, calendar.createCalls);
        assertFalse(calendar.lastCreateNotified);
        assertEquals(SchedulingTexts.DEFAULT_TITLE, calendar.lastMeeting.getTitle());
        assertTrue(calendar.lastMeeting.getAttendeeEmails().isEmpty());
        assertEquals("5553999999999", calendar.lastMeeting.getClientPhone());
        assertTrue(created.contains("Reunião marcada"));
        assertTrue(created.contains("dúvida de Vue"));
    }

    @Test
    void schedule_turnsAProviderConflictIntoNewOptions() {
        calendar.onWrite = new CalendarConflictException("duplicate");

        String result = new ScheduleMeetingService(calendar, rules, clock, CurrentStudent.of(null, "ana@aluno.edu"))
                .schedule("2026-12-18T15:00", "Atendimento CPW2", "outro@exemplo.com", null);

        assertEquals(1, calendar.createCalls);
        assertTrue(result.contains("não está mais livre"));
        assertTrue(calendar.events.isEmpty());
    }

    @Test
    void reschedule_keepsTheMeetLinkAndCancel_waitsForConfirmation() {
        calendar.events.add(event("mine", "Atendimento CPW2", "2026-12-18T15:00", "2026-12-18T16:00", true,
                "5553999999999", List.of("ana@aluno.edu")));
        CurrentStudent student = CurrentStudent.of("5553999999999", "ana@aluno.edu");

        String moved = new RescheduleMeetingService(calendar, rules, clock, student)
                .reschedule("mine", "2026-12-18T16:00");
        assertTrue(moved.contains("Reunião reagendada"));
        assertTrue(moved.contains("https://meet.google.com/abc-defg-hij"));
        assertEquals(1, calendar.updateCalls);

        calendar.events.clear();
        calendar.events.add(event("mine", "Atendimento CPW2", "2026-12-18T15:00", "2026-12-18T16:00", true,
                "5553999999999", List.of("ana@aluno.edu")));
        String pending = new CancelMeetingService(calendar, rules, clock, student).cancel("mine", "imprevisto", false);
        assertEquals(0, calendar.cancelCalls);
        assertTrue(pending.contains("confirme"));

        String cancelled = new CancelMeetingService(calendar, rules, clock, student).cancel("mine", "imprevisto", true);
        assertEquals(1, calendar.cancelCalls);
        assertTrue(cancelled.contains("Reunião cancelada"));
        assertTrue(cancelled.contains("imprevisto"));
    }

    @Test
    void find_listsOnlyThisConversation() {
        calendar.events.add(event("mine", "Atendimento CPW2", "2026-12-18T15:00", "2026-12-18T16:00", true,
                "5553999999999", List.of("ana@aluno.edu")));
        calendar.events.add(event("other", "Atendimento CPW2", "2026-12-18T16:00", "2026-12-18T17:00", true,
                "5553988888888", List.of("outro@aluno.edu")));

        String found = new FindMeetingsService(calendar, rules, clock, CurrentStudent.of("5553999999999", null))
                .find(null, null, null, null);

        assertTrue(found.contains("mine"));
        assertFalse(found.contains("other"));
    }

    @Test
    void find_listsTheSameStudentFromAnyConversation() {
        calendar.events.add(event("mine", "Horário de Atendimento ao Estudante", "2026-12-18T15:00", "2026-12-18T16:00", true,
                null, List.of("ana@aluno.edu"), "ana@aluno.edu"));
        calendar.events.add(event("other", "Horário de Atendimento ao Estudante", "2026-12-18T16:00", "2026-12-18T17:00", true,
                null, List.of("outro@aluno.edu"), "outro@aluno.edu"));

        String firstChat = new FindMeetingsService(calendar, rules, clock, CurrentStudent.of(null, "ana@aluno.edu"))
                .find("digitado@gmail.com", null, null, null);
        String secondChat = new FindMeetingsService(calendar, rules, clock, CurrentStudent.of(null, "ANA@aluno.edu"))
                .find(null, null, null, null);

        assertTrue(firstChat.contains("mine"));
        assertFalse(firstChat.contains("other"));
        assertTrue(secondChat.contains("mine"));
        assertFalse(secondChat.contains("other"));
    }

    @Test
    void find_includesAnOlderMeetingByTheAccountAttendee() {
        calendar.events.add(event("old", "Horário de Atendimento ao Estudante", "2026-12-18T16:00", "2026-12-18T17:00", true,
                null, List.of("ana@aluno.edu")));

        String found = new FindMeetingsService(calendar, rules, clock, CurrentStudent.of(null, "ana@aluno.edu"))
                .find("outro@gmail.com", null, null, null);

        assertTrue(found.contains("old"));
    }

    @Test
    void cancel_fromAnotherConversationOfTheSameStudent() {
        calendar.events.add(event("mine", "Horário de Atendimento ao Estudante", "2026-12-18T15:00", "2026-12-18T16:00", true,
                null, List.of("ana@aluno.edu"), "ana@aluno.edu"));

        String refused = new CancelMeetingService(calendar, rules, clock, CurrentStudent.of(null, "outro@aluno.edu"))
                .cancel("mine", null, true);
        assertEquals(0, calendar.cancelCalls);
        assertTrue(refused.contains("outro estudante"));

        String cancelled = new CancelMeetingService(calendar, rules, clock, CurrentStudent.of(null, "ana@aluno.edu"))
                .cancel("mine", null, true);
        assertEquals(1, calendar.cancelCalls);
        assertTrue(cancelled.contains("Reunião cancelada"));
    }

    private static SchedulingRules fridayRules() {
        return SchedulingRules.of(60, List.of(DayOfWeek.FRIDAY),
                List.of(new TimeWindow(LocalTime.of(15, 0), LocalTime.of(17, 0))), ZONE, 30, true, 5, 24,
                Optional.of(2), true);
    }

    private static Instant instant(String local) {
        return SchedulingTexts.parseStart(local, ZONE);
    }

    private static CalendarEvent event(String id, String title, String start, String end, boolean bella, String phone,
            List<String> emails) {
        return event(id, title, start, end, bella, phone, emails, null);
    }

    private static CalendarEvent event(String id, String title, String start, String end, boolean bella, String phone,
            List<String> emails, String studentEmail) {
        return new CalendarEvent(id, title, instant(start), instant(end), false, emails,
                bella ? "https://meet.google.com/abc-defg-hij" : null, bella, false, false, false, phone,
                studentEmail);
    }

    private static final class RecordingCalendar implements CalendarPort {

        private final List<CalendarEvent> events = new ArrayList<>();
        private int createCalls;
        private int updateCalls;
        private int cancelCalls;
        private boolean lastCreateNotified;
        private NewMeeting lastMeeting;
        private RuntimeException onWrite;

        @Override
        public List<CalendarEvent> listEvents(Instant from, Instant to) {
            return List.copyOf(events);
        }

        @Override
        public Optional<CalendarEvent> findEvent(String eventId) {
            return events.stream().filter(event -> event.getId().equals(eventId)).findFirst();
        }

        @Override
        public CalendarEvent createEvent(NewMeeting meeting, boolean notifyAttendees) {
            createCalls++;
            lastCreateNotified = notifyAttendees;
            lastMeeting = meeting;
            if (onWrite != null) {
                throw onWrite;
            }
            String studentEmail = meeting.getAttendeeEmails().isEmpty() ? null : meeting.getAttendeeEmails().get(0);
            CalendarEvent created = new CalendarEvent("created-" + createCalls, meeting.getTitle(), meeting.getStart(),
                    meeting.getEnd(), false, meeting.getAttendeeEmails(), "https://meet.google.com/abc-defg-hij", true,
                    false, false, false, meeting.getClientPhone(), studentEmail);
            events.add(created);
            return created;
        }

        @Override
        public CalendarEvent updateEventTime(String eventId, Instant start, Instant end, boolean notifyAttendees) {
            updateCalls++;
            CalendarEvent current = findEvent(eventId).orElseThrow();
            CalendarEvent updated = current.withInterval(start, end);
            events.removeIf(event -> event.getId().equals(eventId));
            events.add(updated);
            return updated;
        }

        @Override
        public void cancelEvent(String eventId, boolean notifyAttendees) {
            cancelCalls++;
            events.removeIf(event -> event.getId().equals(eventId));
        }
    }
}
