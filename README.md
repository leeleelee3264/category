# 카테고리 관리 시스템

온라인 쇼핑몰의 상품 카테고리를 관리하는 REST API 시스템입니다.

## 목차

- [실행 방법](#실행-방법)
- [Database 명세](#database-명세)
- [API 명세](#api-명세)
- [기타 구현 사항](#기타-구현-사항)

## 실행 방법

### 요구사항
- Docker & Docker Compose

### 실행
```bash
# 1. 프로젝트 클론
git clone git@github.com:leeleelee3264/category.git
cd category

# 2. Docker Compose로 실행
docker-compose up --build

# 3. 애플리케이션 접속
http://localhost:8080
```

### 종료
```bash
docker-compose down
```

## Database 명세

### ERD
```mermaid
erDiagram
    CATEGORIES {
        BIGINT id PK "AUTO_INCREMENT"
        VARCHAR(100) name "NOT NULL"
        BIGINT parent_id FK "NULL 가능"
        INTEGER depth "NOT NULL, DEFAULT 0"
        TIMESTAMP created_at "NOT NULL"
        TIMESTAMP updated_at "NOT NULL"
    }
    CATEGORIES ||--o{ CATEGORIES : "parent-children"
```

### 테이블 상세

#### categories 테이블

| 컬럼명 | 데이터 타입 | 제약조건 | 기본값 | 설명 |
|--------|-------------|----------|--------|------|
| id | BIGINT | PK, NOT NULL, AUTO_INCREMENT | - | 카테고리 고유 ID |
| name | VARCHAR(100) | NOT NULL | - | 카테고리명 |
| parent_id | BIGINT | FK, NULL 가능 | NULL | 부모 카테고리 ID (NULL이면 루트 카테고리) |
| depth | INTEGER | NOT NULL | 0 | 카테고리 계층 깊이 (루트: 0, 1차: 1, 2차: 2...) |
| created_at | TIMESTAMP | NOT NULL | CURRENT_TIMESTAMP | 생성 시간 |
| updated_at | TIMESTAMP | NOT NULL | CURRENT_TIMESTAMP ON UPDATE | 최종 수정 시간 |

### 제약조건

- **Primary Key**: `id`
- **Foreign Key**: `parent_id` → `categories.id`
- **Unique Constraint**: `(name, parent_id)` 조합
  - 같은 부모 하위에서 동일한 이름의 카테고리 생성 불가
  - 서로 다른 부모 하위에서는 동일한 이름 가능

### 인덱스

- **Primary Index**: `id` (자동 생성)
- **Unique Index**: `name + parent_id` (중복 방지용)
- **Foreign Key Index**: `parent_id` (조회 성능 최적화)

### 자기 참조 구조

- 카테고리는 **트리 구조**로 구성
- 하나의 카테고리는 **여러 하위 카테고리**를 가질 수 있음
- 하나의 카테고리는 **최대 하나의 부모 카테고리**를 가질 수 있음
- `parent_id`가 NULL인 경우 **루트 카테고리**

## API 명세

### Base URL
`http://localhost:8080`

### 공통 응답 구조
모든 API 응답은 다음과 같은 `ApiResponse` 구조를 사용합니다.

```json
{
  "success": true,    // 요청 성공 여부
  "message": "string", // 에러 메시지 (성공 시 null)
  "data": {}          // 실제 응답 데이터
}
```

### API 목록 요약

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/categories` | 카테고리 생성 |
| GET | `/categories` | 전체 카테고리 트리 조회 |
| GET | `/categories/{id}` | 특정 카테고리와 하위 트리 조회 |
| PATCH | `/categories/{id}` | 카테고리 수정 |
| DELETE | `/categories/{id}` | 카테고리 삭제 |

### 1. 카테고리 생성

**Method**: `POST`  
**Path**: `/categories`  
**Description**: 새로운 카테고리를 생성합니다.

**Request Body**:
```json
{
  "name": "전자제품",      // 카테고리 이름 (필수, 최대 100자)
  "parentId": null       // 부모 카테고리 ID (null이면 루트 카테고리)
}
```

**Success Response (201)**:
```json
{
  "success": true,
  "message": null,
  "data": {
    "id": 1,
    "name": "전자제품",
    "parentId": null,
    "depth": 0,
    "children": []
  }
}
```

**Error Cases**:
- `400 Bad Request`: 유효하지 않은 입력 (빈 이름, 100자 초과)
- `400 Bad Request`: 동일 위치에 중복된 이름 존재
- `404 Not Found`: 존재하지 않는 부모 카테고리 ID
- `409 Conflict`: 데이터 무결성 제약 조건 위반 (동시성 이슈)
- `503 Service Unavailable`: DB 연결 문제 또는 타임아웃
- `500 Internal Server Error`: 예상치 못한 서버 오류

### 2. 전체 카테고리 조회

**Method**: `GET`  
**Path**: `/categories`  
**Description**: 모든 카테고리를 트리 구조로 조회합니다.

**Success Response (200)**:
```json
{
  "success": true,
  "message": null,
  "data": [
    {
      "id": 1,
      "name": "전자제품",
      "parentId": null,
      "depth": 0,
      "children": [
        {
          "id": 2,
          "name": "스마트폰",
          "parentId": 1,
          "depth": 1,
          "children": []
        }
      ]
    }
  ]
}
```

**Error Cases**:
- `503 Service Unavailable`: DB 연결 문제 또는 타임아웃
- `500 Internal Server Error`: 예상치 못한 서버 오류

### 3. 특정 카테고리 조회

**Method**: `GET`  
**Path**: `/categories/{id}`  
**Description**: 특정 카테고리와 그 하위 트리를 조회합니다.

**Path Parameters**:
- `id`: 조회할 카테고리 ID

**Success Response (200)**:
```json
{
  "success": true,
  "message": null,
  "data": {
    "id": 1,
    "name": "전자제품",
    "parentId": null,
    "depth": 0,
    "children": [...]
  }
}
```

**Error Cases**:
- `404 Not Found`: 존재하지 않는 카테고리 ID
- `503 Service Unavailable`: DB 연결 문제 또는 타임아웃
- `500 Internal Server Error`: 예상치 못한 서버 오류

### 4. 카테고리 수정

**Method**: `PATCH`  
**Path**: `/categories/{id}`  
**Description**: 카테고리의 이름 또는 부모를 수정합니다.

**Path Parameters**:
- `id`: 수정할 카테고리 ID

**Request Body**:
```json
{
  "name": "string",         // 새 카테고리 이름 (null/공백이면 변경 안함, 최대 100자)
  "parentId": number,       // 새 부모 카테고리 ID
  "changeParent": boolean   // 부모 변경 여부 플래그 (필수)
}
```

**사용 예시**:

1️⃣ **이름만 변경**
```json
{
  "name": "새이름",
  "parentId": null,      // 무시됨
  "changeParent": false
}
```

2️⃣ **부모만 변경 (다른 카테고리로)**
```json
{
  "name": null,          // 이름 유지
  "parentId": 5,
  "changeParent": true
}
```

3️⃣ **부모만 변경 (루트로 이동)**
```json
{
  "name": null,          // 이름 유지
  "parentId": null,      // 루트로 이동
  "changeParent": true
}
```

4️⃣ **이름과 부모 모두 변경**
```json
{
  "name": "새이름",
  "parentId": 5,
  "changeParent": true
}
```

**Success Response (200)**:
```json
{
  "success": true,
  "message": null,
  "data": {
    "id": 1,
    "name": "새이름",
    "parentId": 2,
    "depth": 1,
    "children": []
  }
}
```

**Error Cases**:
- `400 Bad Request`: 순환 참조 발생
- `400 Bad Request`: 동일 위치에 중복된 이름 존재
- `400 Bad Request`: 유효하지 않은 입력 (100자 초과)
- `404 Not Found`: 존재하지 않는 카테고리 또는 부모 카테고리
- `409 Conflict`: 데이터 무결성 제약 조건 위반 (동시성 이슈)
- `503 Service Unavailable`: DB 연결 문제 또는 타임아웃
- `500 Internal Server Error`: 예상치 못한 서버 오류

### 5. 카테고리 삭제

**Method**: `DELETE`  
**Path**: `/categories/{id}`  
**Description**: 카테고리를 삭제합니다. (하위 카테고리가 없는 경우만 가능)

**Path Parameters**:
- `id`: 삭제할 카테고리 ID

**Success Response (204)**:
```json
{
  "success": true,
  "message": null,
  "data": null
}
```

**Error Cases**:
- `400 Bad Request`: 하위 카테고리가 존재하여 삭제 불가
- `404 Not Found`: 존재하지 않는 카테고리 ID
- `409 Conflict`: 데이터 무결성 제약 조건 위반 (외래키 참조)
- `503 Service Unavailable`: DB 연결 문제 또는 타임아웃
- `500 Internal Server Error`: 예상치 못한 서버 오류

## 기타 구현 사항

### 테스트 코드 작성

이 프로젝트는 **Unit Test**와 **Integration Test**로 구성된 포괄적인 테스트 커버리지를 제공합니다.

#### Unit Test
- **CategoryServiceTest**: Service 레이어 단위 테스트, Mock을 활용한 비즈니스 로직 검증
- **CategoryValidatorTest**: 검증 로직 단위 테스트, 각종 예외 상황 시나리오 포함

#### Integration Test  
- **CategoryIntegrationTest**: 생성/조회/삭제 통합 테스트, API 엔드포인트부터 DB까지 전체 플로우 검증
- **CategoryUpdateIntegrationTest**: 수정 통합 테스트, API 엔드포인트부터 DB까지 전체 플로우 검증, 수정의 로직이 제일 복잡하다보니 분리하여 통합테스트 작성

### N+1 문제 해결

#### 문제 발생 지점
- 전체 카테고리 트리 조회 시 (`GET /categories`)
  - 트리 구조로 응답을 구성하기 위해 각 카테고리의 children 컬렉션에 접근
- 특정 카테고리와 하위 트리 조회 시 (`GET /categories/{id}`)  
  - 조회된 카테고리의 하위 트리를 구성하기 위해 children 컬렉션에 접근
- 카테고리 삭제 시 (`DELETE /categories/{id}`)
  - 하위 카테고리 존재 여부 검증을 위해 children 컬렉션 확인

#### 발생 원인
JPA의 기본 Lazy Loading 전략으로 인해 부모 엔티티 조회 후 자식 엔티티 접근 시 추가 쿼리가 실행됩니다. 카테고리가 N개일 때, 각 카테고리의 자식을 조회하기 위해 N개의 추가 쿼리가 발생하는 N+1 문제가 발생합니다.

#### 해결 방법
`@EntityGraph`를 사용한 선택적 Eager Loading을 적용했습니다:

```java
@EntityGraph(attributePaths = {"children"})
@Query("SELECT c FROM Category c")
List<Category> findAllWithChildren();

@EntityGraph(attributePaths = {"children"})
@Query("SELECT c FROM Category c WHERE c.id = :id")
Optional<Category> findByIdWithChildren(@Param("id") Long id);
```

#### EntityGraph 선택 이유
- **Fetch Join 대비 간결한 코드**: 쿼리 메서드와 어노테이션으로 간단하게 구현
- **선택적 적용**: 필요한 메서드에만 적용하여 다른 조회는 Lazy Loading 유지

