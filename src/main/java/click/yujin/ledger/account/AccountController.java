package click.yujin.ledger.account;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts")
class AccountController {

	private final AccountService service;

	AccountController(AccountService service) {
		this.service = service;
	}

	@PostMapping
	ResponseEntity<AccountResponse> create(@Valid @RequestBody CreateAccountRequest request) {
		Account account = service.create(request.ownerName(), request.currency());
		return ResponseEntity.created(URI.create("/api/v1/accounts/" + account.getId()))
			.body(AccountResponse.from(account));
	}

	@GetMapping("/{id}")
	AccountResponse get(@PathVariable UUID id) {
		return AccountResponse.from(service.get(id));
	}

	record CreateAccountRequest(@NotBlank @Size(max = 100) String ownerName,
			@NotNull @Pattern(regexp = "[A-Z]{3}", message = "must be a 3-letter ISO code") String currency) {
	}

	record AccountResponse(UUID id, String ownerName, String currency, long balance, Instant createdAt) {

		static AccountResponse from(Account account) {
			return new AccountResponse(account.getId(), account.getOwnerName(), account.getCurrency(),
					account.getBalance(), account.getCreatedAt());
		}

	}

}
