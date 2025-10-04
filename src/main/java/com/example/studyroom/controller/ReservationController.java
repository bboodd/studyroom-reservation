package com.example.studyroom.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.studyroom.auth.AuthContext;
import com.example.studyroom.auth.AuthFilter;
import com.example.studyroom.docs.ReservationControllerDocs;
import com.example.studyroom.dto.ReservationDto;
import com.example.studyroom.service.ReservationService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/reservations")
@RequiredArgsConstructor
@Tag(name = "Reservations", description = "예약 생성/취소")
public class ReservationController implements ReservationControllerDocs {
	private final ReservationService reservationService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ReservationDto.ReservationResponse createReservation(
		@Valid @RequestBody ReservationDto.CreateReservationRequest req,
		HttpServletRequest http
	) {
		AuthContext ctx = (AuthContext) http.getAttribute(AuthFilter.ATTR);
		return reservationService.createReservation(req, ctx);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cancelReservation(
		@PathVariable Long id,
		HttpServletRequest http
	) {
		AuthContext ctx = (AuthContext) http.getAttribute(AuthFilter.ATTR);
		reservationService.cancelReservation(id, ctx);
	}
}
