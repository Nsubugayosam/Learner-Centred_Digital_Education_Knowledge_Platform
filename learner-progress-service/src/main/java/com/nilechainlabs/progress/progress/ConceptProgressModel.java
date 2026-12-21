package com.nilechainlabs.progress.progress;

/**
 * Roadmap §61's first progress model: deterministic, explainable, versioned — never an opaque
 * ML-based mastery model. {@link #VERSION} must change whenever this rule changes, so historical
 * rows computed under an earlier version are never silently reinterpreted as if freshly computed
 * (a persisted row's {@code model_version} column records which version produced it).
 */
public final class ConceptProgressModel {
  public static final int VERSION = 1;
  private static final double NEEDS_REVIEW_BELOW = 0.5;
  private static final double SECURE_AT_OR_ABOVE = 0.8;

  private ConceptProgressModel() {}

  /** Status by evidence ratio and the reader can verify its own "correctTotal / possibleTotal". */
  public enum Status { NEEDS_REVIEW, DEVELOPING, SECURE }

  /** {@code possibleTotal} must be positive; the caller never classifies concepts with no score. */
  public static Status classify(int correctTotal, int possibleTotal) {
    if (possibleTotal <= 0 || correctTotal < 0 || correctTotal > possibleTotal) {
      throw new IllegalArgumentException("Invalid evidence totals for classification");
    }
    double ratio = (double) correctTotal / possibleTotal;
    if (ratio < NEEDS_REVIEW_BELOW) {
      return Status.NEEDS_REVIEW;
    }
    if (ratio < SECURE_AT_OR_ABOVE) {
      return Status.DEVELOPING;
    }
    return Status.SECURE;
  }
}
