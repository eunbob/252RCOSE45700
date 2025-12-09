package com.koreauniv.interview_bot;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.document.parser.TextDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.data.embedding.Embedding;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class IngestionService {

    private final EmbeddingStore<TextSegment> embeddingStore;
    private final EmbeddingModel embeddingModel;

    @PostConstruct
    public void init() throws IOException {
        System.out.println("🚀 [데이터 적재] 취업 데이터(JD/CS) 로딩 시작...");

        Path documentPath = Paths.get("src/main/resources/data");
        // 문맥 유지를 위해 넉넉하게 1000자 단위로 자릅니다.
        DocumentSplitter splitter = DocumentSplitters.recursive(1000, 100);

        try (Stream<Path> paths = Files.list(documentPath)) {
            paths.filter(path -> path.toString().endsWith(".md"))
                    .forEach(file -> {
                        String fileName = file.getFileName().toString();

                        // 1. 파일 성격 분석 (JD vs CS)
                        String docType = analyzeDocType(fileName);

                        Document document = FileSystemDocumentLoader.loadDocument(file, new TextDocumentParser());
                        document.metadata().put("source_file", fileName);
                        document.metadata().put("doc_type", docType); // 메타데이터 저장

                        List<TextSegment> segments = splitter.split(document);

                        // 2. Context Injection (문맥 주입)
                        List<TextSegment> injectedSegments = segments.stream()
                                .map(segment -> TextSegment.from(
                                        "[" + docType + " 데이터] \n" + segment.text(),
                                        segment.metadata()
                                ))
                                .toList();

                        List<Embedding> embeddings = embeddingModel.embedAll(injectedSegments).content();
                        embeddingStore.addAll(embeddings, injectedSegments);

                        System.out.println("✅ 저장 완료: " + fileName + " -> [" + docType + "]");
                    });
        }
        System.out.println("🎉 면접관 AI 학습 완료!");
    }

    private String analyzeDocType(String fileName) {
        if (fileName.contains("jd") || fileName.contains("공고")) {
            return "채용 공고(Job Description)";
        } else if (fileName.contains("question") || fileName.contains("면접")) {
            return "기술 면접 질문(CS)";
        }
        return "일반 자료";
    }
}