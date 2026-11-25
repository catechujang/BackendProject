-- 운영(prod) DB 최초 1회 실행용 테이블 생성 스크립트
-- 로컬(local)은 ddl-auto: update 로 자동 생성되므로 실행할 필요 없음
-- 엔티티를 바꾸면 이 파일도 함께 수정하세요.
-- 실행: mysql -u {user} -p pairing_db < src/main/resources/db/schema.sql

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;


CREATE TABLE `cocktail` (
  `cocktail_id` bigint NOT NULL AUTO_INCREMENT,
  `abv` decimal(4,1) DEFAULT NULL,
  `external_id` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `glass` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `image_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `instructions` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`cocktail_id`),
  UNIQUE KEY `UKbhhj5owhrsu8e34kx0tixd3uj` (`external_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `cocktail_ingredient` (
  `ci_id` bigint NOT NULL AUTO_INCREMENT,
  `amount` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `cocktail_id` bigint NOT NULL,
  `ingredient_id` bigint NOT NULL,
  PRIMARY KEY (`ci_id`),
  UNIQUE KEY `uk_cocktail_ingredient` (`cocktail_id`,`ingredient_id`),
  KEY `FKjmwkmu750duaxxgvge2qj1dy1` (`ingredient_id`),
  CONSTRAINT `FKdtpdp8nx2opyj5ylwk60f915v` FOREIGN KEY (`cocktail_id`) REFERENCES `cocktail` (`cocktail_id`),
  CONSTRAINT `FKjmwkmu750duaxxgvge2qj1dy1` FOREIGN KEY (`ingredient_id`) REFERENCES `ingredient` (`ingredient_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `comment` (
  `comment_id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `post_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`comment_id`),
  KEY `idx_comment_post` (`post_id`),
  KEY `FKqm52p1v3o13hy268he0wcngr5` (`user_id`),
  CONSTRAINT `FKqm52p1v3o13hy268he0wcngr5` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `FKs1slvnkuemjsq2kj4h3vhx7i1` FOREIGN KEY (`post_id`) REFERENCES `post` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `drink` (
  `drink_id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `abv` decimal(4,1) DEFAULT NULL,
  `category` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`drink_id`),
  UNIQUE KEY `UKgf07vui7f23acsy3j161804ej` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `food` (
  `food_id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `category` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`food_id`),
  UNIQUE KEY `UKqkhr2yo38c1g9n5ss0jl7gxk6` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ingredient` (
  `ingredient_id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`ingredient_id`),
  UNIQUE KEY `UKbcuaj97y3iu3t2vj26jg6hijj` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `pairing` (
  `pairing_id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `like_count` int NOT NULL,
  `reason` text COLLATE utf8mb4_unicode_ci,
  `source` enum('AI','USER') COLLATE utf8mb4_unicode_ci NOT NULL,
  `drink_id` bigint NOT NULL,
  `food_id` bigint NOT NULL,
  PRIMARY KEY (`pairing_id`),
  UNIQUE KEY `uk_pairing_drink_food` (`drink_id`,`food_id`),
  KEY `FKhiuiepq197ws5yyb3k5tbm7gt` (`food_id`),
  CONSTRAINT `FKcu1ifon9q6yx2bc37r99n0eaj` FOREIGN KEY (`drink_id`) REFERENCES `drink` (`drink_id`),
  CONSTRAINT `FKhiuiepq197ws5yyb3k5tbm7gt` FOREIGN KEY (`food_id`) REFERENCES `food` (`food_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `pairing_like` (
  `like_id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `pairing_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`like_id`),
  UNIQUE KEY `uk_pairing_like_user` (`pairing_id`,`user_id`),
  KEY `FKhoofvy93nvbtdd0yna0ovcddg` (`user_id`),
  CONSTRAINT `FK9tlvkxpqh4u6k6xmlcbdn9kfd` FOREIGN KEY (`pairing_id`) REFERENCES `pairing` (`pairing_id`),
  CONSTRAINT `FKhoofvy93nvbtdd0yna0ovcddg` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `post` (
  `post_id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `is_best` varchar(1) COLLATE utf8mb4_unicode_ci NOT NULL,
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `down_count` int NOT NULL,
  `drink_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `food_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `guest_name` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `guest_password` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `up_count` int NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `view_count` int NOT NULL,
  `writer_ip` varchar(45) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `user_id` bigint DEFAULT NULL,
  PRIMARY KEY (`post_id`),
  KEY `idx_post_best` (`is_best`,`post_id`),
  KEY `FK7ky67sgi7k0ayf22652f7763r` (`user_id`),
  CONSTRAINT `FK7ky67sgi7k0ayf22652f7763r` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `post_chk_1` CHECK ((`is_best` in (_utf8mb4'N',_utf8mb4'Y')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `post_vote` (
  `vote_id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `vote_type` enum('DOWN','UP') COLLATE utf8mb4_unicode_ci NOT NULL,
  `post_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`vote_id`),
  UNIQUE KEY `uk_post_vote_user` (`post_id`,`user_id`),
  KEY `FKn3ge6nh343erc13e9t3gjwn1r` (`user_id`),
  CONSTRAINT `FK8ph7fgq4u0fto1tjxjrv8108o` FOREIGN KEY (`post_id`) REFERENCES `post` (`post_id`),
  CONSTRAINT `FKn3ge6nh343erc13e9t3gjwn1r` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `users` (
  `user_id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `login_id` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `nickname` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `role` enum('ADMIN','USER') COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('ACTIVE','BANNED') COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `UKi3xs7wmfu2i3jt079uuetycit` (`login_id`),
  UNIQUE KEY `UK2ty1xmrrgtn89xt7kyxx6ta7h` (`nickname`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;
