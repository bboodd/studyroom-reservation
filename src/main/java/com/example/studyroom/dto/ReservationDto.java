package com.example.studyroom.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public class ReservationDto {

	public record CreateReservationRequest(
		@NotNull Long roomId,
		@NotNull Instant startAt,
		@NotNull Instant endAt
	) {}

	public record ReservationResponse(
		Long id,
		Long roomId,
		Long userId,
		Instant startAt,
		Instant endAt
	) {}
}
