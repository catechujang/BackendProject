package com.pairing.pairing.service;

import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.global.security.LoginUser;
import com.pairing.pairing.domain.Pairing;
import com.pairing.pairing.dto.PairingResponse;
import com.pairing.pairing.dto.RankingResponse;
import com.pairing.pairing.repository.PairingLikeRepository;
import com.pairing.pairing.repository.PairingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 조합 상세 / 인기 랭킹 (docs/DECISIONS.md A11)
 *  - all  : 전체 기간 좋아요 수 (pairing.like_count)
 *  - week : 최근 7일 동안 받은 좋아요 수 (pairing_like.created_at)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PairingQueryService {

    public static final int WEEK_DAYS = 7;
    private static final int MAX_RANKING_SIZE = 50;

    private final PairingRepository pairingRepository;
    private final PairingLikeRepository pairingLikeRepository;
    private final PairingSearchService searchService;
    private final Clock clock;

    public PairingResponse getDetail(Long pairingId, LoginUser loginUser) {
        Pairing pairing = pairingRepository.findWithDrinkAndFoodById(pairingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PAIRING_NOT_FOUND));
        return searchService.toResponses(List.of(pairing), loginUser).get(0);
    }

    public List<RankingResponse> getRanking(String period, int size, LoginUser loginUser) {
        int limit = Math.min(Math.max(size, 1), MAX_RANKING_SIZE);
        String p = period == null ? "all" : period.toLowerCase();
        return switch (p) {
            case "all" -> allTime(limit, loginUser);
            case "week" -> weekly(limit, loginUser);
            default -> throw new BusinessException(ErrorCode.INVALID_RANKING_PERIOD);
        };
    }

    private List<RankingResponse> allTime(int limit, LoginUser loginUser) {
        List<Pairing> pairings = pairingRepository.findRanking(PageRequest.of(0, limit));
        List<PairingResponse> responses = searchService.toResponses(pairings, loginUser);
        List<RankingResponse> result = new ArrayList<>();
        for (int i = 0; i < responses.size(); i++) {
            result.add(new RankingResponse(i + 1, responses.get(i).likeCount(), responses.get(i)));
        }
        return result;
    }

    private List<RankingResponse> weekly(int limit, LoginUser loginUser) {
        LocalDateTime since = LocalDateTime.now(clock).minusDays(WEEK_DAYS);
        List<Object[]> counts = pairingLikeRepository.countLikesSince(since, PageRequest.of(0, limit));
        if (counts.isEmpty()) {
            return List.of();
        }
        List<Long> ids = counts.stream().map(row -> (Long) row[0]).toList();
        Map<Long, Pairing> byId = pairingRepository.findAllWithDrinkAndFoodByIdIn(ids).stream()
                .collect(Collectors.toMap(Pairing::getId, Function.identity()));
        List<Pairing> ordered = ids.stream().map(byId::get).filter(java.util.Objects::nonNull).toList();
        Map<Long, PairingResponse> responses = searchService.toResponses(ordered, loginUser).stream()
                .collect(Collectors.toMap(PairingResponse::pairingId, Function.identity()));

        List<RankingResponse> result = new ArrayList<>();
        int rank = 1;
        for (Object[] row : counts) {
            PairingResponse r = responses.get((Long) row[0]);
            if (r != null) {
                result.add(new RankingResponse(rank++, ((Number) row[1]).longValue(), r));
            }
        }
        return result;
    }
}
