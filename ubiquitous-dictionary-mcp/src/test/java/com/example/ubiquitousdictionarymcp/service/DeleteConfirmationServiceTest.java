package com.example.ubiquitousdictionarymcp.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class DeleteConfirmationServiceTest {

	@Test
	void confirmsMatchingDeleteRequest() {
		var clock = Clock.fixed(Instant.parse("2026-06-26T00:00:00Z"), ZoneId.of("Asia/Seoul"));
		var service = new DeleteConfirmationService(clock);

		var pending = service.createPendingRequest(1L, "justin");

		assertThat(service.isValidConfirmation(1L, "justin", pending.confirmationCode())).isTrue();
	}

	@Test
	void rejectsMismatchedDeleteRequest() {
		var clock = Clock.fixed(Instant.parse("2026-06-26T00:00:00Z"), ZoneId.of("Asia/Seoul"));
		var service = new DeleteConfirmationService(clock);

		var pending = service.createPendingRequest(1L, "justin");

		assertThat(service.isValidConfirmation(1L, "other", pending.confirmationCode())).isFalse();
	}

	@Test
	void cleansUpExpiredPendingRequests() {
		var clock = new MutableClock(LocalDateTime.of(2026, 6, 26, 0, 0), ZoneId.of("Asia/Seoul"));
		var service = new DeleteConfirmationService(clock);

		var pending = service.createPendingRequest(1L, "justin");
		clock.plusMinutes(11);

		service.cleanupExpiredRequests();

		assertThat(service.isValidConfirmation(1L, "justin", pending.confirmationCode())).isFalse();
	}

	private static final class MutableClock extends Clock {
		private LocalDateTime currentDateTime;
		private final ZoneId zoneId;

		private MutableClock(LocalDateTime currentDateTime, ZoneId zoneId) {
			this.currentDateTime = currentDateTime;
			this.zoneId = zoneId;
		}

		@Override
		public ZoneId getZone() {
			return zoneId;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return new MutableClock(currentDateTime, zone);
		}

		@Override
		public Instant instant() {
			return currentDateTime.toInstant(ZoneOffset.ofTotalSeconds(zoneId.getRules().getOffset(currentDateTime).getTotalSeconds()));
		}

		private void plusMinutes(long minutes) {
			currentDateTime = currentDateTime.plusMinutes(minutes);
		}
	}
}
