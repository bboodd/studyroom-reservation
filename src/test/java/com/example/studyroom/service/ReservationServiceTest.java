package com.example.studyroom.service;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.example.studyroom.auth.AuthContext;
import com.example.studyroom.auth.Role;
import com.example.studyroom.domain.Reservation;
import com.example.studyroom.domain.Room;
import com.example.studyroom.dto.ReservationDto;
import com.example.studyroom.repository.ReservationRepository;
import com.example.studyroom.repository.RoomRepository;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class ReservationServiceTest {

	@Container
	static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
		.withDatabaseName("studyroom_test")
		.withUsername("test")
		.withPassword("test");

	@DynamicPropertySource
	static void configure(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
	}

	@Autowired
	private ReservationService reservationService;

	@Autowired
	private RoomRepository roomRepository;

	@Autowired
	private ReservationRepository reservationRepository;

	private Room room;

	@BeforeEach
	void setup() {
		reservationRepository.deleteAll();
		roomRepository.deleteAll();
		room = roomRepository.save(new Room("회의실 A", "서울", 10));
	}

	@Test
	@Transactional
	void 예약_성공() {
		Instant base = Instant.now();
		Instant start = base.plus(1, ChronoUnit.HOURS);
		Instant end = base.plus(2, ChronoUnit.HOURS);
		ReservationDto.CreateReservationRequest req = new ReservationDto.CreateReservationRequest(
			room.getId(), start, end
		);

		AuthContext ctx = new AuthContext(Role.USER, 1L);

		ReservationDto.ReservationResponse reservation = reservationService.createReservation(req, ctx);

		assertThat(reservation.userId()).isEqualTo(ctx.userId());
		assertThat(reservationRepository.findAll()).hasSize(1);
	}

	@Test
	@Transactional
	void 겹치는_예약_실패() {
		Instant base = Instant.now();
		Instant start1 = base.plus(1, ChronoUnit.HOURS);
		Instant end1 = base.plus(2, ChronoUnit.HOURS);

		ReservationDto.CreateReservationRequest r1 = new ReservationDto.CreateReservationRequest(
			room.getId(), start1, end1
		);
		AuthContext ctx1 = new AuthContext(Role.USER, 1L);
		reservationService.createReservation(r1, ctx1);


		Instant start2 = base.plus(30, ChronoUnit.MINUTES);
		Instant end2 = base.plus(30, ChronoUnit.MINUTES);

		ReservationDto.CreateReservationRequest r2 = new ReservationDto.CreateReservationRequest(
			room.getId(), start2, end2
		);
		AuthContext ctx2 = new AuthContext(Role.USER, 2L);

		assertThrows(Exception.class,
			() -> reservationService.createReservation(r2, ctx2));
	}

}