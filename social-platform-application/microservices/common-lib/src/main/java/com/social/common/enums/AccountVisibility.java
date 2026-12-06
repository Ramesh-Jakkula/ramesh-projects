package com.social.common.enums;
/**
 * Account-level visibility chosen by the owner. PUBLIC accounts expose profile
 * details and timeline posts to everyone; PRIVATE accounts restrict both to
 * approved/emitted followers and to the owner. Distinct from post-service's
 * per-post {@code PostVisibility}: an account being PUBLIC does not force its
 * individual posts to be public.
 */
public enum AccountVisibility {
    /** Default: anyone can view the profile and its posts. */
    PUBLIC,

    /** Profile details hidden and posts filtered for non-followers. */
    PRIVATE
}