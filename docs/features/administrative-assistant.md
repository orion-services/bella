---
layout: default
title: Administrative assistant
parent: Features
nav_order: 2
---

# Administrative assistant

The administrative assistant answers institutional questions about the Sistemas para Internet program at IFRS, Porto Alegre campus, and questions about professor Rodrigo Prestes Machado. It works in the same chat as Bella, the professor's virtual assistant. It does not teach programming and it does not write exercise code. It does not introduce itself in Bella's place.

## What it answers

A classifier labels each message `COURSE` or `DISCIPLINE` and rewrites it as a standalone search query.

`COURSE` covers facts that live in official program documents or on the professor's public pages, even when the question names a course such as Construção de Páginas Web II:

- syllabus, objectives, prerequisites, workload, bibliography, or term of any course
- the pedagogical project: graduate profile, competencies, curriculum, duration, degree
- the academic calendar, deadlines, absences, grades, and grade review
- regulations for internships, the final project, complementary activities, and graduation requirements
- the professor's profile, contact, research projects, publications, and the courses he teaches, when the question is about him rather than about lesson content

`DISCIPLINE` covers programming help and office hours with the teacher. Naming a course does not by itself make a question `DISCIPLINE`. Asking what a course studies, or for its syllabus or prerequisites, is `COURSE`.

A short follow-up ("and make a table", "summarize") keeps the previous subject. An explicit change of subject does not. Asking to book office hours does not inherit a previous question about the pedagogical project.

## Documents

The assistant answers only from the passages retrieved for that message. Each passage starts with a `Fonte:` line. When the answer uses a passage, it ends by copying that label. It cites only the passages it actually used.

The program corpus is indexed from local files and from the professor's public pages:

- [ppc-sistemas-para-internet.md](https://github.com/orion-services/bella/blob/main/src/main/resources/rag/ppc-sistemas-para-internet.md), the pedagogical project of the Sistemas para Internet program (December 2025)
- [calendario.md](https://github.com/orion-services/bella/blob/main/src/main/resources/rag/calendario.md), the 2027 academic calendar for subsequent and higher-education courses at IFRS, Porto Alegre, approved by CONCAMP on 8 December 2026
- [rpmhub.dev](https://rpmhub.dev/), [courses](https://rpmhub.dev/disciplinas.html), [projects](https://rpmhub.dev/projetos.html), and [publications](https://rpmhub.dev/publicacoes.html)

The professor pages may be in English. The assistant still answers in Brazilian Portuguese. The courses page lists topics; the official syllabus, workload, and prerequisites still come from the pedagogical project. When it names the testing course, it uses Validação e Verificação de Sistemas.

If the retrieved context is empty or does not contain the fact, the assistant says it did not find that information in the program documents and points the student to the teacher or the official class channels. It does not invent a date, a grade, a deadline, a workload, an absence, or a rule.

The message includes today's date in the Brasília time zone, so relative phrases such as "this week" or "next term" can be compared with the calendar.
