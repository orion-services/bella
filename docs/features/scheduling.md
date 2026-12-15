---
layout: default
title: Scheduling
parent: Features
nav_order: 6
---

# Scheduling

Students can book, look up, move, or cancel an online meeting with the teacher from the same chat. The request is classified as a discipline message, so the programming tutor handles it. She reads the teacher's Google Calendar through tools. She does not guess a free slot, and she does not send the student to Discord or email to check the agenda.

The academic calendar (classes, exams, recesses, official deadlines) is not this feature. Those questions stay with the [administrative assistant]({% link features/administrative-assistant.md %}).

## Rules

Every meeting is a Google Meet. There is no in-person slot. The rules are fixed:

- Fridays only
- 60 minutes
- between 15:00 and 17:00, `America/Sao_Paulo`
- only when the calendar shows the slot free
- at least 24 hours in advance

The event title is always "Horário de Atendimento ao Estudante". The student's name is not added to the title.

## Booking

1. Bella calls `suggest_meeting_slots` and shows exactly the free slots the tool returns. She does not ask for an email.
2. The student picks one.
3. Bella calls `schedule_meeting` with the start time from the suggestion and an empty attendee list. On the website the invitation goes to the email of the signed-in account. On WhatsApp, when the account has no email, the phone number identifies the student and there is no email invitation.
4. She sends the Meet link.

## Moving and cancelling

Meetings belong to the student, not to one conversation. `find_meetings` lists that student's future meetings from any chat, using the account email or the WhatsApp phone stored on the event.

To move a meeting, Bella lists those meetings, suggests free slots while excluding the current event, and calls `reschedule_meeting` only after the student chooses. The Meet link stays. An existing invitation is updated at the account email.

To cancel, she confirms the title and time with the student, then calls `cancel_meeting` with the student's confirmation.
