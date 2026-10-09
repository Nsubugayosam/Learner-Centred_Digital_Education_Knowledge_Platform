package com.nilechainlabs.library.dto;

import java.math.BigDecimal;

public record ReaderStateRequest(String position, BigDecimal percentageComplete) {
}
