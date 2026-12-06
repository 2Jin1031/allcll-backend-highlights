# 올클(ALLCLL) 백엔드 작업 기록

올클은 세종대학교 수강신청 빈자리 알림과 졸업 요건 검사 서비스입니다.
팀 백엔드 레포지토리는 서비스 보안상 비공개라, 이력서에 적은 작업의 코드만 옮겼습니다.

코드는 원본 레포지토리의 main 브랜치를 기준으로 가져왔으며, 일부만 발췌한 파일은 상단 주석에 원본 경로를 남겼습니다.

| 작업 | 결과 | 코드 |
| --- | --- | --- |
| 로그인 실패 판정 수정 | 배포 후 같은 판정 오류로 실패한 사용자 0명 | [수정 전후 비교](https://github.com/2Jin1031/allcll-backend-highlights/compare/bf2e0fdf883769e795be720b712a8c98c783a881...cc857e988a5f0f74e5e15a5f7b8b2b443a61e608?diff=split) |
| 회원 학과 데이터 정합성 | 검증 DB 회원 2,687명 졸업 요건 결과 불일치 0건 | [마이그레이션](department/migration/) · [판단 기록](department/DECISIONS.md) |
| AI 리뷰 처리 흐름 | 체크리스트 처리 전 리뷰어 배정 차단, CI 비용 0 | [워크플로](ai-review/) |

## 1. 로그인 실패 판정 및 오류 분류

세종대 포털은 로그인에 실패해도 HTTP 200을 반환합니다.
기존에는 HTTP 상태 코드로 로그인 성공 여부를 판단했기 때문에, 응답 본문의 `var result` 값을 파싱하고 실패 원인에 따라 예외를 구분하도록 수정했습니다.

- [수정 전 → 현재 비교](https://github.com/2Jin1031/allcll-backend-highlights/compare/bf2e0fdf883769e795be720b712a8c98c783a881...cc857e988a5f0f74e5e15a5f7b8b2b443a61e608?diff=split)
- [#383 반영](https://github.com/2Jin1031/allcll-backend-highlights/compare/bf2e0fdf883769e795be720b712a8c98c783a881...45a21ec0f0cd67edaad9e69debb8dc70f2ad078c?diff=split): 응답 본문의 결과 코드까지 검사하도록 판정 수정
- [#430 반영](https://github.com/2Jin1031/allcll-backend-highlights/commit/cc857e988a5f0f74e5e15a5f7b8b2b443a61e608?diff=split): 원인별 오류 코드 분리 및 중복 로그 정리

판정 로직을 고치면서 더 이상 실행될 일이 없어진 `ToscAuthService`의 응답 본문 검사도 제거했습니다. 같은 실패로 로그가 두 줄씩 찍히던 부분은 원인을 분류하지 못한 경우에만 본문을 남기도록 했습니다.

배포 후 같은 판정 오류로 실패한 사용자는 0명입니다.

## 2. 회원 학과 정보의 참조 구조 변경

회원 테이블에 학과 정보를 6개 컬럼으로 중복 저장하고 있었습니다. 학과 마스터에서 학과명을 수정해도 기존 회원에게는 반영되지 않아 졸업 요건 조회에 실패하는 구조였습니다.

회원이 학과 마스터의 ID를 참조하도록 변경했습니다. 다만 기존 학과 동기화는 모든 학과 행을 삭제하고 다시 삽입하는 방식이었기 때문에, FK를 걸기 전에 동기화 방식부터 upsert로 변경해야 했습니다.

[마이그레이션 SQL](department/migration/)

| 버전 | 변경 내용 |
| --- | --- |
| V14 | 학과 마스터 유니크 제약 추가 |
| V15 | 회원 테이블에 학과 ID FK 컬럼 추가 및 백필 |
| V16 | 기존 학과 정보 컬럼 6개 삭제 |

하위 호환성을 유지하며 운영 배포를 5번으로 나눴습니다. 되돌릴 수 없는 기존 컬럼 삭제는 마지막 배포에서 진행했습니다.

- [GraduationDepartmentInfoSync](department/GraduationDepartmentInfoSync_excerpt.java): 학과 행 id를 유지하는 동기화 upsert
- [UserDepartmentResolver](department/UserDepartmentResolver.java): 학과 마스터 ID로 회원 학과를 조회하는 경로

### 작업 중 내린 판단

주요 판단 네 건은 [DECISIONS.md](department/DECISIONS.md)에 정리했습니다. 결정마다 선택지와 기준, 운영에서 실행한 SQL과 결과를 함께 적었습니다.

- FK를 걸기 전에 학과 동기화를 upsert로 바꾼다.
- 학과 참조 무결성은 DB의 FK로 지킨다.
- 회원은 학과를 ID로 참조한다.
- 기존 컬럼 삭제는 코드 정리와 분리해 마지막 배포로 미룬다.

## 3. AI 코드 리뷰와 사람 리뷰의 순서 변경

AI 리뷰를 처리하지 않은 채 사람 리뷰로 넘어가는 경우가 있었습니다. 사람 리뷰어가 AI가 이미 짚은 내용을 다시 지적해야 했고, 작성자가 AI 리뷰를 적용하거나 거부한 기록도 남지 않았습니다.

PR이 열리면 AI 리뷰를 본문에 체크리스트로 추가하고, 이를 처리한 뒤에 사람 리뷰어가 배정되도록 변경했습니다.

- [리뷰 수집 워크플로](ai-review/codex-review-collect.yml)
- [리뷰어 배정 워크플로](ai-review/codex-review-assign.yml)

[apply-codex.md](ai-review/apply-codex.md)는 리뷰를 적용·보류·거부로 나누고, PR 작성자가 확인한 내용만 반영하도록 만든 Claude Code 커맨드입니다.

AI 호출은 로컬에서만 이루어지므로 별도의 CI 비용이 발생하지 않습니다. 워크플로의 리뷰어 계정은 공개용으로 가렸습니다.
