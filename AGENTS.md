# TRACE AI

TRACE AI는 편입 영어 문제와 시험지를 생성하는 Java 25 기반 Spring Boot 서버다. 모델 연동은 Spring AI를 사용한다.

## 저장소 구성

- `src/main/`에는 서버 코드와 리소스를 두고, `src/test/`에는 테스트를 둔다.
- `docs/reference/`에는 PRD와 아키텍처를 둔다. API 계약, 기능별 규칙, 설계 결정의 문서 위치는 [문서 구성](docs/README.md)을 따른다.
- `.github/`에는 PR 검사와 협업 설정을 둔다.

## 코드 구성

기능을 구현할 때 서비스 진입점은 `api`, 기능 규칙과 실행 흐름은 `domain`, 모델 등의 외부 연동은 `infra`에 둔다. 시험지 생성 코드는 각 계층의 `exam` 패키지 아래에 둔다.

- 시험지 응답의 문항 수, 유형, 보기, 정답 번호, 해설을 확인한다. 기출 자료를 적재하거나 생성 요청에 활용하기 전에 이용 권한과 출처를 확인한다.
- 모델 호출을 추가할 때 일반 테스트에는 고정 응답을 사용한다. API 키와 실제 학습 기록은 테스트 입력에 포함하지 않는다.
- PRD와 기술 정리에서 확인이 필요한 사항은 [AI 아키텍처](docs/reference/ai-architecture-overview.md)에 기록한다.

## 빌드 및 테스트

저장소 루트에서 `./gradlew build`를 실행한다. Windows PowerShell에서는 `./gradlew.bat build`를 사용한다.
