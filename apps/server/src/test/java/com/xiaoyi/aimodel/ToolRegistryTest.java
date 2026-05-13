package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.tools.ToolImplementation;
import com.xiaoyi.aimodel.tools.ToolRegistry;
import io.micronaut.context.BeanContext;
import io.micronaut.inject.BeanDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ToolRegistryTest {

    @Test
    void shouldLoadAndGetToolByCode() {
        BeanContext beanContext = mock(BeanContext.class);
        BeanDefinition<Object> beanDefinition = mock(BeanDefinition.class);
        InviteCodeToolMock toolInstance = new InviteCodeToolMock();

        when(beanContext.getBeanDefinitions(eq(Object.class), any())).thenReturn(List.of(beanDefinition));
        when(beanDefinition.stringValue(ToolImplementation.class)).thenReturn(Optional.of("generate_invite_code"));
        when(beanContext.getBean(beanDefinition)).thenReturn(toolInstance);

        ToolRegistry registry = new ToolRegistry(beanContext);

        assertTrue(registry.getByToolCode("generate_invite_code").isPresent());
        assertSame(toolInstance, registry.getByToolCode("generate_invite_code").orElseThrow());
        assertEquals(1, registry.getAllToolCodes().size());
    }

    @Test
    void shouldReturnMatchedToolsByCodesInOrder() {
        BeanContext beanContext = mock(BeanContext.class);
        BeanDefinition<Object> firstDefinition = mock(BeanDefinition.class);
        BeanDefinition<Object> secondDefinition = mock(BeanDefinition.class);

        InviteCodeToolMock first = new InviteCodeToolMock();
        OtherToolMock second = new OtherToolMock();

        when(beanContext.getBeanDefinitions(eq(Object.class), any())).thenReturn(List.of(firstDefinition, secondDefinition));
        when(firstDefinition.stringValue(ToolImplementation.class)).thenReturn(Optional.of("generate_invite_code"));
        when(secondDefinition.stringValue(ToolImplementation.class)).thenReturn(Optional.of("another_tool"));
        when(beanContext.getBean(firstDefinition)).thenReturn(first);
        when(beanContext.getBean(secondDefinition)).thenReturn(second);

        ToolRegistry registry = new ToolRegistry(beanContext);
        List<Object> selected = registry.getByToolCodes(List.of("another_tool", "missing_tool", "generate_invite_code"));

        assertEquals(2, selected.size());
        assertSame(second, selected.get(0));
        assertSame(first, selected.get(1));
    }

    @ToolImplementation("generate_invite_code")
    private static class InviteCodeToolMock {
    }

    @ToolImplementation("another_tool")
    private static class OtherToolMock {
    }
}
