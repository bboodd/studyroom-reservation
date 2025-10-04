package com.example.studyroom.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.example.studyroom.domain.Room;
import com.example.studyroom.dto.ReservationDto;
import com.example.studyroom.repository.RoomRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class ReservationControllerTest {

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
	private MockMvc mockMvc;

	@Autowired
	private RoomRepository roomRepository;

	@Autowired
	private ObjectMapper objectMapper;

	private Room room;

	@BeforeEach
	void init() {
		roomRepository.deleteAll();
		room = roomRepository.save(new Room("회의실 B", "부산", 6));
	}

	@Test
	void 예약_API_성공() throws Exception {
		Instant base = Instant.now();
		Instant start = base.plus(1, ChronoUnit.HOURS);
		Instant end = base.plus(2, ChronoUnit.HOURS);
		ReservationDto.CreateReservationRequest req = new ReservationDto.CreateReservationRequest(
			room.getId(), start, end
		);

		mockMvc.perform(post("/reservations")
						.header("Authorization", "Bearer user-token-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(req)))
				.andExpect(status().isCreated());

	}

	@Test
	void 겹치는_예약_API_실패() throws Exception {
		Instant base = Instant.now();
		Instant start = base.plus(1, ChronoUnit.HOURS);
		Instant end = base.plus(2, ChronoUnit.HOURS);
		ReservationDto.CreateReservationRequest req = new ReservationDto.CreateReservationRequest(
			room.getId(), start, end
		);

		mockMvc.perform(post("/reservations")
						.header("Authorization", "Bearer user-token-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(req)))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/reservations")
				.header("Authorization", "Bearer user-token-2")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isConflict());
	}
}