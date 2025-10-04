package com.example.studyroom.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.studyroom.auth.AuthContext;
import com.example.studyroom.auth.AuthFilter;
import com.example.studyroom.docs.RoomControllerDocs;
import com.example.studyroom.domain.Room;
import com.example.studyroom.dto.RoomDto;
import com.example.studyroom.service.RoomService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/rooms")
@RequiredArgsConstructor
@Tag(name = "Rooms", description = "회의실 등록 / 가용성 조회")
public class RoomController implements RoomControllerDocs {
	private final RoomService roomService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public RoomDto.RoomResponse createRoom(
		@Valid @RequestBody RoomDto.CreateRoomRequest req,
		HttpServletRequest http
	) {
		AuthContext ctx = (AuthContext) http.getAttribute(AuthFilter.ATTR);
		Room saved = roomService.createRoom(req.name(), req.location(), req.capacity(), ctx);
		return RoomDto.RoomResponse.from(saved);
	}

	@GetMapping
	public List<RoomDto.RoomAvailabilityResponse> availability(
		@RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
	) {
		return roomService.availability(date);
	}
}
