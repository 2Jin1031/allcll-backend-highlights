# 올클 백엔드 핵심 코드

[올클](https://allcll.kr)은 세종대 수강신청 빈자리를 실시간으로 알려 주고 졸업 요건을 검사하는 서비스입니다. 백엔드 레포(allcll/allcll-backend)가 비공개라, 이력서에 적은 작업의 핵심 코드만 옮겨 두었습니다. 파일은 원본 레포 main 브랜치 기준이고, 발췌한 파일은 맨 위에 원본 경로를 적었습니다.

## 1. 로그인 실패 판정과 원인별 안내

포털은 로그인에 실패해도 HTTP 200을 반환해, 상태 코드만 보던 판정이 실패를 성공으로 처리하고 있었습니다. 응답 본문의 결과 코드까지 검사하고, 실패를 원인별 오류 코드로 나눴습니다.

- [`login/AuthService.java`](login/AuthService.java): `validateLoginResponse`, `parseResultCode`, `classifyLoginFailure`
- [`login/AllcllErrorCode_excerpt.java`](login/AllcllErrorCode_excerpt.java): 원인별 오류 코드와 안내 문구

## 2. 회원 학과 데이터 정합성

회원 테이블에 복사해 두던 학과 정보 6개 컬럼을 학과 마스터 참조로 일원화했습니다. 하위 호환 마이그레이션을 5번의 배포로 나누고, 롤백이 불가능한 구 컬럼 삭제는 마지막 배포로 분리했습니다.

- [`department/migration`](department/migration): 유니크 제약(V14) → 학과 ID 컬럼 추가와 백필(V15) → 구 컬럼 삭제(V16)
- [`department/GraduationDepartmentInfoSync_excerpt.java`](department/GraduationDepartmentInfoSync_excerpt.java): 학과 행 id가 유지되도록 바꾼 동기화 upsert
- [`department/UserDepartmentResolver.java`](department/UserDepartmentResolver.java): 회원의 학과를 학과 마스터 ID로만 찾는 단일 경로
- [`department/adr`](department/adr): 작업 규칙(CLAUDE.md)과 판단 기록 예시 2건. AI가 낸 판단은 내가 확인할 때까지 "제안"으로 두고, 기준은 의존성과 되돌리기 비용으로 정했습니다

## 3. AI 리뷰 처리 흐름

AI 리뷰를 처리하지 않아도 사람 리뷰로 넘어갈 수 있던 구조를, 체크리스트를 처리해야 리뷰어가 배정되도록 바꿨습니다. AI 호출은 로컬에서만 해 CI 비용이 들지 않습니다.

- [`ai-review/codex-review-collect.yml`](ai-review/codex-review-collect.yml): AI 리뷰를 모아 PR 본문에 체크리스트로 추가
- [`ai-review/codex-review-assign.yml`](ai-review/codex-review-assign.yml): 체크리스트가 처리된 뒤에만 리뷰어 배정
- [`ai-review/apply-codex.md`](ai-review/apply-codex.md): 리뷰를 적용·보류·거부로 분류하고, 작성자가 확인한 것만 반영하는 Claude Code 커맨드

워크플로우의 리뷰어 계정은 공개용으로 가렸습니다.
