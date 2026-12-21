package com.nilechainlabs.progress.progress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** Known-input/known-output regression for roadmap §61's deterministic first progress model. */
class ConceptProgressModelTest {

  @Test
  void belowHalfCorrectNeedsReview() {
    assertThat(ConceptProgressModel.classify(0, 10))
        .isEqualTo(ConceptProgressModel.Status.NEEDS_REVIEW);
    assertThat(ConceptProgressModel.classify(4, 10))
        .isEqualTo(ConceptProgressModel.Status.NEEDS_REVIEW);
  }

  @Test
  void betweenHalfAndEightyPercentIsDeveloping() {
    assertThat(ConceptProgressModel.classify(5, 10))
        .isEqualTo(ConceptProgressModel.Status.DEVELOPING);
    assertThat(ConceptProgressModel.classify(7, 10))
        .isEqualTo(ConceptProgressModel.Status.DEVELOPING);
  }

  @Test
  void eightyPercentOrAboveIsSecure() {
    assertThat(ConceptProgressModel.classify(8, 10))
        .isEqualTo(ConceptProgressModel.Status.SECURE);
    assertThat(ConceptProgressModel.classify(10, 10))
        .isEqualTo(ConceptProgressModel.Status.SECURE);
  }

  @Test
  void boundariesAreExact() {
    assertThat(ConceptProgressModel.classify(1, 2)).isEqualTo(ConceptProgressModel.Status.DEVELOPING);
    assertThat(ConceptProgressModel.classify(4, 5)).isEqualTo(ConceptProgressModel.Status.SECURE);
    assertThat(ConceptProgressModel.classify(49, 100))
        .isEqualTo(ConceptProgressModel.Status.NEEDS_REVIEW);
    assertThat(ConceptProgressModel.classify(50, 100))
        .isEqualTo(ConceptProgressModel.Status.DEVELOPING);
    assertThat(ConceptProgressModel.classify(79, 100))
        .isEqualTo(ConceptProgressModel.Status.DEVELOPING);
    assertThat(ConceptProgressModel.classify(80, 100))
        .isEqualTo(ConceptProgressModel.Status.SECURE);
  }

  @Test
  void invalidTotalsAreRejected() {
    assertThatThrownBy(() -> ConceptProgressModel.classify(1, 0))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> ConceptProgressModel.classify(-1, 10))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> ConceptProgressModel.classify(11, 10))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
