-- 좋아요를 쓰는 컨슈머를 시작하기 전에 실행한다.
USE svc_community;

SET @add_like_count = IF(
    EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'post_comment' AND column_name = 'like_count'
    ),
    'DO 0',
    'ALTER TABLE post_comment ADD COLUMN like_count BIGINT UNSIGNED NOT NULL DEFAULT 0'
);
PREPARE add_like_count FROM @add_like_count;
EXECUTE add_like_count;
DEALLOCATE PREPARE add_like_count;

UPDATE post_comment AS c
LEFT JOIN (
    SELECT comment_uuid, COUNT(*) AS total FROM comment_like GROUP BY comment_uuid
) AS likes ON likes.comment_uuid = c.uuid
SET c.like_count = COALESCE(likes.total, 0)
WHERE c.like_count <> COALESCE(likes.total, 0);
