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
package dev.orion.bella.adapter.config;

import java.time.Clock;

import dev.orion.bella.application.AssistantRouter;
import dev.orion.bella.application.CancelMeetingService;
import dev.orion.bella.application.ChatService;
import dev.orion.bella.application.CheckAvailabilityService;
import dev.orion.bella.application.ConversationService;
import dev.orion.bella.application.FindMeetingsService;
import dev.orion.bella.application.IngestService;
import dev.orion.bella.application.RescheduleMeetingService;
import dev.orion.bella.application.ScheduleMeetingService;
import dev.orion.bella.application.ResolveAuthenticatedUserService;
import dev.orion.bella.application.SuggestMeetingSlotsService;
import dev.orion.bella.application.WhatsAppMessageService;
import dev.orion.bella.domain.model.SchedulingRules;
import dev.orion.bella.domain.port.in.CancelMeetingUseCase;
import dev.orion.bella.domain.port.in.ChatUseCase;
import dev.orion.bella.domain.port.in.CheckAvailabilityUseCase;
import dev.orion.bella.domain.port.in.ConversationUseCase;
import dev.orion.bella.domain.port.in.FindMeetingsUseCase;
import dev.orion.bella.domain.port.in.HandleWhatsAppMessageUseCase;
import dev.orion.bella.domain.port.in.IngestDocumentsPort;
import dev.orion.bella.domain.port.in.RescheduleMeetingUseCase;
import dev.orion.bella.domain.port.in.ResolveAuthenticatedUserUseCase;
import dev.orion.bella.domain.port.in.RouterUseCase;
import dev.orion.bella.domain.port.in.ScheduleMeetingUseCase;
import dev.orion.bella.domain.port.in.SuggestMeetingSlotsUseCase;
import dev.orion.bella.domain.port.out.AdministrativeAssistant;
import dev.orion.bella.domain.port.out.AuthPort;
import dev.orion.bella.domain.port.out.CalendarPort;
import dev.orion.bella.domain.port.out.CurrentStudent;
import dev.orion.bella.domain.port.out.EmbeddingRepository;
import dev.orion.bella.domain.port.out.IngestPort;
import dev.orion.bella.domain.port.out.MediaDownloaderPort;
import dev.orion.bella.domain.port.out.MessageSenderPort;
import dev.orion.bella.domain.port.out.QuestionRouter;
import dev.orion.bella.domain.port.out.Repository;
import dev.orion.bella.domain.port.out.SkillActivation;
import dev.orion.bella.domain.port.out.SpeechToTextPort;
import dev.orion.bella.domain.port.out.TeacherAssistant;
import dev.orion.bella.domain.port.out.WebScraperPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * CDI wiring for the application layer.
 *
 * <p>The {@code application} package is kept free of framework annotations so
 * its classes remain plain Java and easy to unit test. This class is the only
 * place responsible for instantiating application services and exposing them
 * as CDI beans through their driving ports.
 *
 * @author Rodrigo Prestes Machado
 */
@ApplicationScoped
public class ApplicationBeans {

    @Inject
    Repository chatRepository;

    /** Port that reports whether a skill took part in the current reply. */
    @Inject
    SkillActivation skillActivation;

    /** Port for embedding-based retrieval, used by the RAG use cases. */
    @Inject
    EmbeddingRepository embeddingRepository;

    /** Port for document ingestion into the embedding store. */
    @Inject
    IngestPort ingestPort;

    /** Port used to scrape URLs into ingestible documents. */
    @Inject
    WebScraperPort webScraperPort;

    /** Port that streams programming replies grounded in RAG context. */
    @Inject
    TeacherAssistant teacherAssistant;

    /** Port that streams administrative course replies. */
    @Inject
    AdministrativeAssistant administrativeAssistant;

    /** Port that resolves the authenticated web user from a JWT. */
    @Inject
    AuthPort authPort;

    /** Port used to send WhatsApp replies. */
    @Inject
    MessageSenderPort messageSenderPort;

    /** Port used to download WhatsApp media. */
    @Inject
    MediaDownloaderPort mediaDownloaderPort;

    /** Port used to transcribe WhatsApp voice notes. */
    @Inject
    SpeechToTextPort speechToTextPort;

    /** Classifies a message as programming or administrative before retrieval. */
    @Inject
    QuestionRouter questionRouter;

    /** Number of context chunks retrieved per message. */
    @ConfigProperty(name = "rag.max-results", defaultValue = "3")
    int ragMaxResults;

    /** Minimum similarity score required for a retrieved chunk to be used as context. */
    @ConfigProperty(name = "rag.min-score", defaultValue = "0.6")
    double ragMinScore;

    /** Maximum idle time, in minutes, between user messages before a new chat session starts. */
    @ConfigProperty(name = "chat.inactivity-threshold-minutes", defaultValue = "30")
    long chatInactivityThresholdMinutes;

    /** Active calendar provider, selected by {@code scheduling.calendar-provider}. */
    @Inject
    CalendarPort calendarPort;

    /** Typed scheduling configuration, mapped into {@link SchedulingRules} for the use cases. */
    @Inject
    SchedulingConfig schedulingConfig;

    /** Student of the conversation that is running the current scheduling tool. */
    @Inject
    CurrentStudent currentStudent;

    /**
     * Produces the {@link ChatUseCase} bean backed by a plain {@link ChatService}.
     *
     * @return the chat use case implementation
     */
    @Produces
    @ApplicationScoped
    public ChatUseCase chatUseCase() {
        long inactivityThresholdMs = chatInactivityThresholdMinutes * 60_000L;
        return new ChatService(chatRepository, routerUseCase(), inactivityThresholdMs, skillActivation);
    }

    /**
     * Produces the {@link ConversationUseCase} bean backed by a plain
     * {@link ConversationService}, used by the authenticated web chat flow.
     *
     * @return the conversation use case implementation
     */
    @Produces
    @ApplicationScoped
    public ConversationUseCase conversationUseCase() {
        return new ConversationService(chatRepository, routerUseCase(), skillActivation);
    }

    /**
     * Produces the {@link ResolveAuthenticatedUserUseCase} bean.
     *
     * @return the authenticated-user use case
     */
    @Produces
    @ApplicationScoped
    public ResolveAuthenticatedUserUseCase resolveAuthenticatedUserUseCase() {
        return new ResolveAuthenticatedUserService(authPort);
    }

    /**
     * Produces the {@link HandleWhatsAppMessageUseCase} bean.
     *
     * @return the WhatsApp message use case
     */
    @Produces
    @ApplicationScoped
    public HandleWhatsAppMessageUseCase handleWhatsAppMessageUseCase(ChatUseCase chatUseCase) {
        return new WhatsAppMessageService(chatUseCase, messageSenderPort, mediaDownloaderPort, speechToTextPort);
    }

    private RouterUseCase routerUseCase() {
        return new AssistantRouter(embeddingRepository, teacherAssistant, administrativeAssistant, questionRouter,
                chatRepository, ragMaxResults, ragMinScore);
    }

    /**
     * Produces the {@link IngestDocumentsPort} bean backed by a plain {@link IngestService}.
     *
     * @return the local-directory ingestion use case implementation
     */
    @Produces
    @ApplicationScoped
    public IngestDocumentsPort ingestDocumentsPort() {
        return new IngestService(ingestPort, webScraperPort);
    }

    /**
     * Produces the {@link CheckAvailabilityUseCase} bean. Not offered to the model.
     *
     * @return the availability use case
     */
    @Produces
    @ApplicationScoped
    public CheckAvailabilityUseCase checkAvailabilityUseCase() {
        return new CheckAvailabilityService(calendarPort, schedulingRules(), clock());
    }

    /**
     * Produces the {@link SuggestMeetingSlotsUseCase} bean.
     *
     * @return the slot suggestion use case
     */
    @Produces
    @ApplicationScoped
    public SuggestMeetingSlotsUseCase suggestMeetingSlotsUseCase() {
        return new SuggestMeetingSlotsService(calendarPort, schedulingRules(), clock());
    }

    /**
     * Produces the {@link ScheduleMeetingUseCase} bean.
     *
     * @return the booking use case
     */
    @Produces
    @ApplicationScoped
    public ScheduleMeetingUseCase scheduleMeetingUseCase() {
        return new ScheduleMeetingService(calendarPort, schedulingRules(), clock(), student());
    }

    /**
     * Produces the {@link FindMeetingsUseCase} bean.
     *
     * @return the meeting search use case
     */
    @Produces
    @ApplicationScoped
    public FindMeetingsUseCase findMeetingsUseCase() {
        return new FindMeetingsService(calendarPort, schedulingRules(), clock(), student());
    }

    /**
     * Produces the {@link RescheduleMeetingUseCase} bean.
     *
     * @return the reschedule use case
     */
    @Produces
    @ApplicationScoped
    public RescheduleMeetingUseCase rescheduleMeetingUseCase() {
        return new RescheduleMeetingService(calendarPort, schedulingRules(), clock(), student());
    }

    /**
     * Produces the {@link CancelMeetingUseCase} bean.
     *
     * @return the cancellation use case
     */
    @Produces
    @ApplicationScoped
    public CancelMeetingUseCase cancelMeetingUseCase() {
        return new CancelMeetingService(calendarPort, schedulingRules(), clock(), student());
    }

    private SchedulingRules schedulingRules() {
        return SchedulingRulesFactory.create(schedulingConfig);
    }

    private Clock clock() {
        return Clock.system(schedulingRules().getTimezone());
    }

    private CurrentStudent student() {
        return currentStudent == null ? CurrentStudent.none() : currentStudent;
    }

}
