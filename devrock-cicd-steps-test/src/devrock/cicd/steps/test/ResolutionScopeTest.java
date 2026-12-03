// Licensed under the Apache License, Version 2.0.
package devrock.cicd.steps.test;

import static org.junit.Assert.*;
import java.io.File;
import java.util.List;
import org.junit.Test;
import com.braintribe.devrock.mc.api.context.ResolutionScopeAttribute;
import com.braintribe.utils.collection.impl.AttributeContexts;
import devrock.process.execution.ProcessExecutionBuilder;

public class ResolutionScopeTest {
    @Test public void interceptorRegistrationDoesNotRequireTheOptionalSequencer() {
        var registry = new com.braintribe.model.processing.service.common.ConfigurableDispatchingServiceProcessor();
        new devrock.cicd.steps.wire.space.DevrockCicdStepsRxModuleSpace().registerCrossDomainInterceptors(registry);
    }

    @Test public void noScopeLeavesTheOriginalServiceAndAmbientContextsUntouched() {
        org.junit.Assume.assumeTrue(ResolutionScopeAttribute.current() == null);
        var context = new com.braintribe.model.processing.service.commons.StandardServiceRequestContext(new com.braintribe.model.processing.service.common.eval.ConfigurableServiceRequestEvaluator());
        var ambient = AttributeContexts.peek();
        var request = devrock.cicd.model.api.test.Test1Request.T.create();
        var result = new devrock.cicd.steps.processor.ResolutionScopeAroundProcessor().processReasoned(context, request, proceed((c, r) -> {
            assertSame(context, c);
            assertSame(request, r);
            assertSame(ambient, AttributeContexts.peek());
            return com.braintribe.gm.model.reason.Maybe.complete("unchanged");
        }));
        assertEquals("unchanged", result.get());
        assertSame(ambient, AttributeContexts.peek());
    }

    @Test public void modeledCliScopeReachesMcAndIsRestoredEvenAfterFailure() {
        var options = devrock.cicd.model.api.BuildOptions.T.create();
        options.setResolutionScope("pipeline-option");
        withOptions(options, () -> {
            var context = new com.braintribe.model.processing.service.commons.StandardServiceRequestContext(new com.braintribe.model.processing.service.common.eval.ConfigurableServiceRequestEvaluator());
            var ambient = AttributeContexts.peek();
            try {
                new devrock.cicd.steps.processor.ResolutionScopeAroundProcessor().processReasoned(context,
                        devrock.cicd.model.api.test.Test1Request.T.create(), proceed((c, r) -> {
                            assertEquals("pipeline-option", c.findOrNull(ResolutionScopeAttribute.class));
                            assertEquals("pipeline-option", com.braintribe.devrock.mc.api.context.ResolutionScopeAttribute.find(
                                    com.braintribe.devrock.mc.api.context.OperationContext.create()));
                            throw new IllegalStateException("step failed");
                        }));
                fail("Step failure must propagate");
            } catch (IllegalStateException expected) {
                assertEquals("step failed", expected.getMessage());
            }
            assertSame(ambient, AttributeContexts.peek());
            assertNull(context.findOrNull(ResolutionScopeAttribute.class));
        });
    }

    @Test public void invalidScopeIsReasonedBeforeExecutingTheStep() {
        var options = devrock.cicd.model.api.BuildOptions.T.create();
        options.setResolutionScope("bad\nscope");
        withOptions(options, () -> {
            var result = new devrock.cicd.steps.processor.ResolutionScopeAroundProcessor().processReasoned(
                    new com.braintribe.model.processing.service.commons.StandardServiceRequestContext(new com.braintribe.model.processing.service.common.eval.ConfigurableServiceRequestEvaluator()),
                    devrock.cicd.model.api.test.Test1Request.T.create(), proceed((c, r) -> {
                        throw new AssertionError("Invalid input must never execute a step");
                    }));
            assertTrue(result.isUnsatisfiedBy(com.braintribe.gm.model.reason.essential.InvalidArgument.T));
        });
    }

    private static void withOptions(devrock.cicd.model.api.BuildOptions options, Runnable action) {
        var input = new hiconic.rx.module.api.endpoint.EndpointInput() {
            @SuppressWarnings("unchecked")
            public <I extends com.braintribe.model.generic.GenericEntity> I findInput(com.braintribe.model.generic.reflection.EntityType<I> type) {
                return type.isInstance(options) ? (I) options : null;
            }
            public <I extends com.braintribe.model.generic.GenericEntity> List<I> findInputs(com.braintribe.model.generic.reflection.EntityType<I> type) {
                I value = findInput(type);
                return value == null ? List.of() : List.of(value);
            }
        };
        AttributeContexts.push(AttributeContexts.derivePeek().set(hiconic.rx.module.api.endpoint.EndpointInputAttribute.class, input).build());
        try { action.run(); } finally { AttributeContexts.pop(); }
    }

    private static com.braintribe.model.processing.service.api.ProceedContext proceed(java.util.function.BiFunction<
            com.braintribe.model.processing.service.api.ServiceRequestContext, com.braintribe.model.service.api.ServiceRequest,
            com.braintribe.gm.model.reason.Maybe<?>> next) {
        return new com.braintribe.model.processing.service.api.ProceedContext() {
            public <T> T proceed(com.braintribe.model.service.api.ServiceRequest request) { throw new UnsupportedOperationException(); }
            public <T> T proceed(com.braintribe.model.processing.service.api.ServiceRequestContext context, com.braintribe.model.service.api.ServiceRequest request) { throw new UnsupportedOperationException(); }
            public <T> com.braintribe.gm.model.reason.Maybe<T> proceedReasoned(com.braintribe.model.service.api.ServiceRequest request) { throw new UnsupportedOperationException(); }
            @SuppressWarnings("unchecked")
            public <T> com.braintribe.gm.model.reason.Maybe<T> proceedReasoned(com.braintribe.model.processing.service.api.ServiceRequestContext context, com.braintribe.model.service.api.ServiceRequest request) {
                return (com.braintribe.gm.model.reason.Maybe<T>) next.apply(context, request);
            }
        };
    }

    public static class Child {
        public static void main(String[] args) {
            System.out.print(ResolutionScopeAttribute.current());
        }
    }

    @Test public void subprocessReceivesCallerScopeWithoutChangingGlobalProperties() {
        String previous = System.getProperty(ResolutionScopeAttribute.PROPERTY);
        AttributeContexts.push(AttributeContexts.derivePeek().set(ResolutionScopeAttribute.class, "pipeline-child-test").build());
        try {
            String java = new File(System.getProperty("java.home"), "bin/java").getPath();
            var result = new ProcessExecutionBuilder(List.of(java, "-cp", System.getProperty("java.class.path"), Child.class.getName()), new File(".")).run();
            assertEquals(result.getErrorText(), 0, result.getRetVal());
            assertEquals("pipeline-child-test", result.getNormalText().trim());
            assertEquals(previous, System.getProperty(ResolutionScopeAttribute.PROPERTY));
        } finally {
            AttributeContexts.pop();
        }
    }
}
