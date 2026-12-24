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

import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Fails application startup when {@code scheduling.*} cannot be turned into valid rules.
 *
 * @author Rodrigo Prestes Machado
 */
@Startup
@ApplicationScoped
public class SchedulingStartup {

    /**
     * Validates the scheduling configuration as soon as the bean is created.
     *
     * @param config typed scheduling configuration
     */
    @Inject
    public SchedulingStartup(SchedulingConfig config) {
        SchedulingRulesFactory.create(config);
    }
}
