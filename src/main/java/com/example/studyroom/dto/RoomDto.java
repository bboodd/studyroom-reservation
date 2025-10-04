package com.example.studyroom.dto;

import java.time.Instant;
import java.util.List;

import com.example.studyroom.domain.Room;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class RoomDto {

	public record CreateRoomRequest(
		@NotNull String name,
		@NotNull String location,
		@Min(1) int capacity
	) {}

	public record RoomAvailabilityResponse(
		Long roomId,
		String name,
		String location,
		int capacity,
		List<ReservationWindow> reservations,
		List<FreeSlot> freeSlots
	) {
		public record ReservationWindow(Long id, Long userId, Instant startAt, Instant endAt) {}
		public record FreeSlot(Instant startAt, Instant endAt) {}
	}

	public record RoomResponse(
		Long id,
		String name,
		String location,
		int capacity
	) {
		public static RoomResponse from(Room r) {
			return new RoomResponse(r.getId(), r.getName(), r.getLocation(), r.getCapacity());
		}
	}
}
