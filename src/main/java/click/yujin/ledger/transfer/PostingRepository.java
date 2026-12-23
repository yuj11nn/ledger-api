package click.yujin.ledger.transfer;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

interface PostingRepository extends JpaRepository<Posting, Long> {

	/** Keyset pagination: unlike OFFSET, it does not slow down on old pages or skip rows when new ones appear. */
	List<Posting> findByAccountIdAndIdLessThanOrderByIdDesc(UUID accountId, long beforeId, Limit limit);

}
