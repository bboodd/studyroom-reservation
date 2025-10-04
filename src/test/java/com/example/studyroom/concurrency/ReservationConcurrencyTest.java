package com.example.studyroom.concurrency;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.assertj.core.api.Assertions;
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
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.example.studyroom.domain.Room;
import com.example.studyroom.repository.RoomRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
public class ReservationConcurrencyTest {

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

	private Room room;

	private static final int THREAD_COUNT = 10;

	@BeforeEach
	void init() {
		roomRepository.deleteAll();
		room = roomRepository.save(new Room("회의실 B", "부산", 6));
	}

	@Test
	void 동시_10개_예약_1개만_성공() throws Exception {
		ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
		CountDownLatch ready = new CountDownLatch(THREAD_COUNT);
		CountDownLatch start = new CountDownLatch(1);
		CountDownLatch done = new CountDownLatch(THREAD_COUNT);

		List<Future<ResultActions>> futures = new ArrayList<>();

		for (int i=0; i<THREAD_COUNT; i++) {
			final long userId = i+1;
			futures.add(executor.submit(() -> {
				ready.countDown();
				start.await();
				try {
					return mockMvc.perform(post("/reservations")
						.header("Authorization", "Bearer user-token-" + userId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
							{
							"roomId": 1,
							"startAt": "2025-10-04T10:00:00Z",
							"endAt": "2025-10-04T11:00:00Z"
							}
							""")
					);
				} finally {
					done.countDown();
				}
			}));
		}

		ready.await();
		start.countDown();
		done.await();

		int successCount = 0;

		for (Future<ResultActions> f : futures) {
			var result = f.get();
			int status = result.andReturn().getResponse().getStatus();
			System.out.println("Response status: " + status);
			if (status == 200 || status == 201) {
				successCount++;
			}
		}

		Assertions.assertThat(successCount).isEqualTo(1);

		executor.shutdown();
	}


}
