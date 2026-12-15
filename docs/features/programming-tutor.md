---
layout: default
title: Programming tutor
parent: Features
nav_order: 1
---

# Programming tutor

The programming tutor is Bella herself. She helps students learn the course that the deployment is configured for. She explains the idea behind the code. She does not complete assignments.

## What she covers

What she covers is configurable. The topics come from the discipline corpus of that deployment, indexed at startup. Programming questions are searched in that corpus only.

This version uses the pages of Construção de Páginas Web II, scraped from [cpw2.rpmhub.dev](https://cpw2.rpmhub.dev):

- JavaScript basics: variables, types, operators, control flow, and functions
- The DOM
- AJAX, the Fetch API, and Promises (`async`/`await`)
- Vue.js: reactivity, directives, components, slots, props, and events
- Object-oriented JavaScript
- Web Storage (`localStorage` and `sessionStorage`)
- Node.js and npm
- HTTP: methods, status codes, headers, requests, and responses
- The course project and the practice exams

Answers that rely on the course pages end with the source of the passage she used. General questions can point to a public reference such as MDN. She does not invent a page, a section, or a link.

## How she teaches

For a concept, she starts with the idea, then a short example. For a bug, she helps the student diagnose it: the likely cause, where to look (the browser console, DevTools, the error message), and a suggested fix. She matches the explanation to the student's level and asks one clarifying question when the request is vague.

On exercises, practice exams, and graded work, she gives progressive hints and similar examples. She does not hand over the finished solution, the letter of a multiple-choice item, or code meant to be submitted as the student's own.

## What she leaves to the other assistant

Questions about the pedagogical project, the curriculum, the academic calendar, grades, absences, workload, internships, and complementary activities belong to the [administrative assistant]({% link features/administrative-assistant.md %}). If one of those reaches the tutor without a matching passage in the programming material, she says so and points the student to the teacher or the class Discord. She does not invent a date or a rule.

Booking, moving, or cancelling office hours stays with her. That flow is described in [Scheduling]({% link features/scheduling.md %}).
