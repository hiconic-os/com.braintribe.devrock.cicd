// Licensed under the Apache License, Version 2.0.
package devrock.cicd.steps.processor;

import com.braintribe.devrock.mc.api.context.ResolutionScopeAttribute;
import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.Reasons;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.model.processing.service.api.ProceedContext;
import com.braintribe.model.processing.service.api.ReasonedServiceAroundProcessor;
import com.braintribe.model.processing.service.api.ServiceRequestContext;
import com.braintribe.utils.collection.impl.AttributeContexts;
import devrock.cicd.model.api.BuildOptions;
import devrock.step.model.api.StepRequest;
import hiconic.rx.module.api.endpoint.EndpointInput;

/** Keeps the caller's freshness identity across the sequence, including in-process Ant work. */
public class ResolutionScopeAroundProcessor implements ReasonedServiceAroundProcessor<StepRequest, Object> {
    @Override
    public Maybe<?> processReasoned(ServiceRequestContext context, StepRequest request, ProceedContext proceed) {
        String scope;
        try {
            EndpointInput input = EndpointInput.get();
            BuildOptions options = input.findInput(BuildOptions.T);
            scope = options == null ? null : options.getResolutionScope();
            if (scope == null) scope = context.findOrNull(ResolutionScopeAttribute.class);
            if (scope == null) scope = ResolutionScopeAttribute.current();
            scope = ResolutionScopeAttribute.validate(scope);
        } catch (IllegalArgumentException invalid) {
            return Reasons.build(InvalidArgument.T).text(invalid.getMessage()).toMaybe();
        }
        if (scope == null) return proceed.proceedReasoned(context, request);
        var enriched = context.derive().set(ResolutionScopeAttribute.class, scope).build();
        AttributeContexts.push(AttributeContexts.derivePeek().set(ResolutionScopeAttribute.class, scope).build());
        try {
            return proceed.proceedReasoned(enriched, request);
        } finally {
            AttributeContexts.pop();
        }
    }
}
