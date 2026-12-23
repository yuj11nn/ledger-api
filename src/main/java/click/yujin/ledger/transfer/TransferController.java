package click.yujin.ledger.transfer;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class TransferController {

	private static final long MAX_AMOUNT = 1_000_000_000_000L;

	private final TransferService service;

	TransferController(TransferService service) {
		this.service = service;
	}

	@PostMapping("/transfers")
	ResponseEntity<TransferResponse> transfer(
			@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
			@Valid @RequestBody TransferRequest request) {
		return respond(service.transfer(request.fromAccountId(), request.toAccountId(), request.amount(),
				idempotencyKey));
	}

	@PostMapping("/deposits")
	ResponseEntity<TransferResponse> deposit(
			@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
			@Valid @RequestBody DepositRequest request) {
		return respond(service.deposit(request.accountId(), request.amount(), idempotencyKey));
	}

	@GetMapping("/transfers/{id}")
	TransferResponse get(@PathVariable UUID id) {
		return TransferResponse.from(service.get(id));
	}

	@GetMapping("/accounts/{id}/postings")
	List<PostingResponse> statement(@PathVariable UUID id, @RequestParam(required = false) Long before,
			@RequestParam(defaultValue = "50") @Min(1) @Max(200) int limit) {
		return service.statement(id, before, limit).stream().map(PostingResponse::from).toList();
	}

	/** 201 for a new transfer, 200 when the same request is repeated. */
	private static ResponseEntity<TransferResponse> respond(TransferResult result) {
		TransferResponse body = TransferResponse.from(result.transfer());
		if (result.replayed()) {
			return ResponseEntity.ok(body);
		}
		return ResponseEntity.created(URI.create("/api/v1/transfers/" + body.id())).body(body);
	}

	record TransferRequest(@NotNull UUID fromAccountId, @NotNull UUID toAccountId,
			@NotNull @Positive @Max(MAX_AMOUNT) Long amount) {
	}

	record DepositRequest(@NotNull UUID accountId, @NotNull @Positive @Max(MAX_AMOUNT) Long amount) {
	}

	record TransferResponse(UUID id, TransferType type, UUID fromAccountId, UUID toAccountId, long amount,
			String currency, Instant createdAt) {

		static TransferResponse from(Transfer transfer) {
			return new TransferResponse(transfer.getId(), transfer.getType(), transfer.getFromAccountId(),
					transfer.getToAccountId(), transfer.getAmount(), transfer.getCurrency(), transfer.getCreatedAt());
		}

	}

	record PostingResponse(long id, UUID transferId, long amount, long balanceAfter, Instant createdAt) {

		static PostingResponse from(Posting posting) {
			return new PostingResponse(posting.getId(), posting.getTransferId(), posting.getAmount(),
					posting.getBalanceAfter(), posting.getCreatedAt());
		}

	}

}
