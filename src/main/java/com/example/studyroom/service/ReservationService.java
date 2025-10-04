package com.example.studyroom.service;

import java.time.Instant;
import java.util.NoSuchElementException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.studyroom.auth.AuthContext;
import com.example.studyroom.domain.Reservation;
import com.example.studyroom.domain.Room;
import com.example.studyroom.dto.ReservationDto;
import com.example.studyroom.repository.ReservationRepository;
import com.example.studyroom.repository.RoomRepository;


@Service
public class ReservationService {
	private final ReservationRepository reservationRepository;
	private final RoomRepository roomRepository;

	public ReservationService(ReservationRepository reservationRepository, RoomRepository roomRepository) {
		this.reservationRepository = reservationRepository;
		this.roomRepository = roomRepository;
	}

	@Transactional
	public ReservationDto.ReservationResponse createReservation(ReservationDto.CreateReservationRequest req, AuthContext ctx) {
		if (ctx == null) throw new SecurityException("UNAUTHORIZED");
		if (ctx.userId() == null) throw new SecurityException("FORBIDDEN_RESERVATION_REQUIRES_USER");

		validateRange(req.startAt(), req.endAt());

		Room room = roomRepository.findById(req.roomId())
			.orElseThrow(() -> new NoSuchElementException("room not found"));

		try {
			var saved = reservationRepository.save(new Reservation(room, ctx.userId(), req.startAt(), req.endAt()));
			return new ReservationDto.ReservationResponse(saved.getId(), room.getId(), ctx.userId(), saved.getStartAt(), saved.getEndAt());
		} catch (DataIntegrityViolationException e) {
			if (isExclusionViolation(e)) throw new IllegalStateException("CONFLICT_OVERLAP");
			throw e;
		}
	}

	private void validateRange(Instant start, Instant end) {
		if (start == null || end == null || !start.isBefore(end))
			throw new IllegalArgumentException("startAt < endAt");
	}

	private boolean isExclusionViolation(DataIntegrityViolationException e) {
		Throwable root = e.getMostSpecificCause();

		return root != null && root.getMessage() != null && root.getMessage().contains("exclusion constraint")
			|| (root instanceof org.postgresql.util.PSQLException p && "23P01".equals(p.getSQLState()));
	}

	@Transactional
	public void cancelReservation(Long id, AuthContext ctx) {
		if (ctx == null) throw new SecurityException("UNAUTHORIZED");
		var reservation = reservationRepository.findById(id).orElseThrow(() -> new NoSuchElementException("reservation not found"));
		if (!(ctx.isAdmin()) || ctx.isOwner(reservation.getUserId()))
			throw new SecurityException("FORBIDDEN");
		reservationRepository.delete(reservation);
	}
}
