package com.nawal.insurance_assistant;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class InsuranceController {

    private final File indexFile = new File("index.json");
    private final ChatClient chat;
    private final EmbeddingModel embeddings;
    private SimpleVectorStore store;

    public InsuranceController(ChatClient.Builder builder, EmbeddingModel embeddings) {
        this.chat = builder.build();
        this.embeddings = embeddings;
        if (indexFile.exists()) {
            store = SimpleVectorStore.builder(embeddings).build();
            store.load(indexFile);
        }
    }

    @PostMapping("/upload")
    public String upload(@RequestParam("file") MultipartFile file)
            throws IOException, InterruptedException {
        var pages = new PagePdfDocumentReader(new ByteArrayResource(file.getBytes())).get();
        var chunks = TokenTextSplitter.builder().build().apply(pages);
        var newStore = SimpleVectorStore.builder(embeddings).build();

        for (int i = 0; i < chunks.size(); i++) {
            newStore.add(List.of(chunks.get(i)));
            System.out.println("Fragment " + (i + 1) + "/" + chunks.size());
            Thread.sleep(1500);
        }

        newStore.save(indexFile);
        store = newStore;
        return "PDF indexé : " + chunks.size() + " fragments";
    }

    @GetMapping("/ask")
    public String ask(@RequestParam String question) {
        if (store == null) {
            return "Veuillez d'abord envoyer un PDF.";
        }
        var docs = store.similaritySearch(
                SearchRequest.builder().query(question).topK(8).build());

        String context = docs.stream()
                .map(d -> "[page " + d.getMetadata().get("page_number") + "] " + d.getText())
                .collect(Collectors.joining("\n\n"));

        return chat.prompt()
                .system("Réponds uniquement à partir du contexte fourni et cite la page. \"\n" +
                        "        + \"Si la réponse n'y est pas, dis que tu ne sais pas. \"\n" +
                        "        + \"Réponds en 3 phrases maximum, sans Markdown.")
                .user("Contexte :\n" + context + "\n\nQuestion : " + question)
                .call()
                .content();
    }
}