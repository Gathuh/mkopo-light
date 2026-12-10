package com.tezzar.notifications.client.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ApiResponse<T>(UUID requestId, String message, T result, LocalDateTime timestamp) {
}
