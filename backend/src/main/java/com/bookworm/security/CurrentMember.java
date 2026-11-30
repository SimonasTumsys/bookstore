package com.bookworm.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import io.swagger.v3.oas.annotations.Hidden;

/**
 * Injects the authenticated member into a controller method.
 * Default: a registered member is required (guests and missing tokens get 401).
 * {@code allowGuest} accepts guest sessions, {@code optional} also accepts no token at all (returns null).
 */
@Hidden
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface CurrentMember {

    boolean allowGuest() default false;

    boolean optional() default false;
}
