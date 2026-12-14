# comment-service 배포 가이드

댓글을 다룹니다.

공통 절차는 [서비스별 배포 가이드](https://github.com/louie-kury/louie-kury-document/blob/dev/docs/deploy/서비스별-배포-가이드.md)에 있습니다.

## 이 서비스

| 항목 | 값 |
| --- | --- |
| 저장소 | `KGB-comment-service` |
| Compose 서비스 이름 | `comment-service` |
| 컨테이너 이름 | `comment-service` |
| 이미지 | `DOCKER_USERNAME/comment` 또는 변수 `IMAGE_REPOSITORY` |
| 포트 | 호스트 포트 없음 |
| 개발 배포 | `dev` 브랜치 push, Environment `dev` |
| 운영 배포 | `main` 브랜치 push, Environment `prod` |

## 설정을 바꾸는 방법

`deploy/service.yml` 에 컨테이너로 넣을 키를 적습니다. 값 자리는 `${변수이름}` 입니다. 배포할 때 GitHub Actions Environment `dev` 또는 `prod` 의 같은 이름 변수나 secret 이 그 자리에 들어갑니다. 비밀번호는 secret 으로 둡니다.

로컬 테스트는 저장소 루트의 `.env` 를 사용합니다. `.env.example` 을 `.env` 로 복사한 뒤 값을 채우고, 저장소 루트에서 다음을 실행합니다.

```bash
docker compose --env-file .env -f deploy/service.yml up
```

`.env` 는 커밋하지 않습니다. yml 에 `:-기본값` 이 있는 키는 `.env` 와 Actions 변수가 모두 없으면 그 기본값을 씁니다. `:?` 인 키는 값이 없으면 배포가 멈춥니다.

이 서비스의 변수는 `SPRING_PROFILES_ACTIVE` 입니다. 비밀값으로 채우는 이름은 `DATA_SERVER_HOST`, `MYSQL_PORT`, `REDIS_PORT`, `REDIS_PASSWORD`, `REMOTE_DB_USER`, `REMOTE_DB_PASSWORD` 입니다. 비어 있어도 되는 값은 없음 입니다.

배포는 이 저장소의 `deploy/service.yml` 만 사용하고, 네트워크 `louiekury-network` 에 붙습니다. 프로젝트 이름은 `deploy-service` 입니다. 바꾸려면 변수 `COMPOSE_PROJECT_NAME`, `DOCKER_NETWORK` 를 둡니다.

외부 요청은 게이트웨이를 통해 받습니다. 게이트웨이는 클라이언트가 보낸 `X-Account-Id`를 제거하고 JWT 검증 후 인증한 계정 UUID를 이 헤더에 넣습니다. 댓글 서비스는 이 UUID로 작성자 권한과 사용자별 좋아요를 확인합니다. 서비스 포트는 호스트에 공개하지 않습니다.

## 배포 확인

### 댓글 작성자 정보

댓글·답글 목록과 단건 조회는 기존 `authorUuid`와 함께 `author.memberUuid`, `author.nickname`, `author.profileMedia.mediaId`를 반환합니다. 사진이 없으면 `profileMedia`가 null입니다. 삭제된 댓글과 탈퇴 처리된 회원은 `author`를 null로 반환합니다.

기존 커뮤니티 DB의 `member_nickname`을 읽기 전용으로 사용합니다. `comment-author-profile-v1` 소비자 그룹은 `member.profile.v1`의 보관 중인 이벤트부터 읽어 Redis의 `comment:author:v1:` 접두사 아래에 공개 닉네임과 사진 ID를 반영합니다. 탈퇴 시에는 프로필을 지우고 이전 이벤트로 복원되지 않도록 탈퇴 표시를 남깁니다. Redis 접속 설정은 기존 배포 변수를 사용합니다.

이벤트가 없는 기존 회원은 커뮤니티 닉네임만 표시됩니다. Redis 연결 장애 시에는 탈퇴 여부를 알 수 없어 작성자 프로필을 생략하고 댓글 본문은 반환합니다. Redis 데이터를 초기화하면 Kafka 보관 기간 이전의 사진과 탈퇴 정보를 복원할 수 없으므로 이 키를 임시 캐시처럼 지우지 마세요.

내 PC에서 전용 테스트 Redis를 실행한 뒤 `COMMENT_TEST_REDIS_PORT`에 로컬 포트를 지정하고 `./gradlew test --rerun-tasks`를 실행하면 내장 Kafka와 Redis를 사용하는 사진 교체·삭제·탈퇴 테스트가 포함됩니다. 이 테스트는 임의 UUID의 데이터를 저장하므로 공유 Redis와 분리해 실행하세요.

### 기존 배포 절차

댓글 서비스 배포 전에 MySQL에서 [좋아요 수 마이그레이션](mysql/001_comment_like_count.sql)을 실행합니다. 스크립트는 `post_comment.like_count`가 없으면 추가하고, `comment_like`의 기존 기록으로 댓글별 수를 채웁니다. 이미 좋아요 컨슈머를 운영 중이면 집계 중에는 컨슈머를 중지합니다. 같은 DB에 `svc_community.reaction_request` 테이블이 있어야 합니다.

Kafka 브로커에서 아래 명령으로 좋아요 토픽을 준비합니다. 서비스는 `DATA_SERVER_HOST:9092`로 접속합니다. `comment-like-batch` 컨슈머 그룹은 한 번에 최대 100건을 받아 MySQL에 커밋한 뒤 오프셋을 커밋합니다.

```bash
/opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:9094 --create --if-not-exists \
  --topic community.comment.like.v1 --partitions 3 --replication-factor 1 --config cleanup.policy=delete
```

Actions 에서 개발 PC 배포 또는 운영 EC2 배포가 성공했는지 확인합니다. 실패 로그에는 비어 있는 키 이름만 나오고 값은 나오지 않습니다.

## 댓글 등록 이벤트

댓글과 이벤트를 같은 트랜잭션에서 저장합니다. 새 댓글은 `comment.post-comment.v2`로 발행하고 Kafka 키와 `aggregateUuid`에는 생성된 댓글 UUID를 사용합니다. 엔벨로프에는 `eventId`, `eventType=comment.post-comment.created`, `aggregateUuid`, `occurredAt`, `payload`가 있습니다. `occurredAt`은 댓글 등록 이벤트를 생성한 순간의 UTC 시각이며 마이크로초 정밀도로 기록합니다. 발행기는 커밋된 행만 읽으며 재발행에도 최초 생성 시각을 포함한 저장 본문을 그대로 사용합니다.

payload에는 `postUuid`, `commentUuid`, `commentAuthorUuid`, `parentCommentUuid`가 있습니다. 일반 댓글은 부모 UUID가 null이고 `postAuthorUuid`를 포함합니다. 답글은 직계 부모의 UUID와 `parentCommentAuthorUuid`를 포함합니다.

v2 토픽과 소비자 DLT, 권한을 준비하고 알림 소비자의 v2 파티션 할당을 확인한 뒤 댓글 서비스를 배포합니다. 기존 미발행 `COMMENT_CREATED` 행은 기존 게시글 키와 본문으로 v1에 발행합니다. 구버전 생산자가 모두 종료되고 v1 미발행 행과 소비 지연이 모두 0이 되면 v1 구독을 종료합니다.

### 격리 MySQL 8.4 및 Embedded Kafka 발행 예시

Kafka 키 `ece27551-e513-4501-b4f3-c2862c3215de`

```json
{
  "eventId": "061d18ee-eb57-455f-8b4b-1b787e77968b",
  "payload": {
    "postUuid": "1c98dd78-2e25-404f-a512-c7870c8cb056",
    "commentUuid": "ece27551-e513-4501-b4f3-c2862c3215de",
    "postAuthorUuid": "d0873893-d913-40da-8b3c-79b75178d1cf",
    "commentAuthorUuid": "b72dbf29-e2d6-4b5e-8506-39425bc9f473",
    "parentCommentUuid": null
  },
  "eventType": "comment.post-comment.created",
  "occurredAt": "2026-12-11T09:22:09.966065Z",
  "aggregateUuid": "ece27551-e513-4501-b4f3-c2862c3215de"
}
```

Kafka 키 `ddcb61f9-8cd6-45e2-b58b-11b2a4fbd884`

```json
{
  "eventId": "d2c9bd22-ec09-4781-b15d-eea96835443b",
  "payload": {
    "postUuid": "1c98dd78-2e25-404f-a512-c7870c8cb056",
    "commentUuid": "ddcb61f9-8cd6-45e2-b58b-11b2a4fbd884",
    "commentAuthorUuid": "1df85ded-7717-45ee-8986-d126aef9308c",
    "parentCommentUuid": "ece27551-e513-4501-b4f3-c2862c3215de",
    "parentCommentAuthorUuid": "b72dbf29-e2d6-4b5e-8506-39425bc9f473"
  },
  "eventType": "comment.post-comment.created",
  "occurredAt": "2026-12-11T09:22:10.082339Z",
  "aggregateUuid": "ddcb61f9-8cd6-45e2-b58b-11b2a4fbd884"
}
```

## 댓글·대댓글 좋아요 확정 이벤트 (#24)

기존 요청 토픽은 `community.comment.like.v1`입니다. 배치에서 좋아요가 새로 저장되면 같은 트랜잭션에서 outbox에 기록합니다. 중복 요청이나 취소만으로는 기록하지 않습니다. 취소 이후 별도 배치에서 다시 좋아요를 누르면 새 이벤트가 생깁니다.

제안한 발행 토픽은 `comment.comment-like.v1`이며 Kafka 키와 `aggregateUuid`는 대상 댓글 또는 대댓글 UUID입니다. 이벤트 본문에는 `eventId`, `eventType`(`comment.comment-like.confirmed`), `aggregateUuid`, `occurredAt`(UTC), `payload`가 있습니다. `payload`에는 누른 사람의 `actorUuid`, 대상 댓글 작성자의 `authorUuid`, 원글의 `postUuid`가 들어갑니다. 전송 실패 시 같은 본문을 재전송하므로 수신자는 `eventId`로 중복을 제거합니다.

GitHub Environment 변수 `COMMENT_LIKE_CONFIRMED_CRON`의 기본값은 `-`입니다. 작성 알림은 독립적으로 계속 발행됩니다. 아래 조회로 누적분을 확인하고 원본 토픽 쓰기·읽기, 소비 그룹, DLT 쓰기 권한과 과거 알림 범위를 합의한 뒤 dev에서 `* * * * * *`로 배포합니다. 활성화 시 누적분도 전부 발행됩니다.

```sql
SELECT COUNT(*) AS pending_count, MIN(occurred_at) AS oldest_utc
FROM outbox
WHERE event_type = 'comment.comment-like.confirmed' AND published_at IS NULL;
```

dev에서는 다른 계정으로 댓글과 대댓글에 각각 좋아요를 누르고 대상 UUID별로 알림 저장과 SSE 수신을 확인합니다. 동일 요청 재전송과 취소 시 추가 알림이 없어야 합니다.
