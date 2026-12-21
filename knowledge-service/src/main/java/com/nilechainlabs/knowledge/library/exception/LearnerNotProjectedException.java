package com.nilechainlabs.knowledge.library.exception;

import org.springframework.http.HttpStatus;

/** The caller's learner profile hasn't been projected locally yet — either it genuinely doesn't
 *  exist, or (rare) the LearnerCreated event hasn't been consumed yet. 409, not 404: this is a
 *  transient-consistency condition for a real user, not "this resource never existed". */
public class LearnerNotProjectedException extends BusinessException {
    public LearnerNotProjectedException() {
        super("No learner profile is available yet for this account — if you just created one, "
                        + "try again in a moment.",
                HttpStatus.CONFLICT, "LEARNER_NOT_PROJECTED");
    }
}
