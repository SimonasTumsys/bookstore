package com.bookworm.security;

import com.bookworm.domain.Member;
import com.bookworm.exception.ApiException;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

@Component
public class CurrentMemberResolver implements HandlerMethodArgumentResolver {

    private static final String GENERIC = "Authentication required";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentMember.class)
                && Member.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mav, NativeWebRequest request,
            WebDataBinderFactory binderFactory) {
        CurrentMember options = parameter.getParameterAnnotation(CurrentMember.class);
        Member member = (Member) request.getAttribute(TokenAuthFilter.MEMBER_ATTRIBUTE,
                RequestAttributes.SCOPE_REQUEST);
        if (member == null) {
            if (options.optional()) {
                return null;
            }
            throw ApiException.unauthorized(GENERIC);
        }
        if (!options.allowGuest() && !member.isRegistered()) {
            throw ApiException.unauthorized(GENERIC);
        }
        return member;
    }
}
