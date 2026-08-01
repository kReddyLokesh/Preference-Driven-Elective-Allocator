package com.eaoptimizer.backend.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Small convenience wrapper so controllers write
 * `currentUserResolver.resolve(authentication)` instead of repeating the
 * cast-to-CustomUserDetails-then-getUser() dance in every method. Not
 * strictly necessary (controllers could do the cast themselves) but keeps
 * that detail in one place if the UserDetails implementation ever changes.
 */
@Component
public class CurrentUserResolver {

    public com.eaoptimizer.backend.entity.User resolve(Authentication authentication) {
        CustomUserDetails details = (CustomUserDetails) authentication.getPrincipal();
        return details.getUser();
    }
}
