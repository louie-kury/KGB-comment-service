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

댓글 서비스 배포 전에 MySQL에서 [좋아요 수 마이그레이션](mysql/001_comment_like_count.sql)을 실행합니다. 스크립트는 `post_comment.like_count`가 없으면 추가하고, `comment_like`의 기존 기록으로 댓글별 수를 채웁니다. 이미 좋아요 컨슈머를 운영 중이면 집계 중에는 컨슈머를 중지합니다. 같은 DB에 `svc_community.reaction_request` 테이블이 있어야 합니다.

Kafka 브로커에서 아래 명령으로 좋아요 토픽을 준비합니다. 서비스는 `DATA_SERVER_HOST:9092`로 접속합니다. `comment-like-batch` 컨슈머 그룹은 한 번에 최대 100건을 받아 MySQL에 커밋한 뒤 오프셋을 커밋합니다.

```bash
/opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:9094 --create --if-not-exists \
  --topic community.comment.like.v1 --partitions 3 --replication-factor 1 --config cleanup.policy=delete
```

Actions 에서 개발 PC 배포 또는 운영 EC2 배포가 성공했는지 확인합니다. 실패 로그에는 비어 있는 키 이름만 나오고 값은 나오지 않습니다.

## 댓글 등록 이벤트

일반 댓글과 대댓글은 저장 시 기존 `svc_community.outbox` 테이블에 이벤트도 함께 기록합니다. 발행기는 커밋된 이벤트를 `community.comment-created.v1`에 보내며 Kafka 키는 `postUuid`입니다. 전송 확인에 실패한 이벤트는 같은 `eventId`와 본문으로 재시도합니다. 소비자는 `eventId`로 중복을 처리할 수 있습니다. 토픽 자동 생성이 꺼진 환경에서는 배포 전에 이 토픽을 준비합니다.

두 종류 모두 `eventType=COMMENT_CREATED`, `schemaVersion=1`, `eventId`, `occurredAt`(UTC), `postUuid`, `commentUuid`, `commentAuthorUuid`를 보냅니다. 일반 댓글은 `postAuthorUuid`와 `parentCommentUuid: null`을, 대댓글은 직계 부모의 `parentCommentUuid`와 `parentCommentAuthorUuid`를 보냅니다.
