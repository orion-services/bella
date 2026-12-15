---
layout: default
title: Administrative assistant
parent: Features
nav_order: 2
---

# Administrative assistant

The administrative assistant answers institutional questions about the Sistemas para Internet program at IFRS, Porto Alegre campus. It works in the same chat as Bella. It does not teach programming and it does not write exercise code.

## What it answers

A classifier labels each message `COURSE` or `DISCIPLINE` and rewrites it as a standalone search query.

`COURSE` covers facts that live in official program documents, even when the question names a course such as Construção de Páginas Web II:

- syllabus, objectives, prerequisites, workload, bibliography, or term of any course
- the pedagogical project: graduate profile, competencies, curriculum, duration, degree
- the academic calendar, deadlines, absences, grades, and grade review
- regulations for internships, the final project, complementary activities, and graduation requirements

`DISCIPLINE` covers programming help and office hours with the teacher. Naming a course does not by itself make a question `DISCIPLINE`. Asking what a course studies, or for its syllabus or prerequisites, is `COURSE`.

A short follow-up ("and make a table", "summarize") keeps the previous subject. An explicit change of subject does not. Asking to book office hours does not inherit a previous question about the pedagogical project.

## Documents

The assistant answers only from the passages retrieved for that message. Each passage starts with a `Fonte:` line. When the answer uses a passage, it ends by copying that label. It cites only the passages it actually used.

The program corpus is indexed from local files:

- [ppc-sistemas-para-internet.md](https://github.com/orion-services/bella/blob/main/src/main/resources/rag/ppc-sistemas-para-internet.md), the pedagogical project of the Sistemas para Internet program (December 2025)
- [calendario.md](https://github.com/orion-services/bella/blob/main/src/main/resources/rag/calendario.md), the 2027 academic calendar for subsequent and higher-education courses at IFRS, Porto Alegre, approved by CONCAMP on 8 December 2026

If the retrieved context is empty or does not contain the fact, the assistant says it did not find that information in the program documents and points the student to the teacher or the official class channels. It does not invent a date, a grade, a deadline, a workload, an absence, or a rule.

The message includes today's date in the Brasília time zone, so relative phrases such as "this week" or "next term" can be compared with the calendar.
