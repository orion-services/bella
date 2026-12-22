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
package dev.orion.bella.domain.model;

/**
 * Channel that produced a {@link UserMessage}.
 *
 * <p>Stored on the student message so later analysis can tell whether the
 * prompt came from the website, the VS Code extension or WhatsApp. Agent
 * replies leave this field empty.</p>
 *
 * @author Rodrigo Prestes Machado
 */
public enum MessageSource {

    /** Authenticated website chat. */
    WEB,

    /** Authenticated VS Code extension chat. */
    VSCODE,

    /** Phone-based WhatsApp chat. */
    WHATSAPP
}
