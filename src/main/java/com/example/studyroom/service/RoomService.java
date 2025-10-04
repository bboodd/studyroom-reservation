package com.example.studyroom.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.studyroom.auth.AuthContext;
import com.example.studyroom.domain.Reservation;
import com.example.studyroom.domain.Room;
import com.example.studyroom.dto.RoomDto;
import com.example.studyroom.repository.ReservationRepository;
import com.example.studyroom.repository.RoomRepository;

@Service
public class RoomService {
	private final RoomRepository roomRepository;
	private final ReservationRepository reservationRepository;

	public RoomService(RoomRepository roomRepository, ReservationRepository reservationRepository) {
		this.roomRepository = roomRepository;
		this.reservationRepository = reservationRepository;
	}

	@Transactional
	public Room createRoom(String name, String location, int capacity, AuthContext ctx) {
		if (ctx == null) throw new SecurityException("UNAUTHORIZED");
		if (!ctx.isAdmin()) throw new SecurityException("FORBIDDEN");
		return roomRepository.save(new Room(name, location, capacity));
	}


	@Transactional(readOnly = true)
	public List<RoomDto.RoomAvailabilityResponse> availability(LocalDate dateUtc) {
		// 1) 날짜 구간을 [00:00Z, +1일 00:00Z)로 잡기
		Instant dayStart = dateUtc.atStartOfDay(ZoneOffset.UTC).toInstant();
		Instant dayEnd = dateUtc.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

		// 2) 방 전체와, 해당 구간과 겹치는 예약 전체 조회
		var allRooms = roomRepository.findAll();
		var allReservation = reservationRepository.findAllOverlapping(dayStart, dayEnd);

		// 3) 방 별로 예약 묶기
		Map<Long, List<Reservation>> byRoom = allReservation.stream()
			.collect(Collectors.groupingBy(r -> r.getRoom().getId(), LinkedHashMap::new, Collectors.toList()));

		// 4) 방 별 free slot 계산
		List<RoomDto.RoomAvailabilityResponse> result = new ArrayList<>();
		for (Room room : allRooms) {
			List<Reservation> list = byRoom.getOrDefault(room.getId(), List.of());

			// 빈 구간 계산: 커서를 dayStart로 두고 예약 사이의 간격을 수집
			Instant cursor = dayStart;
			List<RoomDto.RoomAvailabilityResponse.ReservationWindow> reservationWindows = new ArrayList<>();
			List<RoomDto.RoomAvailabilityResponse.FreeSlot> freeSlots = new ArrayList<>();

			for (Reservation r : list) {
				Instant s = r.getStartAt();
				Instant e = r.getEndAt();
				if (s.isAfter(cursor)) {
					freeSlots.add(new RoomDto.RoomAvailabilityResponse.FreeSlot(cursor, s));
				}
				cursor = e.isAfter(cursor) ? e : cursor; // 반개 구간이므로 같은 시각이면 이동 없음
				reservationWindows.add(new RoomDto.RoomAvailabilityResponse.ReservationWindow(
					r.getId(), r.getUserId(), r.getStartAt(), r.getEndAt()
				));
			}
			if (cursor.isBefore(dayEnd)) {
				freeSlots.add(new RoomDto.RoomAvailabilityResponse.FreeSlot(cursor, dayEnd));
			}

			result.add(new RoomDto.RoomAvailabilityResponse(
				room.getId(), room.getName(), room.getLocation(), room.getCapacity(),
				reservationWindows, freeSlots
			));
		}

		result.sort(Comparator.comparing(RoomDto.RoomAvailabilityResponse::roomId));
		return result;
	}
}
