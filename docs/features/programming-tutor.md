---
layout: default
title: Programming tutor
parent: Features
nav_order: 1
---

# Programming tutor

The programming tutor is Bella herself. She is the virtual assistant of professor Rodrigo Prestes Machado. She currently covers Construção de Páginas Web II, Programação para Web II, and Validação e Verificação de Sistemas. She explains the idea behind the code. She does not complete assignments.

When a student greets her, or asks who she is or what she does, she presents herself with that identity, the three courses, and the chat functions: study help, questions about the program, questions about the professor, and office hours.

In Visual Studio Code, when she needs to see the student's code, she asks them to send `\project`. That attaches the open folder for that turn. The student can also attach a selected code or terminal excerpt. She still does not hand over a finished solution.

## What she covers

What she covers is configurable. The topics come from the discipline corpus of that deployment, indexed at startup. Programming questions are searched in that corpus only.

This version scrapes three course sites into the discipline corpus:

Construção de Páginas Web II, from [cpw2.rpmhub.dev](https://cpw2.rpmhub.dev):

- JavaScript basics: variables, types, operators, control flow, and functions
- The DOM
- AJAX, the Fetch API, and Promises (`async`/`await`)
- Vue.js: reactivity, directives, components, slots, props, and events
- Nuxt
- Object-oriented JavaScript
- Web Storage (`localStorage` and `sessionStorage`)
- Node.js and npm
- HTTP: methods, status codes, headers, requests, and responses
- The course project and the practice exams

Programação para Web II, from [pw2.rpmhub.dev](https://pw2.rpmhub.dev):

- Quarkus, microservices, Web Services, REST Client, and JWT
- Configuration, health, metrics, fault tolerance, tracing, and logging
- Hibernate, Panache, and reactive programming
- The course project and the practice exams

Validação e Verificação de Sistemas, from [vvs.rpmhub.dev](https://vvs.rpmhub.dev):

- Static analysis with Maven, PMD, Checkstyle, and Sonar
- Unit, component, system, and release tests
- JUnit, mocks, Rest Assured, K6, JaCoCo, Cypress, Selenium, and Playwright
- Hexagonal architecture
- The course project and the practice exams

When Programação para Web II and Validação e Verificação de Sistemas overlap, building the service uses the first course and testing, coverage, or hexagonal architecture uses the second. The official name of the testing course is Validação e Verificação de Sistemas.

Answers that rely on the course pages end with the source of the passage she used. General questions can point to a public reference such as MDN, Quarkus, or JUnit. She does not invent a page, a section, or a link.

## How she teaches

For a concept, she starts with the idea, then a short example. For a bug, she helps the student diagnose it: the likely cause, where to look (the browser console, DevTools, the error message), and a suggested fix. She matches the explanation to the student's level and asks one clarifying question when the request is vague.

On exercises, practice exams, and graded work, she gives progressive hints and similar examples. She does not hand over the finished solution, the letter of a multiple-choice item, or code meant to be submitted as the student's own.

## What she leaves to the other assistant

Questions about the pedagogical project, the curriculum, the academic calendar, grades, absences, workload, internships, complementary activities, and the professor belong to the [administrative assistant]({% link features/administrative-assistant.md %}). If one of those reaches the tutor without a matching passage in the programming material, she says so and points the student to the teacher or the class Discord (`#cpw2`, `#pw2`, or `#vvs`). She does not invent a date or a rule.

Booking, moving, or cancelling office hours stays with her. That flow is described in [Scheduling]({% link features/scheduling.md %}).
