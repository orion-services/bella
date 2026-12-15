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

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import dev.orion.bella.domain.model.CalendarEvent;
import dev.orion.bella.domain.model.SchedulingRules;
import dev.orion.bella.domain.model.TimeSlot;
import dev.orion.bella.domain.validation.BrazilianPhoneValidator;

/**
 * Portuguese text and parsing shared by the scheduling use cases. Meetings are always online.
 *
 * @author Rodrigo Prestes Machado
 */
final class SchedulingTexts {

    static final String DEFAULT_TITLE = "Horário de Atendimento ao Estudante";

    static final String NO_SLOTS =
            "Não há horários livres nesse período, dentro das sextas e do horário de atendimento. "
                    + "Ofereça outro período ainda dentro da janela de busca e chame a ferramenta de novo. "
                    + "Não ofereça mudar os dias ou horários de atendimento do professor.";

    static final String UNAVAILABLE =
            "Não consegui acessar a agenda agora. Tente novamente em alguns instantes.";

    static final String UNEXPECTED =
            "Ocorreu um erro inesperado ao acessar a agenda. Tente novamente mais tarde.";

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern(
            "EEEE, dd/MM/yyyy 'às' HH:mm", Locale.of("pt", "BR"));

    private static final DateTimeFormatter STUDENT_WEEKDAY = DateTimeFormatter.ofPattern(
            "EEEE", Locale.of("pt", "BR"));

    private static final DateTimeFormatter STUDENT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final DateTimeFormatter CLOCK_TIME = DateTimeFormatter.ofPattern("HH:mm");

    private static final DateTimeFormatter MACHINE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private SchedulingTexts() {
    }

    static String outsideWindow(SchedulingRules rules, Clock clock, String fromDate, String toDate) {
        ZoneId zone = rules.getTimezone();
        ZonedDateTime now = clock.instant().atZone(zone);
        LocalDate firstDay = now.plusHours(rules.getMinNoticeHours()).toLocalDate();
        LocalDate lastDay = now.toLocalDate().plusDays(rules.getSearchWindowDays()).minusDays(1);
        DateTimeFormatter day = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String today = now.format(DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", Locale.of("pt", "BR")));
        StringBuilder text = new StringBuilder();
        String from = blankToNull(fromDate);
        String to = blankToNull(toDate);
        if (from != null) {
            text.append("fromDate ").append(from);
            if (to != null) {
                text.append(" e toDate ").append(to);
            }
            text.append(" estão fora da janela de busca. ");
        }
        text.append("Hoje é ").append(today).append(". A agenda aceita inícios de ")
                .append(firstDay.format(day)).append(" até ").append(lastDay.format(day))
                .append(". Chame de novo com fromDate e toDate dentro desse intervalo. ")
                .append("Não diga ao estudante que não há horários e não ofereça mudar os dias ")
                .append("ou horários de atendimento.");
        return text.toString();
    }

    private static String blankToNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }

    static String unavailable(Logger log, Exception exception) {
        log.log(Level.WARNING, "Falha ao acessar a agenda", exception);
        return UNAVAILABLE;
    }

    static String unexpected(Logger log, Exception exception) {
        log.log(Level.SEVERE, "Erro inesperado ao acessar a agenda", exception);
        return UNEXPECTED;
    }

    static Instant parseOptionalDate(String raw, ZoneId zone, boolean startOfRange) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        try {
            LocalDate date = LocalDate.parse(trimmed);
            LocalDate bound = startOfRange ? date : date.plusDays(1);
            return bound.atStartOfDay(zone).toInstant();
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "Não entendi a data \"" + trimmed + "\". Use o formato AAAA-MM-DD, por exemplo 2026-10-13.");
        }
    }

    static Instant parseStart(String raw, ZoneId zone) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(
                    "Informe a data e a hora de início, no formato 2026-10-13T09:00.");
        }
        String trimmed = raw.trim();
        try {
            if (hasOffset(trimmed)) {
                return OffsetDateTime.parse(ensureSeconds(trimmed)).toInstant();
            }
            return LocalDateTime.parse(ensureSeconds(trimmed)).atZone(zone).toInstant();
        } catch (DateTimeException exception) {
            throw new IllegalArgumentException("Não entendi a data e hora \"" + trimmed
                    + "\". Use o formato 2026-10-13T09:00, no fuso " + zone.getId() + ".");
        }
    }

    static List<String> parseEmails(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        List<String> emails = new ArrayList<>();
        for (String part : raw.split("[,;\\s]+")) {
            if (part.isBlank()) {
                continue;
            }
            String email = normalizeEmail(part);
            if (email == null) {
                throw new IllegalArgumentException("O e-mail \"" + part.trim() + "\" não é válido.");
            }
            if (!emails.contains(email)) {
                emails.add(email);
            }
        }
        return List.copyOf(emails);
    }

    static String normalizeEmail(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String email = raw.trim().toLowerCase(Locale.ROOT);
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return null;
        }
        return email;
    }

    static String normalizeClientPhone(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = BrazilianPhoneValidator.normalize(raw);
        if (normalized != null) {
            return normalized;
        }
        String digits = raw.replaceAll("\\D", "");
        return digits.isBlank() ? null : digits;
    }

    static boolean samePhone(String left, String right) {
        String normalizedLeft = normalizeClientPhone(left);
        String normalizedRight = normalizeClientPhone(right);
        return normalizedLeft != null && normalizedLeft.equals(normalizedRight);
    }

    static String requireEventId(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Informe o identificador da reunião.");
        }
        return eventId.trim();
    }

    static String formatInterval(Instant start, Instant end, ZoneId zone) {
        var zonedStart = start.atZone(zone);
        var zonedEnd = end.atZone(zone);
        return DISPLAY.format(zonedStart) + " até " + CLOCK_TIME.format(zonedEnd) + " (" + zone.getId() + ")";
    }

    static String machineStart(Instant start, ZoneId zone) {
        return MACHINE.format(start.atZone(zone));
    }

    static String slotLine(TimeSlot slot, ZoneId zone) {
        return formatInterval(slot.getStart(), slot.getEnd(), zone)
                + " (início: " + machineStart(slot.getStart(), zone) + ")";
    }

    static String availability(List<TimeSlot> slots, SchedulingRules rules) {
        StringBuilder text = new StringBuilder("Horários livres em ").append(rules.getTimezone().getId()).append(":");
        for (TimeSlot slot : slots) {
            text.append("\n- ").append(slotLine(slot, rules.getTimezone()));
        }
        return text.toString();
    }

    static String studentWeekday(Instant start, ZoneId zone) {
        String day = STUDENT_WEEKDAY.format(start.atZone(zone));
        return day.substring(0, 1).toUpperCase(Locale.of("pt", "BR")) + day.substring(1);
    }

    static String suggestions(List<TimeSlot> slots, SchedulingRules rules) {
        ZoneId zone = rules.getTimezone();
        if (!rules.isPresentOptionsToUser()) {
            TimeSlot slot = slots.get(0);
            return "Melhor horário em " + zone.getId()
                    + ". Não é preciso perguntar ao estudante: marque diretamente este horário.\n- "
                    + slotLine(slot, zone) + "\nUse o início " + machineStart(slot.getStart(), zone)
                    + " na ferramenta de agendamento.";
        }
        StringBuilder text = new StringBuilder(
                "Copie para o estudante a tabela e a pergunta abaixo, sem alterar. "
                        + "Não pergunte qual horário. Não acrescente duração nem fuso horário. "
                        + "Aguarde a escolha antes de marcar.\n\n"
                        + "| Data | Horário | Dia |\n| --- | --- | --- |");
        for (TimeSlot slot : slots) {
            ZonedDateTime start = slot.getStart().atZone(zone);
            text.append("\n| ").append(STUDENT_DATE.format(start))
                    .append(" | ").append(CLOCK_TIME.format(start))
                    .append(" às ").append(CLOCK_TIME.format(slot.getEnd().atZone(zone)))
                    .append(" | ").append(studentWeekday(slot.getStart(), zone))
                    .append(" |");
        }
        text.append("\n\nQual opção você escolhe?");
        text.append("\n\nInícios para a ferramenta de agendamento. Não mostre esta lista ao estudante:");
        for (TimeSlot slot : slots) {
            text.append("\n- ").append(machineStart(slot.getStart(), zone));
        }
        text.append("\nEstas são as primeiras opções da janela de ").append(rules.getSearchWindowDays())
                .append(" dias, não a agenda inteira. Se o estudante pedir outro dia dentro dessa janela, ")
                .append("chame de novo com fromDate e toDate nesse período e mostre o que voltar. ")
                .append("Não invente horários e não diga que a agenda ainda não está aberta.");
        return text.toString();
    }

    static String alternatives(List<TimeSlot> slots, SchedulingRules rules) {
        if (slots.isEmpty()) {
            return NO_SLOTS;
        }
        return "Outras opções:\n" + suggestions(slots, rules);
    }

    static Optional<TimeSlot> matching(List<TimeSlot> slots, Instant start) {
        return slots.stream().filter(slot -> slot.getStart().equals(start)).findFirst();
    }

    static boolean sameBooking(CalendarEvent event, Instant start, String title, List<String> emails,
            String clientPhone) {
        if (!event.isCreatedByBella() || event.isCancelled() || !event.getStart().equals(start)) {
            return false;
        }
        if (!event.getTitle().trim().equalsIgnoreCase(title.trim())) {
            return false;
        }
        if (!emails.isEmpty() || !event.getAttendeeEmails().isEmpty()) {
            Set<String> existing = new HashSet<>();
            for (String email : event.getAttendeeEmails()) {
                existing.add(email.toLowerCase(Locale.ROOT));
            }
            return existing.equals(new HashSet<>(emails));
        }
        if (clientPhone != null && event.getClientPhone() != null) {
            return samePhone(clientPhone, event.getClientPhone());
        }
        return true;
    }

    /**
     * Whether this student owns the meeting. A phone match or an account-e-mail match is enough,
     * so the same student can cancel from any conversation.
     *
     * @param event event being listed, moved or cancelled
     * @param phone student phone, or {@code null}
     * @param email account e-mail, or {@code null}
     * @return {@code true} when the phone or the account e-mail is on the event
     */
    static boolean sameStudent(CalendarEvent event, String phone, String email) {
        String studentPhone = normalizeClientPhone(phone);
        if (studentPhone != null && samePhone(studentPhone, event.getClientPhone())) {
            return true;
        }
        String owner = normalizeEmail(email);
        if (owner == null) {
            return false;
        }
        if (owner.equals(normalizeEmail(event.getStudentEmail()))) {
            return true;
        }
        return event.getAttendeeEmails().stream().anyMatch(address -> owner.equals(normalizeEmail(address)));
    }

    /**
     * Refuses a change when the meeting belongs to another student.
     * With no student identity, the check is skipped.
     *
     * @param event event about to be moved or cancelled
     * @param phone student phone, or {@code null}
     * @param email account e-mail, or {@code null}
     * @return the refusal, or {@code null} when the change may proceed
     */
    static String notThisConversation(CalendarEvent event, String phone, String email) {
        if (normalizeClientPhone(phone) == null && normalizeEmail(email) == null) {
            return null;
        }
        if (sameStudent(event, phone, email)) {
            return null;
        }
        return "Esse atendimento é de outro estudante. Não posso alterar por aqui.";
    }

    static String refusalToChange(CalendarEvent event, SchedulingRules rules, Clock clock, String verb) {
        ZoneId zone = rules.getTimezone();
        if (event.isCancelled()) {
            return "A reunião \"" + event.getTitle() + "\" já foi cancelada.";
        }
        if (!event.isCreatedByBella()) {
            return "Só posso " + verb + " reuniões que eu mesma marquei. Esta reunião não foi criada por mim.";
        }
        if (event.getStart().isBefore(clock.instant())) {
            return "A reunião \"" + event.getTitle() + "\" já aconteceu ("
                    + formatInterval(event.getStart(), event.getEnd(), zone) + "). Não consigo " + verb + " por aqui.";
        }
        if (rules.getMinChangeNoticeHours().isPresent()) {
            int hours = rules.getMinChangeNoticeHours().get();
            Instant limit = clock.instant().plus(Duration.ofHours(hours));
            if (event.getStart().isBefore(limit)) {
                return "Não consigo " + verb + " a reunião \"" + event.getTitle()
                        + "\" com tão pouca antecedência. O mínimo é " + hours
                        + (hours == 1 ? " hora" : " horas") + ".";
            }
        }
        return null;
    }

    static String linkOf(CalendarEvent event) {
        return event.getConferenceLink() == null ? "ainda não disponível" : event.getConferenceLink();
    }

    static String booked(CalendarEvent event, SchedulingRules rules, boolean alreadyExisted, String notes) {
        ZoneId zone = rules.getTimezone();
        String intro = alreadyExisted
                ? "Essa reunião já estava marcada nesse horário. Não criei outra."
                : "Reunião marcada.";
        boolean invited = !event.getAttendeeEmails().isEmpty();
        String emails = String.join(", ", event.getAttendeeEmails());
        String confirm = invited
                ? "Confirme ao estudante a data, a hora com o fuso, o link e que o convite do Google Calendar, "
                        + "com o link do Google Meet, foi enviado para " + emails + "."
                : "Confirme ao estudante a data, a hora com o fuso e o link nesta conversa. Não há convite por e-mail.";
        String noted = notes == null || notes.isBlank() || alreadyExisted
                ? ""
                : "\nNotas: " + notes.trim() + "\nConfirme ao estudante que o assunto foi anotado na reunião.";
        return intro + "\nTítulo: " + event.getTitle() + "\nData e hora: "
                + formatInterval(event.getStart(), event.getEnd(), zone) + "\nLink: " + linkOf(event)
                + "\nID: " + event.getId() + "\n" + confirm + noted;
    }

    static String moved(CalendarEvent previous, CalendarEvent updated, SchedulingRules rules) {
        ZoneId zone = rules.getTimezone();
        String link = updated.getConferenceLink() != null ? updated.getConferenceLink() : previous.getConferenceLink();
        boolean invited = !previous.getAttendeeEmails().isEmpty();
        String linkText = link == null ? "ainda não disponível" : link;
        String linkConfirm = invited
                ? "Confirme ao estudante a nova data, a hora com o fuso e o link. "
                        + "O link da reunião continua o mesmo. O convite do Google Calendar foi atualizado no e-mail."
                : "Confirme ao estudante a nova data, a hora com o fuso e o link nesta conversa. "
                        + "O link da reunião continua o mesmo. Não há convite por e-mail.";
        return "Reunião reagendada.\nTítulo: " + previous.getTitle() + "\nHorário anterior: "
                + formatInterval(previous.getStart(), previous.getEnd(), zone) + "\nNovo horário: "
                + formatInterval(updated.getStart(), updated.getEnd(), zone) + "\nLink: " + linkText
                + "\nID: " + previous.getId() + "\n" + linkConfirm;
    }

    private static boolean hasOffset(String value) {
        return value.endsWith("Z") || value.matches(".*[+-]\\d{2}:\\d{2}$");
    }

    private static String ensureSeconds(String value) {
        if (value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}Z")) {
            return value.substring(0, 16) + ":00Z";
        }
        if (value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}[+-]\\d{2}:\\d{2}")) {
            return value.substring(0, 16) + ":00" + value.substring(16);
        }
        if (value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}")) {
            return value + ":00";
        }
        return value;
    }
}
