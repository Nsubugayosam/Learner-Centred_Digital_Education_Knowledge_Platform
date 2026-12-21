package com.nilechainlabs.knowledge.library.dto;

import java.math.BigDecimal;

public record ReaderStateRequest(String position, BigDecimal percentageComplete) {
}
