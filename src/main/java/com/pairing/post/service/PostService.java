package com.pairing.post.service;

import com.pairing.comment.repository.CommentRepository;
import com.pairing.global.common.PageResponse;
import com.pairing.global.exception.BusinessException;
import com.pairing.global.exception.ErrorCode;
import com.pairing.global.security.LoginUser;
import com.pairing.pairing.service.PairingWriter;
import com.pairing.post.domain.Post;
import com.pairing.post.domain.VoteType;
import com.pairing.post.dto.PostCreateRequest;
import com.pairing.post.dto.PostDetailResponse;
import com.pairing.post.dto.PostListResponse;
import com.pairing.post.dto.PostUpdateRequest;
import com.pairing.post.repository.PostRepository;
import com.pairing.post.repository.PostVoteRepository;
import com.pairing.user.domain.Role;
import com.pairing.user.domain.User;
import com.pairing.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 조합 게시판 - 게시 글
 *
 * 권한 규칙
 *  - 작성 : 누구나 (비회원은 닉네임 + 비밀번호)
 *  - 수정 : 회원 글은 본인만, 비회원 글은 비밀번호가 맞을 때만
 *  - 삭제 : 수정 규칙 + 관리자는 모든 글 삭제 가능
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    public static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> SEARCH_TYPES = Set.of("title", "content", "writer");
    private static final Sort LATEST = Sort.by(Sort.Direction.DESC, "id");

    private final PostRepository postRepository;
    private final PostVoteRepository postVoteRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PairingWriter pairingWriter;

    // ===== 작성 / 수정 / 삭제 =====

    @Transactional
    public Long create(PostCreateRequest req, LoginUser loginUser, String writerIp) {
        String title = req.title().strip();
        String drinkName = blankToNull(req.drinkName());
        String foodName = blankToNull(req.foodName());

        Post post;
        if (loginUser != null) {
            User user = userRepository.findById(loginUser.userId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
            post = Post.ofMember(user, title, req.content(), drinkName, foodName, writerIp);
            // 회원이 술·안주 태그를 둘 다 달면 사용자 조합(USER)으로 등록 (docs/DECISIONS.md A8)
            if (drinkName != null && foodName != null) {
                pairingWriter.registerUserPairing(drinkName, foodName);
            }
        } else {
            String guestName = blankToNull(req.guestName());
            if (guestName == null || !StringUtils.hasText(req.guestPassword())) {
                throw new BusinessException(ErrorCode.GUEST_INFO_REQUIRED);
            }
            // 비회원이 회원 닉네임으로 글을 써서 사칭하는 것을 막음
            if (userRepository.existsByNickname(guestName)) {
                throw new BusinessException(ErrorCode.GUEST_NAME_TAKEN);
            }
            post = Post.ofGuest(guestName, passwordEncoder.encode(req.guestPassword()),
                    title, req.content(), drinkName, foodName, writerIp);
        }
        return postRepository.save(post).getId();
    }

    @Transactional
    public void update(Long postId, PostUpdateRequest req, LoginUser loginUser) {
        Post post = getPost(postId);
        checkWriter(post, loginUser, req.guestPassword());
        post.update(req.title().strip(), req.content(), blankToNull(req.drinkName()), blankToNull(req.foodName()));
    }

    @Transactional
    public void delete(Long postId, LoginUser loginUser, String guestPassword) {
        Post post = getPost(postId);
        if (!isAdmin(loginUser)) {
            checkWriter(post, loginUser, guestPassword);
        }
        // FK 때문에 댓글·추천 기록을 먼저 지움
        commentRepository.deleteAllByPostId(postId);
        postVoteRepository.deleteAllByPostId(postId);
        postRepository.deleteById(postId);
    }

    /** 비회원 글 수정 화면 진입 전 비밀번호 확인 (틀리면 예외) */
    public void verifyGuestPassword(Long postId, String guestPassword) {
        Post post = getPost(postId);
        if (!post.isGuestPost()) {
            throw new BusinessException(ErrorCode.NOT_POST_WRITER);
        }
        checkGuestPassword(post, guestPassword);
    }

    // ===== 조회 =====

    /** 상세 조회 - 조회수 +1 */
    @Transactional
    public PostDetailResponse getDetail(Long postId, LoginUser loginUser) {
        // TODO: 새로고침할 때마다 조회수가 오르지 않도록 IP/회원 기준 중복 방지 (선택)
        postRepository.increaseViewCount(postId);
        Post post = postRepository.findWithUserById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        Long viewerId = loginUser == null ? null : loginUser.userId();
        VoteType myVote = viewerId == null ? null : postVoteRepository.findVoteType(postId, viewerId);
        return PostDetailResponse.of(post, viewerId, myVote);
    }

    /**
     * 목록 / 개념글 / 검색
     *
     * @param bestOnly true 면 개념글만
     * @param type     검색 조건 (title / content / writer) - keyword 가 있을 때만 사용
     */
    public PageResponse<PostListResponse> getList(boolean bestOnly, String type, String keyword, int page, int size) {
        Pageable pageable = pageRequest(page, size);
        Page<Post> posts;

        if (StringUtils.hasText(keyword)) {
            String searchType = type == null ? "title" : type.toLowerCase();
            if (!SEARCH_TYPES.contains(searchType)) {
                throw new BusinessException(ErrorCode.INVALID_SEARCH_TYPE);
            }
            posts = postRepository.search(searchType, keyword.strip(), bestOnly, pageable);
        } else {
            posts = bestOnly ? postRepository.findByBestTrue(pageable) : postRepository.findAllBy(pageable);
        }
        return toListResponse(posts);
    }

    /** 마이 페이지 - 내가 쓴 글 */
    public PageResponse<PostListResponse> getMyPosts(Long userId, int page, int size) {
        return toListResponse(postRepository.findByUserId(userId, pageRequest(page, size)));
    }

    // ===== 내부 =====

    private Post getPost(Long postId) {
        return postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
    }

    private void checkWriter(Post post, LoginUser loginUser, String guestPassword) {
        if (post.isGuestPost()) {
            checkGuestPassword(post, guestPassword);
            return;
        }
        if (loginUser == null || !post.isWrittenBy(loginUser.userId())) {
            throw new BusinessException(ErrorCode.NOT_POST_WRITER);
        }
    }

    private void checkGuestPassword(Post post, String guestPassword) {
        if (!StringUtils.hasText(guestPassword)
                || !passwordEncoder.matches(guestPassword, post.getGuestPassword())) {
            throw new BusinessException(ErrorCode.GUEST_PASSWORD_MISMATCH);
        }
    }

    private boolean isAdmin(LoginUser loginUser) {
        return loginUser != null && loginUser.role() == Role.ADMIN;
    }

    private PageResponse<PostListResponse> toListResponse(Page<Post> posts) {
        List<Long> ids = posts.getContent().stream().map(Post::getId).toList();
        Map<Long, Long> commentCounts = ids.isEmpty() ? Map.of()
                : commentRepository.countByPostIds(ids).stream()
                .collect(Collectors.toMap(CommentRepository.PostCommentCount::getPostId,
                        CommentRepository.PostCommentCount::getCount));
        return PageResponse.of(posts, post -> PostListResponse.of(post, commentCounts.getOrDefault(post.getId(), 0L)));
    }

    private static Pageable pageRequest(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, LATEST);
    }

    private static String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.strip() : null;
    }
}
