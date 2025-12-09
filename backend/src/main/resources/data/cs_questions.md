# 백엔드 개발자 기술 면접 질문 은행 (CS Question Bank)
**문서 설명:** Java, Spring, Database, Network 등 백엔드 직무 면접에서 자주 등장하는 핵심 질문과 모범 답안 키워드입니다.

## 1. Java & Spring Framework
**Q: Java의 Garbage Collection(GC) 동작 원리에 대해 설명해주세요.**
- **핵심 키워드:** Heap 메모리 구조(Young/Old Generation), Minor GC vs Major GC, Stop-the-world.
- **설명:** 더 이상 참조되지 않는 객체를 메모리에서 정리하는 과정입니다. Eden 영역이 꽉 차면 Minor GC가 발생하고, 살아남은 객체는 Survivor 영역을 거쳐 Old 영역으로 이동합니다.

**Q: Spring의 DI(Dependency Injection)와 IoC(Inversion of Control)란 무엇인가요?**
- **핵심 키워드:** 제어의 역전, 의존성 주입, Bean, ApplicationContext.
- **설명:** 개발자가 객체를 직접 생성하는 것이 아니라, 스프링 컨테이너가 객체(Bean)의 생명주기를 관리하고 필요한 곳에 주입해주는 디자인 패턴입니다. 이를 통해 결합도를 낮출 수 있습니다.

**Q: JPA의 N+1 문제란 무엇이며, 어떻게 해결하나요?**
- **핵심 키워드:** 지연 로딩(Lazy Loading), Fetch Join, EntityGraph.
- **설명:** 연관 관계가 설정된 엔티티를 조회할 때, 조회된 데이터 개수(N)만큼 연관된 데이터를 읽어오기 위해 추가 쿼리가 발생하는 성능 문제입니다. 주로 `Fetch Join`을 사용하여 한 번의 쿼리로 데이터를 가져와 해결합니다.

## 2. Database
**Q: RDBMS와 NoSQL의 차이점은 무엇인가요?**
- **핵심 키워드:** 스키마 유무, 확장성(Scale-up vs Scale-out), ACID 트랜잭션.
- **설명:** RDBMS는 정해진 스키마가 있고 데이터 정합성(ACID)이 중요할 때 사용하며, NoSQL은 스키마가 유연하고 대용량 데이터의 수평적 확장(Scale-out)이 필요할 때 유리합니다.

**Q: 인덱스(Index)의 작동 원리와 장단점은?**
- **핵심 키워드:** B-Tree, 검색 속도 향상, 쓰기 성능 저하.
- **설명:** 책의 목차처럼 데이터를 빠르게 찾기 위해 별도로 정렬된 자료구조입니다. 검색 속도는 빨라지지만, 데이터 삽입/수정/삭제 시 인덱스도 갱신해야 하므로 쓰기 성능이 떨어질 수 있습니다.

**Q: 트랜잭션의 격리 수준(Isolation Level) 4가지는?**
- **핵심 키워드:** Read Uncommitted, Read Committed, Repeatable Read, Serializable.
- **설명:** 여러 트랜잭션이 동시에 처리될 때 데이터 일관성을 보장하는 수준입니다. 레벨이 높을수록 데이터 정확성은 높아지지만 동시성(성능)은 떨어집니다.

## 3. Network & OS
**Q: TCP와 UDP의 차이점은?**
- **핵심 키워드:** 연결 지향 vs 비연결 지향, 신뢰성 vs 속도, 3-way handshaking.
- **설명:** TCP는 연결을 맺고 데이터의 신뢰성을 보장하지만 느리고, UDP는 연결 없이 데이터를 던지기만 하므로 빠르지만 데이터 유실 가능성이 있습니다. (예: 스트리밍은 UDP, 금융 거래는 TCP)

**Q: 프로세스와 스레드의 차이는?**
- **핵심 키워드:** 자원 공유 여부, Context Switching 비용.
- **설명:** 프로세스는 독립된 메모리 공간을 할당받지만, 스레드는 프로세스 내에서 Stack을 제외한 메모리(Code, Data, Heap)를 공유합니다. 따라서 스레드 간 전환 비용이 프로세스보다 적습니다.