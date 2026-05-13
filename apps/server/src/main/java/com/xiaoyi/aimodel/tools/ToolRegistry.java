package com.xiaoyi.aimodel.tools;

import io.micronaut.context.BeanContext;
import io.micronaut.inject.BeanDefinition;
import io.micronaut.inject.qualifiers.Qualifiers;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Singleton
public class ToolRegistry {

    private final Map<String, Object> toolInstances;

    public ToolRegistry(BeanContext beanContext) {
        this.toolInstances = Collections.unmodifiableMap(loadToolInstances(beanContext));
    }

    public Optional<Object> getByToolCode(String toolCode) {
        if (toolCode == null || toolCode.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(toolInstances.get(toolCode));
    }

    public List<Object> getByToolCodes(List<String> toolCodes) {
        if (toolCodes == null || toolCodes.isEmpty()) {
            return List.of();
        }
        List<Object> tools = new ArrayList<>();
        for (String toolCode : toolCodes) {
            Object tool = toolInstances.get(toolCode);
            if (tool != null) {
                tools.add(tool);
            }
        }
        return tools;
    }

    public List<String> getPromptInstructionsByToolCodes(List<String> toolCodes) {
        if (toolCodes == null || toolCodes.isEmpty()) {
            return List.of();
        }
        List<String> instructions = new ArrayList<>();
        for (String toolCode : toolCodes) {
            Object tool = toolInstances.get(toolCode);
            if (tool instanceof ToolPromptInstructionProvider provider) {
                String instruction = provider.promptInstruction();
                if (instruction != null && !instruction.isBlank()) {
                    instructions.add(instruction);
                }
            }
        }
        return instructions;
    }

    public Set<String> getAllToolCodes() {
        return toolInstances.keySet();
    }

    private Map<String, Object> loadToolInstances(BeanContext beanContext) {
        Collection<BeanDefinition<Object>> definitions = beanContext.getBeanDefinitions(
            Object.class,
            Qualifiers.byStereotype(ToolImplementation.class)
        );
        Map<String, Object> instances = new LinkedHashMap<>();
        for (BeanDefinition<Object> definition : definitions) {
            Optional<String> codeOptional = definition.stringValue(ToolImplementation.class);
            if (codeOptional.isEmpty() || codeOptional.get().isBlank()) {
                continue;
            }
            String toolCode = codeOptional.get();
            Object bean = beanContext.getBean(definition);
            Object previous = instances.putIfAbsent(toolCode, bean);
            if (previous != null) {
                throw new IllegalStateException("Duplicate tool implementation for toolCode: " + toolCode);
            }
        }
        log.info("tool registry initialized codes={} count={}", instances.keySet(), instances.size());
        return instances;
    }
}
