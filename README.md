# Insurance Contract Assistant

A REST API that answers questions about an insurance contract (PDF) and cites the page.
![Demo](docs/demo.png)
## Tech stack
Java 21, Spring Boot, Spring AI, Google Gemini

## How it works
The PDF is split into chunks, turned into embeddings, and the most relevant chunks are sent to the model (RAG).

## Run
1. Set the `GEMINI_API_KEY` environment variable.
2. Start the application.
3. Upload: `curl -F "file=@contract.pdf" http://localhost:8080/api/upload`
4. Ask: `http://localhost:8080/api/ask?question=...`

## Limitations
Single document, no web interface yet. Answers should be checked against the source page.