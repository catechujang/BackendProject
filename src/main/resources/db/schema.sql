-- =====================================================================
-- 술안주 페어링 DB (pairing_db) 테이블 생성 스크립트
--
--  - 팀 ERD SQL(컬럼·타입·NULL·DEFAULT·COMMENT) 기준 + 서버 동작에 필요한 제약 추가
--      AUTO_INCREMENT : JPA @GeneratedValue(IDENTITY) 사용
--      UNIQUE         : 아이디·닉네임 중복, 중복 좋아요·중복 추천, 같은 술-안주 조합 중복 저장 방지
--      FOREIGN KEY    : 연관 데이터 무결성
--  - 운영(prod): 최초 1회 실행  →  mysql -u {user} -p pairing_db < src/main/resources/db/schema.sql
--  - 로컬(local): ddl-auto: update 로 엔티티 기준 자동 생성되므로 실행할 필요 없음
--  - 엔티티(컬럼)를 바꾸면 이 파일도 함께 수정하세요.
-- =====================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------------------------------------------------------------------
-- 회원
-- ---------------------------------------------------------------------
CREATE TABLE `users` (
    `user_id`    BIGINT                    NOT NULL AUTO_INCREMENT COMMENT '회원 번호',
    `login_id`   VARCHAR(30)               NOT NULL COMMENT '회원 아이디',
    `password`   VARCHAR(100)              NOT NULL COMMENT '비밀번호(BCrypt)',
    `nickname`   VARCHAR(30)               NOT NULL COMMENT '닉네임',
    `email`      VARCHAR(100)              NULL     COMMENT '이메일',
    `role`       ENUM('USER', 'ADMIN')     NOT NULL DEFAULT 'USER'   COMMENT '권한',
    `status`     ENUM('ACTIVE', 'BANNED')  NOT NULL DEFAULT 'ACTIVE' COMMENT '상태',
    `created_at` DATETIME                  NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '가입 시간',
    CONSTRAINT `PK_USERS` PRIMARY KEY (`user_id`),
    CONSTRAINT `uk_users_login_id` UNIQUE (`login_id`),
    CONSTRAINT `uk_users_nickname` UNIQUE (`nickname`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '회원';

-- ---------------------------------------------------------------------
-- 술 / 안주 / 조합
-- ---------------------------------------------------------------------
CREATE TABLE `drink` (
    `drink_id`   BIGINT        NOT NULL AUTO_INCREMENT COMMENT '술 번호',
    `name`       VARCHAR(50)   NOT NULL COMMENT '술 이름',
    `category`   VARCHAR(30)   NULL     COMMENT '주종',
    `abv`        DECIMAL(4, 1) NULL     COMMENT '도수',
    `created_at` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록 시간',
    `ai_searched_at` DATETIME   NULL     COMMENT 'AI 검색 시간 (NULL 이면 AI 검색 전) - 추가 컬럼',
    CONSTRAINT `PK_DRINK` PRIMARY KEY (`drink_id`),
    CONSTRAINT `uk_drink_name` UNIQUE (`name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '술';

CREATE TABLE `food` (
    `food_id`    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '음식 번호',
    `name`       VARCHAR(50)  NOT NULL COMMENT '음식 이름',
    `category`   VARCHAR(30)  NULL     COMMENT '분류',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록 시간',
    `ai_searched_at` DATETIME   NULL     COMMENT 'AI 검색 시간 (NULL 이면 AI 검색 전) - 추가 컬럼',
    CONSTRAINT `PK_FOOD` PRIMARY KEY (`food_id`),
    CONSTRAINT `uk_food_name` UNIQUE (`name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '안주';

CREATE TABLE `pairing` (
    `pairing_id` BIGINT              NOT NULL AUTO_INCREMENT COMMENT '조합 번호',
    `drink_id`   BIGINT              NOT NULL COMMENT '술 번호',
    `food_id`    BIGINT              NOT NULL COMMENT '음식 번호',
    `source`     ENUM('AI', 'USER')  NOT NULL DEFAULT 'AI' COMMENT '조합 출처',
    `reason`     TEXT                NULL     COMMENT '추천 이유',
    `like_count` INT                 NOT NULL DEFAULT 0    COMMENT '좋아요 수',
    `created_at` DATETIME            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록 시간',
    CONSTRAINT `PK_PAIRING` PRIMARY KEY (`pairing_id`),
    CONSTRAINT `uk_pairing_drink_food` UNIQUE (`drink_id`, `food_id`),
    CONSTRAINT `fk_pairing_drink` FOREIGN KEY (`drink_id`) REFERENCES `drink` (`drink_id`),
    CONSTRAINT `fk_pairing_food` FOREIGN KEY (`food_id`) REFERENCES `food` (`food_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '술-안주 조합';

CREATE TABLE `pairing_like` (
    `like_id`    BIGINT    NOT NULL AUTO_INCREMENT COMMENT '좋아요 번호',
    `pairing_id` BIGINT    NOT NULL COMMENT '조합 번호',
    `user_id`    BIGINT    NOT NULL COMMENT '회원 번호',
    `created_at` DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '좋아요 시간',
    CONSTRAINT `PK_PAIRING_LIKE` PRIMARY KEY (`like_id`),
    CONSTRAINT `uk_pairing_like_user` UNIQUE (`pairing_id`, `user_id`),
    CONSTRAINT `fk_pairing_like_pairing` FOREIGN KEY (`pairing_id`) REFERENCES `pairing` (`pairing_id`),
    CONSTRAINT `fk_pairing_like_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '조합 좋아요';

-- ---------------------------------------------------------------------
-- 게시판
-- ---------------------------------------------------------------------
CREATE TABLE `post` (
    `post_id`        BIGINT           NOT NULL AUTO_INCREMENT COMMENT '게시 글 번호',
    `user_id`        BIGINT           NULL     COMMENT '작성자(비회원은 NULL)',
    `guest_name`     VARCHAR(30)      NULL     COMMENT '비회원 닉네임',
    `guest_password` VARCHAR(100)     NULL     COMMENT '비회원 비밀번호',
    `title`          VARCHAR(200)     NOT NULL COMMENT '제목',
    `content`        TEXT             NOT NULL COMMENT '내용',
    `drink_name`     VARCHAR(50)      NULL     COMMENT '조합 태그-술',
    `food_name`      VARCHAR(50)      NULL     COMMENT '조합 태그-안주',
    `view_count`     INT              NOT NULL DEFAULT 0   COMMENT '조회수',
    `up_count`       INT              NOT NULL DEFAULT 0   COMMENT '추천 수',
    `down_count`     INT              NOT NULL DEFAULT 0   COMMENT '비추천 수',
    `is_best`        ENUM('Y', 'N')   NOT NULL DEFAULT 'N' COMMENT '개념글 여부',
    `writer_ip`      VARCHAR(45)      NULL     COMMENT '작성자 IP',
    `created_at`     DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '작성 시간',
    `updated_at`     DATETIME         NULL     COMMENT '수정 시간',
    CONSTRAINT `PK_POST` PRIMARY KEY (`post_id`),
    INDEX `idx_post_best` (`is_best`, `post_id`),
    CONSTRAINT `fk_post_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '조합 게시판 글';

CREATE TABLE `comment` (
    `comment_id` BIGINT    NOT NULL AUTO_INCREMENT COMMENT '댓글 번호',
    `post_id`    BIGINT    NOT NULL COMMENT '게시 글 번호',
    `user_id`    BIGINT    NOT NULL COMMENT '작성자',
    `content`    TEXT      NOT NULL COMMENT '댓글 내용',
    `created_at` DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '작성 시간',
    CONSTRAINT `PK_COMMENT` PRIMARY KEY (`comment_id`),
    INDEX `idx_comment_post` (`post_id`),
    CONSTRAINT `fk_comment_post` FOREIGN KEY (`post_id`) REFERENCES `post` (`post_id`),
    CONSTRAINT `fk_comment_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '댓글';

CREATE TABLE `post_vote` (
    `vote_id`    BIGINT             NOT NULL AUTO_INCREMENT COMMENT '추천 번호',
    `post_id`    BIGINT             NOT NULL COMMENT '게시 글 번호',
    `user_id`    BIGINT             NOT NULL COMMENT '회원 번호',
    `vote_type`  ENUM('UP', 'DOWN') NOT NULL COMMENT '추천/비추천',
    `created_at` DATETIME           NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '추천 시간',
    CONSTRAINT `PK_POST_VOTE` PRIMARY KEY (`vote_id`),
    CONSTRAINT `uk_post_vote_user` UNIQUE (`post_id`, `user_id`),
    CONSTRAINT `fk_post_vote_post` FOREIGN KEY (`post_id`) REFERENCES `post` (`post_id`),
    CONSTRAINT `fk_post_vote_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '게시 글 추천/비추천';

-- ---------------------------------------------------------------------
-- 칵테일
-- ---------------------------------------------------------------------
CREATE TABLE `cocktail` (
    `cocktail_id`  BIGINT         NOT NULL AUTO_INCREMENT COMMENT '칵테일 번호',
    `name`         VARCHAR(100)   NOT NULL COMMENT '칵테일 이름',
    `abv`          DECIMAL(4, 1)  NULL     COMMENT '도수',
    `glass`        VARCHAR(50)    NULL     COMMENT '잔',
    `instructions` TEXT           NOT NULL COMMENT '만드는 법',
    `image_url`    VARCHAR(255)   NULL     COMMENT '이미지 경로',
    `external_id`  VARCHAR(20)    NULL     COMMENT 'TheCocktailDB ID',
    CONSTRAINT `PK_COCKTAIL` PRIMARY KEY (`cocktail_id`),
    CONSTRAINT `uk_cocktail_external_id` UNIQUE (`external_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '칵테일';

CREATE TABLE `ingredient` (
    `ingredient_id` BIGINT        NOT NULL AUTO_INCREMENT COMMENT '재료 번호',
    `name`          VARCHAR(100)  NOT NULL COMMENT '재료 이름',
    `type`          VARCHAR(30)   NULL     COMMENT '분류',
    CONSTRAINT `PK_INGREDIENT` PRIMARY KEY (`ingredient_id`),
    CONSTRAINT `uk_ingredient_name` UNIQUE (`name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '칵테일 재료';

CREATE TABLE `cocktail_ingredient` (
    `ci_id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '연결 번호',
    `cocktail_id`   BIGINT       NOT NULL COMMENT '칵테일 번호',
    `ingredient_id` BIGINT       NOT NULL COMMENT '재료 번호',
    `amount`        VARCHAR(50)  NULL     COMMENT '용량',
    CONSTRAINT `PK_COCKTAIL_INGREDIENT` PRIMARY KEY (`ci_id`),
    CONSTRAINT `uk_cocktail_ingredient` UNIQUE (`cocktail_id`, `ingredient_id`),
    CONSTRAINT `fk_ci_cocktail` FOREIGN KEY (`cocktail_id`) REFERENCES `cocktail` (`cocktail_id`),
    CONSTRAINT `fk_ci_ingredient` FOREIGN KEY (`ingredient_id`) REFERENCES `ingredient` (`ingredient_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '칵테일-재료 연결';

-- 추가 테이블: 칵테일별 AI 안주 추천 결과 저장 (같은 칵테일은 AI 재호출 없이 응답)
CREATE TABLE `cocktail_pairing` (
    `cp_id`       BIGINT    NOT NULL AUTO_INCREMENT COMMENT '칵테일 추천 번호',
    `cocktail_id` BIGINT    NOT NULL COMMENT '칵테일 번호',
    `food_id`     BIGINT    NOT NULL COMMENT '음식 번호',
    `reason`      TEXT      NULL     COMMENT '추천 이유',
    `created_at`  DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록 시간',
    CONSTRAINT `PK_COCKTAIL_PAIRING` PRIMARY KEY (`cp_id`),
    CONSTRAINT `uk_cocktail_pairing` UNIQUE (`cocktail_id`, `food_id`),
    CONSTRAINT `fk_cp_cocktail` FOREIGN KEY (`cocktail_id`) REFERENCES `cocktail` (`cocktail_id`),
    CONSTRAINT `fk_cp_food` FOREIGN KEY (`food_id`) REFERENCES `food` (`food_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '칵테일 AI 안주 추천';

SET FOREIGN_KEY_CHECKS = 1;
