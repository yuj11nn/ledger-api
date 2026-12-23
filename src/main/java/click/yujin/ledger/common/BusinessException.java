package click.yujin.ledger.common;

import org.springframework.http.HttpStatus;

/** A business rule was violated. The status tells the API client what kind of problem it is. */
public class BusinessException extends RuntimeException {

	private final HttpStatus status;

	public BusinessException(HttpStatus status, String message) {
		super(message);
		this.status = status;
	}

	public HttpStatus getStatus() {
		return status;
	}

}
