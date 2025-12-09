package com.koreauniv.interview_bot;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.input.PromptTemplate;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.transformer.CompressingQueryTransformer;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private final InterviewAdvisor advisor;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final EmbeddingModel embeddingModel;

    public ChatService(ChatModel chatModel,
                       EmbeddingStore<TextSegment> embeddingStore,
                       EmbeddingModel embeddingModel) {

        this.embeddingStore = embeddingStore;
        this.embeddingModel = embeddingModel;

        // 1. 검색어 압축기 (사용자 질문에서 핵심 키워드만 뽑아냄)
        // 예: "나 자바랑 스프링 했는데 삼성 갈 수 있어?" -> "Java Spring 삼성SDS 채용 공고 자격요건"
        CompressingQueryTransformer queryTransformer = CompressingQueryTransformer.builder()
                .chatModel(chatModel)
                .promptTemplate(PromptTemplate.from("""
                    사용자의 텍스트에서 '기술 스택(Java, Spring 등)', '직무(백엔드 등)', '회사명' 같은 핵심 키워드를 추출해서 검색 쿼리로 요약해줘.
                    텍스트: {{query}}
                    """))
                .build();

        // 2. 검색기 설정 (자동 검색용, 여기서는 Advisor 생성용으로만 사용됨)
        ContentRetriever contentRetriever = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(15)
                .minScore(0.8)
                .build();

        // 3. RAG 파이프라인 조립
        RetrievalAugmentor retrievalAugmentor = DefaultRetrievalAugmentor.builder()
                .queryTransformer(queryTransformer)
                .contentRetriever(contentRetriever)
                .build();

        // 4. AI 서비스 생성 (면접관 페르소나 탑재)
        this.advisor = AiServices.builder(InterviewAdvisor.class)
                .chatModel(chatModel)
                .retrievalAugmentor(retrievalAugmentor)
                .chatMemoryProvider(chatId -> MessageWindowChatMemory.withMaxMessages(20)) // 대화 기억
                .build();
    }

    public String chat(String sessionId, String userMessage) {

        // =================================================================
        // [수동 검색 단계] 답변의 정확도와 출처 표기를 위해 직접 검색 수행
        // =================================================================
        System.out.println("🔍 사용자 질문: " + userMessage);

        // 1. 질문을 벡터로 변환
        Response<Embedding> embeddingResponse = embeddingModel.embed(userMessage);

        // 2. DB 검색 요청 생성 (필터 없음 - 전체 데이터에서 가장 유사한 것 검색)
        EmbeddingSearchRequest searchRequest = EmbeddingSearchRequest.builder()
                .queryEmbedding(embeddingResponse.content())
                .maxResults(15)        // 15개 조각 가져오기
                .minScore(0.5)         // 유사도 0.5 이상만
                .build();

        // 3. 실제 검색 수행
        EmbeddingSearchResult<TextSegment> searchResult = embeddingStore.search(searchRequest);
        List<EmbeddingMatch<TextSegment>> matches = searchResult.matches();

        // 4. 문맥(Context) 텍스트 생성
        String context = matches.stream()
                .map(match -> match.embedded().text())
                .collect(Collectors.joining("\n\n"));

        // [디버깅] 검색된 파일명 콘솔 출력
        System.out.println("✅ [검색된 문서 개수]: " + matches.size());
        matches.forEach(m -> System.out.println("   - " + m.embedded().metadata().getString("source_file")));

        // 데이터가 아예 없으면 조기 종료
        if (context.isEmpty()) {
            return "죄송합니다. 질문하신 내용과 관련된 채용 공고나 면접 질문 데이터를 찾지 못했습니다. (SK하이닉스, 삼성SDS, 백엔드 기술 관련 질문을 해보세요)";
        }

        // =================================================================
        // [답변 생성 단계] 검색된 문맥을 프롬프트에 넣어서 AI에게 전달
        // =================================================================
        String augmentedUserMessage = """
                [참고 자료 (채용 공고 및 면접 예상 질문)]
                %s
                
                [사용자 질문/요청]
                %s
                """.formatted(context, userMessage);

        // AI가 답변 생성
        Result<String> result = advisor.chat(sessionId, augmentedUserMessage);

        // =================================================================
        // [출처 표기 단계] 답변 뒤에 파일명 붙이기
        // =================================================================
        StringBuilder responseBuilder = new StringBuilder(result.content());

        if (!matches.isEmpty()) {
            responseBuilder.append("\n\n---\n📚 **근거 자료 (References):**\n");

            // 파일명별로 가장 점수가 높은(유사한) 조각 하나씩만 뽑아서 스니펫으로 보여줌
            Map<String, String> bestSnippets = new java.util.HashMap<>();

            for (EmbeddingMatch<TextSegment> match : matches) {
                String fileName = match.embedded().metadata().getString("source_file");
                if (fileName == null) continue;

                // [핵심 1] 태그 제거: "[... 데이터] \n" 형태의 헤더를 지움
                String rawText = match.embedded().text();
                String cleanText = rawText.replaceAll("\\[.*?\\] \\n", "").trim();

                // [핵심 2] 줄바꿈을 공백으로 변경 (한 줄로 예쁘게 보이게)
                cleanText = cleanText.replace("\n", " ");

                // [핵심 3] 길이 확장: 50자 -> 150자 (내용이 보이도록)
                if (cleanText.length() > 150) {
                    cleanText = cleanText.substring(0, 150) + "...";
                }

                // 파일별로 이미 저장된 게 없으면 추가 (가장 점수 높은 1타 조각만 저장됨)
                bestSnippets.putIfAbsent(fileName, cleanText);
            }

            for (java.util.Map.Entry<String, String> entry : bestSnippets.entrySet()) {
                responseBuilder.append("- 🔗 **").append(entry.getKey()).append("**\n");
                // 인용구 문법(>) 사용
                responseBuilder.append("  > *\"").append(entry.getValue()).append("\"*\n");
            }
        }

        return responseBuilder.toString();
    }
}