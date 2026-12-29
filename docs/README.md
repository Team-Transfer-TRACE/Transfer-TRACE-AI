# TRACE AI 문서 구성

서버 코드는 `src/`, 문서는 `docs/`에 둔다. 저장소에서 코딩 에이전트가 작업할 때는 [AGENTS.md](../AGENTS.md)를 따른다. 현재 작성된 문서는 [제품 요구사항](reference/prd.md)과 [AI 아키텍처](reference/ai-architecture-overview.md)다. 아래 파일은 요구사항이나 설계 결정을 확정할 때 추가한다.

| 디렉터리 | 담을 내용 | 추가할 파일 제안 |
| --- | --- | --- |
| `reference/` | 제품 요구사항, 기능 흐름, 전체 기술 설계 | `service-flow.md`에 기출 선택부터 복습까지의 흐름을 정리한다. `trd.md`에 합의한 기술 스택과 운영·성능 기준을 정리한다. |
| `contract/` | 서비스 서버와 AI 서버가 공유하는 API·데이터 계약 | `exam-analysis-contract.md`에 입력 지표, 영역 식별자, 응답 형태, 오류 및 재시도 계약을 정의한다. |
| `domain-guides/` | 기능별 규칙과 예시 | `exam-analysis.md`에 점수·정답률 계산 기준을, `study-recommendation.md`에 영역 추천과 문제 연습 연결 기준을 정리한다. |
| `adr/` | 선택 배경, 검토한 선택지, 결정 및 영향 | `model-provider.md`에 모델 선택을, `analysis-data-handling.md`에 외부 모델로 전달하는 데이터와 저장 정책을 기록한다. |

## 작성 순서

1. Notion PRD와 기술 정리를 대조해 출시 범위와 담당 서버를 확정한다.
2. `service-flow.md`와 `exam-analysis-contract.md`에 서비스 서버와 AI 서버가 주고받는 입력·응답·실패 상태를 합의한다.
3. `trd.md`와 관련 ADR에 채택한 Spring Boot·Spring AI 조합, 모델 제공자, 외부 전송 데이터를 기록한다.
4. 입력과 기대 결과 예시를 기능 문서에 추가하고, 그 예시를 기준으로 구현과 테스트를 진행한다.

프롬프트, 모델 평가, 검색 증강 생성(RAG) 문서는 실제로 해당 기능을 채택한 뒤 필요한 위치에 추가한다.

[팀 기술 정리 Notion](https://app.notion.com/p/4410e277c95f80539cc5ccda4b063e2f?source=copy_link)
