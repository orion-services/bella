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

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.agent.tool.ToolSpecifications;
import dev.langchain4j.invocation.InvocationContext;
import dev.langchain4j.service.tool.DefaultToolExecutor;
import dev.langchain4j.service.tool.ToolExecutionResult;
import dev.langchain4j.service.tool.ToolExecutor;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.ToolProviderRequest;
import dev.langchain4j.service.tool.ToolProviderResult;
import dev.orion.bella.domain.port.out.SkillActivation;
import io.quarkus.logging.Log;
import io.quarkiverse.langchain4j.runtime.skills.SkillsConfigurator;
import io.quarkiverse.langchain4j.skills.runtime.DefaultSkillsConfigurator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

/**
 * Replaces the English skills catalogue with a Portuguese instruction for the teacher agent.
 *
 * <p>The default configurator remains responsible for loading skills and exposing
 * {@code activate_skill}. This bean changes the system message appended to the prompt
 * and records, through {@link SkillActivation}, when that tool runs.</p>
 *
 * @author Rodrigo Prestes Machado
 */
@ApplicationScoped
public class TeacherSkillsConfigurator implements SkillsConfigurator {

    /** Tool the model calls to load a skill into the conversation. */
    private static final String ACTIVATE_SKILL = "activate_skill";

    private final DefaultSkillsConfigurator delegate;

    private final SkillActivation skillActivation;

    private final Instance<TeacherSchedulingTools> schedulingTools;

    private final SchedulingToolTexts schedulingTexts;

    private final String schedulingInstructions;

    /**
     * Creates the configurator that delegates skill wiring to the extension default
     * and also exposes the online office-hour tools.
     *
     * <p>The scheduling tools are resolved only when a turn asks for tools, so building
     * the teacher agent does not cycle through the use cases that this class helps wire.
     *
     * @param delegate         built-in configurator that loads skills and builds the tool provider
     * @param skillActivation  port that remembers a skill activation until the reply is saved
     * @param schedulingTools  tools that book, move and cancel Google Meet office hours
     */
    @Inject
    public TeacherSkillsConfigurator(DefaultSkillsConfigurator delegate, SkillActivation skillActivation,
            Instance<TeacherSchedulingTools> schedulingTools) {
        this.delegate = delegate;
        this.skillActivation = skillActivation;
        this.schedulingTools = schedulingTools;
        this.schedulingTexts = SchedulingToolTexts.tools();
        this.schedulingInstructions = SchedulingToolTexts.instructions();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ToolProvider createToolProvider(List<String> skillNames) {
        ToolProvider delegateProvider = delegate.createToolProvider(skillNames);
        return new ToolProvider() {
            @Override
            public ToolProviderResult provideTools(ToolProviderRequest request) {
                TeacherSchedulingTools tools = schedulingTools.get();
                // The instance is a CDI proxy. Reading annotations on it yields no tools.
                List<ToolSpecification> scheduling = described(
                        ToolSpecifications.toolSpecificationsFrom(TeacherSchedulingTools.class));
                Map<String, Method> schedulingMethods = schedulingMethods();
                ToolProviderResult skills = markingActivateSkill(delegateProvider.provideTools(request),
                        request.chatMemoryId());
                ToolProviderResult.Builder builder = ToolProviderResult.builder();
                skills.aiServiceTools().forEach(builder::add);
                for (ToolSpecification specification : scheduling) {
                    Method method = schedulingMethods.get(specification.name());
                    if (method == null) {
                        throw new IllegalStateException("Ferramenta sem método: " + specification.name());
                    }
                    builder.add(specification, new DefaultToolExecutor(tools, method));
                }
                if (skills.immediateReturnToolNames() != null && !skills.immediateReturnToolNames().isEmpty()) {
                    builder.immediateReturnToolNames(skills.immediateReturnToolNames());
                }
                ToolProviderResult provided = builder.build();
                Log.info("Ferramentas do professor: " + provided.tools().keySet().stream()
                        .map(ToolSpecification::name)
                        .toList());
                return provided;
            }

            @Override
            public boolean isDynamic() {
                return delegateProvider.isDynamic();
            }
        };
    }

    private List<ToolSpecification> described(List<ToolSpecification> specifications) {
        List<ToolSpecification> described = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (ToolSpecification specification : specifications) {
            used.add(specification.name());
            if (specification.parameters() != null && specification.parameters().properties() != null) {
                specification.parameters().properties().keySet()
                        .forEach(name -> used.add(specification.name() + "." + name));
            }
            described.add(schedulingTexts.describe(specification));
        }
        if (!used.equals(schedulingTexts.keys())) {
            Set<String> missing = new HashSet<>(used);
            missing.removeAll(schedulingTexts.keys());
            Set<String> extra = new HashSet<>(schedulingTexts.keys());
            extra.removeAll(used);
            throw new IllegalStateException(
                    "Textos de atendimento divergentes. Faltando: " + missing + ". Sobrando: " + extra + ".");
        }
        return described;
    }

    private static Map<String, Method> schedulingMethods() {
        Map<String, Method> methods = new HashMap<>();
        for (Method method : TeacherSchedulingTools.class.getDeclaredMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool == null) {
                continue;
            }
            String name = tool.name() == null || tool.name().isBlank() ? method.getName() : tool.name();
            methods.put(name, method);
        }
        return methods;
    }

    /**
     * Wraps {@code activate_skill} so a successful call marks the conversation.
     *
     * @param result     tools exposed by the default configurator
     * @param memoryId   chat id of the turn, used as the assistant memory id
     * @return the same tools, with the activation tool recording the conversation
     */
    private ToolProviderResult markingActivateSkill(ToolProviderResult result, Object memoryId) {
        String conversationId = memoryId == null ? null : memoryId.toString();
        ToolProviderResult.Builder builder = ToolProviderResult.builder();
        result.aiServiceTools().forEach(tool -> {
            if (ACTIVATE_SKILL.equals(tool.name()) && conversationId != null) {
                builder.add(tool.toBuilder()
                        .toolExecutor(markingExecutor(tool.toolExecutor(), conversationId))
                        .build());
            } else {
                builder.add(tool);
            }
        });
        if (result.immediateReturnToolNames() != null && !result.immediateReturnToolNames().isEmpty()) {
            builder.immediateReturnToolNames(result.immediateReturnToolNames());
        }
        return builder.build();
    }

    /**
     * Marks the conversation and then runs the original skill executor.
     *
     * @param original       executor that loads the skill instructions
     * @param conversationId chat id to mark
     * @return an executor that records the activation before delegating
     */
    private ToolExecutor markingExecutor(ToolExecutor original, String conversationId) {
        return new ToolExecutor() {
            @Override
            public String execute(ToolExecutionRequest request, Object memoryId) {
                skillActivation.mark(conversationId);
                return original.execute(request, memoryId);
            }

            @Override
            public ToolExecutionResult executeWithContext(ToolExecutionRequest request, InvocationContext context) {
                skillActivation.mark(conversationId);
                return original.executeWithContext(request, context);
            }
        };
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String formatAvailableSkills(List<String> skillNames) {
        return delegate.formatAvailableSkills(skillNames);
    }

    /**
     * Tells the model, in Portuguese, which skills exist, when to activate them,
     * and to follow the returned study strategy over hints, sketches, and step-by-step help.
     *
     * @param skillNames skill names exposed to this AI service
     * @return the catalogue plus the activation instruction
     */
    @Override
    public String buildSkillsSystemMessage(List<String> skillNames) {
        return """
                Você tem acesso às seguintes skills:
                %s
                Ative a skill antes de qualquer frase ao estudante quando a mensagem remeter \
                a querer a resolução pronta, sem compreender como o problema, a questão ou a tarefa \
                se resolve. Exemplos, não uma lista fechada: resolver um exercício, indicar a \
                alternativa, entregar o código, dizer a resposta, colar o enunciado, pedir o \
                resultado ou pedir para fazer no lugar dele. Siga somente o que a skill devolver. \
                Nesse turno, o retorno é uma estratégia de vários passos de estudo e vale mais do \
                que o formato usual da resposta: substitui dica, esboço e ajuda por etapas. \
                Não ative em cumprimento, em pergunta administrativa do curso (PPC, ementa, \
                carga horária, calendário, notas, faltas, estágio, TCC, atividades complementares), \
                nem quando o estudante já está compreendendo (pede o conceito, traz um erro ou \
                mostra uma tentativa). Não ative em pedido de atendimento com o professor. \
                Se essas instruções já estiverem nesta conversa, não ative \
                de novo. Não diga o nome da skill ao estudante.

                %s
                """.formatted(formatAvailableSkills(skillNames), schedulingInstructions);
    }
}
